package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class GoogleGms extends Blocker
{

    private static final String BANNER = "com.google.android.gms.ads.AdView";
    private static final String BANNER_PREFIX = "com.google.android.gms.ads";

    private static final String SEARCH_BANNER = "com.google.android.gms.ads.search.SearchAdView";
    private static final String AD_MANAGER_BANNER = "com.google.android.gms.ads.admanager.AdManagerAdView";
    private static final String INTER_ADS = "com.google.android.gms.ads.InterstitialAd";

    private static final String AD_LOADER = "com.google.android.gms.ads.AdLoader";

    // SDK 20+: full-screen formats load through static load(context, adUnitId, request[, orientation], callback)
    private static final String INTERSTITIAL = "com.google.android.gms.ads.interstitial.InterstitialAd";
    private static final String REWARDED = "com.google.android.gms.ads.rewarded.RewardedAd";
    private static final String REWARDED_INTERSTITIAL = "com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd";
    private static final String APP_OPEN = "com.google.android.gms.ads.appopen.AppOpenAd";

    private static final String LOAD_AD_ERROR = "com.google.android.gms.ads.LoadAdError";
    private static final String AD_ERROR = "com.google.android.gms.ads.AdError";
    private static final String RESPONSE_INFO = "com.google.android.gms.ads.ResponseInfo";

    // AdRequest.ERROR_CODE_NO_FILL in MobileAds.ERROR_DOMAIN
    private static final int NO_FILL_CODE = 3;
    private static final String ERROR_DOMAIN = "com.google.android.gms.ads";

    public boolean handleLoadPackage(final String packageName, LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, BANNER, "loadAd", lpparam);
        result |= ApiBlocking.removeBanner(packageName, SEARCH_BANNER, "loadAd", lpparam);
        // After AdView, so the BaseAdView#loadAd both inherit is already hooked as an AdMob banner
        result |= ApiBlocking.removeBanner(packageName, AD_MANAGER_BANNER, "loadAd", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "show", lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, AD_LOADER, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, AD_LOADER, "loadAds", lpparam);

        result |= ApiBlocking.blockAdLoad(packageName, INTERSTITIAL, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, REWARDED, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, REWARDED_INTERSTITIAL, "load", NO_FILL, lpparam);
        result |= ApiBlocking.blockAdLoad(packageName, APP_OPEN, "load", NO_FILL, lpparam);

        return result;
    }

    // The load callback is always the last argument; it receives AdLoadCallback#onAdFailedToLoad(LoadAdError)
    static final ApiBlocking.LoadFailure NO_FILL = new ApiBlocking.LoadFailure()
    {
        @Override
        public void report(Object unused, Object[] args)
        {
            Object callback = args[args.length - 1];

            if (callback == null)
                return;

            ClassLoader classLoader = callback.getClass().getClassLoader();
            Object error = XposedHelpers.newInstance(XposedHelpers.findClass(LOAD_AD_ERROR, classLoader),
                    new Class<?>[]{int.class, String.class, String.class, XposedHelpers.findClass(AD_ERROR, classLoader), XposedHelpers.findClass(RESPONSE_INFO, classLoader)},
                    NO_FILL_CODE, "No fill.", ERROR_DOMAIN, null, null);

            XposedHelpers.callMethod(callback, "onAdFailedToLoad", error);
        }
    };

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
