package io.xlr8labs.guard.providers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import io.xlr8labs.guard.Main;
import io.xlr8labs.guard.blocker.Blocker;

public class ProviderCatalogueTest
{
    @Test
    public void everyBlockerBelongsToExactlyOneProvider()
    {
        List<String> problems = new ArrayList<>();

        for (Blocker blocker : Main.blockers)
        {
            int owners = 0;
            for (Provider provider : ProviderCatalogue.ALL)
            {
                if (provider.blockers.contains(blocker.getName()))
                    owners++;
            }

            if (owners != 1)
                problems.add(blocker.getName() + " belongs to " + owners + " providers");
        }

        assertTrue(String.join("\n", problems), problems.isEmpty());
    }

    @Test
    public void googleBlockersShareOneProvider()
    {
        Provider google = ProviderCatalogue.forBlocker("GoogleGms");

        assertEquals("google", google.id);
        assertSame(google, ProviderCatalogue.forBlocker("GoogleAdmob"));
        assertSame(google, ProviderCatalogue.forBlocker("GoogleGmsDoubleClick"));
    }

    @Test
    public void levelPlayAndIronsourceShareOneProvider()
    {
        assertEquals("levelplay", ProviderCatalogue.forBlocker("LevelPlay").id);
        assertSame(ProviderCatalogue.forBlocker("LevelPlay"), ProviderCatalogue.forBlocker("Ironsource"));
    }

    @Test
    public void longestPackageWins()
    {
        assertEquals("unityads", ProviderCatalogue.forClass("com.unity3d.services.ads.adunit.AdUnitActivity").id);
        assertEquals("levelplay", ProviderCatalogue.forClass("com.unity3d.mediation.interstitial.LevelPlayInterstitialAd").id);
        assertNull(ProviderCatalogue.forClass("android.webkit.WebView"));
    }

    @Test
    public void stackIsCreditedToTheNearestProviderFrame()
    {
        StackTraceElement[] stack = stack(
                "io.xlr8labs.guard.dns.LookupHook$1",
                "java.net.InetAddress",
                "com.vungle.ads.internal.network.VungleApiClient",
                "com.unity3d.ads.UnityAds");

        assertEquals("vungle", ProviderCatalogue.forStack(stack).id);
    }

    @Test
    public void appOnlyStackIsNotCredited()
    {
        assertNull(ProviderCatalogue.forStack(stack("org.telegram.ui.ChatActivity", "android.app.Activity")));
    }

    @Test
    public void ownAdsProvidersAreNeverCreditedForLookups()
    {
        assertNull(ProviderCatalogue.forStack(stack("org.telegram.tgnet.ConnectionsManager", "org.telegram.ui.ChatActivity")));
        assertEquals("telegram", ProviderCatalogue.forClass("org.telegram.tgnet.TLRPC$TL_messages_getSponsoredMessages").id);
    }

    @Test
    public void providersWithoutBlockerAreKnown()
    {
        Provider pangle = ProviderCatalogue.byId("pangle");

        assertNotNull(pangle);
        assertFalse(pangle.hasBlocker());
    }

    private static StackTraceElement[] stack(String... classNames)
    {
        StackTraceElement[] frames = new StackTraceElement[classNames.length];
        for (int i = 0; i < classNames.length; i++)
            frames[i] = new StackTraceElement(classNames[i], "run", null, 0);
        return frames;
    }

    @Test
    public void blockedTelegramRequestIsCreditedToTelegram()
    {
        AdEvent event = ProviderCatalogue.blockedEvent("org.telegram.tgnet.TLRPC$TL_messages_getSponsoredMessages", 7);

        assertEquals("telegram", event.providerId);
        assertEquals("TL_messages_getSponsoredMessages", event.detail);
    }

    @Test
    public void blockedSiteNamesItsClassWithoutTheMethod()
    {
        AdEvent event = ProviderCatalogue.blockedEvent("com.vungle.ads.BaseFullscreenAd#load", 7);

        assertEquals("vungle", event.providerId);
        assertEquals("BaseFullscreenAd", event.detail);
        assertNull(ProviderCatalogue.blockedEvent(null, 7).detail);
    }
}
