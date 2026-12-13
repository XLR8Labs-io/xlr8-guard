package io.xlr8labs.guard.dns;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Builds DNS queries and reads the addresses out of answers, in the wire format of RFC 1035 that DNS over HTTPS
 * carries.
 */
final class DnsMessage
{
    static final int TYPE_A = 1;
    static final int TYPE_AAAA = 28;

    private static final int CLASS_IN = 1;
    private static final int FLAG_RESPONSE = 0x8000;
    private static final int FLAG_RECURSION_DESIRED = 0x0100;
    private static final int RCODE_NAME_ERROR = 3;

    private DnsMessage()
    {
    }

    /**
     * @throws IllegalArgumentException if the host cannot be written as a DNS name, such as one with non-ASCII
     *                                  characters
     */
    static byte[] query(String host, int type)
    {
        String name = host.endsWith(".") ? host.substring(0, host.length() - 1) : host;
        ByteArrayOutputStream out = new ByteArrayOutputStream(name.length() + 18);

        // RFC 8484 asks for ID 0, so identical queries can be cached by HTTP
        writeShort(out, 0);
        writeShort(out, FLAG_RECURSION_DESIRED);
        writeShort(out, 1);
        writeShort(out, 0);
        writeShort(out, 0);
        writeShort(out, 0);

        for (String label : name.split("\\.", -1))
        {
            if (label.isEmpty() || label.length() > 63 || !isAscii(label))
                throw new IllegalArgumentException("Not a DNS name: " + host);

            byte[] bytes = label.getBytes(StandardCharsets.US_ASCII);

            out.write(bytes.length);
            out.write(bytes, 0, bytes.length);
        }
        out.write(0);

        writeShort(out, type);
        writeShort(out, CLASS_IN);

        return out.toByteArray();
    }

    static Answer parse(byte[] message, int type) throws IOException
    {
        try
        {
            ByteBuffer in = ByteBuffer.wrap(message);
            in.getShort();
            int flags = readShort(in);
            int questions = readShort(in);
            int answers = readShort(in);
            in.getShort();
            in.getShort();

            if ((flags & FLAG_RESPONSE) == 0)
                throw new IOException("Not a DNS response");

            int rcode = flags & 0xF;
            if (rcode == RCODE_NAME_ERROR)
                return Answer.NAME_ERROR;
            if (rcode != 0)
                throw new IOException("DNS server answered with code " + rcode);

            for (int i = 0; i < questions; i++)
            {
                skipName(in);
                in.position(in.position() + 4);
            }

            List<byte[]> addresses = new ArrayList<>();
            long ttl = Long.MAX_VALUE;

            // Records of other types, such as the CNAMEs leading to these addresses, are skipped
            for (int i = 0; i < answers; i++)
            {
                skipName(in);
                int recordType = readShort(in);
                in.getShort();
                long recordTtl = in.getInt() & 0xFFFFFFFFL;
                int length = readShort(in);

                if (recordType != type)
                {
                    in.position(in.position() + length);
                    continue;
                }

                if (length != (type == TYPE_A ? 4 : 16))
                    throw new IOException("Address of the wrong length in DNS answer");

                byte[] address = new byte[length];
                in.get(address);
                addresses.add(address);
                ttl = Math.min(ttl, recordTtl);
            }

            return new Answer(false, addresses, addresses.isEmpty() ? 0 : ttl);
        }
        catch (BufferUnderflowException | IllegalArgumentException e)
        {
            // ByteBuffer.position throws IllegalArgumentException when a length points past the end
            throw new IOException("Malformed DNS answer", e);
        }
    }

    private static void skipName(ByteBuffer in)
    {
        while (true)
        {
            int length = in.get() & 0xFF;

            if (length == 0)
                return;

            // A compression pointer ends the name; where it points does not matter here
            if ((length & 0xC0) == 0xC0)
            {
                in.get();
                return;
            }

            in.position(in.position() + length);
        }
    }

    private static boolean isAscii(String text)
    {
        for (int i = 0; i < text.length(); i++)
        {
            if (text.charAt(i) > 0x7F)
                return false;
        }

        return true;
    }

    private static int readShort(ByteBuffer in)
    {
        return in.getShort() & 0xFFFF;
    }

    private static void writeShort(ByteArrayOutputStream out, int value)
    {
        out.write(value >> 8);
        out.write(value);
    }

    static final class Answer
    {
        static final Answer NAME_ERROR = new Answer(true, Collections.<byte[]>emptyList(), 0);

        /** The name does not exist (NXDOMAIN). */
        final boolean nameError;
        final List<byte[]> addresses;
        final long ttlSeconds;

        Answer(boolean nameError, List<byte[]> addresses, long ttlSeconds)
        {
            this.nameError = nameError;
            this.addresses = addresses;
            this.ttlSeconds = ttlSeconds;
        }
    }
}
