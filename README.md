# Orbit Space

## Version 0.3.0
- Rounded cream/orange interface based on the supplied HTML palette: background #F6F1E7, cards #FFFDF8, accent #F45A0B.
- Home, Hidden and Settings navigation.
- Add Clone screen with app search and optional system-app listing.
- Clone menu includes Open, Select, Copy, Rename, Add note, Add to home screen, Hide, Force stop, Repair, Export, Clear data, Remove and Delete permanently.
- Implemented actions: Open, Rename Orbit label, Add note, Hide, Remove. Other privileged or data-transfer actions clearly explain that their backend is not yet connected.
- Work-profile Google Play services availability check.

## Google Play services
Orbit Space does not bundle Google Play services into each app copy. On Google-certified Android devices, Google Play services is provided by the device/profile environment and may be present in the managed work profile. Availability depends on the ROM and profile provisioning. Orbit Space cannot add Google's proprietary services to a non-GMS ROM.

## Android limits
- Standard Android 10 supports one managed work profile. Each package can be installed once in that profile; multiple simultaneous copies of the same package are not supported.
- Per-clone hardware identity spoofing and per-clone VPN routing are not implemented.
- Force stop, repair, export/import, launcher shortcut pinning and clear-data actions still need privileged Android implementation.

## Build and install
Pushes to main trigger GitHub Actions. Open Actions, choose the latest successful Build Android APK run, download the Orbit-Space-debug-apk artifact ZIP, extract it and install the APK.
