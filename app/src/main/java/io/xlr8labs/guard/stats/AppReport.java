package io.xlr8labs.guard.stats;

import java.util.List;

import io.xlr8labs.guard.providers.AdEvent;

/**
 * What XLR8 Guard has recorded for one app, for its page.
 */
public final class AppReport
{
    public final int totalBlocked;
    public final int blockedToday;
    /** Most active first */
    public final List<ProviderReport> providers;
    /** Ad addresses no provider could be credited with */
    public final List<String> otherHosts;
    /** Newest first */
    public final List<AdEvent> recent;

    AppReport(int totalBlocked, int blockedToday, List<ProviderReport> providers, List<String> otherHosts, List<AdEvent> recent)
    {
        this.totalBlocked = totalBlocked;
        this.blockedToday = blockedToday;
        this.providers = providers;
        this.otherHosts = otherHosts;
        this.recent = recent;
    }

    public static final class ProviderReport
    {
        public final String providerId;
        public final int blocked;
        public final int shown;
        public final List<String> hosts;

        ProviderReport(String providerId, int blocked, int shown, List<String> hosts)
        {
            this.providerId = providerId;
            this.blocked = blocked;
            this.shown = shown;
            this.hosts = hosts;
        }
    }
}
