# Quest Files

Android/Quest file utility with a red-and-black UI.

## Features
- Browse a folder tree chosen with Android's Storage Access Framework.
- Open folders and navigate up.
- Create folders, rename items, delete items, copy files within the current folder, and view file details.
- Search launchable installed apps.
- Export the base APK and split APK files for apps Android makes readable.
- Shizuku status screen: checks whether the service is running and requests app permission.

## Shizuku notes
Install and start Shizuku separately. The app can detect the service and request permission. File browsing currently uses Android's selected-folder document permissions (SAF); Shizuku is connected for status/permission handling but is not used to bypass Android storage restrictions or execute shell commands. A Shizuku permission grant alone does not unlock every folder.

## Build
Requirements: JDK 17, Android SDK Platform 35, Build Tools 35.0.0, Gradle 8.7.

From this directory:
```
gradle --no-daemon clean assembleDebug
```

APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## Quest install
Install the debug APK using a sideloading method available on the headset. Open Quest Files, select **File Manager**, then choose a folder. Use **Apps** to export APKs. The **Shizuku** screen displays connection and permission state.

## Limitations
- Folder access is limited to locations Android exposes through the folder picker.
- File copy is currently file-only (not recursive directory copy).
- Export is limited to APK files Android makes readable. It does not export OBB files, game assets, or app private data.
- Keep split APKs together for reinstall.
- Quest firmware and document providers may restrict operations; verify on the target headset.
