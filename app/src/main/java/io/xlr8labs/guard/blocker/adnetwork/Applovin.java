package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

public class Applovin extends Blocker
{
    private static final String MAX_ADVIEW = "com.applovin.mediation.ads.MaxAdView";
    private static final String MAX_INTER = "com.applovin.mediation.ads.MaxInterstitialAd";
    private static final String MAX_REWARDED = "com.applovin.mediation.ads.MaxRewardedAd";
    private static final String MAX_APP_OPEN = "com.applovin.mediation.ads.MaxAppOpenAd";
    private static final String MAX_PREFIX = "com.applovin.mediation.ads";

    // MaxError.NO_FILL and the message the SDK pairs with it
    private static final String MAX_ERROR = "com.applovin.impl.mediation.MaxErrorImpl";
    private static final int NO_FILL_CODE = 204;

    private static final String SDK_ENABLED = "com.applovin.sdk.AppLovinSdk";

    private static final String NATIVE_ADS = "com.applovin.impl.sdk.NativeAdServiceImpl";

    private static final String APPLOVIN_ADS = "com.applovin.impl.sdk.AppLovinAdServiceImpl";
    private static final String APPLOVIN_ADS_NESTED = APPLOVIN_ADS + "$a";

    public boolean handleLoadPackage(final String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = false;

        result = ApiBlocking.removeBanner(packageName, MAX_ADVIEW, "loadAd", lpparam);

        for (String fullscreenAd : new String[]{MAX_INTER, MAX_REWARDED, MAX_APP_OPEN})
        {
            result |= ApiBlocking.rememberListener(packageName, fullscreenAd, "setListener", lpparam);
            result |= ApiBlocking.blockAdLoad(packageName, fullscreenAd, "loadAd", NO_FILL, lpparam);
            result |= ApiBlocking.blockAdFunctionWithResult(packageName, fullscreenAd, "isReady", false, lpparam);
        }

        result |= ApiBlocking.blockAdFunctionWithResult(packageName, SDK_ENABLED, "isEnabled", false, lpparam);

        result |= ApiBlocking.blockAdFunction(packageName, NATIVE_ADS, "loadNativeAds", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, APPLOVIN_ADS_NESTED, "adReceived", lpparam);
        return result;
    }

    private static final ApiBlocking.LoadFailure NO_FILL = new ApiBlocking.LoadFailure()
    {
        @Override
        public void report(Object ad, Object[] args)
        {
            Object listener = ApiBlocking.listenerOf(ad);

            if (listener == null)
                return;

            Object error = XposedHelpers.newInstance(XposedHelpers.findClass(MAX_ERROR, ad.getClass().getClassLoader()),
                    new Class<?>[]{int.class, String.class}, NO_FILL_CODE, "No Fill");

            XposedHelpers.callMethod(listener, "onAdLoadFailed", XposedHelpers.callMethod(ad, "getAdUnitId"), error);
        }
    };

    @Override
    public String getBannerPrefix()
    {
        return MAX_PREFIX;
    }

    @Override
    public String getBanner()
    {
        return MAX_ADVIEW;
    }
}