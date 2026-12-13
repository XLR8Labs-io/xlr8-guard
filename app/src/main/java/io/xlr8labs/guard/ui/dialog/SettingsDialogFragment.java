package io.xlr8labs.guard.ui.dialog;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.ui.MainActivity;
import io.xlr8labs.guard.ui.ThemeSetting;

public class SettingsDialogFragment extends DialogFragment
{
    public static SettingsDialogFragment newInstance()
    {
        return new SettingsDialogFragment();
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState)
    {
        final SharedPreferences uiPref = requireContext().getSharedPreferences(Common.UI_PREFS, Context.MODE_PRIVATE);
        View view = getLayoutInflater().inflate(R.layout.dialog_settings, null);

        RadioGroup theme = view.findViewById(R.id.settings_theme);
        theme.check(themeButton(ThemeSetting.get(uiPref)));
        theme.setOnCheckedChangeListener((group, checkedId) ->
        {
            String chosen = themeValue(checkedId);
            uiPref.edit().putString(Common.KEY_THEME, chosen).apply();
            ThemeSetting.apply(chosen);
        });

        MaterialSwitch showSystemApps = view.findViewById(R.id.settings_show_system_apps);
        showSystemApps.setChecked(uiPref.getBoolean(Common.KEY_SHOW_SYSTEM_APPS, false));
        showSystemApps.setOnCheckedChangeListener((button, checked) ->
        {
            uiPref.edit().putBoolean(Common.KEY_SHOW_SYSTEM_APPS, checked).apply();
            ((MainActivity) requireActivity()).loadApps();
        });

        final TextView urlExceptionsSummary = view.findViewById(R.id.settings_url_exceptions_summary);
        showUrlExceptionsCount(urlExceptionsSummary);
        view.findViewById(R.id.settings_url_exceptions).setOnClickListener(v ->
                UrlExceptionsDialogFragment.newInstance().show(getParentFragmentManager(), "url_exceptions"));
        getParentFragmentManager().setFragmentResultListener(UrlExceptionsDialogFragment.RESULT_SAVED, this,
                (key, result) -> showUrlExceptionsCount(urlExceptionsSummary));

        final TextView dnsSummary = view.findViewById(R.id.settings_dns_summary);
        final SharedPreferences modPref = UrlExceptionsDialogFragment.modPref(requireContext());
        dnsSummary.setText(DnsDialogFragment.summary(requireContext(), modPref));
        view.findViewById(R.id.settings_dns).setOnClickListener(v ->
                DnsDialogFragment.newInstance().show(getParentFragmentManager(), "dns"));
        getParentFragmentManager().setFragmentResultListener(DnsDialogFragment.RESULT_SAVED, this,
                (key, result) -> dnsSummary.setText(DnsDialogFragment.summary(requireContext(), modPref)));

        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.action_settings)
                .setView(view)
                .setPositiveButton(R.string.btn_done, null)
                .create();
    }

    private void showUrlExceptionsCount(TextView summary)
    {
        int count = UrlExceptionsDialogFragment.read(UrlExceptionsDialogFragment.modPref(requireContext())).size();

        summary.setText(count == 0 ? getString(R.string.url_exceptions_none) : getResources().getQuantityString(R.plurals.url_exceptions_count, count, count));
    }

    private static int themeButton(String theme)
    {
        switch (theme)
        {
            case ThemeSetting.LIGHT:
                return R.id.settings_theme_light;
            case ThemeSetting.DARK:
                return R.id.settings_theme_dark;
            default:
                return R.id.settings_theme_system;
        }
    }

    private static String themeValue(int buttonId)
    {
        if (buttonId == R.id.settings_theme_light)
            return ThemeSetting.LIGHT;
        if (buttonId == R.id.settings_theme_dark)
            return ThemeSetting.DARK;
        return ThemeSetting.SYSTEM;
    }
}
