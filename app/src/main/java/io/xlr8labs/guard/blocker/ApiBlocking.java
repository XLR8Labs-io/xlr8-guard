package io.xlr8labs.guard.blocker;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.XposedHelpers.ClassNotFoundError;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.Main;
import io.xlr8labs.guard.providers.ProviderSettings;

/**
 * Created by fatminmin on 2015/10/27.
 */
public final class ApiBlocking
{
    /**
     * Tells the app a blocked load found no ad, through the SDK's own failure callback, so the app stops
     * waiting for one. Without it a rewarded-ad button can spin forever.
     */
    public interface LoadFailure
    {
        void report(Object receiver, Object[] args) throws Throwable;
    }

    // A real "no fill" arrives after a network round trip; answering at once would let an app that retries on
    // failure spin in a tight loop
    private static final long LOAD_FAILURE_DELAY_MS = 2000;

    private static Handler mainHandler;

    // Keyed weakly by ad object; listeners are held weakly too because they often reference the ad
    private static final Map<Object, WeakReference<Object>> listeners = Collections.synchronizedMap(new WeakHashMap<Object, WeakReference<Object>>());

    public static void handle(final String packageName, final XC_LoadPackage.LoadPackageParam lpparam, final Context context, ProviderSettings settings)
    {
        for (Blocker blocker : Main.blockers)
        {
            try
            {
                String name = blocker.getClass().getSimpleName();

                // An allowed provider is not hooked at all, so its ads load and show as the app intends
                if (!settings.runsBlocker(name))
                    continue;

                boolean result = blocker.handleLoadPackage(packageName, lpparam);

                if (result)
                {
                    Util.notifyAdNetwork(context, packageName, name);
                }
            }
            catch (Exception e)
            {
                Util.log(packageName, e.toString());
            }
        }
    }

    /*
        Used for blocking banner function and removing banner
     */
    public static boolean removeBanner(final String packageName, final String bannerClass, final String bannerFunc, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        return removeBannerWithResult(packageName, bannerClass, bannerFunc, new Object(), lpparam);
    }

    public static boolean removeBannerWithResult(final String packageName, final String bannerClass, final String bannerFunc, final Object result, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            Util.hookAllMethods(bannerClass, lpparam.classLoader, bannerFunc, new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("removeBannerWithResult: Detect %s %s in %s", bannerClass, bannerFunc, packageName);

                    Util.log(packageName, debugMsg);

                    ViewBlocking.removeAdView(packageName, (View) param.thisObject, bannerClass);

                    param.setResult(result);
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("removeBannerWithResult: Method %s not found in %s.", bannerFunc, bannerClass));
            }

