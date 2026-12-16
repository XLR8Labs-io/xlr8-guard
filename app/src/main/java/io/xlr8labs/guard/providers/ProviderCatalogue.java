package io.xlr8labs.guard.providers;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Every ad provider XLR8 Guard can name, and how code is credited to one. Providers without a blocker are
 * listed too, so their ads can be named and their lookups blocked.
 */
public final class ProviderCatalogue
{
    public static final List<Provider> ALL = Collections.unmodifiableList(Arrays.asList(
            network("ad2iction", "Ad2iction", new String[]{"com.ad2iction."}, "Ad2iction"),
            network("adbert", "Adbert", new String[]{"com.adbert."}, "Adbert"),
            network("adcolony", "AdColony", new String[]{"com.adcolony."}, "Adcolony"),
            network("adfurikun", "Adfurikun", new String[]{"jp.tjkapp.adfurikunsdk."}, "Adfurikun"),
            network("admarvel", "AdMarvel", new String[]{"com.admarvel."}, "AdMarvel"),
            network("adtech", "ADTECH", new String[]{"com.adtech."}, "Adtech"),
            network("amazon", "Amazon Publisher Services", new String[]{"com.amazon.device.ads.", "com.amazon.aps."}, "Amazon"),
            network("amobee", "Amobee", new String[]{"com.amobee."}, "Amobee"),
            network("aotter", "Aotter", new String[]{"com.aotter."}, "Aotter"),
            network("appbrain", "AppBrain", new String[]{"com.appbrain."}, "AppBrain"),
            mediator("applovin", "AppLovin", new String[]{"com.applovin."}, "Applovin"),
            network("appnext", "Appnext", new String[]{"com.appnext."}, "Appnext"),
            network("appodeal", "Appodeal", new String[]{"com.appodeal."}, "AppodealMRAID"),
            network("avocarrot", "Avocarrot", new String[]{"com.avocarrot."}, "Avocarrot"),
            network("bonzai", "Bonzai", new String[]{"com.bonzai."}, "Bonzai"),
            network("chartboost", "Chartboost", new String[]{"com.chartboost."}, "Chartboost"),
            network("clickforce", "ClickForce", new String[]{"com.adcustom."}, "Clickforce"),
            network("domob", "Domob", new String[]{"cn.domob."}, "Domob"),
            network("facebook", "Meta Audience Network", new String[]{"com.facebook.ads."}, "Facebook"),
            network("flurry", "Flurry", new String[]{"com.flurry."}, "Flurry"),
            network("freewheel", "FreeWheel", new String[]{"tv.freewheel."}, "Freewheel"),
            mediator("google", "Google AdMob", new String[]{"com.google.android.gms.ads.", "com.google.ads.", "com.google.android.ads."},
                    "GoogleAdmob", "GoogleGms", "GoogleGmsDoubleClick"),
            network("hodo", "Hodo", new String[]{"com.hodo."}, "Hodo"),
            network("inmobi", "InMobi", new String[]{"com.inmobi."}, "Inmobi"),
            network("intowow", "Intowow", new String[]{"com.intowow."}, "Intowow"),
            mediator("levelplay", "ironSource LevelPlay", new String[]{"com.ironsource.", "com.unity3d.mediation."}, "LevelPlay", "Ironsource"),
            network("madserve", "mAdserve", new String[]{"com.adsdk.sdk.banner."}, "mAdserve"),
            network("madvertise", "Madvertise", new String[]{"de.madvertise."}, "Madvertise"),
            network("masad", "MasAd", new String[]{"mediba.ad."}, "MasAd"),
            network("mdotm", "MdotM", new String[]{"com.mdotm."}, "MdotM"),
            network("millennial", "Millennial Media", new String[]{"com.millennialmedia."}, "Millennial"),
            network("mobclix", "Mobclix", new String[]{"com.mobclix."}, "Mobclix"),
            network("mobfox", "MobFox", new String[]{"com.adsdk.sdk.", "com.mobfox."}, "MobFox"),
            network("mopub", "MoPub", new String[]{"com.mopub."}, "MoPub"),
            network("nend", "nend", new String[]{"net.nend."}, "Nend"),
            network("og", "OG", new String[]{"com.og."}, "Og"),
            network("onelouder", "OneLouder", new String[]{"com.onelouder."}, "Onelouder"),
            network("openx", "OpenX", new String[]{"com.openx."}, "OpenX"),
            network("smartadserver", "Smart AdServer", new String[]{"com.smartadserver."}, "SmartAdserver"),
            network("sourcekit", "Nexage MRAID", new String[]{"org.nexage."}, "SourcekitMRAID"),
            network("startapp", "Start.io", new String[]{"com.startapp."}, "Startapp"),
            network("tapfortap", "Tap for Tap", new String[]{"com.tapfortap."}, "Tapfortap"),
            network("twmads", "TWMads", new String[]{"com.taiwanmobile.pt.adp."}, "TWMads"),
            network("unityads", "Unity Ads", new String[]{"com.unity3d.ads.", "com.unity3d.services."}, "UnityAds"),
            network("vpadn", "Vpadn", new String[]{"com.vpadn."}, "Vpadn"),
            network("vpon", "Vpon", new String[]{"com.vpon."}, "Vpon"),
            network("vungle", "Vungle", new String[]{"com.vungle."}, "Vungle"),
            network("waystorm", "Waystorm", new String[]{"com.waystorm."}, "Waystorm"),
            network("yandex", "Yandex Ads", new String[]{"com.yandex.mobile.ads."}, "Yandex"),

            ownAds("coinmarketcap", "CoinMarketCap ads", new String[]{"com.coinmarketcap.android.ad.", "com.coinmarketcap.android.util.AdUtil"}, "CoinMarketCap"),
            ownAds("telegram", "Telegram sponsored messages", new String[]{"org.telegram.tgnet."}, "TelegramSponsored"),

            network("pangle", "Pangle", new String[]{"com.bytedance.sdk.openadsdk.", "com.pangle."}),
            network("mintegral", "Mintegral", new String[]{"com.mbridge.msdk."}),
            network("bigo", "Bigo Ads", new String[]{"sg.bigo.ads."}),
            network("moloco", "Moloco", new String[]{"com.moloco.sdk."}),
            network("dtexchange", "DT Exchange", new String[]{"com.fyber.", "com.digitalturbine."})
    ));

