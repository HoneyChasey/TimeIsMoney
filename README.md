# Time is Money

Application Android de suivi de budget, en français, au style simple et épuré. Les données restent dans l'application, sur l'appareil.

## Captures d'écran

| Accueil | Détail d'une catégorie | Historique |
|---|---|---|
| <img src=".forgejo/screenshots/accueil.png" width="250" alt="Solde du mois et graphique des dépenses"> | <img src=".forgejo/screenshots/categorie.png" width="250" alt="Catégorie Logement sélectionnée avec son historique"> | <img src=".forgejo/screenshots/historique.png" width="250" alt="Liste des opérations du mois"> |

| À venir | Nouvelle catégorie | Mode sombre |
|---|---|---|
| <img src=".forgejo/screenshots/a-venir.png" width="250" alt="Prochaines échéances"> | <img src=".forgejo/screenshots/nouvelle-categorie.png" width="250" alt="Choix du nom, de l'emoji et de la couleur"> | <img src=".forgejo/screenshots/sombre.png" width="250" alt="Écran d'accueil en mode sombre"> |

## Fonctionnalités

- Revenus et dépenses, avec une description facultative.
- Solde par mois : le compteur repart à zéro à chaque nouveau mois, les mois précédents restent consultables.
- Catégories personnalisables (nom, emoji, couleur), supprimables sans perdre l'historique.
- Graphique en anneau : toucher une part affiche son historique.
- Opérations à venir, ponctuelles ou répétées (semaine, mois, année).
- Mode clair et sombre selon le réglage du téléphone.

Android 12 (API 31) ou plus récent.

## Compiler l'APK sur un PC

### 1. Prérequis

- [Android Studio](https://developer.android.com/studio) (il fournit Java et le SDK Android).
- Dans **SDK Manager** : **Android SDK Platform 37**.
- Une connexion internet pour le premier build (Gradle télécharge ses dépendances, et un JDK 25 s'il n'en trouve pas).

### 2. Compiler

Ouvrez un terminal à la racine du projet.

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

**Linux** (adaptez `JAVA_HOME` à votre dossier d'installation d'Android Studio)

```bash
export JAVA_HOME="$HOME/android-studio/jbr"
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug
```

L'APK est créé ici :

```
app/build/outputs/apk/debug/app-debug.apk
```

### 3. Installer sur un téléphone

Activez le **débogage USB** sur le téléphone, branchez-le, puis lancez :

```bash
"$ANDROID_HOME/platform-tools/adb" install -r app/build/outputs/apk/debug/app-debug.apk
```

Sous Windows (PowerShell) :

```powershell
& "$env:ANDROID_HOME\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

Vous pouvez aussi copier l'APK sur le téléphone et l'ouvrir, en autorisant l'installation depuis cette source.

> **Attention :** cet APK est une version de débogage, signée avec une clé propre à chaque PC. Pour installer un APK compilé sur un autre PC, Android oblige à désinstaller l'application d'abord, ce qui **efface les données**.

## Tests

```bash
./gradlew testDebugUnitTest
```

Sous Windows : `.\gradlew.bat testDebugUnitTest`.
