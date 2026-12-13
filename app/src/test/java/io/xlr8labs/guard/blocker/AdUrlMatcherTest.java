package io.xlr8labs.guard.blocker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

public class AdUrlMatcherTest
{
    private static final List<String> AD_HOSTS = Arrays.asList("ad.com", "doubleclick.net", "ads.example.org");

    @Test
    public void blocksAPageThatLoadsFromAnAdHost()
    {
        AdUrlMatcher matcher = new AdUrlMatcher(AD_HOSTS, Collections.<String>emptyList());

        assertEquals("doubleclick.net", matcher.findAdPattern("https://g.doubleclick.net/pagead", ""));
        assertEquals("ad.com", matcher.findAdPattern("", "<script src=\"https://ad.com/x.js\">"));
    }

    @Test
    public void neverBlocksAPageFromAnExceptedSiteOrItsSubdomains()
    {
        // "road.com" contains the ad host "ad.com", the false positive exceptions exist for
        AdUrlMatcher matcher = new AdUrlMatcher(AD_HOSTS, Collections.singletonList("road.com"));

        assertNull(matcher.findAdPattern("https://road.com/news", ""));
        assertNull(matcher.findAdPattern("https://www.road.com/news?ref=ad.com", ""));
        assertEquals("ad.com", matcher.findAdPattern("https://notroad.com/ad.com", ""));
    }

    @Test
    public void anExceptedHostIsNoLongerAnAdHost()
    {
        AdUrlMatcher matcher = new AdUrlMatcher(AD_HOSTS, Collections.singletonList("example.org"));

        assertNull(matcher.findAdPattern("https://site.net/", "<img src=\"https://ads.example.org/b.png\">"));
        assertEquals("doubleclick.net", matcher.findAdPattern("https://site.net/", "https://doubleclick.net/x"));
    }

    @Test
    public void reducesWhatTheUserTypedToAHost()
    {
        assertEquals("example.com", AdUrlMatcher.normalizeHost("  https://Example.com:8080/page?q=1 "));
        assertEquals("example.com", AdUrlMatcher.normalizeHost("*.example.com"));
        assertEquals("sub.example.com", AdUrlMatcher.normalizeHost("sub.example.com/"));
        assertEquals("", AdUrlMatcher.normalizeHost("   "));
    }

    @Test
    public void ignoresBlankExceptions()
    {
        AdUrlMatcher matcher = new AdUrlMatcher(AD_HOSTS, Arrays.asList("", "  "));

        assertEquals("ad.com", matcher.findAdPattern("https://ad.com/", ""));
    }
}
