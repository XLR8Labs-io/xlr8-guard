package io.xlr8labs.guard;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import java.io.File;
import java.util.List;
import java.util.concurrent.Executors;

import de.robv.android.xposed.IXposedHookLoadPackage;
import de.robv.android.xposed.IXposedHookZygoteInit;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodReplacement;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;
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
import io.xlr8labs.guard.blocker.adnetwork.KuAd;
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
import io.xlr8labs.guard.blocker.adnetwork.Tapfortap;
import io.xlr8labs.guard.blocker.adnetwork.UnityAds;
import io.xlr8labs.guard.blocker.adnetwork.Vpadn;
import io.xlr8labs.guard.blocker.adnetwork.Vpon;
import io.xlr8labs.guard.blocker.adnetwork.Vungle;
import io.xlr8labs.guard.blocker.adnetwork.Waystorm;
import io.xlr8labs.guard.blocker.adnetwork.Yandex;
import io.xlr8labs.guard.blocker.adnetwork.mAdserve;
import io.xlr8labs.guard.blocker.custom_mod.NextMedia;
import io.xlr8labs.guard.blocker.custom_mod.OneWeather;
import io.xlr8labs.guard.blocker.custom_mod.Viafree;
import io.xlr8labs.guard.blocker.custom_mod._2chMate;

public class Main implements IXposedHookZygoteInit, IXposedHookLoadPackage
{
    private static final String MY_PACKAGE_NAME = Main.class.getPackage().getName();
    public static Integer xposedVersionCode;
    private SharedPreferences pref;

    public static Blocker[] blockers = {
            /* Popular adnetwork */
            new Ad2iction(), new Adbert(), new Adcolony(), new Adfurikun(), new AdMarvel(), new AppodealMRAID(), new GoogleAdmob(), new GoogleGms(), new Adtech(), new Amazon(), new Amobee(),
            new Aotter(), new AppBrain(), new Applovin(), new Appnext(), new Avocarrot(), new Bonzai(), new Chartboost(), new Clickforce(), new Domob(), new Facebook(),
            new Freewheel(), new Flurry(), new GoogleGmsDoubleClick(), new Hodo(), new Inmobi(), new Intowow(), new Ironsource(), new KuAd(), new mAdserve(), new Madvertise(),
            new MasAd(), new MdotM(), new Millennial(), new Mobclix(), new MobFox(), new MoPub(), new Nend(), new Og(), new Onelouder(), new OpenX(), new SmartAdserver(), new SourcekitMRAID(),
            new Startapp(), new Tapfortap(), new TWMads(), new UnityAds(), new Vpadn(), new Vpon(), new Vungle(), new Waystorm(), new Yandex(),
            /* Custom Mod*/
    };

    private static boolean isEnabled(SharedPreferences pref, String pkgName)
    {
        String mode = pref.getString(Common.KEY_MODE, Common.VALUE_MODE_BLACKLIST);

        if (mode.equals(Common.VALUE_MODE_AUTO))
        {
            return true;
        }
        else if (mode.equals(Common.VALUE_MODE_BLACKLIST))
        {
            return pref.getBoolean(pkgName, false);
        }
        else
        {
            return !pref.getBoolean(Common.getWhiteListKey(pkgName), false);
        }
    }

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

        Util.notifyWorker = Executors.newSingleThreadExecutor();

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

        /**
         * https://developer.android.com/about/versions/11/privacy/package-visibility
         * API30 adds new restrictions limiting apps from seeing our custom content provider at content://io.xlr8labs.guard/
         * used to report back ad networks and removed ads.
         *
         * To get around this the target app needs:
         * ...
         *    <queries>
         *        <package android:name="io.xlr8labs.guard" />
         *    </queries>
         * ...
         * OR
         * ...
         *    <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES"
         * ...
         * in its AndroidManifest.xml, this hack does tha latter.
         *
         * Note that this implies a) hooking System Framework in LSposed Manager and b) needs a reboot after enabling an app in XLR8 Guard
         * because only android can access com.android.server.pm.permission.PermissionManagerService !!!
         *
         * The implementation is based on Mino260806's snippet (Thanks!)
         * https://forum.xda-developers.com/t/xposed-for-devs-how-to-dynamically-declare-permissions-for-a-target-app-without-altering-its-manifest-and-changing-its-signature.4440379/post-86833435
         *
         * More:
         * https://stackoverflow.com/questions/63563995/failed-to-find-content-provider-in-api-30
         * https://github.com/Lawiusz/xposed_lockscreen_visualizer/blob/master/app/src/main/java/pl/lawiusz/lockscreenvisualizerxposed/PermGrant.java
         */
        if (Build.VERSION.SDK_INT > 29) {
            if (lpparam.packageName.equals("android")) {
                try {
                    XposedBridge.hookAllMethods(XposedHelpers.findClass("com.android.server.pm.permission.PermissionManagerService", lpparam.classLoader), "restorePermissionState", new XC_MethodHook() {
                        @Override
                        protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
                            String pkgName = (String) XposedHelpers.getObjectField(param.args[0], "packageName");
                            Util.log(MY_PACKAGE_NAME, "Package  " + pkgName + " is requesting permissions");
                            if (isEnabled(pref, pkgName)) {
                                List<String> permissions = (List<String>) XposedHelpers.getObjectField(param.args[0], "requestedPermissions");
                                String query_all_perm = "android.permission.QUERY_ALL_PACKAGES";
                                if (!permissions.contains(query_all_perm)) {
                                    permissions.add(query_all_perm);
                                    Util.log(MY_PACKAGE_NAME, "Added " + query_all_perm + " permission to " + pkgName);
                                }
                            }
                        }
                    });
                } catch (Exception e) {
                    Util.log(MY_PACKAGE_NAME, "PermissionManagerService -> " + e);
                }
            }
        }

        /**
         * https://developer.android.com/reference/android/app/Application.html#onCreate()
         * wait for the app started to get remote preferences
         */
        XposedHelpers.findAndHookMethod("android.app.Application", lpparam.classLoader, "onCreate", new XC_MethodHook()
        {
            @Override
            protected void afterHookedMethod(MethodHookParam param)
            {
                final String packageName = lpparam.packageName;
                Context context = Util.getCurrentApplication();

                if (null == context)
                {
                    Util.log(packageName, "failed to get context");
                    return;
                }

                if (isEnabled(pref, packageName))
                {
                    Util.log(packageName, "is enabled for XLR8 Guard");

                    // Api based blocking
                    ApiBlocking.handle(packageName, lpparam, param);
                    appSpecific(packageName, lpparam);

                    // Name based blocking
                    NameBlocking.nameBasedBlocking(packageName, lpparam);

                    // url filtering
                    if (pref.getBoolean(packageName + "_url", false))
                    {
                        UrlFiltering.removeWebViewAds(packageName, lpparam);
                    }
                }
            }
        });
    }
}
