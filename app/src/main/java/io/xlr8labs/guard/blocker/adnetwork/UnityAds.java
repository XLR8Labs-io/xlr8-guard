package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class UnityAds extends Blocker
{
    private static final String UNITY_ADS = "com.unity3d.ads.UnityAds";

    private static final String BANNER = "com.unity3d.services.banners.BannerView";
    private static final String BANNER_PREFIX = "com.unity3d.services.banners";

    // Object API, checked against Unity Ads 4.22; the static load() methods only forward to these companions
    private static final String INTERSTITIAL = "com.unity3d.ads.InterstitialAd";
    private static final String INTERSTITIAL_LOADER = "com.unity3d.ads.InterstitialAd$Companion";
    private static final String REWARDED = "com.unity3d.ads.RewardedAd";
    private static final String REWARDED_LOADER = "com.unity3d.ads.RewardedAd$Companion";
    private static final String BANNER_LOADER = "com.unity3d.ads.BannerAd$Companion";

    private static final String AD_ERROR = "com.unity3d.ads.UnityAdsError";
    private static final String LEGACY_LOAD_ERROR = "com.unity3d.ads.UnityAds$UnityAdsLoadError";

    // PublicErrorCode.LOAD_NO_FILL and the message the SDK pairs with it
    private static final int NO_FILL_CODE = 52100;
    private static final String NO_FILL_MESSAGE = "Unity Ads SDK ad load failed: No ad fill available for the requested placement.";

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.blockAdLoad(packageName, UNITY_ADS, "load", LEGACY_NO_FILL, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, UNITY_ADS, "show", lpparam);
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, UNITY_ADS, "canShow", false, lpparam);
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, UNITY_ADS, "canShowAds", false, lpparam);

        result |= ApiBlocking.removeBanner(packageName, BANNER, "load", lpparam);

        result |= ApiBlocking.blockAdLoad(packageName, INTERSTITIAL_LOADER, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTERSTITIAL, "show", lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, REWARDED_LOADER, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, REWARDED, "show", lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, BANNER_LOADER, "load", NO_FILL, lpparam);

        return result;
    }

    // load(configuration, listener): the SDK reports a failed load as onAdLoaded(null, error)
    private static final ApiBlocking.LoadFailure NO_FILL = new ApiBlocking.LoadFailure()
    {
        @Override
        public void report(Object loader, Object[] args)
        {
            Object listener = args[1];
            Class<?> errorClass = XposedHelpers.findClass(AD_ERROR, loader.getClass().getClassLoader());
            Object error = XposedHelpers.newInstance(errorClass, NO_FILL_CODE, NO_FILL_MESSAGE);

            XposedHelpers.callMethod(listener, "onAdLoaded", new Class<?>[]{Object.class, errorClass}, null, error);
        }
    };

    // load(placementId), load(placementId, listener), load(placementId, options, listener)
    private static final ApiBlocking.LoadFailure LEGACY_NO_FILL = new ApiBlocking.LoadFailure()
    {
        @Override
        public void report(Object unused, Object[] args)
        {
            Object listener = args.length > 1 ? args[args.length - 1] : null;

            if (listener == null)
                return;

            Object noFill = XposedHelpers.getStaticObjectField(XposedHelpers.findClass(LEGACY_LOAD_ERROR, listener.getClass().getClassLoader()), "NO_FILL");

            XposedHelpers.callMethod(listener, "onUnityAdsFailedToLoad", args[0], noFill, NO_FILL_MESSAGE);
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
