package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class AppBrain extends Blocker
{
    private static final String BANNER = "com.appbrain.AppBrainBanner";

    private static final String INTER_ADS = "com.appbrain.AppBrain";

    public boolean handleLoadPackage(final String packageName, LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, BANNER, "requestAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "getAds", lpparam);

        return result;
    }

    @Override
    public String getBannerPrefix()
    {
        return null;
    }

    @Override
    public String getBanner()
    {
        return BANNER;
    }
}
