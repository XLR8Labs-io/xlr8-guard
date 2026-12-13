package io.xlr8labs.guard.ui.models;

import android.content.pm.ApplicationInfo;
import android.widget.ImageView;

import io.xlr8labs.guard.ui.image.GlideModule;

public class AppDetails
{

    private String name;
    private String packageName;
    private ApplicationInfo applicationInfo;

    public AppDetails(String name, String packageName, ApplicationInfo applicationInfo)
    {
        this.name = name;
        this.applicationInfo = applicationInfo;
        this.packageName = packageName;
    }

    public String getName()
    {
        return name;
    }

    public String getPackageName()
    {
        return packageName;
    }

    public void loadIcon(ImageView imageView) {
        GlideModule.loadApplicationIcon(imageView.getContext(), applicationInfo, imageView);
    }
}
