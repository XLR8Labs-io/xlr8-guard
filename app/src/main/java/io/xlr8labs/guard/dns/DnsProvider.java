package io.xlr8labs.guard.dns;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Where cleaned apps send their DNS lookups. The setting is stored as one DNS over HTTPS address; the provider is
 * read back from it, so the hooks and the settings screen cannot disagree.
 */
public enum DnsProvider
{
    OFF, ADGUARD, NEXTDNS, CUSTOM;

    // AdGuard's default servers, which block ads and trackers
    static final String ADGUARD_URL = "https://dns.adguard-dns.com/dns-query";
    private static final String NEXTDNS_URL = "https://dns.nextdns.io/";
    private static final Pattern NEXTDNS_ID = Pattern.compile("[a-z0-9]{1,32}");

    /**
     * The provider a stored address belongs to. Anything that is not a usable https address counts as off.
     */
    public static DnsProvider of(String url)
    {
        if (url == null || !url.equals(CUSTOM.url(url)))
            return OFF;

        if (url.equals(ADGUARD_URL))
            return ADGUARD;

        if (url.startsWith(NEXTDNS_URL) && NEXTDNS_ID.matcher(url.substring(NEXTDNS_URL.length())).matches())
            return NEXTDNS;

        return CUSTOM;
    }

    /**
     * What the user typed for a stored address: the configuration ID for NextDNS, the address for a custom
     * provider, and nothing for the others.
     */
    public static String detail(String url)
    {
        switch (of(url))
        {
            case NEXTDNS:
                return url.substring(NEXTDNS_URL.length());
            case CUSTOM:
                return url;
            default:
                return "";
        }
    }

    /**
     * Builds the address to store from what the user typed for this provider.
     *
     * @return the address, an empty string for {@link #OFF}, or null if the input cannot be used
     */
    public String url(String input)
    {
        switch (this)
        {
            case OFF:
                return "";
            case ADGUARD:
                return ADGUARD_URL;
            case NEXTDNS:
                String id = input.trim().toLowerCase(Locale.ROOT);
                return NEXTDNS_ID.matcher(id).matches() ? NEXTDNS_URL + id : null;
            default:
                return httpsUrl(input.trim());
        }
    }

    private static String httpsUrl(String input)
    {
        try
        {
            URI uri = new URI(input);

            // Plain http would show every lookup to the network, which is what the user is getting away from
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null || uri.getRawUserInfo() != null || uri.getRawFragment() != null)
                return null;

            return uri.toString();
        }
        catch (URISyntaxException e)
        {
            return null;
        }
    }
}
