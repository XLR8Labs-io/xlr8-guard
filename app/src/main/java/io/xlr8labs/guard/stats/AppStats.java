package io.xlr8labs.guard.stats;

/**
 * What XLR8 Guard has recorded for one app: the ad networks found in it and how many ads were blocked.
 */
public final class AppStats
{
    private final String packageName;
    private final String adNetworks;
    private final int blockedAds;

    AppStats(String packageName, String adNetworks, int blockedAds)
    {
        this.packageName = packageName;
        this.adNetworks = adNetworks;
        this.blockedAds = blockedAds;
    }

    public String getPackageName()
    {
        return packageName;
    }

    /** Network names separated by spaces */
    public String getAdNetworks()
    {
        return adNetworks;
    }

    public int getBlockedAds()
    {
        return blockedAds;
    }
}
