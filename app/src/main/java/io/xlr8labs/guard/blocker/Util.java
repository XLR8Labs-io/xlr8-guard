package io.xlr8labs.guard.blocker;

import android.app.AndroidAppHelper;
import android.app.Application;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.net.Uri;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import io.xlr8labs.guard.BuildConfig;
import io.xlr8labs.guard.Common;

public final class Util
{
    // change it to false for release build
    public static boolean DEBUG = BuildConfig.DEBUG;

    public static ExecutorService notifyWorker;

    // Blockers that walk to the same SDK superclass would otherwise hook its methods twice and answer the app twice
    private static final Set<Method> hookedMethods = Collections.newSetFromMap(new ConcurrentHashMap<Method, Boolean>());

    public static final String TAG = "XLR8Guard";
    private static final String PACKAGE = "io.xlr8labs.guard";

    private Util() throws InstantiationException
    {
        throw new InstantiationException("This class is not for instantiation");
    }

    public static Boolean xposedEnabled()
    {
        return false;
    }

    public static String getAppVersion(Context context)
    {
        String version = null;
        PackageManager pm = context.getPackageManager();

        try
        {
            version = pm.getPackageInfo(PACKAGE, 0).versionName;
        }
        catch (PackageManager.NameNotFoundException e)
        {
        }

        return version;
    }

    public static void log(String packageName, String msg)
    {
        if (DEBUG)
        {
            //Log.d(TAG, packageName + ": " + msg);
            XposedBridge.log(packageName + ": " + msg);
        }
    }

    public static Application getCurrentApplication()
    {
        try
        {
            return AndroidAppHelper.currentApplication();
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }

        return null;
    }

    public static void notifyAdNetwork(final Context context, final String pkgName, final String adNetwork)
    {
        new Thread(new Runnable()
        {
            @Override
            public void run()
            {
                try
                {
                    ContentResolver resolver = context.getContentResolver();
                    Uri uri = Uri.parse("content://io.xlr8labs.guard/");
                    ContentValues values = new ContentValues();

                    values.put(Common.KEY_PKG_NAME, pkgName);
                    values.put(Common.KEY_NETWORK, adNetwork);
                    resolver.update(uri, values, null, null);
                }
                catch (Exception e)
                {
                    e.printStackTrace();
                }
            }
        }).start();
    }

    private static final BlockedAdCounter blockedAdCounter = new BlockedAdCounter();

    /**
     * Counts a blocked ad, once per ad object, or per ad unit for static calls (site names the hooked method).
     */
    public static void countBlockedAd(Context context, String pkgName, Object receiver, String site, Object[] args)
    {
        if (blockedAdCounter.isNewAd(receiver, site, args))
            notifyRemoveAdView(context, pkgName, 1);
    }

    public static void notifyRemoveAdView(final Context context, final String pkgName, final int blockNum)
    {
        final Context mContext;

        if (context == null)
            mContext = getCurrentApplication();
        else
            mContext = context;

        Runnable task = new Runnable()
        {
            @Override
            public void run()
            {
                try
                {
                    ContentResolver resolver = mContext.getContentResolver();
                    Uri uri = Uri.parse("content://io.xlr8labs.guard/");
                    ContentValues values = new ContentValues();

                    values.put(Common.KEY_PKG_NAME, pkgName);
                    values.put(Common.KEY_BLOCK_NUM, blockNum);
                    resolver.update(uri, values, null, null);
                }
                catch (Exception e)
                {
                    e.printStackTrace();
                }
            }
        };

        notifyWorker.submit(task);
    }

    /**
     * Hooks every overload of {@code method} on {@code className}, including ones it inherits from the
     * SDK's own superclasses (e.g. AdView#loadAd lives in BaseAdView). XposedBridge.hookAllMethods only
     * sees declared methods and throws on the first abstract one, leaving the remaining overloads unhooked.
     *
     * A method already hooked by another blocker is left alone.
     *
     * @throws NoSuchMethodError if no overload exists, so callers do not report an SDK that is not there
     */
    public static void hookAllMethods(String className, ClassLoader classLoader, String method, XC_MethodHook callBack)
    {
        List<Method> methods = findHookableMethods(XposedHelpers.findClass(className, classLoader), method);

        if (methods.isEmpty())
            throw new NoSuchMethodError(className + "#" + method);

        for (Method hookable : methods)
        {
            if (hookedMethods.add(hookable))
                XposedBridge.hookMethod(hookable, callBack);
        }
    }

    static List<Method> findHookableMethods(Class<?> clazz, String method)
    {
        List<Method> methods = new ArrayList<>();
        Set<String> signatures = new HashSet<>();

        for (Class<?> current = clazz; current != null; current = current.getSuperclass())
        {
            // A hook on a platform superclass would fire for every instance in the app, not just ads
            if (current != clazz && isPlatformClass(current))
                break;

            for (Method candidate : current.getDeclaredMethods())
            {
                if (!candidate.getName().equals(method)
                        || Modifier.isAbstract(candidate.getModifiers())
                        || candidate.isBridge())
                    continue;

                // A subclass override is found first and replaces the superclass method it hides
                if (signatures.add(Arrays.toString(candidate.getParameterTypes())))
                    methods.add(candidate);
            }
        }

        return methods;
    }

    private static boolean isPlatformClass(Class<?> clazz)
    {
        // Android returns BootClassLoader, not null, for framework classes
        if (clazz.getClassLoader() == Object.class.getClassLoader())
            return true;

        String name = clazz.getName();

        return name.startsWith("androidx.") || name.startsWith("android.support.");
    }
}
