# Afree Auto Like

Assistant Android intelligent (Kotlin + Jetpack Compose + Material 3) compatible **Android 10 à Android 15+** conçu pour fonctionner de manière transparente et avec l'autorisation explicite de l'utilisateur avec l'application **Afree**.

## Fonctionnalités principales

- **Auto Scroll** : détection des nouvelles vidéos via `AccessibilityService`, attente selon la durée de visionnage configurée, puis défilement vertical fluide (`dispatchGesture`) selon la vitesse choisie (`Lent`, `Normal`, `Rapide`).
- **Auto Like intelligent & anti-doublon** :
  1. Vérification dans l'arbre d'accessibilité (`isSelected`, `isChecked`, `stateDescription`, `contentDescription`).
  2. Reconnaissance visuelle locale sur Android 11+ (`takeScreenshot` + analyse colorimétrique HSV sur la zone du bouton Like).
  3. Mémorisation locale par signature SHA-256 (Room) pour ne jamais liker deux fois la même vidéo.
- **Tableau de bord en français** :
  - Boutons **START** et **STOP** (également accessible depuis la notification persistante transparente).
  - Compteurs temps réel : *Vidéos regardées*, *Likes effectués*, *Déjà likées*.
  - Historique détaillé des actions et de la méthode de détection utilisée.
- **Paramètres** : durée de visionnage (`2 s` à `30 s`), vitesse du scroll, activation/désactivation indépendante d'Auto Like, Auto Scroll et reconnaissance visuelle, filtre de package cible Afree, révocation du consentement.

## Compiler un APK installable

### Option 1 : Via Android Studio
1. Ouvrez ce dossier dans **Android Studio** (Ladybug ou supérieur recommandé).
2. Laissez Gradle synchroniser les dépendances.
3. Dans le menu supérieur, sélectionnez **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Une fois la compilation terminée, cliquez sur **locate** dans la notification pour récupérer `app-debug.apk` dans `app/build/outputs/apk/debug/app-debug.apk`.

### Option 2 : En ligne de commande (Terminal)
```bash
# APK Debug installable directement sur téléphone (activer "Sources inconnues" si nécessaire)
./gradlew assembleDebug

# Ou APK Release (après configuration de votre keystore de signature)
./gradlew assembleRelease
```

L'APK généré se trouve dans :
- `app/build/outputs/apk/debug/app-debug.apk`

### Option 3 : Compilation automatique via GitHub Actions
Le workflow `.github/workflows/build-apk.yml` :
- Utilise le SDK Android déjà préinstallé sur `ubuntu-latest` et accepte automatiquement les licences Android SDK.
- Configure Java 17, restaure `debug.keystore` depuis `debug.keystore.base64`, exécute les tests unitaires et compile `app/build/outputs/apk/debug/app-debug.apk` via `./gradlew assembleDebug`.
- Se déclenche automatiquement à chaque `push` ou manuellement depuis l'onglet **Actions** (`workflow_dispatch`), puis met l'APK à disposition dans la section **Artifacts** (`afree-auto-like-debug-apk`).
