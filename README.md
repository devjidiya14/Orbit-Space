# Orbit Space

Orbit Space is an Android work-profile app manager for installing a second, isolated copy of apps already installed in the personal profile.

## Current implementation

- Provisions one Android managed work profile using DevicePolicyManager.
- Lists launchable user apps in the personal profile.
- Installs an app and its split APKs into the managed profile through Android PackageInstaller, with Android user confirmation when required.
- Launches the work-profile copy using LauncherApps.
- Removes the work-profile package without removing the personal-profile original.
- Stores an Orbit-only display alias and internal UUID for each cloned package.
- Uses the same device network by default.

## Android platform limits

- Standard Android 10 permits only one managed work profile on a device. This project provisions one work profile.
- A package can be installed once per Android user/profile. This version therefore creates one work-profile copy per package, not multiple simultaneous copies of the same package inside that one profile.
- The alias and UUID are Orbit Space metadata only. They do not change Android ID, IMEI, serial number, model, advertising ID, or values reported by Android to the cloned app. The work-profile copy runs under Android's managed-profile identity; Orbit Space cannot assign a different arbitrary hardware identity to each app.
- Android controls profile-scoped identifiers. A regular non-root app cannot reliably spoof hardware identifiers separately for each app. Shizuku does not override these platform restrictions.
- All clones use the device's normal network connection. No per-clone VPN routing is configured.
- The profile owner may need to enable “Allow app installs” for Orbit Space inside the work profile before installing APKs.

## Requirements

- Android Studio with JDK 17.
- Android SDK Platform 35.
- Android 8.0 (API 26) or newer.
- A device that allows managed-profile provisioning.

## Build

Open the project in Android Studio and run the app configuration on a supported device. The repository does not include Gradle wrapper launcher files or wrapper JAR. Generate them using a local Gradle installation:

```bash
gradle wrapper --gradle-version 8.9
```

Then run `./gradlew assembleDebug` (Windows: `gradlew.bat assembleDebug`).

## Clone lifecycle

1. Set up the Orbit Space managed work profile.
2. Select an app installed in the personal profile.
3. Orbit Space sends its installed APK split paths to the work-profile installer.
4. Android may ask you to enable app installs or confirm installation.
5. Open, rename the Orbit display label, or remove the work-profile copy.
6. Removing a clone does not uninstall the original personal-profile app.

## License

No license has been specified. All rights remain with the respective copyright holder until a license is added.


## Build APK with GitHub Actions

Every push to the `main` branch starts the **Build Android APK** workflow. You can also start it manually from the **Actions** tab.

To download and install the latest debug APK:

1. Open the repository on GitHub and select **Actions**.
2. Open the latest **Build Android APK** run.
3. Wait until the build job shows **Success**.
4. In **Artifacts**, download `Orbit-Space-debug-apk`.
5. Extract the ZIP and install the APK on your Android device. If Android asks, allow installation from that browser or file manager.

The artifact is retained for 30 days. A failed workflow does not produce a usable APK; open the run to view the build log.
