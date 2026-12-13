package io.xlr8labs.guard.dns;

import java.io.ByteArrayOutputStream;
import java.util.Arrays;

/** Builds DNS answers to a query, the way a provider would send them. */
final class DnsResponses
{
    static final int TYPE_CNAME = 5;
    static final int RCODE_SERVER_FAILURE = 2;
    static final int RCODE_NAME_ERROR = 3;

    private final ByteArrayOutputStream records = new ByteArrayOutputStream();
    private int count;

    DnsResponses record(int type, long ttl, byte[] data)
    {
        // A pointer to the name in the question
        writeShort(0xC00C);
        writeShort(type);
        writeShort(1);
        writeShort((int) (ttl >> 16));
        writeShort((int) ttl);
        writeShort(data.length);
        records.write(data, 0, data.length);
        count++;
        return this;
    }

    byte[] answer(byte[] query)
    {
        return build(query, 0);
    }

    static byte[] error(byte[] query, int rcode)
    {
        return new DnsResponses().build(query, rcode);
    }

    static byte[] ip(int... parts)
    {
        byte[] address = new byte[parts.length];
        for (int i = 0; i < parts.length; i++)
            address[i] = (byte) parts[i];
        return address;
    }

    private byte[] build(byte[] query, int rcode)
    {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0);
        out.write(0);
        out.write(0x81);
        out.write(0x80 | rcode);
        out.write(0);
        out.write(1);
        out.write(count >> 8);
        out.write(count);
        out.write(new byte[4], 0, 4);

        byte[] question = Arrays.copyOfRange(query, 12, query.length);
        out.write(question, 0, question.length);
        byte[] answers = records.toByteArray();
        out.write(answers, 0, answers.length);

        return out.toByteArray();
    }

    private void writeShort(int value)
    {
        records.write(value >> 8);
        records.write(value);
    }
}
