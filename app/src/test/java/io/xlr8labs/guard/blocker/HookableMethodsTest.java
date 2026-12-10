package io.xlr8labs.guard.blocker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import org.junit.Test;

public class HookableMethodsTest
{
    static class SdkBaseAdView
    {
        public void loadAd() {}

        public void loadAd(String adUnit) {}
    }

    static class SdkAdView extends SdkBaseAdView
    {
        @Override
        public void loadAd() {}
    }

    abstract static class SdkInterstitial
    {
        public abstract void show();

        public void show(int flags) {}
    }

    static class SdkAdList extends ArrayList<String> {}

    static class SdkRequest
    {
        public Object build()
        {
            return null;
        }
    }

    static class SdkBannerRequest extends SdkRequest
    {
        @Override
        public String build()
        {
            return null;
        }
    }

    @Test
    public void includesOverloadsInheritedFromSdkSuperclasses()
    {
        List<Method> methods = Util.findHookableMethods(SdkAdView.class, "loadAd");

        assertEquals(2, methods.size());
        assertEquals(SdkAdView.class, methods.get(0).getDeclaringClass());
        assertEquals(SdkBaseAdView.class, methods.get(1).getDeclaringClass());
        assertEquals(1, methods.get(1).getParameterTypes().length);
    }

    @Test
    public void skipsAbstractOverloadsButKeepsTheRest()
    {
        List<Method> methods = Util.findHookableMethods(SdkInterstitial.class, "show");

        assertEquals(1, methods.size());
        assertEquals(int.class, methods.get(0).getParameterTypes()[0]);
    }

    @Test
    public void doesNotClimbIntoPlatformClasses()
    {
        assertTrue(Util.findHookableMethods(SdkAdList.class, "add").isEmpty());
    }

    @Test
    public void hooksTheOverrideNotItsBridge()
    {
        List<Method> methods = Util.findHookableMethods(SdkBannerRequest.class, "build");

        assertEquals(1, methods.size());
        assertEquals(String.class, methods.get(0).getReturnType());
    }
}
