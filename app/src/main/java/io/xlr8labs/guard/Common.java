package io.xlr8labs.guard;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Created by fatminmin on 2015/10/1.
 */
public class Common
{
    public final static String PACKAGE_NAME = BuildConfig.APPLICATION_ID;

    public final static String MOD_PREFS = "ModSettings";
    public final static String UI_PREFS = "UI_PREF";

    // UI Pref
    public final static String KEY_SHOW_SYSTEM_APPS = "show_system_apps";
    public final static String KEY_THEME = "theme";

    // Xposed Mod Pref
    public final static String KEY_MODE = "mode";
    public final static String VALUE_MODE_AUTO = "auto";
    public final static String VALUE_MODE_BLACKLIST = "blacklist";
    public final static String VALUE_MODE_WHITELIST = "whitelist";
    // Sites URL filtering never blocks, as hosts
    public final static String KEY_URL_EXCEPTIONS = "url_exceptions";
    // DNS over HTTPS address for cleaned apps' lookups; empty when off
    public final static String KEY_DNS_URL = "dns_url";

    // GuardProvider
    public final static String KEY_PKG_NAME = "PKG_NAME";
    public final static String KEY_NETWORK = "AD_NETWORKS";
    public final static String URI_STATS = "content://io.xlr8labs.guard/";
    public final static String URI_EVENTS = "content://io.xlr8labs.guard/events";
    public final static String URI_HOSTS = "content://io.xlr8labs.guard/hosts";
    // Columns of an event row and of a remembered host
    public final static String KEY_KIND = "KIND";
    public final static String KEY_PROVIDER = "PROVIDER";
    public final static String KEY_DETAIL = "DETAIL";
    public final static String KEY_TIME = "TIME";
    public final static String KEY_COUNT = "COUNT";
    public final static String KEY_HOST = "HOST";

    private Common() throws InstantiationException
    {
        throw new InstantiationException("This class is not for instantiation");
    }

    /**
     * Whether ads are blocked in an app under the current mode. Shared by the hooks and the UI so the switches
     * always show what the hooks do; it lives here because the UI process cannot load Main.
     */
    public static boolean isBlockingEnabled(SharedPreferences pref, String pkgName)
    {
        String mode = pref.getString(KEY_MODE, VALUE_MODE_BLACKLIST);

        if (mode.equals(VALUE_MODE_AUTO))
            return true;

        if (mode.equals(VALUE_MODE_BLACKLIST))
            return pref.getBoolean(pkgName, false);

        return !pref.getBoolean(getWhiteListKey(pkgName), false);
    }

    public static String getWhiteListKey(String pkgName)
    {
        return pkgName + "_whitelist";
    }

    // Per app: whether every ad provider is blocked or only the chosen ones
    public final static String VALUE_PROVIDERS_ALL = "all";
    public final static String VALUE_PROVIDERS_CHOSEN = "chosen";

    public static String providerModeKey(String pkgName)
    {
        return pkgName + "_provider_mode";
    }

    /** Providers switched against the app's mode: allowed ones when all are blocked, blocked ones otherwise */
    public static String providerExceptionsKey(String pkgName)
    {
        return pkgName + "_provider_exceptions";
    }

    public static String blockedHostsKey(String pkgName)
    {
        return pkgName + "_blocked_hosts";
    }

    public static Integer getPrefMode() { return Context.MODE_PRIVATE; }
}
