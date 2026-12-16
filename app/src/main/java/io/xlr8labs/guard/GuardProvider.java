package io.xlr8labs.guard;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Binder;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.xlr8labs.guard.providers.AdEvent;
import io.xlr8labs.guard.stats.StatsDatabase;

public class GuardProvider extends ContentProvider
{

    @Override
    public boolean onCreate()
    {
        return true;
    }

    /* An app reads back the hosts it has already credited to providers, and only its own */
    @Nullable
    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder)
    {
        if (!"hosts".equals(uri.getLastPathSegment()) || selectionArgs == null || selectionArgs.length == 0 || !isCallerPackage(selectionArgs[0]))
            return null;

        MatrixCursor cursor = new MatrixCursor(new String[]{Common.KEY_HOST, Common.KEY_PROVIDER});
        for (Map.Entry<String, String> host : StatsDatabase.get(getContext()).readHostProviders(selectionArgs[0]).entrySet())
            cursor.addRow(new Object[]{host.getKey(), host.getValue()});

        return cursor;
    }

    @Nullable
    @Override
    public String getType(Uri uri)
    {
        return null;
    }

    @Nullable
    @Override
    public Uri insert(Uri uri, ContentValues values)
    {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs)
    {
        return 0;
    }

    /* Hooked apps report from their own process, so an app may only report stats for itself */
    private boolean isCallerPackage(String pkgName)
    {
        String[] callerPackages = getContext().getPackageManager().getPackagesForUid(Binder.getCallingUid());

        if (callerPackages == null)
            return false;

        for (String callerPackage : callerPackages)
        {
            if (callerPackage.equals(pkgName))
                return true;
        }
        return false;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs)
    {
        String pkgName = values == null ? null : values.getAsString(Common.KEY_PKG_NAME);
        String network = values == null ? null : values.getAsString(Common.KEY_NETWORK);

        if (pkgName == null || network == null || !isCallerPackage(pkgName))
            return 0;

        StatsDatabase.get(getContext()).recordNetwork(pkgName, network);
        return 1;
    }

    /* A batch of ad activity from one app; refused whole if any row names another app */
    @Override
    public int bulkInsert(@NonNull Uri uri, @NonNull ContentValues[] rows)
    {
        if (!"events".equals(uri.getLastPathSegment()) || rows.length == 0)
            return 0;

        String pkgName = rows[0].getAsString(Common.KEY_PKG_NAME);
        if (pkgName == null || !isCallerPackage(pkgName))
            return 0;

        List<AdEvent> events = new ArrayList<>(rows.length);
        for (ContentValues row : rows)
        {
            AdEvent event = toEvent(row);
            if (event == null || !pkgName.equals(row.getAsString(Common.KEY_PKG_NAME)))
                return 0;

            events.add(event);
        }

        StatsDatabase.get(getContext()).recordEvents(pkgName, events);
        return rows.length;
    }

    private static AdEvent toEvent(ContentValues row)
    {
        Long time = row.getAsLong(Common.KEY_TIME);
        Integer count = row.getAsInteger(Common.KEY_COUNT);
        String detail = row.getAsString(Common.KEY_DETAIL);

        if (time == null || count == null || count < 1)
            return null;

        try
        {
            AdEvent.Kind kind = AdEvent.Kind.valueOf(row.getAsString(Common.KEY_KIND));

            // Hosts are stored and shown, so they are held to the shape of a host name
            if ((kind == AdEvent.Kind.LOOKUP || kind == AdEvent.Kind.LINK) && (detail == null || !detail.matches("[A-Za-z0-9.-]{1,253}")))
                return null;

            return new AdEvent(kind, row.getAsString(Common.KEY_PROVIDER), detail, time, count);
        }
        catch (IllegalArgumentException | NullPointerException e)
        {
            return null;
        }
    }
}
