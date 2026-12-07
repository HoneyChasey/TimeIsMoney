# Time is Money

Application Android de suivi de budget, au style simple et épuré. En anglais par défaut, disponible en français. Elle n'envoie rien elle-même sur internet (la sauvegarde automatique d'Android peut copier ses données sur votre compte Google).

## Captures d'écran

| Accueil | Détail d'une catégorie | Historique |
|---|---|---|
| <img src=".forgejo/screenshots/accueil.png" width="250" alt="Solde du mois et graphique des dépenses"> | <img src=".forgejo/screenshots/categorie.png" width="250" alt="Catégorie Logement sélectionnée avec son historique"> | <img src=".forgejo/screenshots/historique.png" width="250" alt="Liste des opérations du mois"> |

| À venir | Nouvelle catégorie | Mode sombre |
|---|---|---|
| <img src=".forgejo/screenshots/a-venir.png" width="250" alt="Prochaines échéances"> | <img src=".forgejo/screenshots/nouvelle-categorie.png" width="250" alt="Choix du nom, de l'emoji et de la couleur"> | <img src=".forgejo/screenshots/sombre.png" width="250" alt="Écran d'accueil en mode sombre"> |

| Réglages | Code à 4 chiffres |
|---|---|
| <img src=".forgejo/screenshots/reglages.png" width="250" alt="Langue, devise et sécurité"> | <img src=".forgejo/screenshots/code.png" width="250" alt="Clavier de l'application et cercles de saisie"> |

## Fonctionnalités

- Revenus et dépenses, avec une description facultative.
- Solde par mois : le compteur repart à zéro à chaque nouveau mois, les mois précédents restent consultables.
- Catégories personnalisables (nom, emoji, couleur), supprimables sans perdre l'historique.
- Graphique en anneau : toucher une part affiche son historique.
- Opérations à venir, ponctuelles ou répétées (semaine, mois, année).
- Mode clair et sombre selon le réglage du téléphone.
- Page de réglages (⚙️) : langue (anglais ou français) et devise (euro, dollar, livre, etc.). Changer de devise ne convertit pas les montants.
- Verrouillage facultatif de l'application (voir ci-dessous).

Android 12 (API 31) ou plus récent.

## Verrouillage

Dans les réglages, activez **Verrouiller l'application** et choisissez un code à 4 chiffres sur le clavier de l'application. Il est demandé à chaque retour dans l'application.

- Les chiffres du clavier changent de place à chaque saisie, pour que la position des doigts ne révèle pas le code.
- Empreinte digitale en option, vérifiée par Android : toute empreinte enregistrée sur le téléphone ouvre l'application.
- Après 5 codes faux, l'attente commence à 30 secondes et double à chaque nouvel échec (1 heure au maximum).
- Tant que le verrou est actif, les captures d'écran de l'application sont bloquées.
- **Code oublié :** il faut effacer les données de l'application dans les réglages Android, ce qui supprime tout l'historique.

Le verrou protège l'écran de l'application ; il ne chiffre pas les données enregistrées.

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
