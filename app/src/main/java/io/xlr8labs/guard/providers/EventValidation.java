package io.xlr8labs.guard.providers;

/**
 * What XLR8 Guard accepts from an app's report. Any installed app can call the provider, so a report is held to
 * known providers and to details shaped like a class name or host.
 */
public final class EventValidation
{
    // The longest a host name can be
    private static final int MAX_DETAIL = 253;

    private EventValidation()
    {
    }

    public static boolean isValid(AdEvent event)
    {
        if (event.count < 1 || (event.providerId != null && ProviderCatalogue.byId(event.providerId) == null))
            return false;

        boolean needsDetail = event.kind == AdEvent.Kind.LOOKUP || event.kind == AdEvent.Kind.LINK;
        if (event.detail == null)
            return !needsDetail;

        return event.detail.length() <= MAX_DETAIL && event.detail.matches("[^\\s\\p{Cntrl}]+");
    }
}
