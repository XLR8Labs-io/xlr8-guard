package io.xlr8labs.guard.providers;

import android.app.Application;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.blocker.Util;

/**
 * Sends a cleaned app's ad activity to XLR8 Guard. Events are batched, because an app can look up dozens of
 * addresses a second, and kept until the app's Application exists, because lookups start before it does.
 */
public final class EventReporter
{
    private static final long FLUSH_DELAY_SECONDS = 2;

    private static final EventBatch batch = new EventBatch();
    private static final AtomicBoolean flushScheduled = new AtomicBoolean();
    private static final Map<String, String> rememberedHosts = new ConcurrentHashMap<>();
    private static volatile boolean hostsLoaded;
    private static volatile String packageName;

    private static final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(new ThreadFactory()
    {
        @Override
        public Thread newThread(Runnable runnable)
        {
            Thread thread = new Thread(runnable, "XLR8Guard-events");
            thread.setDaemon(true);
            return thread;
        }
    });

    private EventReporter()
    {
    }

    public static void init(String pkgName)
    {
        packageName = pkgName;
    }

    public static void report(AdEvent event)
    {
        if (packageName == null)
            return;

        batch.add(event);
        scheduleFlush();
    }

    /**
     * @return the provider a host was credited to in an earlier session, or null
     */
    public static String rememberedProvider(String host)
    {
        return rememberedHosts.get(host);
    }

    public static void remember(String host, String providerId)
    {
        rememberedHosts.put(host, providerId);
    }

    /**
     * Loads the hosts credited in earlier sessions as soon as the app exists, since ad SDKs start looking up
     * their servers while it is still starting.
     */
    public static void start(final Application app)
    {
        worker.execute(new Runnable()
        {
            @Override
            public void run()
            {
                if (!hostsLoaded)
                    loadRememberedHosts(app);
            }
        });
    }

    private static void scheduleFlush()
    {
        if (flushScheduled.compareAndSet(false, true))
        {
            worker.schedule(new Runnable()
            {
                @Override
                public void run()
                {
                    flushScheduled.set(false);
                    flush();
                }
            }, FLUSH_DELAY_SECONDS, TimeUnit.SECONDS);
        }
    }

    private static void flush()
    {
        Application app = Util.getCurrentApplication();
        if (app == null)
        {
            scheduleFlush();
            return;
        }

        if (!hostsLoaded)
            loadRememberedHosts(app);

        List<AdEvent> events = batch.drain();
        if (events.isEmpty())
            return;

        ContentValues[] rows = new ContentValues[events.size()];
        for (int i = 0; i < rows.length; i++)
        {
            AdEvent event = events.get(i);
            ContentValues row = new ContentValues();
            row.put(Common.KEY_PKG_NAME, packageName);
            row.put(Common.KEY_KIND, event.kind.name());
            row.put(Common.KEY_PROVIDER, event.providerId);
            row.put(Common.KEY_DETAIL, event.detail);
            row.put(Common.KEY_TIME, event.time);
            row.put(Common.KEY_COUNT, event.count);
            rows[i] = row;
        }

        try
        {
            int accepted = app.getContentResolver().bulkInsert(Uri.parse(Common.URI_EVENTS), rows);
            if (accepted < rows.length)
                Util.log(packageName, "XLR8 Guard kept " + accepted + " of " + rows.length + " ad activity reports");
        }
        catch (Exception e)
        {
            // XLR8 Guard may be updating or stopped; this batch is dropped rather than held forever
            Util.log(packageName, "Could not report ad activity: " + e);
        }
    }

    private static void loadRememberedHosts(Application app)
    {
        hostsLoaded = true;

        try (Cursor cursor = app.getContentResolver().query(Uri.parse(Common.URI_HOSTS), null, null, new String[]{packageName}, null))
        {
            while (cursor != null && cursor.moveToNext())
                rememberedHosts.put(cursor.getString(0), cursor.getString(1));
        }
        catch (Exception e)
        {
            Util.log(packageName, "Could not read remembered ad addresses: " + e);
        }
    }
}
