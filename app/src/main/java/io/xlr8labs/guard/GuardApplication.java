package io.xlr8labs.guard;

import android.app.Application;

import io.xlr8labs.guard.ui.ThemeSetting;

public class GuardApplication extends Application
{
    @Override
    public void onCreate()
    {
        super.onCreate();
        // Before any activity starts, so the first screen already draws in the chosen theme
        ThemeSetting.apply(ThemeSetting.get(getSharedPreferences(Common.UI_PREFS, MODE_PRIVATE)));
    }
}
