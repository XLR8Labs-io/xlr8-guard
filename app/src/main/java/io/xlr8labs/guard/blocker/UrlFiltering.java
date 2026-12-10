package io.xlr8labs.guard.blocker;

import android.view.View;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XC_MethodHook.MethodHookParam;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers.ClassNotFoundError;
import de.robv.android.xposed.callbacks.XC_LoadPackage.LoadPackageParam;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static de.robv.android.xposed.XposedHelpers.findClass;

public final class UrlFiltering
{
    /* Ad host lists bundled in the module APK, one pattern per line */
    private static final String[] PATTERN_ASSETS = {"assets/host/output_file", "assets/host/mmg_pattern"};

    /* Set from initZygote: path of the module APK */
    public static String modulePath;

    private UrlFiltering() throws InstantiationException
    {
        throw new InstantiationException("This class is not for instantiation");
    }

    public static void removeWebViewAds(final String packageName, LoadPackageParam lpparam)
    {
        final Set<String> patterns = loadPatterns(packageName);

        if (patterns.isEmpty())
        {
            Util.log(packageName, "No ad url patterns loaded, url filtering disabled");
            return;
        }

        try
        {
            Class<?> adView = findClass("android.webkit.WebView", lpparam.classLoader);

            XposedBridge.hookAllMethods(adView, "loadUrl", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String url = (String) param.args[0];
                    urlFiltering(url, "", param, packageName, patterns);
                }
            });

            XposedBridge.hookAllMethods(adView, "loadData", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String data = (String) param.args[0];
                    urlFiltering("", data, param, packageName, patterns);
                }
            });

            XposedBridge.hookAllMethods(adView, "loadDataWithBaseURL", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String url = (String) param.args[0];
                    String data = (String) param.args[1];
                    urlFiltering(url, data, param, packageName, patterns);
                }
            });
        }
        catch (ClassNotFoundError e)
        {
            Util.log(packageName, packageName + "can not clear webview ads");
        }
    }

    /* Read the pattern assets straight from the module APK (a zip), independent of the Xposed resources API */
    private static Set<String> loadPatterns(String packageName)
    {
        if (modulePath == null)
            return Collections.emptySet();

        Set<String> patterns = new HashSet<>();

        try (ZipFile apk = new ZipFile(modulePath))
        {
            for (String asset : PATTERN_ASSETS)
            {
                ZipEntry entry = apk.getEntry(asset);

                if (entry == null)
                    continue;

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(apk.getInputStream(entry), "UTF-8")))
                {
                    String line;

                    while ((line = reader.readLine()) != null)
                    {
                        line = line.trim();

                        // An empty pattern would match every url
                        if (!line.isEmpty())
                            patterns.add(line);
                    }
                }
            }
        }
        catch (IOException e)
        {
            Util.log(packageName, "Failed to load ad url patterns: " + e);
        }

        return patterns;
    }

    private static boolean urlFiltering(String url, String data, MethodHookParam param, String packageName, Set<String> patterns)
    {

        Util.log(packageName, "Url filtering");

        if (url == null)
            url = "";

        if (data == null)
            data = "";

        try
        {
            url = URLDecoder.decode(url, "UTF-8");
        }
        catch (UnsupportedEncodingException e)
        {
            e.printStackTrace();
        }

        Util.log(packageName, packageName + " url:\n" + url);

        for (String adUrl : patterns)
        {
            if (url.contains(adUrl))
            {
                Util.log(packageName, "Detect " + packageName + " load url from " + adUrl);

                ViewBlocking.removeAdView(packageName, (View) param.thisObject);
                param.setResult(new Object());

                return true;
            }
        }

        Util.log(packageName, packageName + " data:\n" + data);

        try
        {
            data = URLDecoder.decode(data, "UTF-8");
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }

        for (String adUrl : patterns)
        {
            if (data.contains(adUrl))
            {
                Util.log(packageName, "Detect " + packageName + " load data from " + adUrl);
                ViewBlocking.removeAdView(packageName, (View) param.thisObject);
                param.setResult(new Object());

                return true;
            }
        }

        return false;
    }
}
