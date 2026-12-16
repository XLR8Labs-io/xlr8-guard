package io.xlr8labs.guard.dns;

import io.xlr8labs.guard.providers.Provider;
import io.xlr8labs.guard.providers.ProviderSettings;

/**
 * What happens to one address lookup in a cleaned app.
 */
final class LookupRules
{
    enum Outcome
    {
        /** The user blocked this address for the app */
        BLOCK_HOST,
        /** The user blocked a provider that has no blocker, so its lookups are what can be stopped */
        BLOCK_PROVIDER,
        /** An ad lookup worth showing on the app's page */
        RECORD,
        /** The app's own traffic, which is not recorded */
        IGNORE
    }

    private LookupRules()
    {
    }

    /**
     * @param provider the provider credited with the lookup, or null
     * @param adHost   whether the host is on the bundled ad host list
     */
    static Outcome decide(String host, ProviderSettings settings, Provider provider, boolean adHost)
    {
        if (settings.isHostBlocked(host))
            return Outcome.BLOCK_HOST;

        if (provider != null && !provider.hasBlocker() && settings.isBlocked(provider.id))
            return Outcome.BLOCK_PROVIDER;

        return provider != null || adHost ? Outcome.RECORD : Outcome.IGNORE;
    }
}
