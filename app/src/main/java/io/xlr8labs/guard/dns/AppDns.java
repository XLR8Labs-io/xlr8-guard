package io.xlr8labs.guard.dns;

import android.os.Looper;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import io.xlr8labs.guard.blocker.Util;

/**
 * Sends an app's DNS lookups to the provider the user chose. Only lookups made through Java's InetAddress are
 * covered, which is how OkHttp, HttpURLConnection and most ad SDKs resolve names; WebView and native code ask the
 * system resolver directly.
 */
public final class AppDns
{
    // Network.getAllByName passes the network it is bound to; the default network passes NETID_UNSET
    private static final int NETID_UNSET = 0;

    private AppDns()
    {
    }

    public static void install(final String packageName, String url)
    {
        if (DnsProvider.of(url) == DnsProvider.OFF)
            return;

        Method lookup = findLookup();
        if (lookup == null)
        {
            Util.log(packageName, "No DNS lookup method found, so DNS is left alone");
            return;
        }

        final DohResolver resolver;
        try
        {
            resolver = new DohResolver(new URI(url).toURL());
        }
        catch (URISyntaxException | MalformedURLException e)
        {
            Util.log(packageName, "Unusable DNS address " + url);
            return;
        }

        XposedBridge.hookMethod(lookup, new XC_MethodHook()
        {
            @Override
            protected void beforeHookedMethod(MethodHookParam param)
            {
                String host = (String) param.args[0];

                // Lookups bound to a network, the provider's own address, names only the phone can answer, and
                // lookups on the main thread, which Android refuses, all go to the phone's DNS as before
                if ((int) param.args[1] != NETID_UNSET || host.equalsIgnoreCase(resolver.providerHost()) || isLocalName(host)
                        || Looper.getMainLooper().isCurrentThread())
                    return;

                try
                {
                    param.setResult(resolver.resolve(host));
                }
                catch (UnknownHostException e)
                {
                    param.setThrowable(e);
                }
                catch (IOException | IllegalArgumentException e)
                {
                    // Falling back keeps the app working while the provider is unreachable
                    Util.log(packageName, "DNS over HTTPS failed for " + host + ", using the phone's DNS: " + (e.getCause() != null ? e.getCause() : e));
                }
            }
        });

        Util.log(packageName, "DNS lookups go to " + resolver.providerHost());
    }

    /**
     * Names answered by the phone itself: localhost and other single-label names from its hosts file, and .local
     * names over mDNS.
     */
    private static boolean isLocalName(String host)
    {
        String name = host.endsWith(".") ? host.substring(0, host.length() - 1) : host;

        return name.indexOf('.') < 0 || name.toLowerCase(Locale.ROOT).endsWith(".local");
    }

    /**
     * The private method every Java lookup ends in, after numeric addresses are handled: it lives in
     * Inet6AddressImpl from Android 7, and in InetAddress on Android 6.
     */
    private static Method findLookup()
    {
        for (String className : new String[]{"java.net.Inet6AddressImpl", "java.net.InetAddress"})
        {
            Method method = XposedHelpers.findMethodExactIfExists(className, null, "lookupHostByName", String.class, int.class);
            if (method != null)
                return method;
        }

        return null;
    }
}
