package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

/**
 * ironSource LevelPlay mediation. Blocking here stops every network it mediates (Unity Ads, Vungle,
 * AppLovin, Meta and others) before their adapters are asked for an ad.
 */
public class LevelPlay extends Blocker
{
    private static final String BANNER = "com.unity3d.mediation.banner.LevelPlayBannerAdView";
    private static final String BANNER_PREFIX = "com.unity3d.mediation.banner";

    private static final String INTERSTITIAL = "com.unity3d.mediation.interstitial.LevelPlayInterstitialAd";

    private static final String REWARDED = "com.unity3d.mediation.rewarded.LevelPlayRewardedAd";

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, BANNER, "loadAd", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, INTERSTITIAL, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTERSTITIAL, "showAd", lpparam);
        // Apps check readiness before showing; never ready means they skip the ad instead of waiting for it
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, INTERSTITIAL, "isAdReady", false, lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, REWARDED, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, REWARDED, "showAd", lpparam);
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, REWARDED, "isAdReady", false, lpparam);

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
