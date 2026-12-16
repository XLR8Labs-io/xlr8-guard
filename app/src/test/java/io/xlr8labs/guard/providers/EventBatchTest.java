package io.xlr8labs.guard.providers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.junit.Test;

public class EventBatchTest
{
    @Test
    public void repeatedLookupsOfAHostMergeIntoOne()
    {
        EventBatch batch = new EventBatch();
        for (int i = 0; i < 3; i++)
            batch.add(new AdEvent(AdEvent.Kind.LOOKUP, "vungle", "api.vungle.com", 1000 + i, 1));

        List<AdEvent> events = batch.drain();

        assertEquals(1, events.size());
        assertEquals(3, events.get(0).count);
        assertEquals(1002, events.get(0).time);
    }

    @Test
    public void otherEventsAreKeptInOrder()
    {
        EventBatch batch = new EventBatch();
        batch.add(new AdEvent(AdEvent.Kind.BLOCKED, "vungle", "BaseFullscreenAd", 1, 1));
        batch.add(new AdEvent(AdEvent.Kind.SHOWN, "unityads", "AdUnitActivity", 2, 1));
        batch.add(new AdEvent(AdEvent.Kind.LINK, "unityads", "unity.com", 3, 1));

        List<AdEvent> events = batch.drain();

        assertEquals(AdEvent.Kind.BLOCKED, events.get(0).kind);
        assertEquals(AdEvent.Kind.SHOWN, events.get(1).kind);
        assertEquals(AdEvent.Kind.LINK, events.get(2).kind);
    }

    @Test
    public void drainEmptiesTheBatch()
    {
        EventBatch batch = new EventBatch();
        batch.add(new AdEvent(AdEvent.Kind.BLOCKED, "vungle", "BaseFullscreenAd", 1, 1));

        batch.drain();

        assertTrue(batch.isEmpty());
        assertTrue(batch.drain().isEmpty());
    }

    @Test
    public void batchStopsGrowingAtItsLimit()
    {
        EventBatch batch = new EventBatch();
        for (int i = 0; i < 600; i++)
            batch.add(new AdEvent(AdEvent.Kind.BLOCKED, "vungle", "Ad" + i, i, 1));

        assertEquals(500, batch.drain().size());
    }
}
