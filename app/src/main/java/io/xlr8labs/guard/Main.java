package io.xlr8labs.guard;

import android.app.Application;
import android.content.Context;
import android.os.Build;

import java.io.File;
import java.util.Collections;
import java.util.concurrent.atomic.AtomicBoolean;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
import io.xlr8labs.guard.blocker.AdHostList;
import io.xlr8labs.guard.blocker.ApiBlocking;
import io.xlr8labs.guard.blocker.Blocker;
import io.xlr8labs.guard.blocker.NameBlocking;
import io.xlr8labs.guard.blocker.UrlFiltering;
import io.xlr8labs.guard.blocker.Util;
import io.xlr8labs.guard.blocker.adnetwork.Ad2iction;
import io.xlr8labs.guard.blocker.adnetwork.AdMarvel;
import io.xlr8labs.guard.blocker.adnetwork.Adbert;
import io.xlr8labs.guard.blocker.adnetwork.Adcolony;
import io.xlr8labs.guard.blocker.adnetwork.Adfurikun;
import io.xlr8labs.guard.blocker.adnetwork.Adtech;
import io.xlr8labs.guard.blocker.adnetwork.Amazon;
import io.xlr8labs.guard.blocker.adnetwork.Amobee;
import io.xlr8labs.guard.blocker.adnetwork.Aotter;
import io.xlr8labs.guard.blocker.adnetwork.AppBrain;
import io.xlr8labs.guard.blocker.adnetwork.Applovin;
import io.xlr8labs.guard.blocker.adnetwork.Appnext;
import io.xlr8labs.guard.blocker.adnetwork.AppodealMRAID;
import io.xlr8labs.guard.blocker.adnetwork.Avocarrot;
import io.xlr8labs.guard.blocker.adnetwork.Bonzai;
import io.xlr8labs.guard.blocker.adnetwork.Chartboost;
import io.xlr8labs.guard.blocker.adnetwork.Clickforce;
import io.xlr8labs.guard.blocker.adnetwork.CoinMarketCap;
import io.xlr8labs.guard.blocker.adnetwork.Domob;
import io.xlr8labs.guard.blocker.adnetwork.Facebook;
import io.xlr8labs.guard.blocker.adnetwork.Flurry;
import io.xlr8labs.guard.blocker.adnetwork.Freewheel;
import io.xlr8labs.guard.blocker.adnetwork.GoogleAdmob;
import io.xlr8labs.guard.blocker.adnetwork.GoogleGms;
import io.xlr8labs.guard.blocker.adnetwork.GoogleGmsDoubleClick;
import io.xlr8labs.guard.blocker.adnetwork.Hodo;
import io.xlr8labs.guard.blocker.adnetwork.Inmobi;
import io.xlr8labs.guard.blocker.adnetwork.Intowow;
import io.xlr8labs.guard.blocker.adnetwork.Ironsource;
import io.xlr8labs.guard.blocker.adnetwork.LevelPlay;
import io.xlr8labs.guard.blocker.adnetwork.Madvertise;
import io.xlr8labs.guard.blocker.adnetwork.MasAd;
import io.xlr8labs.guard.blocker.adnetwork.MdotM;
import io.xlr8labs.guard.blocker.adnetwork.Millennial;
import io.xlr8labs.guard.blocker.adnetwork.MoPub;
import io.xlr8labs.guard.blocker.adnetwork.MobFox;
import io.xlr8labs.guard.blocker.adnetwork.Mobclix;
import io.xlr8labs.guard.blocker.adnetwork.Nend;
import io.xlr8labs.guard.blocker.adnetwork.Og;
import io.xlr8labs.guard.blocker.adnetwork.Onelouder;
import io.xlr8labs.guard.blocker.adnetwork.OpenX;
import io.xlr8labs.guard.blocker.adnetwork.SmartAdserver;
import io.xlr8labs.guard.blocker.adnetwork.SourcekitMRAID;
import io.xlr8labs.guard.blocker.adnetwork.Startapp;
import io.xlr8labs.guard.blocker.adnetwork.TWMads;
import io.xlr8labs.guard.blocker.adnetwork.TelegramSponsored;
import io.xlr8labs.guard.blocker.adnetwork.Tapfortap;
import io.xlr8labs.guard.blocker.adnetwork.UnityAds;
import io.xlr8labs.guard.blocker.adnetwork.Vpadn;
import io.xlr8labs.guard.blocker.adnetwork.Vpon;
import io.xlr8labs.guard.blocker.adnetwork.Vungle;
import io.xlr8labs.guard.blocker.adnetwork.Waystorm;
import io.xlr8labs.guard.blocker.adnetwork.Yandex;
import io.xlr8labs.guard.blocker.adnetwork.mAdserve;
import io.xlr8labs.guard.dns.LookupHook;
import io.xlr8labs.guard.providers.AdActivityWatcher;
import io.xlr8labs.guard.providers.EventReporter;
import io.xlr8labs.guard.providers.ProviderSettings;
import io.xlr8labs.guard.blocker.custom_mod.NextMedia;
import io.xlr8labs.guard.blocker.custom_mod.OneWeather;
import io.xlr8labs.guard.blocker.custom_mod.Viafree;
import io.xlr8labs.guard.blocker.custom_mod._2chMate;

