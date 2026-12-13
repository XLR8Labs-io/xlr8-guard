package io.xlr8labs.guard;

import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

import io.xlr8labs.guard.blocker.Blocker;

public class BlockerOrderTest
{
    // Name blocking credits the first blocker whose prefix matches, so a broader prefix must come later
    @Test
    public void noBlockerPrefixShadowsALaterBlocker()
    {
        Blocker[] blockers = Main.blockers;
        List<String> shadowed = new ArrayList<>();

        for (int i = 0; i < blockers.length; i++)
        {
            String prefix = blockers[i].getBannerPrefix();

            if (prefix == null)
                continue;

            for (int j = i + 1; j < blockers.length; j++)
            {
                String banner = blockers[j].getBanner();
                String laterPrefix = blockers[j].getBannerPrefix();

                if ((banner != null && banner.startsWith(prefix)) || (laterPrefix != null && laterPrefix.startsWith(prefix)))
                    shadowed.add(blockers[i].getName() + " (" + prefix + ") shadows " + blockers[j].getName());
            }
        }

        assertTrue(String.join("\n", shadowed), shadowed.isEmpty());
    }
}
