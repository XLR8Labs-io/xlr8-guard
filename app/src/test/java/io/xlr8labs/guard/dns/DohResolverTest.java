package io.xlr8labs.guard.dns;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.fail;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class DohResolverTest
{
    private final AtomicInteger requests = new AtomicInteger();
    private ServerSocket server;
    private DohResolver resolver;

    /** What the provider answers to a query of a type, or null for an HTTP error. */
    private interface Provider
    {
        byte[] answer(int type, byte[] query);
    }

    private Provider provider;

    @Before
    public void startProvider() throws IOException
    {
        server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        Thread thread = new Thread(() ->
        {
            while (!server.isClosed())
            {
                try (Socket socket = server.accept())
                {
                    serve(socket);
                }
                catch (IOException e)
                {
                    // Closed by stopProvider
                }
            }
        });
        thread.setDaemon(true);
        thread.start();

        resolver = new DohResolver(new URL("http://127.0.0.1:" + server.getLocalPort() + "/dns-query"));
    }

    @After
    public void stopProvider() throws IOException
    {
        server.close();
    }

    /** Answers one HTTP request on a connection the client may not reuse. */
    private void serve(Socket socket) throws IOException
    {
        DataInputStream in = new DataInputStream(socket.getInputStream());
        int length = 0;
        for (String line; !(line = readLine(in)).isEmpty(); )
        {
            if (line.toLowerCase(Locale.ROOT).startsWith("content-length:"))
                length = Integer.parseInt(line.substring(15).trim());
        }

        byte[] query = new byte[length];
        in.readFully(query);
        requests.incrementAndGet();
        byte[] answer = provider.answer(query[query.length - 3], query);

        OutputStream out = socket.getOutputStream();
        String head = answer == null
                ? "HTTP/1.1 500 Server Error\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
                : "HTTP/1.1 200 OK\r\nContent-Type: application/dns-message\r\nContent-Length: " + answer.length + "\r\nConnection: close\r\n\r\n";
        out.write(head.getBytes(StandardCharsets.US_ASCII));
        if (answer != null)
            out.write(answer);
        out.flush();
    }

    @Test
    public void returnsIpv4AddressesFirstAndCachesThem() throws IOException
    {
        provider = (type, query) -> type == DnsMessage.TYPE_A
                ? new DnsResponses().record(DnsMessage.TYPE_A, 300, DnsResponses.ip(192, 0, 2, 1)).answer(query)
                : new DnsResponses().record(DnsMessage.TYPE_AAAA, 300, DnsResponses.ip(0x20, 1, 0xd, 0xb8, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1)).answer(query);

        InetAddress[] addresses = resolver.resolve("ads.example.com");

        assertEquals(2, addresses.length);
        assertArrayEquals(DnsResponses.ip(192, 0, 2, 1), addresses[0].getAddress());
        assertEquals("ads.example.com", addresses[0].getHostName());
        assertEquals(16, addresses[1].getAddress().length);

        resolver.resolve("ADS.example.com");
        assertEquals(2, requests.get());
    }

    @Test
    public void treatsAnAnswerOfZerosAsBlocked() throws IOException
    {
        provider = (type, query) -> type == DnsMessage.TYPE_A
                ? new DnsResponses().record(DnsMessage.TYPE_A, 10, DnsResponses.ip(0, 0, 0, 0)).answer(query)
                : new DnsResponses().record(DnsMessage.TYPE_AAAA, 10, new byte[16]).answer(query);

        assertUnknownHost("tracker.example.com");
        assertUnknownHost("tracker.example.com");
        assertEquals(2, requests.get());
    }

    @Test
    public void stopsAtANameThatDoesNotExist() throws IOException
    {
        provider = (type, query) -> DnsResponses.error(query, DnsResponses.RCODE_NAME_ERROR);

        assertUnknownHost("gone.example.com");
        assertEquals(1, requests.get());
    }

    @Test
    public void reportsAProviderFailureAsSomethingOtherThanAnUnknownHost()
    {
        provider = (type, query) -> null;

        assertProviderFailure("ads.example.com");
    }

    @Test
    public void leavesAFailedProviderAloneForAWhile()
    {
        provider = (type, query) -> null;

        assertProviderFailure("ads.example.com");
        assertProviderFailure("other.example.com");
        assertEquals(1, requests.get());
    }

    private void assertProviderFailure(String host)
    {
        try
        {
            resolver.resolve(host);
            fail("Expected the lookup to fail");
        }
        catch (IOException e)
        {
            // The hook falls back to the phone's DNS for these, but passes an UnknownHostException to the app
            assertFalse(e instanceof UnknownHostException);
        }
    }

    private void assertUnknownHost(String host) throws IOException
    {
        try
        {
            resolver.resolve(host);
            fail("Expected " + host + " not to resolve");
        }
        catch (UnknownHostException expected)
        {
            assertEquals("Unable to resolve host \"" + host + "\": No address associated with hostname", expected.getMessage());
        }
    }

    private static String readLine(DataInputStream in) throws IOException
    {
        StringBuilder line = new StringBuilder();
        for (int c; (c = in.read()) != '\n'; )
        {
            if (c == -1)
                throw new IOException("Connection closed");
            if (c != '\r')
                line.append((char) c);
        }
        return line.toString();
    }

    @Test
    public void providerHostIsLowerCase() throws IOException
    {
        assertEquals("dns.example.com", new DohResolver(new URL("https://DNS.Example.com/dns-query")).providerHost());
    }
}
