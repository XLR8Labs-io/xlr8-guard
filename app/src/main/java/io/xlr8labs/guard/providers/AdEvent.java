package io.xlr8labs.guard.providers;

/**
 * Something an ad provider did in an app, as reported to XLR8 Guard.
 */
public final class AdEvent
{
    public enum Kind
    {
        /** An ad, or a lookup of an address the user blocked, was stopped */
        BLOCKED,
        /** A provider's full-screen ad screen was opened */
        SHOWN,
        /** A provider's code opened a link, such as from the ad's "i" button; detail is the host */
        LINK,
        /** An address was looked up; detail is the host */
        LOOKUP
    }

    public final Kind kind;
    /** Null when no provider could be credited */
    public final String providerId;
    public final String detail;
    public final long time;
    public final int count;

    public AdEvent(Kind kind, String providerId, String detail, long time, int count)
    {
        this.kind = kind;
        this.providerId = providerId;
        this.detail = detail;
        this.time = time;
        this.count = count;
    }
}
