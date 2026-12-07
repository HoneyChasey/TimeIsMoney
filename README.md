# Time is Money

[![Release APK](https://github.com/HoneyChasey/TimeIsMoney/actions/workflows/release.yml/badge.svg?branch=main)](https://github.com/HoneyChasey/TimeIsMoney/actions/workflows/release.yml)

A simple, clean Android budget tracking app. English by default, also available in French. The app itself sends nothing over the internet (Android's automatic backup may copy its data to your Google account).

## Screenshots

| Home | Category details | History |
|---|---|---|
| <img src=".github/screenshots/accueil.png" width="250" alt="Monthly balance and spending chart"> | <img src=".github/screenshots/categorie.png" width="250" alt="Housing category selected, with its history"> | <img src=".github/screenshots/historique.png" width="250" alt="List of this month's transactions"> |

| Upcoming | New category | Dark mode |
|---|---|---|
| <img src=".github/screenshots/a-venir.png" width="250" alt="Upcoming payments"> | <img src=".github/screenshots/nouvelle-categorie.png" width="250" alt="Choosing a name, an emoji and a color"> | <img src=".github/screenshots/sombre.png" width="250" alt="Home screen in dark mode"> |

| Settings | 4-digit code |
|---|---|
| <img src=".github/screenshots/reglages.png" width="250" alt="Language, currency and security"> | <img src=".github/screenshots/code.png" width="250" alt="In-app keypad and entry circles"> |

## Features

- Income and expenses, with an optional description.
- Monthly balance: the counter starts from zero each new month, and past months remain available.
- Custom categories (name, emoji, color), which can be deleted without losing history.
- Donut chart: tap a slice to see its history.
- Upcoming transactions, one-off or repeating (weekly, monthly, yearly).
- Light and dark mode, following the phone's setting.
- Settings page (⚙️): language (English or French) and currency (euro, dollar, pound, etc.). Changing the currency does not convert amounts.
- Optional app lock (see below).

Requires Android 12 (API 31) or later.

## App lock

In Settings, turn on **Lock the app** and choose a 4-digit code on the in-app keypad. The code is asked every time you return to the app.

- The digits change places on the keypad for each code entry, so finger positions do not reveal the code.
- Optional fingerprint unlock, checked by Android: any fingerprint enrolled on the phone opens the app.
- After 5 wrong codes, you have to wait 30 seconds, and the delay doubles with each further failure (1 hour at most).
- While the lock is on, screenshots of the app are blocked.
- **Forgotten code:** you have to clear the app's data in Android settings, which deletes your whole history.

The lock protects the app's screen; it does not encrypt the stored data.

## Building the APK on a computer

### 1. Requirements

- [Android Studio](https://developer.android.com/studio) (it provides Java and the Android SDK).
- In **SDK Manager**: **Android SDK Platform 37**.
- An internet connection for the first build (Gradle downloads its dependencies, and a JDK 25 if it does not find one).

### 2. Build

Open a terminal at the root of the project.

**Windows (PowerShell)**

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat assembleDebug
```

**macOS**

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
export ANDROID_HOME="$HOME/Library/Android/sdk"
./gradlew assembleDebug
```

**Linux** (adjust `JAVA_HOME` to your Android Studio installation folder)

```bash
export JAVA_HOME="$HOME/android-studio/jbr"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug
```

The APK is created here:

```
app/build/outputs/apk/debug/app-debug.apk
```

### 3. Install on a phone

Turn on **USB debugging** on the phone, plug it in, then run:

```bash
"$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows (PowerShell):

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

You can also copy the APK to the phone and open it, allowing installation from that source.

> **Warning:** this APK is a debug build, signed with a key specific to each computer. To install an APK built on another computer, Android requires you to uninstall the app first, which **erases its data**.

## Automatic releases

Pushing a tag such as `v1.0.0` runs [`.github/workflows/release.yml`](.github/workflows/release.yml): it runs the tests, builds a signed APK, uploads it as a workflow artifact and attaches it to a new GitHub release.

### One-time setup

1. Create the signing key, outside the project folder. Choose a strong password when asked.

   ```bash
   keytool -genkeypair -keystore ~/timeismoney-release.jks -alias timeismoney -keyalg RSA -keysize 4096 -validity 10000
   ```

   On macOS, if `keytool` is not found, use `"/Applications/Android Studio.app/Contents/jbr/Contents/Home/bin/keytool"`.

2. Encode the key as text (macOS copies it to the clipboard):

   ```bash
   base64 < ~/timeismoney-release.jks | pbcopy
   ```

3. On GitHub, open **Settings > Secrets and variables > Actions** and add two repository secrets:
   - `KEYSTORE_BASE64`: the text from step 2.
   - `KEYSTORE_PASSWORD`: the password from step 1.

4. Back up the `.jks` file and its password somewhere safe. Without them, you can no longer publish updates that install over the existing app. Never commit them.

### Publishing a version

Commit and push your changes, then:

```bash
git tag v1.0.0
```

```bash
git push origin v1.0.0
```

The version name comes from the tag, and the version code from the workflow run number.

> **Warning:** a release APK is not signed with the same key as a debug APK. To switch from one to the other, you must uninstall the app first, which **erases its data**.

## Tests

```bash
./gradlew testDebugUnitTest
```

On Windows: `.\gradlew.bat testDebugUnitTest`.
