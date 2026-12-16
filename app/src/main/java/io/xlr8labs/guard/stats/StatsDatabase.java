package io.xlr8labs.guard.stats;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.database.sqlite.SQLiteStatement;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import io.xlr8labs.guard.providers.AdEvent;
import io.xlr8labs.guard.providers.Provider;
import io.xlr8labs.guard.providers.ProviderCatalogue;

/**
 * Blocking statistics and ad activity reported by hooked apps. File, table and columns of APP_DATA match the
 * ones greenDAO created, so statistics recorded by earlier versions are kept; version 2 adds the rest.
 */
public final class StatsDatabase extends SQLiteOpenHelper
{
    private static final String NAME = "mmg";
    private static final int VERSION = 2;

    private static final String TABLE = "APP_DATA";
    private static final String PACKAGE_NAME = "PKG_NAME";
    private static final String AD_NETWORKS = "AD_NETWORKS";
    private static final String BLOCKED_ADS = "BLOCK_NUM";

    // The newest events kept per app; totals are kept separately and are not affected
    private static final int EVENT_LIMIT = 200;
    // Addresses kept per app; any app can report about itself, so this bounds what one can store
    private static final int ADDRESS_LIMIT = 500;

    private static StatsDatabase instance;

    public static synchronized StatsDatabase get(Context context)
    {
        if (instance == null)
            instance = new StatsDatabase(context.getApplicationContext());

        return instance;
    }

