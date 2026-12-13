package io.xlr8labs.guard;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import androidx.annotation.Nullable;
import io.xlr8labs.guard.stats.StatsDatabase;

public class GuardProvider extends ContentProvider
{

    @Override
    public boolean onCreate()
    {
        return true;
    }

    @Nullable
    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder)
    {
        return null;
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

        if (pkgName == null || !isCallerPackage(pkgName))
            return 0;

        StatsDatabase.get(getContext()).record(pkgName, values.getAsString(Common.KEY_NETWORK), values.getAsInteger(Common.KEY_BLOCK_NUM));

        return 1;
    }
}
