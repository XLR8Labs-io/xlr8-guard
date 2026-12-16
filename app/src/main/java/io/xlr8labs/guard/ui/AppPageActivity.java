package io.xlr8labs.guard.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.text.DateFormat;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.providers.AdEvent;
import io.xlr8labs.guard.providers.Provider;
import io.xlr8labs.guard.providers.ProviderCatalogue;
import io.xlr8labs.guard.providers.ProviderSettings;
import io.xlr8labs.guard.stats.AppReport;
import io.xlr8labs.guard.stats.StatsDatabase;
import io.xlr8labs.guard.ui.models.IntegrityProtection;

/**
 * One app's ad activity and the choices XLR8 Guard makes for it: which providers and addresses are blocked.
 */
public class AppPageActivity extends AppCompatActivity
{
    private static final String EXTRA_PACKAGE = "package";
    private static final String EXTRA_NAME = "name";
    private static final int RECENT_SHOWN = 50;

    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private String pkgName;
    private SharedPreferences modPref;
    private AppReport report;

    private TextView modeHint;
    private ViewGroup events;
    private ViewGroup providers;
    private ViewGroup otherHosts;
    private View otherHostsLabel;
    private View restartHint;

    public static Intent intent(Context context, String pkgName, String appName)
    {
        return new Intent(context, AppPageActivity.class).putExtra(EXTRA_PACKAGE, pkgName).putExtra(EXTRA_NAME, appName);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_app_page);

        pkgName = getIntent().getStringExtra(EXTRA_PACKAGE);
        modPref = UIUtils.modPref(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(getIntent().getStringExtra(EXTRA_NAME));
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_app_page);
        toolbar.setOnMenuItemClickListener(item ->
        {
            UIUtils.restartApp(this, pkgName);
            restartHint.setVisibility(View.GONE);
            return true;
        });

        try
        {
            ApplicationInfo app = getPackageManager().getApplicationInfo(pkgName, 0);
            ((ImageView) findViewById(R.id.page_icon)).setImageDrawable(getPackageManager().getApplicationIcon(app));
            warnIfProtected(app);
        }
        catch (PackageManager.NameNotFoundException e)
        {
            // Uninstalled while the list was open; the rest of the page is still accurate
        }
        ((TextView) findViewById(R.id.page_package)).setText(pkgName);

        modeHint = findViewById(R.id.page_mode_hint);
        events = findViewById(R.id.page_events);
        providers = findViewById(R.id.page_providers);
        otherHosts = findViewById(R.id.page_other_hosts);
        otherHostsLabel = findViewById(R.id.page_other_hosts_label);
        restartHint = findViewById(R.id.page_restart_hint);

        setUpBlockSwitch();
        setUpMode();

