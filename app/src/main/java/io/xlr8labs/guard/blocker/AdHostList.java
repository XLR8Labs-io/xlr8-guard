package io.xlr8labs.guard.blocker;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * The ad hosts bundled with XLR8 Guard. URL filtering matches them inside page addresses; lookups match them as
 * hosts, where a listed host also covers its subdomains.
 */
public final class AdHostList
{
    private static final String[] PATTERN_ASSETS = {"assets/host/output_file", "assets/host/mmg_pattern"};

    private static volatile AdHostList loaded = new AdHostList(Collections.<String>emptySet());

    private final Set<String> hosts;

    AdHostList(Set<String> hosts)
    {
        this.hosts = hosts;
    }

    /**
     * The list read by {@link #loadAsync}, or an empty one until it has been read.
     */
    public static AdHostList get()
    {
        return loaded;
    }

    /**
     * Reads the list off the app's main path: it has tens of thousands of entries, and lookups must not wait.
     */
    public static void loadAsync(final String modulePath)
    {
        Thread thread = new Thread(new Runnable()
        {
            @Override
            public void run()
            {
                loaded = new AdHostList(readPatterns(modulePath));
            }
        }, "XLR8Guard-hosts");
        thread.setDaemon(true);
        thread.start();
    }

    public boolean contains(String host)
    {
        if (hosts.isEmpty())
            return false;

        String name = host.toLowerCase(Locale.ROOT);
        if (name.endsWith("."))
            name = name.substring(0, name.length() - 1);

        while (true)
        {
            if (hosts.contains(name))
                return true;

            int dot = name.indexOf('.');
            if (dot < 0)
                return false;

            name = name.substring(dot + 1);
        }
    }

    /* Read straight from the module APK (a zip), independent of the Xposed resources API */
    static Set<String> readPatterns(String modulePath)
    {
        if (modulePath == null)
            return Collections.emptySet();

        Set<String> patterns = new HashSet<>();

        try (ZipFile apk = new ZipFile(modulePath))
        {
            for (String asset : PATTERN_ASSETS)
            {
                ZipEntry entry = apk.getEntry(asset);

                if (entry == null)
                    continue;

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(apk.getInputStream(entry), StandardCharsets.UTF_8)))
                {
                    String line;

                    while ((line = reader.readLine()) != null)
                    {
                        line = line.trim();

                        // An empty pattern would match every url
                        if (!line.isEmpty())
                            patterns.add(line);
                    }
                }
            }
        }
        catch (IOException e)
        {
            Util.log("XLR8 Guard", "Failed to load ad url patterns: " + e);
        }

        return patterns;
    }
}
