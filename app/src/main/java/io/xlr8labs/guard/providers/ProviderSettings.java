package io.xlr8labs.guard.providers;

import android.content.SharedPreferences;

import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import io.xlr8labs.guard.Common;

/**
 * One app's choices about ad providers and addresses. Either every provider is blocked except the ones allowed,
 * or only the ones chosen are blocked; the exceptions are the providers switched against that rule.
 */
public final class ProviderSettings
{
    private final boolean blockAll;
    private final Set<String> exceptions;
    private final Set<String> blockedHosts = new HashSet<>();

    public ProviderSettings(boolean blockAll, Set<String> exceptions, Set<String> blockedHosts)
    {
        this.blockAll = blockAll;
        this.exceptions = new HashSet<>(exceptions);

        for (String host : blockedHosts)
            this.blockedHosts.add(normalize(host));
    }

    public static ProviderSettings read(SharedPreferences pref, String pkgName)
    {
        boolean blockAll = !Common.VALUE_PROVIDERS_CHOSEN.equals(pref.getString(Common.providerModeKey(pkgName), Common.VALUE_PROVIDERS_ALL));

        return new ProviderSettings(blockAll,
                pref.getStringSet(Common.providerExceptionsKey(pkgName), Collections.<String>emptySet()),
                pref.getStringSet(Common.blockedHostsKey(pkgName), Collections.<String>emptySet()));
    }

    public boolean blocksAll()
    {
        return blockAll;
    }

    public boolean isBlocked(String providerId)
    {
        return blockAll != exceptions.contains(providerId);
    }

    /**
     * The blockers that do not run in this app, for code that checks often, such as on every view added.
     */
    public Set<String> skippedBlockers()
    {
        Set<String> skipped = new HashSet<>();

        for (Provider provider : ProviderCatalogue.ALL)
        {
            if (!isBlocked(provider.id))
                skipped.addAll(provider.blockers);
        }

        return skipped;
    }

    /**
     * Whether a blocker runs in this app: not when its provider is allowed, so its ads come through.
     */
    public boolean runsBlocker(String blockerName)
    {
        Provider provider = ProviderCatalogue.forBlocker(blockerName);

        return provider == null || isBlocked(provider.id);
    }

    /**
     * A blocked host also covers its subdomains, as blocking a provider's domain is meant to.
     */
    public boolean isHostBlocked(String host)
    {
        if (blockedHosts.isEmpty())
            return false;

        for (String name = normalize(host); ; name = name.substring(name.indexOf('.') + 1))
        {
            if (blockedHosts.contains(name))
                return true;

            if (name.indexOf('.') < 0)
                return false;
        }
    }

    private static String normalize(String host)
    {
        String name = host.toLowerCase(Locale.ROOT);

        return name.endsWith(".") ? name.substring(0, name.length() - 1) : name;
    }
}
