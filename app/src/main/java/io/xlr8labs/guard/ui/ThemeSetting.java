package io.xlr8labs.guard.ui;

import android.content.SharedPreferences;

import androidx.appcompat.app.AppCompatDelegate;

import io.xlr8labs.guard.Common;

public final class ThemeSetting
{
    public static final String SYSTEM = "system";
    public static final String LIGHT = "light";
    public static final String DARK = "dark";

    private ThemeSetting() throws InstantiationException
    {
        throw new InstantiationException("This class is not for instantiation");
    }

    public static String get(SharedPreferences uiPref)
    {
        return uiPref.getString(Common.KEY_THEME, SYSTEM);
    }

    public static void apply(String theme)
    {
        switch (theme)
        {
            case LIGHT:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case DARK:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}
