package io.xlr8labs.guard.blocker;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BlockedAdCounterTest
{
    private static final String LOAD = "com.example.ads.RewardedAd#loadAd";

    @Test
    public void countsAnAdObjectOnceHoweverOftenItIsBlocked()
    {
        BlockedAdCounter counter = new BlockedAdCounter();
        Object ad = new Object();

        assertTrue(counter.isNewAd(ad, LOAD, new Object[0]));
        assertFalse(counter.isNewAd(ad, LOAD, new Object[0]));
        assertFalse(counter.isNewAd(ad, "com.example.ads.RewardedAd#isAdReady", new Object[0]));
    }

    @Test
    public void countsEachAdObjectSeparately()
    {
        BlockedAdCounter counter = new BlockedAdCounter();

        assertTrue(counter.isNewAd(new Object(), LOAD, new Object[0]));
        assertTrue(counter.isNewAd(new Object(), LOAD, new Object[0]));
    }

    @Test
    public void countsStaticLoadsOncePerAdUnit()
    {
        BlockedAdCounter counter = new BlockedAdCounter();
        String load = "com.example.ads.InterstitialAd#load";

        assertTrue(counter.isNewAd(null, load, new Object[]{null, "unit-1", null}));
        assertFalse(counter.isNewAd(null, load, new Object[]{null, "unit-1", null}));
        assertTrue(counter.isNewAd(null, load, new Object[]{null, "unit-2", null}));
        assertTrue(counter.isNewAd(null, "com.example.ads.RewardedAd#load", new Object[]{null, "unit-1", null}));
    }

    @Test
    public void countsStaticCallsWithoutAnAdUnitOncePerMethod()
    {
        BlockedAdCounter counter = new BlockedAdCounter();

        assertTrue(counter.isNewAd(null, "com.example.ads.Sdk#show", new Object[0]));
        assertFalse(counter.isNewAd(null, "com.example.ads.Sdk#show", null));
    }
}
