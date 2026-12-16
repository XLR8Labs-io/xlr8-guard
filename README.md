# ![icon](images/ic_launcher.png) XLR8 Guard

[![Build](https://github.com/XLR8Labs-io/xlr8-guard/actions/workflows/build.yml/badge.svg)](https://github.com/XLR8Labs-io/xlr8-guard/actions/workflows/build.yml)

XLR8 Guard is an ad remover for Android built on the Xposed framework (LSPosed). It removes both the ads inside apps and the empty space those ads leave behind, so the app's own content expands into it instead of leaving a blank banner slot.

It is for people with a rooted Android device running LSPosed who want ads gone from the apps they use, without a system-wide host blocker.

XLR8 Guard is a fork of [MinMinGuard](https://github.com/chiehmin/MinMinGuard) by FatMinMin and contributors.

**Download:** [latest release](https://github.com/XLR8Labs-io/xlr8-guard/releases/latest). Needs a rooted phone running LSPosed (Android 8.1 or newer).

- [Features](#features)
- [How it works](#how-it-works)
- [Installing](#installing)
- [Building](#building)
- [Releases](#releases)
- [Adding a new ad network](#adding-a-new-ad-network)
- [Credits](#credits)
- [License](#license)

## Features

- Blocks ads from current ad SDKs (ironSource LevelPlay, Unity Ads, Vungle, Google AdMob and Ad Manager, AppLovin MAX) and many older networks. The app is told no ad was available, so it doesn't sit waiting for one.
- Closes up the space a removed ad leaves.
- Also hides ads some apps serve themselves: CoinMarketCap's banners and launch ad, and sponsored messages in Telegram and apps built on it, such as Plus Messenger.
- Cleans all apps, only the apps you choose, or all apps except the ones you choose.
- Gives each app its own page: ads blocked, full-screen ads shown, links opened by ads (such as the "i" button), every ad provider found and the addresses each one uses.
- Blocks or allows each provider and each address per app. An app can block every provider, or only the ones you pick, so a game can keep the rewarded ads you want and drop a provider whose ads run too long.
- Optional URL filtering for ads in an app's web pages, with exceptions for sites it breaks.
- Optional DNS over HTTPS for the apps it cleans: AdGuard, NextDNS or any https address.
- Light, dark or system theme.

Some apps carry Google Play's anti-tamper protection and close a second after starting whenever they are in any LSPosed module's scope, whether or not XLR8 Guard does anything in them. XLR8 Guard marks those apps on their page; the only fix is to take them out of its scope. It can't remove ads that arrive as ordinary content, like sponsored posts in the Facebook feed, or ads in web pages shown by Chrome and other browsers with their own engine. For browsers, Android's Private DNS setting with an ad-blocking provider such as `dns.adguard-dns.com` covers the whole phone.

## How it works

For every app it is enabled for (all apps, selected apps, or all apps except selected ones), XLR8 Guard hooks app startup and applies:

- **API blocking**: each class in `blocker/adnetwork` hooks one ad SDK's load/show calls and turns them into no-ops.
- **Name blocking**: views whose class matches a known ad SDK are collapsed when they are added or inflated.
- **App-served ads**: some apps run their own ads instead of an ad SDK. `CoinMarketCap` blocks that app's ad views and its launch ad; `TelegramSponsored` answers Telegram's requests for sponsored content with Telegram's own empty reply, in its network layer, whose names official builds keep.
- **URL filtering** (per app, opt-in): WebView loads matching the bundled ad host list are blocked.
- **Ad activity and per-app choices**: `providers/ProviderCatalogue` names each ad provider by its code packages. Blocks are credited to the provider whose class was blocked; a provider's own activity starting is a shown ad; a link opened with a provider's code on the stack is an ad tap. Address lookups are credited the same way, or by a host already credited, and the hosts it records are only ad hosts. A provider the user allows is not hooked; one without a blocker is stopped by failing its lookups. Hooked apps send this to `GuardProvider` in batches; it only accepts an app's reports about itself.
- **DNS** (opt-in, Settings): lookups the app makes through Java's `InetAddress`, which covers OkHttp, `HttpURLConnection` and most ad SDKs, go to a DNS over HTTPS provider (AdGuard, NextDNS or any https address) instead of the phone's DNS. Names the provider blocks fail to resolve. WebView and native code still use the phone's DNS, and if the provider can't be reached, lookups fall back to it.

Blocked ads are collapsed together with any small parent container, so no empty space is left.

## Installing

1. Install the APK from [Releases](https://github.com/XLR8Labs-io/xlr8-guard/releases) on a rooted device with LSPosed. Google Play Protect may warn that it doesn't recognise the app; you can choose to install it anyway. A debug build or another build of XLR8 Guard must be uninstalled first, because Android only installs updates signed with the same key.
2. Enable XLR8 Guard in LSPosed Manager. On Android 11 and newer, also add **System Framework** to its scope and reboot once. This lets the apps you clean see XLR8 Guard, and only XLR8 Guard, so they can report what was blocked.
3. Add the apps you want cleaned to its scope, then switch them on in XLR8 Guard, or set **Block ads in** to **All apps**.
4. Changes apply the next time each app starts.

Release APKs are signed with this certificate (SHA-256), which `apksigner verify --print-certs` shows:

```
b987871ff8d43e48da603c545bb17c49f3f6a50fc5b5cafdd890e44f93e17c39
```

## Building

Requires JDK 21 and the Android SDK (platform 37). XLR8 Guard runs on Android 6.0 and newer.

```sh
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`. Every push and pull request is tested and built by GitHub Actions, which uploads the APK as an artifact.

Release builds are signed only when these environment variables are set; otherwise the release APK is unsigned:

| Variable | Meaning |
| --- | --- |
| `RELEASE_STORE_FILE` | Path to the keystore |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_ALIAS` | Key alias |
| `RELEASE_KEY_PASSWORD` | Key password |

## Releases

Signed APKs are published on the [Releases](https://github.com/XLR8Labs-io/xlr8-guard/releases) page. To make a release:

1. In `app/build.gradle`, set `versionName` and raise `versionCode`. In `CHANGELOG.md`, add a heading for the new version above its changes.
2. Commit, then push a tag named after the version, such as `v3.0.0`.

The Release workflow checks that the tag matches `versionName`, builds and signs the APK, and publishes it with that version's changelog section. The signing key and its password are kept by the founders outside the repository, and in the repository secrets `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Every release must be signed with this key: Android refuses an update signed with a different one.

XLR8 Guard is also in the [LSPosed module repository](https://github.com/Xposed-Modules-Repo/io.xlr8labs.guard), which LSPosed Manager and [modules.lsposed.org](https://modules.lsposed.org) read from. Publish every release there too, by hand for now: create a release tagged `<versionCode>-<versionName>` (for 3.0.0, `72-3.0.0`), titled with the version name, with the changelog section as its text and the signed APK attached. Their bot only picks up a release that has the APK attached when it is created, so don't add the APK afterwards. The repository's description and website can only be changed in the browser.

Every push also builds a debug APK; download it from the `app-debug` artifact of the Build workflow run.

## Adding a new ad network

If an app's ads are not removed, it probably uses an ad network XLR8 Guard does not know yet. Reverse-engineer the app to find the ad SDK's classes, then add a blocker by extending `Blocker`:

```java
public abstract class Blocker
{
    /** @return true if the current app uses this ad network */
    abstract public boolean handleLoadPackage(final String packageName, XC_LoadPackage.LoadPackageParam lpparam);

    abstract public String getBanner();

    abstract public String getBannerPrefix();
}
```

`handleLoadPackage` does **API based blocking**: use `ApiBlocking.removeBanner` to block a banner's load call and collapse the banner view, and `ApiBlocking.blockAdFunction` to block other ad calls. `getBanner` and `getBannerPrefix` drive **name based blocking**; return `null` to opt out.

For example, `GoogleAdmob`:

```java
public class GoogleAdmob extends Blocker
{
    private static final String BANNER = "com.google.ads.AdView";
    private static final String BANNER_PREFIX = "com.google.ads";
    private static final String INTER_ADS = "com.google.ads.InterstitialAd";
    private static final String AD_LOADER = "com.google.android.ads.AdLoader";

    public boolean handleLoadPackage(final String packageName, LoadPackageParam lpparam)
    {
        boolean result = ApiBlocking.removeBanner(packageName, BANNER, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "loadAd", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, INTER_ADS, "show", lpparam);
        result |= ApiBlocking.blockAdFunction(packageName, AD_LOADER, "loadAd", lpparam);
        return result;
    }

    @Override
    public String getBannerPrefix() { return BANNER_PREFIX; }

    @Override
    public String getBanner() { return BANNER; }
}
```

Then register the new blocker in the `blockers` array in `Main`. Name blocking credits the first blocker whose prefix matches, so a blocker with a more specific prefix (`com.google.android.gms.ads.doubleclick`) must come before a broader one (`com.google.android.gms.ads`). `BlockerOrderTest` fails if it does not.

`removeBanner` and `blockAdFunction` hook every overload of the method, including ones the class inherits from the SDK's own superclasses, so name the public ad class rather than its internal base class.

If the app waits for a load result, block the load with `ApiBlocking.blockAdLoad` and pass a `LoadFailure` that calls the SDK's own "no fill" callback; otherwise a button that offers a reward for watching an ad can spin forever. `LevelPlay`, `UnityAds` and `Vungle` show the three ways an SDK hands over its listener: through a setter, as a method argument, or through a getter on the ad.

## Credits

XLR8 Guard builds on MinMinGuard and the work of its contributors:

- FatMinMin
- [MSkjel](https://github.com/MSkjel)
- [skyguy126](https://github.com/skyguy126)
- [pyler](https://github.com/pylerSM)

Several blocking fixes follow bugs first found in [MinMinGuard-next](https://github.com/Ilham311/MinMinGuard-next) by Ilham311.

## License

XLR8 Guard, like MinMinGuard, is licensed under the [GPL-3.0 license](LICENSE).
