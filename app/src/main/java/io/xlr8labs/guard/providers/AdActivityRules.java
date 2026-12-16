package io.xlr8labs.guard.providers;

import java.util.Locale;

/**
 * What an activity start in a cleaned app says about its ads: a provider's own screen is a full-screen ad
 * being shown, and a link opened by a provider's code is a tap on an ad or its "i" button.
 */
final class AdActivityRules
{
    private static final String ACTION_VIEW = "android.intent.action.VIEW";

    private AdActivityRules()
    {
    }

    /**
     * @param component the started activity's class, or null for an implicit intent
     * @return the event to record, or null for the app's own screens and links the user opens
     */
    static AdEvent eventFor(String component, String action, String scheme, String host, StackTraceElement[] stack, long time)
    {
        if (component != null)
        {
            Provider provider = ProviderCatalogue.forClass(component);

            return provider == null ? null : new AdEvent(AdEvent.Kind.SHOWN, provider.id, component.substring(component.lastIndexOf('.') + 1), time, 1);
        }

        if (!ACTION_VIEW.equals(action) || scheme == null)
            return null;

        Provider provider = ProviderCatalogue.forStack(stack);
        if (provider == null)
            return null;

        // A web link names its site; a store link has no site worth naming, so its scheme stands in
        boolean web = scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https");
        String detail = web && host != null ? host : scheme;

        return new AdEvent(AdEvent.Kind.LINK, provider.id, detail.toLowerCase(Locale.ROOT), time, 1);
    }
}
