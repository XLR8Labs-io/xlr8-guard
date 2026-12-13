package io.xlr8labs.guard;

import android.os.Build;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import androidx.annotation.RequiresApi;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XSharedPreferences;
import de.robv.android.xposed.XposedBridge;
import de.robv.android.xposed.XposedHelpers;
import io.xlr8labs.guard.blocker.Util;

/**
 * Since Android 11 an app can only see the packages it declares in its manifest, so the apps we
 * clean cannot reach GuardProvider to report what was blocked. Runs in system_server and makes this
 * module, and nothing else, visible to the apps it is enabled for.
 */
@RequiresApi(Build.VERSION_CODES.R)
final class ModuleVisibility
{
    /* getPackageName() on Android 13+, the "name" field before that; resolved once per class */
    private static final Map<Class<?>, Object> NAME_ACCESSORS = new ConcurrentHashMap<>();
    private static final Object NO_ACCESSOR = new Object();

    private ModuleVisibility() throws InstantiationException
    {
        throw new InstantiationException("This class is not for instantiation");
    }

    static void hook(ClassLoader classLoader, final XSharedPreferences pref)
    {
        Class<?> appsFilter = XposedHelpers.findClassIfExists("com.android.server.pm.AppsFilterBase", classLoader);

        if (appsFilter == null)
            appsFilter = XposedHelpers.findClassIfExists("com.android.server.pm.AppsFilter", classLoader);

        if (appsFilter == null)
        {
            Util.log(Common.PACKAGE_NAME, "AppsFilter not found, apps cannot report blocked ads");
            return;
        }

        XposedBridge.hookAllMethods(appsFilter, "shouldFilterApplication", new XC_MethodHook()
        {
            @Override
            protected void beforeHookedMethod(MethodHookParam param)
            {
                // Android 11-12: (callingUid, callingSetting, targetSetting, userId)
                // Android 13+:   (snapshot, callingUid, callingSetting, targetSetting, userId)
                int offset = param.args.length - 4;

                if (offset != 0 && offset != 1)
                    return;

                if (!Common.PACKAGE_NAME.equals(packageName(param.args[offset + 2])))
                    return;

                // Apps sharing a UID arrive as a SharedUserSetting, named after the shared user id
                String caller = packageName(param.args[offset + 1]);

                if (caller == null)
                    return;

                // system_server outlives every settings change, so pick up apps enabled since boot
                if (pref.hasFileChanged())
                    pref.reload();

                if (Common.isBlockingEnabled(pref, caller))
                    param.setResult(false);
            }
        });
    }

    private static String packageName(Object setting)
    {
        if (setting == null)
            return null;

        Class<?> clazz = setting.getClass();
        Object accessor = NAME_ACCESSORS.get(clazz);

        if (accessor == null)
        {
            accessor = findNameAccessor(clazz);
            NAME_ACCESSORS.put(clazz, accessor);
        }

        try
        {
            if (accessor instanceof Method)
                return (String) ((Method) accessor).invoke(setting);

            if (accessor instanceof Field)
                return (String) ((Field) accessor).get(setting);
        }
        catch (IllegalAccessException | InvocationTargetException e)
        {
            Util.log(Common.PACKAGE_NAME, "Cannot read package name from " + clazz.getName() + ": " + e);
        }

        return null;
    }

    private static Object findNameAccessor(Class<?> clazz)
    {
        Method method = XposedHelpers.findMethodExactIfExists(clazz, "getPackageName");

        if (method != null)
            return method;

        Field field = XposedHelpers.findFieldIfExists(clazz, "name");

        return field != null ? field : NO_ACCESSOR;
    }
}
