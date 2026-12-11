package io.xlr8labs.guard.blocker.adnetwork;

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

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.blockAdFunction(packageName, UNITY_ADS, "load", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, UNITY_ADS, "show", lpparam);
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, UNITY_ADS, "canShow", false, lpparam);
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, UNITY_ADS, "canShowAds", false, lpparam);

        result |= ApiBlocking.removeBanner(packageName, BANNER, "load", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, INTERSTITIAL_LOADER, "load", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTERSTITIAL, "show", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, REWARDED_LOADER, "load", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, REWARDED, "show", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, BANNER_LOADER, "load", lpparam);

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
