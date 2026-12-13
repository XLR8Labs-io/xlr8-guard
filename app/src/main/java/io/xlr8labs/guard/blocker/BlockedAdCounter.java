package io.xlr8labs.guard.blocker;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Decides whether a block is a new ad. Apps retry blocked loads, poll readiness and add the same view twice,
 * and none of that is another ad, so each ad object or view is counted once per process. Static calls have no
 * object, so they are counted once per ad unit, the first string argument.
 */
final class BlockedAdCounter
{
    private final Set<Object> countedAds = Collections.newSetFromMap(new WeakHashMap<Object, Boolean>());
    private final Set<String> countedAdUnits = new HashSet<>();

    synchronized boolean isNewAd(Object receiver, String site, Object[] args)
    {
        if (receiver != null)
            return countedAds.add(receiver);

        return countedAdUnits.add(site + "/" + firstString(args));
    }

    private static String firstString(Object[] args)
    {
        if (args != null)
        {
            for (Object arg : args)
            {
                if (arg instanceof String)
                    return (String) arg;
            }
        }

        return "";
    }
}