        MaterialSwitch urlFilter = findViewById(R.id.page_url_filter);
        urlFilter.setChecked(modPref.getBoolean(pkgName + "_url", false));
        urlFilter.setOnCheckedChangeListener((button, checked) -> changed(modPref.edit().putBoolean(pkgName + "_url", checked)));
    }

    /* Intents for two apps differ only in their extras, so Android can hand one to the page showing the other */
    @Override
    protected void onNewIntent(Intent intent)
    {
        super.onNewIntent(intent);
        setIntent(intent);
        recreate();
    }

    /* Reading the app's APKs takes long enough to be worth keeping off the main thread */
    private void warnIfProtected(final ApplicationInfo app)
    {
        loader.execute(() ->
        {
            final boolean protectedApp = IntegrityProtection.isProtected(app);

            mainHandler.post(() ->
            {
                if (!isDestroyed() && protectedApp)
                    findViewById(R.id.page_protected).setVisibility(View.VISIBLE);
            });
        });
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        // Activity keeps arriving while the app runs in the background
        final StatsDatabase database = StatsDatabase.get(this);
        loader.execute(() ->
        {
            final AppReport loaded = database.readReport(pkgName);
            mainHandler.post(() ->
            {
                if (isDestroyed())
                    return;

                report = loaded;
                showReport();
            });
        });
    }

    @Override
    protected void onDestroy()
    {
        loader.shutdownNow();
        super.onDestroy();
    }

    private void setUpBlockSwitch()
    {
        MaterialSwitch blockSwitch = findViewById(R.id.page_block_switch);
        final BlockingMode mode = BlockingMode.fromPref(modPref.getString(Common.KEY_MODE, Common.VALUE_MODE_BLACKLIST));

        // Every app in scope is cleaned in "all apps" mode, so there is nothing to switch
        blockSwitch.setVisibility(mode == BlockingMode.ALL ? View.GONE : View.VISIBLE);
        blockSwitch.setChecked(Common.isBlockingEnabled(modPref, pkgName));
        blockSwitch.setOnCheckedChangeListener((button, checked) ->
        {
            if (mode == BlockingMode.SELECTED)
                changed(modPref.edit().putBoolean(pkgName, checked));
            else
                changed(modPref.edit().putBoolean(Common.getWhiteListKey(pkgName), !checked));
        });
    }

    private void setUpMode()
    {
        MaterialButtonToggleGroup modeGroup = findViewById(R.id.page_mode);
        modeGroup.check(settings().blocksAll() ? R.id.page_mode_all : R.id.page_mode_chosen);
        showModeHint();

        modeGroup.addOnButtonCheckedListener((group, checkedId, isChecked) ->
        {
            if (!isChecked)
                return;

            boolean blockAll = checkedId == R.id.page_mode_all;
            if (blockAll == settings().blocksAll())
                return;

            // An exception means "allowed" under one choice and "blocked" under the other, so none carry over
            changed(modPref.edit()
                    .putString(Common.providerModeKey(pkgName), blockAll ? Common.VALUE_PROVIDERS_ALL : Common.VALUE_PROVIDERS_CHOSEN)
                    .remove(Common.providerExceptionsKey(pkgName)));
            showModeHint();
            showReport();
        });
    }

    private void showModeHint()
    {
        modeHint.setText(settings().blocksAll() ? R.string.page_mode_all_hint : R.string.page_mode_chosen_hint);
    }

    private ProviderSettings settings()
    {
        return ProviderSettings.read(modPref, pkgName);
    }

    private void showReport()
    {
        if (report == null)
            return;

        ((TextView) findViewById(R.id.page_totals)).setText(getResources().getQuantityString(R.plurals.page_totals,
                report.totalBlocked, report.totalBlocked, report.blockedToday));

        ProviderSettings settings = settings();
        LayoutInflater inflater = getLayoutInflater();

        events.removeAllViews();
        List<AdEvent> recent = report.recent.subList(0, Math.min(RECENT_SHOWN, report.recent.size()));
        for (AdEvent event : recent)
            events.addView(eventRow(inflater, event, settings));
        findViewById(R.id.page_events_empty).setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);

        providers.removeAllViews();
        for (AppReport.ProviderReport provider : report.providers)
            providers.addView(providerRow(inflater, provider, settings));
        findViewById(R.id.page_providers_empty).setVisibility(report.providers.isEmpty() ? View.VISIBLE : View.GONE);

        otherHosts.removeAllViews();
        for (String host : report.otherHosts)
            otherHosts.addView(hostRow(inflater, otherHosts, host, settings));
        otherHostsLabel.setVisibility(report.otherHosts.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private View eventRow(LayoutInflater inflater, AdEvent event, ProviderSettings settings)
    {
        View row = inflater.inflate(R.layout.item_event, events, false);
        Provider provider = ProviderCatalogue.byId(event.providerId);

        ((TextView) row.findViewById(R.id.event_time)).setText(DateUtils.formatSameDayTime(event.time, System.currentTimeMillis(),
                DateFormat.SHORT, DateFormat.SHORT));
        ((TextView) row.findViewById(R.id.event_provider)).setText(provider != null ? provider.name
                : getString(event.detail == null ? R.string.event_web_ad : R.string.event_address));
        ((TextView) row.findViewById(R.id.event_what)).setText(describe(event));

        MaterialSwitch blockSwitch = row.findViewById(R.id.event_switch);
        if (provider == null)
            blockSwitch.setVisibility(View.INVISIBLE);
        else
            bindProviderSwitch(blockSwitch, provider, settings);

        return row;
    }

    private String describe(AdEvent event)
    {
        switch (event.kind)
        {
            case SHOWN:
                return getString(R.string.event_shown);
            case LINK:
                return "market".equals(event.detail) ? getString(R.string.event_link_store) : getString(R.string.event_link, event.detail);
            default:
                return event.detail == null ? getString(R.string.event_blocked_plain) : getString(R.string.event_blocked, event.detail);
        }
    }

    private View providerRow(LayoutInflater inflater, AppReport.ProviderReport report, ProviderSettings settings)
    {
        View row = inflater.inflate(R.layout.item_provider, providers, false);
        Provider provider = ProviderCatalogue.byId(report.providerId);

        ((TextView) row.findViewById(R.id.provider_name)).setText(provider == null ? report.providerId : provider.name);
        ((TextView) row.findViewById(R.id.provider_summary)).setText(getString(R.string.provider_summary, report.blocked, report.shown));

        TextView note = row.findViewById(R.id.provider_note);
        if (provider != null && provider.mediator)
            note.setText(R.string.provider_note_mediator);
        else if (provider != null && !provider.hasBlocker())
            note.setText(R.string.provider_note_lookups);
        note.setVisibility(note.length() == 0 ? View.GONE : View.VISIBLE);

        MaterialSwitch blockSwitch = row.findViewById(R.id.provider_switch);
        if (provider == null)
            blockSwitch.setVisibility(View.INVISIBLE);
        else
            bindProviderSwitch(blockSwitch, provider, settings);

        final ViewGroup hosts = row.findViewById(R.id.provider_hosts);
        for (String host : report.hosts)
            hosts.addView(hostRow(inflater, hosts, host, settings));
        if (!report.hosts.isEmpty())
            row.findViewById(R.id.provider_row).setOnClickListener(v -> hosts.setVisibility(hosts.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE));

        return row;
    }

    private View hostRow(LayoutInflater inflater, ViewGroup parent, final String host, ProviderSettings settings)
    {
        View row = inflater.inflate(R.layout.item_host, parent, false);
        ((TextView) row.findViewById(R.id.host_name)).setText(host);

        MaterialSwitch blockSwitch = row.findViewById(R.id.host_switch);
        blockSwitch.setChecked(settings.isHostBlocked(host));
        blockSwitch.setContentDescription(getString(R.string.block_provider, host));
        blockSwitch.setOnCheckedChangeListener((button, checked) -> changed(modPref.edit()
                .putStringSet(Common.blockedHostsKey(pkgName), toggled(Common.blockedHostsKey(pkgName), host, checked))));

        return row;
    }

    private void bindProviderSwitch(MaterialSwitch blockSwitch, final Provider provider, ProviderSettings settings)
    {
        blockSwitch.setChecked(settings.isBlocked(provider.id));
        blockSwitch.setContentDescription(getString(R.string.block_provider, provider.name));
        blockSwitch.setOnCheckedChangeListener((button, checked) ->
        {
            // An exception is a provider switched against the app's choice
            boolean exception = checked != settings().blocksAll();
            changed(modPref.edit().putStringSet(Common.providerExceptionsKey(pkgName), toggled(Common.providerExceptionsKey(pkgName), provider.id, exception)));
            // The same provider can appear in several rows
            showReport();
        });
    }

    private Set<String> toggled(String key, String value, boolean present)
    {
        Set<String> values = new HashSet<>(modPref.getStringSet(key, Collections.<String>emptySet()));
        if (present)
            values.add(value);
        else
            values.remove(value);
        return values;
    }

    private void changed(SharedPreferences.Editor edit)
    {
        edit.apply();
        restartHint.setVisibility(View.VISIBLE);
    }
}
