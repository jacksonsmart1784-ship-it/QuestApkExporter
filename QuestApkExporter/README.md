# Quest APK Exporter

An Android app intended for Meta Quest headsets. It lists launchable installed apps and copies each selected app's APK files into a folder chosen through Android's Storage Access Framework.

## Features
- Search installed launchable apps by app label or package name.
- Export the base APK and any split APKs reported by Android.
- Choose an export destination using the system folder picker.
- No root access required.

## Build
Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0, and Gradle 8.7.

From this directory run:
gradle --no-daemon clean assembleDebug

Output:
app/build/outputs/apk/debug/app-debug.apk

## Quest use
Install the debug APK through a sideloading method already available on the headset. Launch Quest APK Exporter, select a game, choose an output folder, then tap Export APK.

## Limitations
- Quest firmware may limit which installed packages are visible.
- Only launchable apps are listed.
- The exporter can copy package APK files that Android makes readable to this app. It does not extract OBB files, Unity data, or other game assets.
- Keep all split APK files together; base.apk alone may not reinstall a split package.
- Compatibility must be verified on the target Quest firmware.
