package io.xlr8labs.guard.stats;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Blocking statistics reported by hooked apps. File, table and columns match the ones greenDAO created, so
 * statistics recorded by earlier versions are kept.
 */
public final class StatsDatabase extends SQLiteOpenHelper
{
    private static final String NAME = "mmg";
    private static final int VERSION = 1;

    private static final String TABLE = "APP_DATA";
    private static final String PACKAGE_NAME = "PKG_NAME";
    private static final String AD_NETWORKS = "AD_NETWORKS";
    private static final String BLOCKED_ADS = "BLOCK_NUM";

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
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion)
    {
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
     * Adds an ad network and blocked ads to an app's statistics; either may be null.
     */
    public synchronized void record(String packageName, String adNetwork, Integer blockedAds)
    {
        SQLiteDatabase db = getWritableDatabase();

        db.beginTransaction();
        try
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

            if (blockedAds != null)
                blocked += blockedAds;

            ContentValues values = new ContentValues();
            values.put(AD_NETWORKS, networks);
            values.put(BLOCKED_ADS, blocked);

            if (exists)
            {
                db.update(TABLE, values, PACKAGE_NAME + " = ?", new String[]{packageName});
            }
            else
            {
                values.put(PACKAGE_NAME, packageName);
                db.insert(TABLE, null, values);
            }

            db.setTransactionSuccessful();
        }
        finally
        {
            db.endTransaction();
        }
    }
}
