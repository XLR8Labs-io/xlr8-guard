package io.xlr8labs.guard.blocker;

import android.view.View;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers.ClassNotFoundError;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.Set;

import static de.robv.android.xposed.XposedHelpers.findClass;

public final class UrlFiltering
{
    /* Ad host lists bundled in the module APK, one pattern per line */

    /* Set from initZygote: path of the module APK */
    public static String modulePath;

    private UrlFiltering() throws InstantiationException
    {
        throw new InstantiationException("This class is not for instantiation");
    }

    public static void removeWebViewAds(final String packageName, LoadPackageParam lpparam, Set<String> exceptions)
    {
        final Set<String> patterns = AdHostList.readPatterns(modulePath);

        if (patterns.isEmpty())
        {
            Util.log(packageName, "No ad url patterns loaded, url filtering disabled");
            return;
        }

        final AdUrlMatcher matcher = new AdUrlMatcher(patterns, exceptions);

        try
        {
            Class<?> adView = findClass("android.webkit.WebView", lpparam.classLoader);

            XposedBridge.hookAllMethods(adView, "loadUrl", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String url = (String) param.args[0];
                    urlFiltering(url, "", param, packageName, matcher);
                }
            });

            XposedBridge.hookAllMethods(adView, "loadData", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String data = (String) param.args[0];
                    urlFiltering("", data, param, packageName, matcher);
                }
            });

            XposedBridge.hookAllMethods(adView, "loadDataWithBaseURL", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String url = (String) param.args[0];
                    String data = (String) param.args[1];
                    urlFiltering(url, data, param, packageName, matcher);
                }
            });
        }
        catch (ClassNotFoundError e)
        {
            Util.log(packageName, packageName + "can not clear webview ads");
        }
    }

    private static void urlFiltering(String url, String data, MethodHookParam param, String packageName, AdUrlMatcher matcher)
    {
        String adPattern = matcher.findAdPattern(decode(url), decode(data));

        if (adPattern == null)
            return;

        Util.log(packageName, "Detect " + packageName + " load from " + adPattern);

        ViewBlocking.removeAdView(packageName, (View) param.thisObject, null);
        param.setResult(new Object());
    }

    private static String decode(String text)
    {
        if (text == null)
            return "";

        try
        {
            return URLDecoder.decode(text, "UTF-8");
        }
        catch (UnsupportedEncodingException | IllegalArgumentException e)
        {
            // Malformed escapes: match against the text as it is
            return text;
        }
    }
}
