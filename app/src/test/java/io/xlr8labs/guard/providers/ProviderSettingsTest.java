package io.xlr8labs.guard.providers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.Set;

import org.junit.Test;

public class ProviderSettingsTest
{
    private static final Set<String> NONE = Collections.emptySet();

    @Test
    public void blockAllBlocksEveryProviderExceptExceptions()
    {
        ProviderSettings settings = new ProviderSettings(true, Collections.singleton("unityads"), NONE);

        assertTrue(settings.isBlocked("vungle"));
        assertFalse(settings.isBlocked("unityads"));
    }

    @Test
    public void chosenBlocksOnlyExceptions()
    {
        ProviderSettings settings = new ProviderSettings(false, Collections.singleton("vungle"), NONE);

        assertTrue(settings.isBlocked("vungle"));
        assertFalse(settings.isBlocked("unityads"));
    }

    @Test
    public void blockedHostCoversSubdomainsOnly()
    {
        ProviderSettings settings = new ProviderSettings(true, NONE, Collections.singleton("vungle.com"));

        assertTrue(settings.isHostBlocked("api.vungle.com"));
        assertTrue(settings.isHostBlocked("VUNGLE.COM."));
        assertFalse(settings.isHostBlocked("notvungle.com"));
        assertFalse(settings.isHostBlocked("vungle.com.evil.net"));
    }

    @Test
    public void allowingGoogleStopsEveryGoogleBlocker()
    {
        ProviderSettings settings = new ProviderSettings(true, Collections.singleton("google"), NONE);

        assertFalse(settings.runsBlocker("GoogleGms"));
        assertFalse(settings.runsBlocker("GoogleAdmob"));
        assertFalse(settings.runsBlocker("GoogleGmsDoubleClick"));
        assertTrue(settings.runsBlocker("Vungle"));
    }

    @Test
    public void skippedBlockersAreWorkedOutOnce()
    {
        ProviderSettings settings = new ProviderSettings(true, Collections.singleton("google"), NONE);

        assertTrue(settings.skippedBlockers().containsAll(java.util.Arrays.asList("GoogleGms", "GoogleAdmob", "GoogleGmsDoubleClick")));
        assertFalse(settings.skippedBlockers().contains("Vungle"));
    }
}
