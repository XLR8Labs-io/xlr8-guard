# Changelog

## Unreleased

- Cleaned apps no longer get permission to see every app on the device. They can see XLR8 Guard and nothing else, and turning XLR8 Guard on for an app no longer needs a reboot.
- MinMinGuard is now XLR8 Guard, with its own app ID (`io.xlr8labs.guard`). It installs alongside MinMinGuard rather than over it, so per-app settings start fresh.
- WebView ad filtering works again on LSPosed. The ad host list was never loaded there, so the option did nothing.
- The empty space around removed ads now closes up on LSPosed too; before, only the ad itself was hidden.
- Apps can no longer write blocking statistics for other apps, and statistics no longer lose counts when several apps report at once.
- The Donate menu item is gone, and About opens the XLR8 Guard repository.
- The project builds with current Android tooling, and every push is built by GitHub Actions.
