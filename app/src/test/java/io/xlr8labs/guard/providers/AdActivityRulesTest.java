package io.xlr8labs.guard.providers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class AdActivityRulesTest
{
    private static final StackTraceElement[] VUNGLE_TAP = {
            new StackTraceElement("android.app.Instrumentation", "execStartActivity", null, 0),
            new StackTraceElement("com.vungle.ads.internal.ui.view.MRAIDAdWidget", "onClick", null, 0)};
    private static final StackTraceElement[] CHAT_TAP = {
            new StackTraceElement("android.app.Instrumentation", "execStartActivity", null, 0),
            new StackTraceElement("org.telegram.ui.ChatActivity", "openUrl", null, 0)};

    @Test
    public void providerScreenIsAShownAd()
    {
        AdEvent event = AdActivityRules.eventFor("com.vungle.ads.internal.ui.VungleActivity", null, null, null, CHAT_TAP, 5);

        assertEquals(AdEvent.Kind.SHOWN, event.kind);
        assertEquals("vungle", event.providerId);
        assertEquals("VungleActivity", event.detail);
    }

    @Test
    public void linkOpenedByProviderCodeIsRecordedWithItsHost()
    {
        AdEvent event = AdActivityRules.eventFor(null, "android.intent.action.VIEW", "https", "Vungle.com", VUNGLE_TAP, 5);

        assertEquals(AdEvent.Kind.LINK, event.kind);
        assertEquals("vungle", event.providerId);
        assertEquals("vungle.com", event.detail);
    }

    @Test
    public void linkTheUserOpensIsNeverRecorded()
    {
        assertNull(AdActivityRules.eventFor(null, "android.intent.action.VIEW", "https", "example.com", CHAT_TAP, 5));
    }

    @Test
    public void storeLinkOpenedByProviderCodeIsRecordedByScheme()
    {
        AdEvent event = AdActivityRules.eventFor(null, "android.intent.action.VIEW", "market", "details", VUNGLE_TAP, 5);

        assertEquals(AdEvent.Kind.LINK, event.kind);
        assertEquals("market", event.detail);
    }

    @Test
    public void appScreensAndOtherIntentsAreIgnored()
    {
        assertNull(AdActivityRules.eventFor("org.telegram.ui.LaunchActivity", null, null, null, VUNGLE_TAP, 5));
        assertNull(AdActivityRules.eventFor(null, "android.intent.action.SEND", null, null, VUNGLE_TAP, 5));
    }
}
