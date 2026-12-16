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
import io.xlr8labs.guard.blocker.AdHostList;
import io.xlr8labs.guard.blocker.Util;
import io.xlr8labs.guard.providers.AdEvent;
import io.xlr8labs.guard.providers.EventReporter;
import io.xlr8labs.guard.providers.Provider;
import io.xlr8labs.guard.providers.ProviderCatalogue;
import io.xlr8labs.guard.providers.ProviderSettings;

/**
 * Watches a cleaned app's address lookups: it records the ones ad providers make, blocks the addresses and
 * providers the user chose, and sends lookups to the DNS over HTTPS provider when one is set. Only lookups made
 * through Java's InetAddress are seen, which is how OkHttp, HttpURLConnection and most ad SDKs resolve names;
 * WebView and native code ask the system resolver directly.
 */
public final class LookupHook
{
    // Network.getAllByName passes the network it is bound to; the default network passes NETID_UNSET
    private static final int NETID_UNSET = 0;

    private LookupHook()
    {
    }

    public static void install(final String packageName, final ProviderSettings settings, String dohUrl)
    {
        Method lookup = findLookup();
        if (lookup == null)
        {
            Util.log(packageName, "No DNS lookup method found, so lookups are left alone");
            return;
        }

        final DohResolver resolver = DnsProvider.of(dohUrl) == DnsProvider.OFF ? null : createResolver(packageName, dohUrl);

        XposedBridge.hookMethod(lookup, new XC_MethodHook()
        {
            @Override
            protected void beforeHookedMethod(MethodHookParam param)
            {
                String host = ((String) param.args[0]).toLowerCase(Locale.ROOT);

                // Lookups bound to a network and names only the phone can answer go on as before
                if ((int) param.args[1] != NETID_UNSET || isLocalName(host))
                    return;

                // The DNS provider's own address is XLR8 Guard's lookup, not the app's
                if (resolver != null && host.equals(resolver.providerHost()))
                    return;

                Provider provider = creditedProvider(host);

                switch (LookupRules.decide(host, settings, provider, AdHostList.get().contains(host)))
                {
                    case BLOCK_HOST:
                    case BLOCK_PROVIDER:
                        Util.countBlockedLookup(host, provider);
                        param.setThrowable(new UnknownHostException("Unable to resolve host \"" + host + "\": No address associated with hostname"));
                        return;
                    case RECORD:
                        EventReporter.report(new AdEvent(AdEvent.Kind.LOOKUP, provider == null ? null : provider.id, host, System.currentTimeMillis(), 1));
                        break;
                    case IGNORE:
                        break;
                }

                // Lookups on the main thread, which Android refuses, go to the phone's DNS as before
                if (resolver != null && !Looper.getMainLooper().isCurrentThread())
                    resolveOverHttps(packageName, resolver, host, param);
            }
        });

        if (resolver != null)
            Util.log(packageName, "DNS lookups go to " + resolver.providerHost());
    }

    /**
     * The provider whose code made this lookup. Many SDKs look up addresses on a shared OkHttp thread with
     * none of their code on the stack, so a host credited once is remembered and credited from then on.
     */
    private static Provider creditedProvider(String host)
    {
        String remembered = EventReporter.rememberedProvider(host);
        if (remembered != null)
            return ProviderCatalogue.byId(remembered);

        Provider provider = ProviderCatalogue.forStack(Thread.currentThread().getStackTrace());
        if (provider != null)
            EventReporter.remember(host, provider.id);

        return provider;
    }

    private static void resolveOverHttps(String packageName, DohResolver resolver, String host, XC_MethodHook.MethodHookParam param)
    {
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

    private static DohResolver createResolver(String packageName, String url)
    {
        try
        {
            return new DohResolver(new URI(url).toURL());
        }
        catch (URISyntaxException | MalformedURLException e)
        {
            Util.log(packageName, "Unusable DNS address " + url);
            return null;
        }
    }

    /**
     * Names answered by the phone itself: localhost and other single-label names from its hosts file, and .local
     * names over mDNS.
     */
    private static boolean isLocalName(String host)
    {
        String name = host.endsWith(".") ? host.substring(0, host.length() - 1) : host;

        return name.indexOf('.') < 0 || name.endsWith(".local");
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
