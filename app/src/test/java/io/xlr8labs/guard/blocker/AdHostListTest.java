package io.xlr8labs.guard.blocker;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.HashSet;

import org.junit.Test;

public class AdHostListTest
{
    private final AdHostList list = new AdHostList(new HashSet<>(Arrays.asList("googlesyndication.com", "ads.example.org")));

    @Test
    public void listedHostAndItsSubdomainsMatch()
    {
        assertTrue(list.contains("googlesyndication.com"));
        assertTrue(list.contains("pagead2.GOOGLESYNDICATION.com."));
    }

    @Test
    public void lookalikeAndParentHostsDoNotMatch()
    {
        assertFalse(list.contains("notgooglesyndication.com"));
        assertFalse(list.contains("example.org"));
    }
}
