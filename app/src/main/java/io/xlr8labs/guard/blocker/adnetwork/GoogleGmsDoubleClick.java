package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class GoogleGmsDoubleClick extends Blocker
{
    private static final String PUBLISHER_BANNER = "com.google.android.gms.ads.doubleclick.PublisherAdView";
    private static final String BANNER_PREFIX = "com.google.android.gms.ads.doubleclick";

    private static final String INTER_ADS = "com.google.android.gms.ads.doubleclick.PublisherInterstitialAd";

    // SDK 20 renamed the DoubleClick classes to Ad Manager; its banner is handled with AdView in GoogleGms
    private static final String AD_MANAGER_INTERSTITIAL = "com.google.android.gms.ads.admanager.AdManagerInterstitialAd";

    public boolean handleLoadPackage(final String packageName, LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, PUBLISHER_BANNER, "loadAd", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "show", lpparam);

        result |= ApiBlocking.blockAdLoad(packageName, AD_MANAGER_INTERSTITIAL, "load", GoogleGms.NO_FILL, lpparam);

        return result;
    }

    @Override
    public String getBannerPrefix()
    {
        return BANNER_PREFIX;
    }

    @Override
    public String getBanner()
    {
        return PUBLISHER_BANNER;
    }
}