            return false;
        }
        return true;
    }

    /*
        Used for blocking ad loads and answering them with the SDK's failure callback
     */
    public static boolean blockAdLoad(final String packageName, final String adClass, final String adFunc, final LoadFailure failure, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            Util.hookAllMethods(adClass, lpparam.classLoader, adFunc, new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(final MethodHookParam param)
                {
                    Util.log(packageName, String.format("blockAdLoad: Detect %s %s in %s", adClass, adFunc, packageName));
                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(null);

                    final Object receiver = param.thisObject;
                    final Object[] args = param.args.clone();

                    mainHandler().postDelayed(new Runnable()
                    {
                        @Override
                        public void run()
                        {
                            try
                            {
                                failure.report(receiver, args);
                            }
                            catch (Throwable t)
                            {
                                Util.log(packageName, String.format("blockAdLoad: Cannot report failure of %s %s: %s", adClass, adFunc, t));
                            }
                        }
                    }, LOAD_FAILURE_DELAY_MS);
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdLoad: Method %s not found in %s.", adFunc, adClass));
            }

            return false;
        }

        return true;
    }

    /*
        Used for SDKs that take their listener through a setter, so a blocked load can still be answered
     */
    public static boolean rememberListener(final String packageName, final String adClass, final String setter, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            Util.hookAllMethods(adClass, lpparam.classLoader, setter, new XC_MethodHook()
            {
                @Override
                protected void afterHookedMethod(MethodHookParam param)
                {
                    listeners.put(param.thisObject, new WeakReference<>(param.args[0]));
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            return false;
        }

        return true;
    }

    public static Object listenerOf(Object ad)
    {
        WeakReference<Object> listener = listeners.get(ad);

        return listener == null ? null : listener.get();
    }

    private static synchronized Handler mainHandler()
    {
        if (mainHandler == null)
            mainHandler = new Handler(Looper.getMainLooper());

        return mainHandler;
    }

    /*
        Used for blocking ad functions
     */
    public static boolean blockAdFunction(final String packageName, final String adClass, final String adFunc, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            Util.hookAllMethods(adClass, lpparam.classLoader, adFunc, new XC_MethodHook()
            {

                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("blockAdFunction: Detect %s %s in %s", adClass, adFunc, packageName);

                    Util.log(packageName, debugMsg);
                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(new Object());
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunction: Method %s not found in %s.", adFunc, adClass));
            }

            return false;
        }

        return true;
    }

    public static boolean blockAdFunctionExact(final String packageName, final String adClass, final String adFunc, final Object parameter, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            XposedHelpers.findAndHookMethod(adClass, lpparam.classLoader, adFunc, parameter, new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("Detect %s %s(%s) in %s", adClass, adFunc, parameter.toString(), packageName);

                    Util.log(packageName, debugMsg);

                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(new Object());
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunction: Method %s(%s) not found in %s.", adFunc, parameter.toString(), adClass));
            }

            return false;
        }

        return true;
    }

    public static boolean blockAdFunctionExact(final String packageName, final String adClass, final String adFunc, final Object parameter1, final Object parameter2, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            XposedHelpers.findAndHookMethod(adClass, lpparam.classLoader, adFunc, parameter1, parameter2, new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("Detect %s %s(%s, %s) in %s", adClass, adFunc, parameter1.toString(), parameter2.toString(), packageName);

                    Util.log(packageName, debugMsg);

                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(new Object());
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunction: Method %s(%s, %s) not found in %s.", adFunc, parameter1.toString(), parameter2.toString(), adClass));
            }

            return false;
        }

        return true;
    }

    public static boolean blockAdFunctionExact(final String packageName, final String adClass, final String adFunc, final Object parameter1, final Object parameter2, final Object parameter3, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            XposedHelpers.findAndHookMethod(adClass, lpparam.classLoader, adFunc, parameter1, parameter2, parameter3, new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("Detect %s %s(%s, %s, %s) in %s", adClass, adFunc, parameter1.toString(), parameter2.toString(), parameter3.toString(), packageName);

                    Util.log(packageName, debugMsg);

                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(new Object());
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunction: Method %s(%s, %s, %s) not found in %s.", adFunc, parameter1.toString(), parameter2.toString(), parameter3.toString(), adClass));
            }

            return false;
        }

        return true;
    }

    public static boolean blockAdFunctionWithResult(final String packageName, final String adClass, final String adFunc, final Object result, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            XposedHelpers.findAndHookMethod(adClass, lpparam.classLoader, adFunc, new XC_MethodHook()
            {

                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("blockAdFunctionWithResult: Detect %s %s in %s", adClass, adFunc, packageName);

                    Util.log(packageName, debugMsg);

                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(result);
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunctionWithResult: Method %s not found in %s.", adFunc, adClass));
            }

            return false;
        }

        return true;
    }


    public static boolean blockAdFunctionWithResultExact(final String packageName, final String adClass, final String adFunc, final Object parameter, final Object result, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            XposedHelpers.findAndHookMethod(adClass, lpparam.classLoader, adFunc, parameter, new XC_MethodHook()
            {

                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("Detect %s %s(%s) in %s", adClass, adFunc, parameter.toString(), packageName);

                    Util.log(packageName, debugMsg);

                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(result);
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunctionWithResult: Method %s(%s) not found in %s.", adFunc, parameter.toString(), adClass));
            }

            return false;
        }

        return true;
    }


    public static boolean blockAdFunctionWithResultExact(final String packageName, final String adClass, final String adFunc, final Object parameter1, final Object parameter2, final Object result, final XC_LoadPackage.LoadPackageParam lpparam)
    {
        try
        {
            XposedHelpers.findAndHookMethod(adClass, lpparam.classLoader, adFunc, parameter1, parameter2, new XC_MethodHook()
            {

                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    String debugMsg = String.format("Detect %s %s(%s, %s) in %s", adClass, adFunc, parameter1.toString(), parameter2.toString(), packageName);

                    Util.log(packageName, debugMsg);

                    Util.countBlockedAd(packageName, param.thisObject, adClass + "#" + adFunc, param.args);

                    param.setResult(result);
                }
            });
        }
        catch (ClassNotFoundError | NoSuchMethodError e)
        {
            if (e instanceof NoSuchMethodError)
            {
                Util.log(packageName, String.format("blockAdFunctionWithResultExact: Method %s(%s, %s) not found in %s.", adFunc, parameter1.toString(), parameter2.toString(), adClass));
            }

            return false;
        }

        return true;
    }
}