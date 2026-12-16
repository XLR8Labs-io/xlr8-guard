package io.xlr8labs.guard.providers;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;

import de.robv.android.xposed.XC_MethodHook;
import io.xlr8labs.guard.blocker.Util;

/**
 * Records full-screen ads shown and links opened by ads in a cleaned app. It only watches: an allowed provider's
 * ads still show, and are listed on the app's page so a provider with unwanted ads can be switched off.
 */
public final class AdActivityWatcher
{
    private AdActivityWatcher()
    {
    }

    public static void install(final String packageName, ClassLoader classLoader)
    {
        try
        {
            // Every activity start in an app, from an Activity or any other Context, passes through here
            Util.hookAllMethods("android.app.Instrumentation", classLoader, "execStartActivity", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param)
                {
                    Intent intent = firstIntent(param.args);
                    if (intent == null)
                        return;

                    ComponentName component = intent.getComponent();
                    Uri data = intent.getData();

                    AdEvent event = AdActivityRules.eventFor(component == null ? null : component.getClassName(), intent.getAction(),
                            data == null ? null : data.getScheme(), data == null ? null : data.getHost(),
                            Thread.currentThread().getStackTrace(), System.currentTimeMillis());

                    if (event != null)
                        EventReporter.report(event);
                }
            });
        }
        catch (NoSuchMethodError e)
        {
            Util.log(packageName, "Activity starts cannot be watched: " + e);
        }
    }

    private static Intent firstIntent(Object[] args)
    {
        for (Object arg : args)
        {
            if (arg instanceof Intent)
                return (Intent) arg;
        }

        return null;
    }
}
