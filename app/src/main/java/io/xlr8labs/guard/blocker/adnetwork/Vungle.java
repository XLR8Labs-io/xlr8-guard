package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.XposedHelpers;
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

    // Reason AD_RESPONSE_EMPTY: what the SDK reports when there is no ad to serve
    private static final String NO_FILL_ERROR = "com.vungle.ads.AdResponseEmptyError";

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.blockAdFunctionWithResult(packageName, VUNGLE_WARREN_STORAGE, "findValidAdvertisementForPlacement", null, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, VUNGLE_WARREN, "loadAd", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, VUNGLE_PUBLISHER, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, VUNGLE_PUBLISHER, "isAdPlayable", lpparam);

        // BaseFullscreenAd overrides BaseAd#load(String); together the two cover every ad type
        result |= ApiBlocking.blockAdLoad(packageName, FULLSCREEN_AD, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, BASE_AD, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, FULLSCREEN_AD, "play", lpparam);
        result |= ApiBlocking.removeBanner(packageName, BANNER, "load", lpparam);

        return result;
    }

    private static final ApiBlocking.LoadFailure NO_FILL = new ApiBlocking.LoadFailure()
    {
        @Override
        public void report(Object ad, Object[] args)
        {
            Object listener = XposedHelpers.callMethod(ad, "getAdListener");

            if (listener == null)
                return;

            Object error = XposedHelpers.newInstance(XposedHelpers.findClass(NO_FILL_ERROR, ad.getClass().getClassLoader()), "Ad response is empty");

            XposedHelpers.callMethod(listener, "onAdFailedToLoad", ad, error);
        }
    };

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
