package io.xlr8labs.guard.ui.models;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class IntegrityProtectionTest
{
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void appBundlingPlaysAntiTamperLibraryIsProtected() throws IOException
    {
        String apk = apk("base.apk", "classes.dex", "lib/arm64-v8a/libpairipcore.so");

        assertTrue(IntegrityProtection.isProtected(apk));
    }

    @Test
    public void libraryInAnySplitCounts() throws IOException
    {
        String base = apk("base.apk", "classes.dex");
        String split = apk("split_config.arm64_v8a.apk", "lib/arm64-v8a/libpairipcore.so");

        assertTrue(IntegrityProtection.isProtected(base, split));
    }

    @Test
    public void ordinaryAppIsNotProtected() throws IOException
    {
        String apk = apk("plain.apk", "classes.dex", "lib/arm64-v8a/libunity.so", "res/layout/main.xml");

        assertFalse(IntegrityProtection.isProtected(apk));
    }

    @Test
    public void unreadableApkIsNotTakenAsProtected() throws IOException
    {
        File notAZip = folder.newFile("broken.apk");

        assertFalse(IntegrityProtection.isProtected(notAZip.getPath()));
        assertFalse(IntegrityProtection.isProtected(folder.getRoot() + "/missing.apk"));
        assertFalse(IntegrityProtection.isProtected());
    }

    private String apk(String name, String... entries) throws IOException
    {
        File file = folder.newFile(name);

        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(file)))
        {
            for (String entry : entries)
            {
                zip.putNextEntry(new ZipEntry(entry));
                zip.write(new byte[]{1, 2, 3});
                zip.closeEntry();
            }
        }

        return file.getPath();
    }
}
