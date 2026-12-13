package io.xlr8labs.guard.blocker;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Decides whether a web page load is an ad, given the bundled ad hosts and the sites the user never wants filtered.
 * A site exception covers its subdomains, both as the page being loaded and as an ad host.
 */
public final class AdUrlMatcher
{
    private final Set<String> adPatterns = new HashSet<>();
    private final Set<String> exceptions = new HashSet<>();

    public AdUrlMatcher(Collection<String> adPatterns, Collection<String> exceptions)
    {
        for (String exception : exceptions)
        {
            String host = normalizeHost(exception);
            if (!host.isEmpty())
                this.exceptions.add(host);
        }

        // Filtered once here rather than on every page load
        for (String pattern : adPatterns)
        {
            if (!isException(pattern))
                this.adPatterns.add(pattern);
        }
    }

    /**
     * @return the ad pattern that matches the page address or its content, or null if the load may go ahead
     */
    public String findAdPattern(String url, String data)
    {
        if (url != null && isException(hostOf(url)))
            return null;

        for (String pattern : adPatterns)
        {
            if ((url != null && url.contains(pattern)) || (data != null && data.contains(pattern)))
                return pattern;
        }

        return null;
    }

    private boolean isException(String host)
    {
        for (String exception : exceptions)
        {
            if (host.equals(exception) || host.endsWith("." + exception))
                return true;
        }

        return false;
    }

    /**
     * Reduces what a user typed or pasted ("https://Example.com:8080/page") to a host ("example.com").
     */
    public static String normalizeHost(String input)
    {
        String host = input.trim().toLowerCase(Locale.ROOT);

        int scheme = host.indexOf("://");
        if (scheme >= 0)
            host = host.substring(scheme + 3);

        if (host.startsWith("*."))
            host = host.substring(2);

        return cutAt(host, "/?#:");
    }

    static String hostOf(String url)
    {
        int scheme = url.indexOf("://");

        return scheme < 0 ? "" : cutAt(url.substring(scheme + 3).toLowerCase(Locale.ROOT), "/?#:");
    }

    private static String cutAt(String text, String delimiters)
    {
        for (int i = 0; i < text.length(); i++)
        {
            if (delimiters.indexOf(text.charAt(i)) >= 0)
                return text.substring(0, i);
        }

        return text;
    }
}
