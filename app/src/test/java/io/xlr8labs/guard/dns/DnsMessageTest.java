package io.xlr8labs.guard.dns;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.Arrays;

import org.junit.Test;

public class DnsMessageTest
{
    @Test
    public void writesTheNameAsLabelsAfterTheHeader()
    {
        byte[] query = DnsMessage.query("ads.example.com.", DnsMessage.TYPE_AAAA);

        byte[] expected = {
                0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 0, 0,
                3, 'a', 'd', 's', 7, 'e', 'x', 'a', 'm', 'p', 'l', 'e', 3, 'c', 'o', 'm', 0,
                0, 28, 0, 1};
        assertArrayEquals(expected, query);
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesANameThatIsNotAscii()
    {
        DnsMessage.query("bücher.example", DnsMessage.TYPE_A);
    }

    @Test(expected = IllegalArgumentException.class)
    public void refusesAnEmptyLabel()
    {
        DnsMessage.query("ads..example.com", DnsMessage.TYPE_A);
    }

    @Test
    public void readsTheAddressesBehindACname() throws IOException
    {
        byte[] query = DnsMessage.query("ads.example.com", DnsMessage.TYPE_A);
        byte[] response = new DnsResponses()
                .record(DnsResponses.TYPE_CNAME, 3600, new byte[]{3, 'c', 'd', 'n', 0})
                .record(DnsMessage.TYPE_A, 300, DnsResponses.ip(192, 0, 2, 1))
                .record(DnsMessage.TYPE_A, 120, DnsResponses.ip(192, 0, 2, 2))
                .answer(query);

        DnsMessage.Answer answer = DnsMessage.parse(response, DnsMessage.TYPE_A);

        assertEquals(2, answer.addresses.size());
        assertArrayEquals(DnsResponses.ip(192, 0, 2, 2), answer.addresses.get(1));
        assertEquals(120, answer.ttlSeconds);
    }

    @Test
    public void reportsANameThatDoesNotExist() throws IOException
    {
        byte[] query = DnsMessage.query("gone.example.com", DnsMessage.TYPE_A);

        assertTrue(DnsMessage.parse(DnsResponses.error(query, DnsResponses.RCODE_NAME_ERROR), DnsMessage.TYPE_A).nameError);
    }

    @Test(expected = IOException.class)
    public void treatsAServerFailureAsNoAnswer() throws IOException
    {
        byte[] query = DnsMessage.query("ads.example.com", DnsMessage.TYPE_A);

        DnsMessage.parse(DnsResponses.error(query, DnsResponses.RCODE_SERVER_FAILURE), DnsMessage.TYPE_A);
    }

    @Test(expected = IOException.class)
    public void refusesATruncatedAnswer() throws IOException
    {
        byte[] query = DnsMessage.query("ads.example.com", DnsMessage.TYPE_A);
        byte[] response = new DnsResponses().record(DnsMessage.TYPE_A, 300, DnsResponses.ip(192, 0, 2, 1)).answer(query);

        DnsMessage.parse(Arrays.copyOf(response, response.length - 2), DnsMessage.TYPE_A);
    }
}
