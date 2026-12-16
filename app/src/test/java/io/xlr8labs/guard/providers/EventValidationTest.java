package io.xlr8labs.guard.providers;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class EventValidationTest
{
    @Test
    public void hostsWithUnderscoresColonsAndUnicodeAreAccepted()
    {
        assertTrue(EventValidation.isValid(new AdEvent(AdEvent.Kind.LOOKUP, null, "ghm_bulgaria.hit.gemius.pl", 1, 1)));
        assertTrue(EventValidation.isValid(new AdEvent(AdEvent.Kind.LINK, "vungle", "2001:db8::1", 1, 1)));
        assertTrue(EventValidation.isValid(new AdEvent(AdEvent.Kind.LINK, "vungle", "bücher.example", 1, 1)));
    }

    @Test
    public void unknownProvidersAndOddDetailsAreRejected()
    {
        assertFalse(EventValidation.isValid(new AdEvent(AdEvent.Kind.BLOCKED, "made-up", "AdView", 1, 1)));
        assertFalse(EventValidation.isValid(new AdEvent(AdEvent.Kind.LOOKUP, null, "two words.com", 1, 1)));
        assertFalse(EventValidation.isValid(new AdEvent(AdEvent.Kind.LOOKUP, null, null, 1, 1)));
        assertFalse(EventValidation.isValid(new AdEvent(AdEvent.Kind.SHOWN, "vungle", new String(new char[300]).replace('\0', 'a'), 1, 1)));
        assertFalse(EventValidation.isValid(new AdEvent(AdEvent.Kind.BLOCKED, "vungle", "AdView", 1, 0)));
    }

    @Test
    public void blockedWithoutDetailIsValid()
    {
        assertTrue(EventValidation.isValid(new AdEvent(AdEvent.Kind.BLOCKED, null, null, 1, 1)));
    }
}
