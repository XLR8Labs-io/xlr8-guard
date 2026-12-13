package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.XposedHelpers;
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

    private static final String AD_ERROR = "com.unity3d.mediation.LevelPlayAdError";

    // LevelPlay's own no-fill codes (IronSourceError.ERROR_IS_LOAD_NO_FILL and ERROR_RV_LOAD_NO_FILL)
    private static final int INTERSTITIAL_NO_FILL = 1158;
    private static final int REWARDED_NO_FILL = 1058;

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, BANNER, "loadAd", lpparam);

        result |= ApiBlocking.rememberListener(packageName, INTERSTITIAL, "setListener", lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, INTERSTITIAL, "loadAd", noFill(INTERSTITIAL_NO_FILL), lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTERSTITIAL, "showAd", lpparam);
        // Apps check readiness before showing; never ready means they skip the ad instead of waiting for it
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, INTERSTITIAL, "isAdReady", false, lpparam);

        result |= ApiBlocking.rememberListener(packageName, REWARDED, "setListener", lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, REWARDED, "loadAd", noFill(REWARDED_NO_FILL), lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, REWARDED, "showAd", lpparam);
        result |= ApiBlocking.blockAdFunctionWithResult(packageName, REWARDED, "isAdReady", false, lpparam);

        return result;
    }

    private static ApiBlocking.LoadFailure noFill(final int errorCode)
    {
        return new ApiBlocking.LoadFailure()
        {
            @Override
            public void report(Object ad, Object[] args)
            {
                Object listener = ApiBlocking.listenerOf(ad);

                if (listener == null)
                    return;

                Class<?> errorClass = XposedHelpers.findClass(AD_ERROR, ad.getClass().getClassLoader());
                Object error = XposedHelpers.newInstance(errorClass,
                        new Class<?>[]{String.class, String.class, int.class, String.class},
                        XposedHelpers.callMethod(ad, "getAdId"), XposedHelpers.callMethod(ad, "getAdUnitId"), errorCode, "No fill");

                XposedHelpers.callMethod(listener, "onAdLoadFailed", error);
            }
        };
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