public class Main implements IXposedHookZygoteInit, IXposedHookLoadPackage
{
    private static final String MY_PACKAGE_NAME = Main.class.getPackage().getName();
    public static Integer xposedVersionCode;
    private XSharedPreferences pref;

    public static Blocker[] blockers = {
            /* Popular adnetwork */
            new Ad2iction(), new Adbert(), new Adcolony(), new Adfurikun(), new AdMarvel(), new AppodealMRAID(), new GoogleAdmob(), new GoogleGmsDoubleClick(), new GoogleGms(), new Adtech(), new Amazon(), new Amobee(),
            new Aotter(), new AppBrain(), new Applovin(), new Appnext(), new Avocarrot(), new Bonzai(), new Chartboost(), new Clickforce(), new Domob(), new Facebook(),
            new Freewheel(), new Flurry(), new Hodo(), new Inmobi(), new Intowow(), new Ironsource(), new LevelPlay(), new mAdserve(), new Madvertise(),
            new MasAd(), new MdotM(), new Millennial(), new Mobclix(), new MobFox(), new MoPub(), new Nend(), new Og(), new Onelouder(), new OpenX(), new SmartAdserver(), new SourcekitMRAID(),
            new Startapp(), new Tapfortap(), new TWMads(), new UnityAds(), new Vpadn(), new Vpon(), new Vungle(), new Waystorm(), new Yandex(),
            /* Ads an app serves itself */
            new CoinMarketCap(), new TelegramSponsored(),
            /* Custom Mod*/
    };

    private static void appSpecific(String packageName, LoadPackageParam lpparam)
    {
        _2chMate.handleLoadPackage(packageName, lpparam);
        OneWeather.handleLoadPackage(packageName, lpparam);
        NextMedia.handleLoadPackage(packageName, lpparam);
        Viafree.handleLoadPackage(packageName, lpparam);
    }

    @SuppressWarnings("deprecation")
    @Override
    public void initZygote(StartupParam startupParam) throws Throwable
    {
        try
        {
            xposedVersionCode = XposedBridge.getXposedVersion();
        }
        catch(Exception e)
        {
            xposedVersionCode = XposedBridge.XPOSED_BRIDGE_VERSION;
        }

        UrlFiltering.modulePath = startupParam.modulePath;

        if (xposedVersionCode < 93) {
            /* This doesn't work in LSPosed API >=93 because prefs are stored in a random directory
               https://github.com/LSPosed/LSPosed/wiki/New-XSharedPreferences#for-the-hooked-app */
            String dataDir = "data/";
            if (Build.VERSION.SDK_INT > 23) dataDir = "user_de/0/";

            File f = new File("/data/" + dataDir + MY_PACKAGE_NAME + "/shared_prefs/" + Common.MOD_PREFS + ".xml");
            pref = new XSharedPreferences(f);
            Util.log(MY_PACKAGE_NAME, "Using LEGACY XSharedPreferences");
        } else {
            pref = new XSharedPreferences(MY_PACKAGE_NAME, Common.MOD_PREFS);
            Util.log(MY_PACKAGE_NAME, "Using NEW XSharedPreferences");
        }
    }

