package io.xlr8labs.guard.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.materialswitch.MaterialSwitch;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.stats.AppStats;

public class AppDetailsSheet extends BottomSheetDialogFragment
{
    private static final String ARG_NAME = "name";
    private static final String ARG_PACKAGE = "package";
    private static final String ARG_NETWORKS = "networks";
    private static final String ARG_BLOCKED = "blocked";

    public static AppDetailsSheet newInstance(String appName, String pkgName, @Nullable AppStats stats)
    {
        Bundle args = new Bundle();
        args.putString(ARG_NAME, appName);
        args.putString(ARG_PACKAGE, pkgName);
        if (stats != null)
        {
            args.putString(ARG_NETWORKS, stats.getAdNetworks());
            args.putInt(ARG_BLOCKED, stats.getBlockedAds());
        }

        AppDetailsSheet sheet = new AppDetailsSheet();
        sheet.setArguments(args);
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState)
    {
        return inflater.inflate(R.layout.sheet_app_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState)
    {
        Bundle args = requireArguments();
        final String pkgName = args.getString(ARG_PACKAGE);
        String networks = args.getString(ARG_NETWORKS, "");
        int blocked = args.getInt(ARG_BLOCKED, 0);

        try
        {
            ((ImageView) view.findViewById(R.id.details_icon)).setImageDrawable(requireContext().getPackageManager().getApplicationIcon(pkgName));
        }
        catch (PackageManager.NameNotFoundException e)
        {
            // Uninstalled while the list was open; the rest of the sheet is still accurate
        }

        ((TextView) view.findViewById(R.id.details_name)).setText(args.getString(ARG_NAME));
        ((TextView) view.findViewById(R.id.details_package)).setText(pkgName);
        ((TextView) view.findViewById(R.id.details_networks)).setText(networks.isEmpty() ? getString(R.string.msg_not_detected) : networks.replace(" ", ", "));
        ((TextView) view.findViewById(R.id.details_blocked)).setText(String.valueOf(blocked));

        Context deviceContext = ContextCompat.createDeviceProtectedStorageContext(requireContext());
        if (deviceContext == null) deviceContext = requireContext();
        final SharedPreferences modPref = deviceContext.getSharedPreferences(Common.MOD_PREFS, Common.getPrefMode());

        MaterialSwitch urlFilter = view.findViewById(R.id.details_url_filter);
        urlFilter.setChecked(modPref.getBoolean(pkgName + "_url", false));
        urlFilter.setOnCheckedChangeListener((button, checked) -> modPref.edit().putBoolean(pkgName + "_url", checked).apply());
        view.findViewById(R.id.details_url_filter_label).setOnClickListener(v -> urlFilter.toggle());

        view.findViewById(R.id.details_restart).setOnClickListener(v ->
        {
            UIUtils.restartApp(requireActivity(), pkgName);
            dismiss();
        });
    }
}