    private ProviderCatalogue()
    {
    }

    public static Provider byId(String id)
    {
        for (Provider provider : ALL)
        {
            if (provider.id.equals(id))
                return provider;
        }

        return null;
    }

    public static Provider forBlocker(String blockerName)
    {
        for (Provider provider : ALL)
        {
            if (provider.blockers.contains(blockerName))
                return provider;
        }

        return null;
    }

    /**
     * @return the provider whose package prefix is the longest match for the class, or null
     */
    public static Provider forClass(String className)
    {
        if (className == null)
            return null;

        Provider best = null;
        int bestLength = 0;

        for (Provider provider : ALL)
        {
            for (String prefix : provider.packages)
            {
                if (prefix.length() > bestLength && className.startsWith(prefix))
                {
                    best = provider;
                    bestLength = prefix.length();
                }
            }
        }

        return best;
    }

    /**
     * Credits the code running now to the provider nearest the top of the stack. When that is an app's own ad
     * code, which also does the app's ordinary networking, nothing is credited.
     */
    public static Provider forStack(StackTraceElement[] stack)
    {
        for (StackTraceElement frame : stack)
        {
            Provider provider = forClass(frame.getClassName());

            if (provider != null)
                return provider.recordsLookups ? provider : null;
        }

        return null;
    }

    /**
     * A blocked ad, credited by its site: the ad class, optionally followed by "#" and the hooked method.
     */
    public static AdEvent blockedEvent(String site, long time)
    {
        String adClass = site == null ? null : site.split("#", 2)[0];
        Provider provider = forClass(adClass);
        String detail = adClass == null ? null : adClass.substring(Math.max(adClass.lastIndexOf('.'), adClass.lastIndexOf('$')) + 1);

        return new AdEvent(AdEvent.Kind.BLOCKED, provider == null ? null : provider.id, detail, time, 1);
    }

    private static Provider network(String id, String name, String[] packages, String... blockers)
    {
        return new Provider(id, name, packages, blockers, false, true);
    }

    private static Provider mediator(String id, String name, String[] packages, String... blockers)
    {
        return new Provider(id, name, packages, blockers, true, true);
    }

    private static Provider ownAds(String id, String name, String[] packages, String... blockers)
    {
        return new Provider(id, name, packages, blockers, false, false);
    }
}
