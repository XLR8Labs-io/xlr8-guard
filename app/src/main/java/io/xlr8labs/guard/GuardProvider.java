package io.xlr8labs.guard;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Binder;
import androidx.annotation.Nullable;
import io.xlr8labs.guard.orm.AppData;
import io.xlr8labs.guard.orm.AppDataDao;
import io.xlr8labs.guard.orm.DaoMaster;
import io.xlr8labs.guard.orm.DaoSession;

import java.util.List;

public class GuardProvider extends ContentProvider
{

    private DaoMaster.DevOpenHelper helper;
    private SQLiteDatabase db;
    private DaoMaster daoMaster;
    private DaoSession daoSession;
    private AppDataDao appDataDao;

    @Override
    public boolean onCreate()
    {

        helper = new DaoMaster.DevOpenHelper(getContext(), "mmg", null);
        db = helper.getWritableDatabase();
        daoMaster = new DaoMaster(db);
        daoSession = daoMaster.newSession();
        appDataDao = daoSession.getAppDataDao();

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

    /* synchronized: binder threads run concurrently and blockNum is read-modify-write */
    @Override
    public synchronized int update(Uri uri, ContentValues values, String selection, String[] selectionArgs)
    {
        String pkgName = values == null ? null : values.getAsString(Common.KEY_PKG_NAME);

        if (pkgName == null || !isCallerPackage(pkgName))
            return 0;

        String network = values.getAsString(Common.KEY_NETWORK);
        Integer blockNum = values.getAsInteger(Common.KEY_BLOCK_NUM);

        List<AppData> list = appDataDao.queryBuilder().where(AppDataDao.Properties.PkgName.eq(pkgName)).list();
        AppData appData;
        if (list.size() == 1)
        {
            appData = list.get(0);
        }
        else
        {
            appData = new AppData(pkgName, "", 0);
        }
        if (blockNum != null)
        {
            appData.setBlockNum(appData.getBlockNum() + blockNum);
        }
        if (network != null && !appData.getAdNetworks().contains(network))
        {
            String cur = appData.getAdNetworks();
            if (cur.length() > 0)
            {
                cur += " ";
            }
            cur += network;
            appData.setAdNetworks(cur);
        }

        if (list.size() == 1)
        {
            appDataDao.update(appData);
        }
        else
        {
            appDataDao.insert(appData);
        }

        return 1;
    }
}
