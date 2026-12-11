package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class Vungle extends Blocker
{
    private static final String VUNGLE_WARREN = "com.vungle.warren.Vungle";

    private static final String VUNGLE_WARREN_STORAGE = "com.vungle.warren.Storage";

    private static final String VUNGLE_PUBLISHER = "com.vungle.publisher.VunglePub";

    // Vungle 7 (checked against 7.8.1): interstitial, rewarded, native and banner ads all load through BaseAd
    private static final String BASE_AD = "com.vungle.ads.BaseAd";
    private static final String FULLSCREEN_AD = "com.vungle.ads.BaseFullscreenAd";
    private static final String BANNER = "com.vungle.ads.VungleBannerView";
    private static final String BANNER_PREFIX = "com.vungle.ads";

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.blockAdFunctionWithResult(packageName, VUNGLE_WARREN_STORAGE, "findValidAdvertisementForPlacement", null, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, VUNGLE_WARREN, "loadAd", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, VUNGLE_PUBLISHER, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, VUNGLE_PUBLISHER, "isAdPlayable", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, BASE_AD, "load", lpparam);
        // Overrides BaseAd#load(String), so the BaseAd hook does not see interstitial and rewarded loads
        result |= ApiBlocking.blockAdFunctionExact(packageName, FULLSCREEN_AD, "load", String.class, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, FULLSCREEN_AD, "play", lpparam);
        result |= ApiBlocking.removeBanner(packageName, BANNER, "load", lpparam);

        return result;
    }

    @Override
    public String getBanner()
    {
        return BANNER;
    }

    @Override
    public String getBannerPrefix()
    {
        return BANNER_PREFIX;
    }
}
