package io.xlr8labs.guard.blocker.adnetwork;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedHelpers;
import de.robv.android.xposed.callbacks.XC_LoadPackage;
import io.xlr8labs.guard.blocker.Blocker;
import io.xlr8labs.guard.blocker.Util;

/**
 * Sponsored messages in Telegram channels, and sponsored channels in search, in Telegram and the apps built
 * from its code. Official Telegram builds obfuscate the classes that show them, but the network classes keep
 * their names because native code calls them. So the requests for sponsored content are answered here with
 * Telegram's own empty reply, and never reach the server.
 */
public class TelegramSponsored extends Blocker
{
    private static final String CONNECTIONS_MANAGER = "org.telegram.tgnet.ConnectionsManager";
    private static final String TL_OBJECT = "org.telegram.tgnet.TLObject";
    private static final String TL_ERROR = "org.telegram.tgnet.TLRPC$TL_error";
    private static final String REQUEST_DELEGATE = "org.telegram.tgnet.RequestDelegate";

    private static final String SPONSORED_MESSAGES_EMPTY = "org.telegram.tgnet.TLRPC$TL_messages_sponsoredMessagesEmpty";

    // Each request for sponsored content, and the class of the reply that says there is none
    private static final String[][] SPONSORED_REQUESTS = {
            {"org.telegram.tgnet.TLRPC$TL_messages_getSponsoredMessages", SPONSORED_MESSAGES_EMPTY},
            {"org.telegram.tgnet.tl.TL_feed$TL_feed_getSponsoredMessages", SPONSORED_MESSAGES_EMPTY},
            {"org.telegram.tgnet.TLRPC$TL_contacts_getSponsoredPeers", "org.telegram.tgnet.TLRPC$TL_contacts_sponsoredPeersEmpty"},
    };

    @Override
    public boolean handleLoadPackage(final String packageName, XC_LoadPackage.LoadPackageParam lpparam)
    {
        final ClassLoader classLoader = lpparam.classLoader;
        final Map<String, Class<?>> emptyReplies = new HashMap<>();

        // Telegram versions and forks differ in which of these exist; only the ones present are answered
        for (String[] request : SPONSORED_REQUESTS)
        {
            Class<?> reply = XposedHelpers.findClassIfExists(request[1], classLoader);
            if (reply != null && XposedHelpers.findClassIfExists(request[0], classLoader) != null)
                emptyReplies.put(request[0], reply);
        }

        if (emptyReplies.isEmpty())
            return false;

        try
        {
            final Method onComplete = XposedHelpers.findMethodExact(REQUEST_DELEGATE, classLoader, "run",
                    XposedHelpers.findClass(TL_OBJECT, classLoader), XposedHelpers.findClass(TL_ERROR, classLoader));

            // Every sendRequest overload queues its request through this one method, on Telegram's network
            // queue, where real replies are delivered too
            Util.hookAllMethods(CONNECTIONS_MANAGER, classLoader, "sendRequestInternal", new XC_MethodHook()
            {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) throws Throwable
                {
                    Object request = param.args[0];
                    Object delegate = param.args[1];
                    Class<?> replyClass = request == null ? null : emptyReplies.get(request.getClass().getName());

                    // Sponsored content is always requested with a plain reply callback; anything else goes through
                    if (replyClass == null || delegate == null)
                        return;

                    Util.log(packageName, "TelegramSponsored: answered " + request.getClass().getSimpleName() + " with no sponsored content");
                    Util.countBlockedAd(packageName, request, request.getClass().getName(), null);

                    onComplete.invoke(delegate, XposedHelpers.newInstance(replyClass), null);
                    param.setResult(null);
                }
            });
        }
        catch (XposedHelpers.ClassNotFoundError | NoSuchMethodError e)
        {
            return false;
        }

        return true;
    }

    @Override
    public String getBannerPrefix()
    {
        return null;
    }

    @Override
    public String getBanner()
    {
        return null;
    }
}
