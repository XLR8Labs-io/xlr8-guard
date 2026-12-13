package io.xlr8labs.guard.dns;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class DnsProviderTest
{
    @Test
    public void readsTheProviderBackFromTheStoredAddress()
    {
        assertEquals(DnsProvider.OFF, DnsProvider.of(DnsProvider.OFF.url("")));
        assertEquals(DnsProvider.ADGUARD, DnsProvider.of(DnsProvider.ADGUARD.url("")));
        assertEquals(DnsProvider.NEXTDNS, DnsProvider.of(DnsProvider.NEXTDNS.url("abc123")));
        assertEquals(DnsProvider.CUSTOM, DnsProvider.of(DnsProvider.CUSTOM.url("https://dns.example.com/dns-query")));
    }

    @Test
    public void buildsTheNextDnsAddressFromTheConfigurationId()
    {
        String url = DnsProvider.NEXTDNS.url(" ABC123 ");

        assertEquals("https://dns.nextdns.io/abc123", url);
        assertEquals("abc123", DnsProvider.detail(url));
    }

    @Test
    public void refusesAConfigurationIdThatIsNotOne()
    {
        assertNull(DnsProvider.NEXTDNS.url(""));
        assertNull(DnsProvider.NEXTDNS.url("abc/123"));
        assertNull(DnsProvider.NEXTDNS.url("https://dns.nextdns.io/abc123"));
    }

    @Test
    public void acceptsOnlyHttpsAddressesForOtherProviders()
    {
        assertEquals("https://dns.example.com/dns-query", DnsProvider.CUSTOM.url("  https://dns.example.com/dns-query "));
        assertNull(DnsProvider.CUSTOM.url("http://dns.example.com/dns-query"));
        assertNull(DnsProvider.CUSTOM.url("dns.example.com"));
        assertNull(DnsProvider.CUSTOM.url("https://user:secret@dns.example.com/dns-query"));
        assertNull(DnsProvider.CUSTOM.url("https://dns.example.com/dns query"));
    }

    @Test
    public void treatsAnUnusableStoredAddressAsOff()
    {
        assertEquals(DnsProvider.OFF, DnsProvider.of(null));
        assertEquals(DnsProvider.OFF, DnsProvider.of("http://dns.example.com/dns-query"));
        assertEquals(DnsProvider.OFF, DnsProvider.of(" https://dns.example.com/dns-query"));
        assertEquals("", DnsProvider.detail("http://dns.example.com/dns-query"));
    }
}
