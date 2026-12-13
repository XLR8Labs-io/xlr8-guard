package io.xlr8labs.guard.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import io.xlr8labs.guard.Common;
import io.xlr8labs.guard.PrefFileManager;
import io.xlr8labs.guard.R;
import io.xlr8labs.guard.blocker.Util;
import io.xlr8labs.guard.stats.AppStats;
import io.xlr8labs.guard.stats.StatsDatabase;
import io.xlr8labs.guard.ui.adapter.AppsAdapter;
import io.xlr8labs.guard.ui.dialog.SettingsDialogFragment;
import io.xlr8labs.guard.ui.models.AppDetails;

public class MainActivity extends AppCompatActivity
{
    private final ExecutorService appLoader = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private SharedPreferences uiPref;
    private SharedPreferences modPref;
    private PrefFileManager prefFileManager;

    private AppsAdapter adapter;
    private SwipeRefreshLayout swipeRefresh;
    private TextView modeHint;

    private List<AppDetails> apps = new ArrayList<>();
    private Map<String, AppStats> stats = Collections.emptyMap();
    private String query = "";

    @Override
    public void attachBaseContext(Context newBase)
    {
        super.attachBaseContext(newBase);
        prefFileManager = PrefFileManager.getInstance(this);
    }

    @Override
    protected void onStart()
    {
        super.onStart();
        prefFileManager.onResume();
    }

    @Override
    protected void onStop()
    {
        prefFileManager.onPause();
        super.onStop();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        prefFileManager.fixFolderPermissionsAsync();

        Context deviceContext = ContextCompat.createDeviceProtectedStorageContext(this);
        if (deviceContext == null) deviceContext = this;

        uiPref = getSharedPreferences(Common.UI_PREFS, MODE_PRIVATE);
        modPref = deviceContext.getSharedPreferences(Common.MOD_PREFS, Common.getPrefMode());

        setContentView(R.layout.activity_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        findViewById(R.id.inactive_banner).setVisibility(Util.xposedEnabled() ? View.GONE : View.VISIBLE);

        adapter = new AppsAdapter(this, modPref);
        RecyclerView appList = findViewById(R.id.app_list);
        appList.setLayoutManager(new LinearLayoutManager(this));
        appList.setAdapter(adapter);

        modeHint = findViewById(R.id.mode_hint);
        setUpModeMenu(findViewById(R.id.mode_menu));

        swipeRefresh = findViewById(R.id.swipe_refresh);
        swipeRefresh.setOnRefreshListener(new SwipeRefreshLayout.OnRefreshListener()
        {
            @Override
            public void onRefresh()
            {
                loadApps();
            }
        });

        // Keep the app around when leaving the main screen, as before
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true)
        {
            @Override
            public void handleOnBackPressed()
            {
                moveTaskToBack(true);
            }
        });
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        // Statistics change while the app is in the background
        loadApps();
    }

    @Override
    protected void onDestroy()
    {
        appLoader.shutdownNow();
        super.onDestroy();
    }

    private void setUpModeMenu(MaterialAutoCompleteTextView modeMenu)
    {
        final BlockingMode[] modes = BlockingMode.values();
        String[] labels = new String[modes.length];
        for (int i = 0; i < modes.length; i++)
            labels[i] = getString(modes[i].label);

        modeMenu.setSimpleItems(labels);
        modeMenu.setOnItemClickListener((parent, view, position, id) -> showMode(modes[position], true));

        BlockingMode current = BlockingMode.fromPref(modPref.getString(Common.KEY_MODE, Common.VALUE_MODE_BLACKLIST));
        modeMenu.setText(getString(current.label), false);
        showMode(current, false);
    }

    private void showMode(BlockingMode mode, boolean save)
    {
        if (save)
            modPref.edit().putString(Common.KEY_MODE, mode.prefValue).apply();

        modeHint.setText(mode.hint);
        adapter.setMode(mode);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu)
    {
        getMenuInflater().inflate(R.menu.menu_main, menu);

        SearchView searchView = (SearchView) menu.findItem(R.id.action_search).getActionView();
        searchView.setQueryHint(getString(R.string.search_hint));
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener()
        {
            @Override
            public boolean onQueryTextSubmit(String text)
            {
                return false;
            }

            @Override
            public boolean onQueryTextChange(String text)
            {
                query = text;
                showApps();
                return true;
            }
        });

        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item)
    {
        int id = item.getItemId();

        if (id == R.id.action_settings)
        {
            SettingsDialogFragment.newInstance().show(getSupportFragmentManager(), "settings");
            return true;
        }

        if (id == R.id.action_about)
        {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/XLR8Labs-io/xlr8-guard")));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    /** Reloads installed apps and their statistics off the main thread. */
    public void loadApps()
    {
        swipeRefresh.setRefreshing(true);

        final boolean showSystemApps = uiPref.getBoolean(Common.KEY_SHOW_SYSTEM_APPS, false);
        final PackageManager pm = getPackageManager();
        final StatsDatabase statsDatabase = StatsDatabase.get(this);

        appLoader.execute(() ->
        {
            final List<AppDetails> loaded = readInstalledApps(pm, showSystemApps);
            final Map<String, AppStats> loadedStats = statsDatabase.readAll();

            mainHandler.post(() ->
            {
                if (isDestroyed())
                    return;

                apps = loaded;
                stats = loadedStats;
                showApps();
                swipeRefresh.setRefreshing(false);
            });
        });
    }

    private List<AppDetails> readInstalledApps(PackageManager pm, boolean showSystemApps)
    {
        List<AppDetails> installed = new ArrayList<>();
        SharedPreferences.Editor defaults = null;

        for (PackageInfo info : pm.getInstalledPackages(0))
        {
            boolean isSystem = (info.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) != 0;

            if (showSystemApps || !isSystem)
                installed.add(new AppDetails(info.applicationInfo.loadLabel(pm).toString(), info.packageName, info.applicationInfo));

            // System apps start excluded in "all apps except selected", so that mode does not touch them unasked
            if (isSystem && !modPref.contains(info.packageName))
            {
                if (defaults == null) defaults = modPref.edit();
                defaults.putBoolean(info.packageName, false).putBoolean(Common.getWhiteListKey(info.packageName), true);
            }
        }

        if (defaults != null)
            defaults.apply();

        Collections.sort(installed, new Comparator<AppDetails>()
        {
            @Override
            public int compare(AppDetails l, AppDetails r)
            {
                return l.getName().compareToIgnoreCase(r.getName());
            }
        });

        return installed;
    }

    private void showApps()
    {
        String keyword = query.toLowerCase(Locale.ROOT);
        List<AppDetails> shown = new ArrayList<>();

        for (AppDetails app : apps)
        {
            if (keyword.isEmpty() || app.getName().toLowerCase(Locale.ROOT).contains(keyword))
                shown.add(app);
        }

        adapter.setApps(shown, stats);
    }
}
