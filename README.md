# Time is Money

A simple, clean Android budget tracking app. English by default, also available in French. The app itself sends nothing over the internet (Android's automatic backup may copy its data to your Google account).

## Screenshots

| Home | Category details | History |
|---|---|---|
| <img src=".forgejo/screenshots/accueil.png" width="250" alt="Monthly balance and spending chart"> | <img src=".forgejo/screenshots/categorie.png" width="250" alt="Housing category selected, with its history"> | <img src=".forgejo/screenshots/historique.png" width="250" alt="List of this month's transactions"> |

| Upcoming | New category | Dark mode |
|---|---|---|
| <img src=".forgejo/screenshots/a-venir.png" width="250" alt="Upcoming payments"> | <img src=".forgejo/screenshots/nouvelle-categorie.png" width="250" alt="Choosing a name, an emoji and a color"> | <img src=".forgejo/screenshots/sombre.png" width="250" alt="Home screen in dark mode"> |

| Settings | 4-digit code |
|---|---|
| <img src=".forgejo/screenshots/reglages.png" width="250" alt="Language, currency and security"> | <img src=".forgejo/screenshots/code.png" width="250" alt="In-app keypad and entry circles"> |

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

## Tests

```bash
./gradlew testDebugUnitTest
```

On Windows: `.\gradlew.bat testDebugUnitTest`.
