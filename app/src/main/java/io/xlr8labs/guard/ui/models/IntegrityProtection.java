package io.xlr8labs.guard.ui.models;

import android.content.pm.ApplicationInfo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Whether an app carries Google Play's anti-tamper protection. Such an app checks its own process for changes
 * and kills itself about a second after starting whenever LSPosed is in it, whether or not XLR8 Guard does
 * anything there. The protection is part of the app, so nothing XLR8 Guard does can prevent that.
 */
public final class IntegrityProtection
{
    private static final String MARKER = "/libpairipcore.so";

    private IntegrityProtection()
    {
    }

    public static boolean isProtected(ApplicationInfo app)
    {
        List<String> apks = new ArrayList<>();
        apks.add(app.sourceDir);

        if (app.splitSourceDirs != null)
        {
            for (String split : app.splitSourceDirs)
                apks.add(split);
        }

        return isProtected(apks.toArray(new String[0]));
    }

    /**
     * Reads the app's APKs rather than its unpacked libraries, which most apps no longer have on disk.
     */
    static boolean isProtected(String... apkPaths)
    {
        for (String path : apkPaths)
        {
            try (ZipFile apk = new ZipFile(path))
            {
                for (Enumeration<? extends ZipEntry> entries = apk.entries(); entries.hasMoreElements(); )
                {
                    String name = entries.nextElement().getName();

                    if (name.startsWith("lib/") && name.endsWith(MARKER))
                        return true;
                }
            }
            catch (IOException | SecurityException e)
            {
                // An APK XLR8 Guard cannot read says nothing either way, and the app list must still load
            }
        }

        return false;
    }
}