    private StatsDatabase(Context context)
    {
        super(context, NAME, null, VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db)
    {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE + " (" + PACKAGE_NAME + " TEXT PRIMARY KEY NOT NULL, "
                + AD_NETWORKS + " TEXT, " + BLOCKED_ADS + " INTEGER)");
        createActivityTables(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion)
    {
        if (oldVersion < 2)
            createActivityTables(db);
    }

    private static void createActivityTables(SQLiteDatabase db)
    {
        db.execSQL("CREATE TABLE IF NOT EXISTS PROVIDER_STATS (PKG_NAME TEXT NOT NULL, PROVIDER TEXT NOT NULL, "
                + "BLOCKED INTEGER NOT NULL DEFAULT 0, SHOWN INTEGER NOT NULL DEFAULT 0, LAST_SEEN INTEGER, PRIMARY KEY (PKG_NAME, PROVIDER))");
        db.execSQL("CREATE TABLE IF NOT EXISTS DAILY_BLOCKED (PKG_NAME TEXT NOT NULL, DAY TEXT NOT NULL, "
                + "BLOCKED INTEGER NOT NULL DEFAULT 0, PRIMARY KEY (PKG_NAME, DAY))");
        db.execSQL("CREATE TABLE IF NOT EXISTS ADDRESSES (PKG_NAME TEXT NOT NULL, HOST TEXT NOT NULL, PROVIDER TEXT, "
                + "LOOKUPS INTEGER NOT NULL DEFAULT 0, LAST_SEEN INTEGER, PRIMARY KEY (PKG_NAME, HOST))");
        db.execSQL("CREATE TABLE IF NOT EXISTS EVENTS (_id INTEGER PRIMARY KEY AUTOINCREMENT, PKG_NAME TEXT NOT NULL, "
                + "TIME INTEGER NOT NULL, PROVIDER TEXT, KIND TEXT NOT NULL, DETAIL TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS EVENTS_BY_APP ON EVENTS (PKG_NAME, _id)");
    }

    public Map<String, AppStats> readAll()
    {
        Map<String, AppStats> stats = new HashMap<>();

        try (Cursor cursor = getReadableDatabase().query(TABLE, new String[]{PACKAGE_NAME, AD_NETWORKS, BLOCKED_ADS}, null, null, null, null, null))
        {
            while (cursor.moveToNext())
            {
                String packageName = cursor.getString(0);
                stats.put(packageName, new AppStats(packageName, cursor.isNull(1) ? "" : cursor.getString(1), cursor.getInt(2)));
            }
        }

        return stats;
    }

    /**
     * Adds an ad network to an app's statistics.
     */
    public synchronized void recordNetwork(String packageName, String adNetwork)
    {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try
        {
            addToAppData(db, packageName, adNetwork, 0);
            db.setTransactionSuccessful();
        }
        finally
        {
            db.endTransaction();
        }
    }

    public synchronized void recordEvents(String packageName, List<AdEvent> events)
    {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try
        {
            for (AdEvent event : events)
            {
                switch (event.kind)
                {
                    case BLOCKED:
                        addToAppData(db, packageName, null, event.count);
                        addToDailyBlocked(db, packageName, event);
                        if (event.providerId != null)
                            addToProviderStats(db, packageName, event.providerId, event.count, 0, event.time);
                        insertEvent(db, packageName, event);
                        break;
                    case SHOWN:
                        if (event.providerId != null)
                            addToProviderStats(db, packageName, event.providerId, 0, event.count, event.time);
                        insertEvent(db, packageName, event);
                        break;
                    case LINK:
                        insertEvent(db, packageName, event);
                        break;
                    case LOOKUP:
                        addToAddresses(db, packageName, event);
                        break;
                }
            }

            db.execSQL("DELETE FROM EVENTS WHERE PKG_NAME = ? AND _id NOT IN "
                    + "(SELECT _id FROM EVENTS WHERE PKG_NAME = ? ORDER BY _id DESC LIMIT " + EVENT_LIMIT + ")", new Object[]{packageName, packageName});
            db.setTransactionSuccessful();
        }
        finally
        {
            db.endTransaction();
        }
    }

    /**
     * Hosts already credited to a provider in an app, so lookups that run without the provider's code on the
     * stack can still be credited.
     */
    public Map<String, String> readHostProviders(String packageName)
    {
        Map<String, String> hosts = new HashMap<>();

        try (Cursor cursor = getReadableDatabase().rawQuery("SELECT HOST, PROVIDER FROM ADDRESSES WHERE PKG_NAME = ? AND PROVIDER IS NOT NULL", new String[]{packageName}))
        {
            while (cursor.moveToNext())
                hosts.put(cursor.getString(0), cursor.getString(1));
        }

        return hosts;
    }

    public AppReport readReport(String packageName)
    {
        SQLiteDatabase db = getReadableDatabase();
        int total = 0;
        int today = 0;
        // Providers in the order they are listed; detected ad networks appear even before any activity
        final Map<String, int[]> counts = new LinkedHashMap<>();
        Map<String, List<String>> hosts = new HashMap<>();
        List<String> otherHosts = new ArrayList<>();
        List<AdEvent> recent = new ArrayList<>();

        try (Cursor cursor = db.query(TABLE, new String[]{AD_NETWORKS, BLOCKED_ADS}, PACKAGE_NAME + " = ?", new String[]{packageName}, null, null, null))
        {
            if (cursor.moveToFirst())
            {
                total = cursor.getInt(1);

                for (String network : (cursor.isNull(0) ? "" : cursor.getString(0)).split(" "))
                {
                    Provider provider = ProviderCatalogue.forBlocker(network);
                    if (provider != null && !counts.containsKey(provider.id))
                        counts.put(provider.id, new int[2]);
                }
            }
        }

        try (Cursor cursor = db.rawQuery("SELECT BLOCKED FROM DAILY_BLOCKED WHERE PKG_NAME = ? AND DAY = ?", new String[]{packageName, day(System.currentTimeMillis())}))
        {
            if (cursor.moveToFirst())
                today = cursor.getInt(0);
        }

        try (Cursor cursor = db.rawQuery("SELECT PROVIDER, BLOCKED, SHOWN FROM PROVIDER_STATS WHERE PKG_NAME = ?", new String[]{packageName}))
        {
            while (cursor.moveToNext())
                counts.put(cursor.getString(0), new int[]{cursor.getInt(1), cursor.getInt(2)});
        }

        try (Cursor cursor = db.rawQuery("SELECT HOST, PROVIDER FROM ADDRESSES WHERE PKG_NAME = ? ORDER BY LOOKUPS DESC", new String[]{packageName}))
        {
            while (cursor.moveToNext())
            {
                if (cursor.isNull(1))
                {
                    otherHosts.add(cursor.getString(0));
                    continue;
                }

                String provider = cursor.getString(1);
                if (!counts.containsKey(provider))
                    counts.put(provider, new int[2]);

                List<String> providerHosts = hosts.get(provider);
                if (providerHosts == null)
                    hosts.put(provider, providerHosts = new ArrayList<>());
                providerHosts.add(cursor.getString(0));
            }
        }

        try (Cursor cursor = db.rawQuery("SELECT KIND, PROVIDER, DETAIL, TIME FROM EVENTS WHERE PKG_NAME = ? ORDER BY _id DESC", new String[]{packageName}))
        {
            while (cursor.moveToNext())
                recent.add(new AdEvent(AdEvent.Kind.valueOf(cursor.getString(0)), cursor.getString(1), cursor.getString(2), cursor.getLong(3), 1));
        }

        List<AppReport.ProviderReport> providers = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : counts.entrySet())
        {
            List<String> providerHosts = hosts.get(entry.getKey());
            providers.add(new AppReport.ProviderReport(entry.getKey(), entry.getValue()[0], entry.getValue()[1],
                    providerHosts == null ? Collections.<String>emptyList() : providerHosts));
        }

        Collections.sort(providers, new Comparator<AppReport.ProviderReport>()
        {
            @Override
            public int compare(AppReport.ProviderReport l, AppReport.ProviderReport r)
            {
                return Integer.compare(r.blocked + r.shown, l.blocked + l.shown);
            }
        });

        return new AppReport(total, today, providers, otherHosts, recent);
    }

