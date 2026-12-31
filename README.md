# Orbit Space

Orbit Space is an Android app-cloning prototype built with Kotlin and Android Work Profiles.

## Features

- Set up an Android managed work profile.
- Install a copy of a selected app into the work profile.
- Launch the work-profile copy.
- Rename the displayed clone label in Orbit Space.
- Remove an app from the work profile.

## Requirements

- Android Studio with JDK 17.
- Android SDK Platform 35.
- A device running Android 8.0 (API 26) or newer.
- A device that permits managed work-profile provisioning.

## Build

1. Open this repository in Android Studio.
2. Allow Gradle to sync and install the required Android SDK components.
3. Connect a supported Android device with USB debugging enabled.
4. Select the `app` run configuration and run it.

The ZIP currently contains the Gradle wrapper properties but not the wrapper launcher scripts or wrapper JAR. Android Studio can import the project using its installed Gradle tooling; alternatively, generate wrapper files from a local Gradle installation with `gradle wrapper --gradle-version 8.9`.

## Project layout

```text
.
├── app/
│   ├── src/main/
│   │   ├── java/com/example/mycloner/
│   │   │   ├── MainActivity.kt
│   │   │   └── WorkProfile.kt
│   │   ├── res/xml/device_admin.xml
│   │   └── AndroidManifest.xml
│   └── build.gradle.kts
├── gradle/wrapper/gradle-wrapper.properties
├── build.gradle.kts
├── gradle.properties
└── settings.gradle.kts
```

## Notes

App installation and work-profile provisioning are controlled by Android and device policy. Behavior varies by device manufacturer and Android version. The app may require user confirmation during package installation.

## License

No license has been specified yet. All rights remain with the respective copyright holder until a license is added.
