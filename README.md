# Gravity Drift — Android app project

This folder is a complete Android project. It wraps the game (`app/src/main/assets/index.html`)
in a full-screen landscape app. The app asks for **no permissions** and never uses the internet.

## Way 1 — build the APK on GitHub (no software to install)

1. Create a free account on github.com and make a **new repository** (private is fine).
2. Click **uploading an existing file**, drag in **everything inside this folder**
   (including the hidden `.github` folder) and press **Commit changes**.
   If your computer hides `.github`, upload it with the "Add file → Create new file" button:
   type `.github/workflows/build-apk.yml` as the name and paste that file's text.
3. Open the **Actions** tab. A run called **Build APK** starts by itself (about 3–5 minutes).
4. Open the finished run and download **GravityDrift-apk** under *Artifacts*.
   Unzip it: inside is `app-debug.apk`.
5. Send `app-debug.apk` to the phone, tap it and allow "install unknown apps".

## Way 2 — build it in Android Studio

1. Install Android Studio and choose **Open**, then pick this folder.
2. Wait for "Gradle sync" to finish (the first time it downloads the Android tools).
3. Menu **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
4. The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Updating the game later

Replace `app/src/main/assets/index.html` with the new game file and build again.
Raise `versionCode` in `app/build.gradle` each time so the phone accepts the update.

## Notes

- `app-debug.apk` is signed with a debug key: fine for testing on your own phones,
  not accepted by the Play Store. A Play Store release needs your own signing key.
- Minimum Android version: 6.0. Saving the finish photo to the gallery needs Android 10+.
