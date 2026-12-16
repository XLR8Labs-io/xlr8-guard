package io.xlr8labs.guard.providers;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * One ad provider as the user sees it: a name, the packages its code lives in, and the blockers that handle
 * it. Several blockers can be one provider, such as Google's three.
 */
public final class Provider
{
    /** Stable id, stored in settings and statistics */
    public final String id;
    public final String name;
    /** Package prefixes ending in a dot, or the name of a single class outside those packages */
    public final List<String> packages;
    /** Simple names of the blockers that handle this provider */
    public final List<String> blockers;
    /** Picks which network serves each ad, so blocking it blocks every network under it */
    public final boolean mediator;
    /** False for ads an app serves itself, whose code also does the app's ordinary networking */
    public final boolean recordsLookups;

    Provider(String id, String name, String[] packages, String[] blockers, boolean mediator, boolean recordsLookups)
    {
        this.id = id;
        this.name = name;
        this.packages = Collections.unmodifiableList(Arrays.asList(packages));
        this.blockers = Collections.unmodifiableList(Arrays.asList(blockers));
        this.mediator = mediator;
        this.recordsLookups = recordsLookups;
    }

    public boolean hasBlocker()
    {
        return !blockers.isEmpty();
    }
}