    @Override
    public void handleLoadPackage(final LoadPackageParam lpparam)
    {
        if (lpparam.packageName.equals(MY_PACKAGE_NAME)) {
            XposedHelpers.findAndHookMethod("io.xlr8labs.guard.blocker.Util", lpparam.classLoader, "xposedEnabled", XC_MethodReplacement.returnConstant(true));
            if (xposedVersionCode >= 93)
                XposedHelpers.findAndHookMethod("io.xlr8labs.guard.Common", lpparam.classLoader, "getPrefMode", XC_MethodReplacement.returnConstant(Context.MODE_WORLD_READABLE));
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && lpparam.packageName.equals("android"))
        {
            ModuleVisibility.hook(lpparam.classLoader, pref);
        }

        // Read once, so every hook in this app works from the same choices
        final ProviderSettings settings = !lpparam.packageName.equals("android") && !lpparam.packageName.equals(MY_PACKAGE_NAME)
                && Common.isBlockingEnabled(pref, lpparam.packageName) ? ProviderSettings.read(pref, lpparam.packageName) : null;

        // Installed here rather than with the other blocking, because content providers start before the
        // Application and their SDKs already look up ad servers
        if (settings != null && lpparam.isFirstApplication)
        {
            EventReporter.init(lpparam.packageName);
            AdHostList.loadAsync(UrlFiltering.modulePath);
            LookupHook.install(lpparam.packageName, settings, pref.getString(Common.KEY_DNS_URL, ""));
            AdActivityWatcher.install(lpparam.packageName, lpparam.classLoader);
        }

        // Instrumentation is the path every app takes; Application.onCreate is the fallback for apps that
        // replace Instrumentation. Each alone misses apps: one whose onCreate skips super.onCreate() never
        // reaches the Application hook.
        final AtomicBoolean blockingInstalled = new AtomicBoolean();

        XposedHelpers.findAndHookMethod("android.app.Instrumentation", lpparam.classLoader, "callApplicationOnCreate", Application.class, new XC_MethodHook()
        {
            @Override
            protected void beforeHookedMethod(MethodHookParam param)
            {
                if (!blockingInstalled.getAndSet(true))
                    installBlocking((Application) param.args[0], lpparam, settings);
            }
        });

        XposedHelpers.findAndHookMethod("android.app.Application", lpparam.classLoader, "onCreate", new XC_MethodHook()
        {
            @Override
            protected void afterHookedMethod(MethodHookParam param)
            {
                if (!blockingInstalled.getAndSet(true))
                    installBlocking((Application) param.thisObject, lpparam, settings);
            }
        });
    }

    private void installBlocking(Application app, LoadPackageParam lpparam, ProviderSettings settings)
    {
        final String packageName = lpparam.packageName;

        if (settings == null)
            return;

        Util.log(packageName, "is enabled for XLR8 Guard");
        EventReporter.start(app);

        // Api based blocking
        ApiBlocking.handle(packageName, lpparam, app, settings);
        appSpecific(packageName, lpparam);

        // Name based blocking
        NameBlocking.nameBasedBlocking(packageName, lpparam, settings);

        // url filtering
        if (pref.getBoolean(packageName + "_url", false))
        {
            UrlFiltering.removeWebViewAds(packageName, lpparam, pref.getStringSet(Common.KEY_URL_EXCEPTIONS, Collections.<String>emptySet()));
        }
    }
}