    private static void addToAppData(SQLiteDatabase db, String packageName, String adNetwork, int blockedAds)
    {
        String networks = "";
        int blocked = 0;
        boolean exists;

        try (Cursor cursor = db.query(TABLE, new String[]{AD_NETWORKS, BLOCKED_ADS}, PACKAGE_NAME + " = ?", new String[]{packageName}, null, null, null))
        {
            exists = cursor.moveToFirst();
            if (exists)
            {
                networks = cursor.isNull(0) ? "" : cursor.getString(0);
                blocked = cursor.getInt(1);
            }
        }

        // Whole names: "GoogleGms" is a prefix of "GoogleGmsDoubleClick" but a different network
        if (adNetwork != null && !Arrays.asList(networks.split(" ")).contains(adNetwork))
            networks = networks.isEmpty() ? adNetwork : networks + " " + adNetwork;

        ContentValues values = new ContentValues();
        values.put(AD_NETWORKS, networks);
        values.put(BLOCKED_ADS, blocked + blockedAds);

        if (exists)
        {
            db.update(TABLE, values, PACKAGE_NAME + " = ?", new String[]{packageName});
        }
        else
        {
            values.put(PACKAGE_NAME, packageName);
            db.insert(TABLE, null, values);
        }
    }

    private static void addToDailyBlocked(SQLiteDatabase db, String packageName, AdEvent event)
    {
        String day = day(event.time);

        if (update(db, "UPDATE DAILY_BLOCKED SET BLOCKED = BLOCKED + ? WHERE PKG_NAME = ? AND DAY = ?", event.count, packageName, day) == 0)
            db.execSQL("INSERT INTO DAILY_BLOCKED (PKG_NAME, DAY, BLOCKED) VALUES (?, ?, ?)", new Object[]{packageName, day, event.count});
    }

    private static void addToProviderStats(SQLiteDatabase db, String packageName, String providerId, int blocked, int shown, long time)
    {
        if (update(db, "UPDATE PROVIDER_STATS SET BLOCKED = BLOCKED + ?, SHOWN = SHOWN + ?, LAST_SEEN = ? WHERE PKG_NAME = ? AND PROVIDER = ?",
                blocked, shown, time, packageName, providerId) == 0)
            db.execSQL("INSERT INTO PROVIDER_STATS (PKG_NAME, PROVIDER, BLOCKED, SHOWN, LAST_SEEN) VALUES (?, ?, ?, ?, ?)",
                    new Object[]{packageName, providerId, blocked, shown, time});
    }

    private static void addToAddresses(SQLiteDatabase db, String packageName, AdEvent event)
    {
        // A lookup no provider was credited with never replaces a provider found earlier
        if (update(db, "UPDATE ADDRESSES SET LOOKUPS = LOOKUPS + ?, LAST_SEEN = ?, PROVIDER = COALESCE(?, PROVIDER) WHERE PKG_NAME = ? AND HOST = ?",
                event.count, event.time, event.providerId, packageName, event.detail) == 0
                && DatabaseUtils.queryNumEntries(db, "ADDRESSES", "PKG_NAME = ?", new String[]{packageName}) < ADDRESS_LIMIT)
            db.execSQL("INSERT INTO ADDRESSES (PKG_NAME, HOST, PROVIDER, LOOKUPS, LAST_SEEN) VALUES (?, ?, ?, ?, ?)",
                    new Object[]{packageName, event.detail, event.providerId, event.count, event.time});
    }

    private static void insertEvent(SQLiteDatabase db, String packageName, AdEvent event)
    {
        db.execSQL("INSERT INTO EVENTS (PKG_NAME, TIME, PROVIDER, KIND, DETAIL) VALUES (?, ?, ?, ?, ?)",
                new Object[]{packageName, event.time, event.providerId, event.kind.name(), event.detail});
    }

    // SQLite on Android 6 predates UPSERT, so an update that changes nothing is followed by an insert
    private static int update(SQLiteDatabase db, String sql, Object... args)
    {
        try (SQLiteStatement statement = db.compileStatement(sql))
        {
            for (int i = 0; i < args.length; i++)
            {
                Object arg = args[i];
                if (arg == null)
                    statement.bindNull(i + 1);
                else if (arg instanceof String)
                    statement.bindString(i + 1, (String) arg);
                else
                    statement.bindLong(i + 1, ((Number) arg).longValue());
            }

            return statement.executeUpdateDelete();
        }
    }

    private static String day(long time)
    {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date(time));
    }
}
