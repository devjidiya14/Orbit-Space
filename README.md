# Orbit Space 1.1.0

- Rounded cream/orange UI palette: #F6F1E7, #FFFDF8 and #F45A0B.
- Home, Hidden and Settings tabs; grid/list, search and installed app icons.
- Intro screens, app rename/notes, hide/unhide, launcher shortcut, clear-data and remove actions.
- Shizuku API/provider and authorization request support.
- Device profile label is local Orbit Space metadata only; it does not change real hardware identity.
- Work-profile operations depend on Android's profile-owner restrictions.
- Google Play services are not bundled; availability depends on the certified device ROM and work-profile provisioning.
- Android 10 normally supports one managed work profile, so one install of a package in that profile.

## Build
GitHub Actions builds a debug APK on pushes to main. Download the Orbit-Space-debug-apk artifact from the latest successful run. Debug APKs use the repository's stable development signing key.
