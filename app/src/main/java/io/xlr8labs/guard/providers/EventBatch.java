package io.xlr8labs.guard.providers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Events waiting to be sent to XLR8 Guard. An app looks up the same host many times, so lookups of one host
 * are sent as one event with a count; everything else is kept as it happened.
 */
final class EventBatch
{
    // Bounds what an app holds if XLR8 Guard cannot be reached for a while
    private static final int LIMIT = 500;

    private final Map<String, AdEvent> events = new LinkedHashMap<>();
    private int sequence;

    synchronized void add(AdEvent event)
    {
        if (event.kind == AdEvent.Kind.LOOKUP)
        {
            String key = "lookup/" + event.providerId + "/" + event.detail;
            AdEvent earlier = events.remove(key);

            if (earlier != null)
                event = new AdEvent(event.kind, event.providerId, event.detail, event.time, earlier.count + event.count);
            else if (events.size() >= LIMIT)
                return;

            events.put(key, event);
            return;
        }

        if (events.size() < LIMIT)
            events.put("event/" + sequence++, event);
    }

    synchronized List<AdEvent> drain()
    {
        List<AdEvent> drained = new ArrayList<>(events.values());
        events.clear();
        return drained;
    }

    synchronized boolean isEmpty()
    {
        return events.isEmpty();
    }
}
