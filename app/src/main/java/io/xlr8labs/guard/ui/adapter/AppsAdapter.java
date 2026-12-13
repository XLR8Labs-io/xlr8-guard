package io.xlr8labs.guard.ui.adapter;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.stats.AppStats;
import io.xlr8labs.guard.ui.AppDetailsSheet;
import io.xlr8labs.guard.ui.BlockingMode;
import io.xlr8labs.guard.ui.models.AppDetails;

/**
 * Created by fatminmin on 2015/10/1.
 */
public class AppsAdapter extends RecyclerView.Adapter<AppsAdapter.ViewHolder>
{
    private final AppCompatActivity activity;
    private final SharedPreferences modPref;

    private BlockingMode mode = BlockingMode.SELECTED;
    private List<AppDetails> apps = new ArrayList<>();
    private Map<String, AppStats> stats = Collections.emptyMap();

    public AppsAdapter(AppCompatActivity activity, SharedPreferences modPref)
    {
        this.activity = activity;
        this.modPref = modPref;
    }

    public void setMode(BlockingMode mode)
    {
        this.mode = mode;
        notifyItemRangeChanged(0, getItemCount());
    }

    // Searching and reloading replace the whole list, so there is no narrower change to report
    @SuppressLint("NotifyDataSetChanged")
    public void setApps(List<AppDetails> apps, Map<String, AppStats> stats)
    {
        this.apps = apps;
        this.stats = stats;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType)
    {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_app, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position)
    {
        final AppDetails app = apps.get(position);
        final AppStats appStats = stats.get(app.getPackageName());
        int blocked = appStats == null ? 0 : appStats.getBlockedAds();

        app.loadIcon(holder.icon);
        holder.name.setText(app.getName());
        holder.stats.setVisibility(blocked == 0 ? View.GONE : View.VISIBLE);
        holder.stats.setText(activity.getResources().getQuantityString(R.plurals.ads_blocked, blocked, blocked));

        // Every app in scope is cleaned in "all apps" mode, so there is nothing to switch
        holder.blockSwitch.setVisibility(mode == BlockingMode.ALL ? View.GONE : View.VISIBLE);
        holder.blockSwitch.setOnCheckedChangeListener(null);
        holder.blockSwitch.setChecked(Common.isBlockingEnabled(modPref, app.getPackageName()));
        holder.blockSwitch.setContentDescription(activity.getString(R.string.block_ads_in, app.getName()));
        holder.blockSwitch.setOnCheckedChangeListener((button, checked) -> setBlockingEnabled(app.getPackageName(), checked));

        holder.itemView.setOnClickListener(v ->
                AppDetailsSheet.newInstance(app.getName(), app.getPackageName(), appStats).show(activity.getSupportFragmentManager(), "details"));
    }

    @Override
    public int getItemCount()
    {
        return apps.size();
    }

    private void setBlockingEnabled(String pkgName, boolean enabled)
    {
        if (mode == BlockingMode.SELECTED)
            modPref.edit().putBoolean(pkgName, enabled).apply();
        else if (mode == BlockingMode.ALL_EXCEPT_SELECTED)
            modPref.edit().putBoolean(Common.getWhiteListKey(pkgName), !enabled).apply();
    }

    static class ViewHolder extends RecyclerView.ViewHolder
    {
        final ImageView icon;
        final TextView name;
        final TextView stats;
        final MaterialSwitch blockSwitch;

        ViewHolder(View view)
        {
            super(view);
            icon = view.findViewById(R.id.app_icon);
            name = view.findViewById(R.id.app_name);
            stats = view.findViewById(R.id.app_stats);
            blockSwitch = view.findViewById(R.id.app_switch);
        }
    }
}
