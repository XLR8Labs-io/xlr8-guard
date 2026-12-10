package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class Waystorm extends Blocker
{
    private static final String BANNER = "com.waystorm.ads.WSAdBanner";
    private static final String BANNER_PREFIX = "com.waystorm.ads";
    private static final String INTER_ADS = "com.waystorm.ads.WSAdInterstitial";

    public boolean handleLoadPackage(final String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, BANNER, "loadAd", lpparam);
        result |= ApiBlocking.removeBanner(packageName, BANNER, "setWSAdListener", lpparam);
        result |= ApiBlocking.removeBanner(packageName, BANNER, "setApplicationId", lpparam);
        result |= ApiBlocking.removeBanner(packageName, BANNER, "mediationLoadAd", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "loadAd", lpparam);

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
        return BANNER;
    }
}
