package io.xlr8labs.guard.dns;

import static org.junit.Assert.assertEquals;

import java.util.Collections;

import org.junit.Test;

import io.xlr8labs.guard.providers.ProviderCatalogue;
import io.xlr8labs.guard.providers.ProviderSettings;

public class LookupRulesTest
{
    private final ProviderSettings blockPangleAndHost = new ProviderSettings(false,
            Collections.singleton("pangle"), Collections.singleton("tracker.example.com"));

    @Test
    public void blockedHostIsBlockedWhoeverAsks()
    {
        assertEquals(LookupRules.Outcome.BLOCK_HOST, LookupRules.decide("cdn.tracker.example.com", blockPangleAndHost, null, false));
    }

    @Test
    public void blockedProviderWithoutBlockerHasItsLookupsBlocked()
    {
        assertEquals(LookupRules.Outcome.BLOCK_PROVIDER,
                LookupRules.decide("api16-access-sg.pangle.io", blockPangleAndHost, ProviderCatalogue.byId("pangle"), false));
    }

    @Test
    public void blockedProviderWithBlockerIsLeftToItsBlocker()
    {
        ProviderSettings blockVungle = new ProviderSettings(false, Collections.singleton("vungle"), Collections.<String>emptySet());

        assertEquals(LookupRules.Outcome.RECORD, LookupRules.decide("api.vungle.com", blockVungle, ProviderCatalogue.byId("vungle"), false));
    }

    @Test
    public void onlyProviderOrAdHostLookupsAreRecorded()
    {
        assertEquals(LookupRules.Outcome.RECORD, LookupRules.decide("pagead2.googlesyndication.com", blockPangleAndHost, null, true));
        assertEquals(LookupRules.Outcome.IGNORE, LookupRules.decide("api.telegram.org", blockPangleAndHost, null, false));
    }
}
