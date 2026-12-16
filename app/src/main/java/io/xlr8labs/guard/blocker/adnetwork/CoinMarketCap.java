package io.xlr8labs.guard.blocker.adnetwork;

import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;

/**
 * CoinMarketCap serves its own ads rather than using an ad network: banners from its own servers
 * (CommonAdView) or through Prebid (PrebidAdView), each placed in an AdLayout, and a full-screen ad at
 * launch. The Buy button's sponsored exchanges are left alone, since they are how a coin is bought.
 */
public class CoinMarketCap extends Blocker
{
    private static final String BANNER = "com.coinmarketcap.android.ad.cmc.AdLayout";
    private static final String BANNER_PREFIX = "com.coinmarketcap.android.ad.cmc.view";

    private static final String AD_UTIL = "com.coinmarketcap.android.util.AdUtil";

    @Override
    public boolean handleLoadPackage(String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        boolean result = ApiBlocking.removeBanner(packageName, BANNER, "loadAd", lpparam);

        // The launch screen asks this before showing its ad; answering no takes the app's own path for
        // having none, which opens the main screen after its usual short delay
        result |= ApiBlocking.blockAdFunctionWithResultExact(packageName, AD_UTIL, "shouldSplashShow", String.class, false, lpparam);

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
