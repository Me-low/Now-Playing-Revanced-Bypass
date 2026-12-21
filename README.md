# Now Playing Revanced Bypass

Passerelle Android minimaliste : elle fait croire à la fonction **« En écoute »** (Now Playing) d'un Pixel
qu'un service de streaming est installé, puis **redirige le titre reconnu vers YouTube Music ReVanced**
en ouvrant directement le premier résultat.

> Projet personnel, non affilié à Tidal, Spotify, Deezer, Apple, Amazon, Qobuz, Google ou ReVanced.
> Tous les noms et marques appartiennent à leurs propriétaires. Les icônes fournies sont **génériques**
> (initiale sur fond de couleur) et ne reproduisent aucun logo officiel.

## Fonctionnement

1. Un APK par plateforme est généré (`applicationId` identique à celui de l'app officielle, d'où l'apparition
   dans « Service musical connecté » si l'app officielle n'est pas installée).
2. Quand « En écoute » lance un titre, `RedirectActivity` (transparente) reçoit l'intent
   (`MEDIA_PLAY_FROM_SEARCH` ou un lien de la plateforme).
3. La requête (`SearchManager.QUERY`, artiste + titre, ou paramètre `q` de l'URL) est extraite.
4. Selon le mode choisi dans l'app :
   - **1er résultat (ID vidéo)** *(défaut)* : résout l'ID du premier titre via la recherche YouTube Music
     puis ouvre `music.youtube.com/watch?v=ID` dans ReVanced ;
   - **Lecture native** : envoie `MEDIA_PLAY_FROM_SEARCH` directement à ReVanced ;
   - **Page de recherche** : ouvre `music.youtube.com/search?q=…`.
5. L'écran de debug (icône de l'app) affiche les 10 derniers intents reçus, avec **Copier** / **Vider**.

## Plateformes

| APK | Package |
|---|---|
| Tidal | `com.aspiro.tidal` |
| Spotify | `com.spotify.music` |
| Deezer | `deezer.android.app` |
| Apple Music | `com.apple.android.music` |
| Amazon Music | `com.amazon.mp3` |
| Qobuz | `com.qobuz.music` |

Installe uniquement l'APK de la plateforme voulue. Si l'app officielle correspondante est déjà installée,
Android refusera l'installation (même package, signature différente).

## Installation

1. Télécharge l'APK voulu dans les [Releases](../../releases/latest) (`NowPlayingBypass-<plateforme>.apk`).
2. Autorise l'installation depuis ta source (navigateur / Fichiers) puis installe.
3. Ouvre l'app une fois, puis choisis le service dans « En écoute » → « Service musical connecté ».

Package ReVanced ciblé : `com.revanced.android.apps.youtube.music`, puis
`app.revanced.android.apps.youtube.music` (voir `REVANCED_PACKAGES` dans `RedirectActivity.kt`).

## Mise à jour automatique

L'app interroge `https://api.github.com/repos/Me-low/Now-Playing-Revanced-Bypass/releases/latest` (au plus toutes les 6 h, à
l'ouverture et après une redirection), télécharge l'APK de sa plateforme et l'installe via `PackageInstaller`.
Bouton **Mettre à jour** pour forcer. Il faut autoriser « Installer des applications inconnues » pour l'app.
La première mise à jour demande en général une confirmation ; les suivantes peuvent être silencieuses
(Android 12+, si l'app a installé la version précédente elle-même).

Si tu forkes le projet, change `REPO` dans `Updater.kt`.

## Compiler

Via GitHub Actions : chaque push sur `main` compile tous les APK et publie une release `build-N`
(N = numéro de run = `versionCode`), avec des APK nommés `NowPlayingBypass-<plateforme>.apk`.

En local : JDK 17, Android SDK (API 36), Gradle 8.10+ :

```bash
gradle assembleRelease          # tous les APK
gradle assembleTidalRelease     # une seule plateforme
```

Les APK sont dans `app/build/outputs/apk/<plateforme>/release/`.

## Personnaliser

- **Ajouter une plateforme** : un bloc `create("nom")` dans `productFlavors` (`app/build.gradle.kts`) et un
  dossier `app/src/nom/` avec `AndroidManifest.xml` (liens à intercepter, voir les exemples) et
  `res/mipmap-xxxhdpi/ic_launcher.png`.
- **Changer une icône** : remplace `app/src/<plateforme>/res/mipmap-xxxhdpi/ic_launcher.png` (192×192).

## Signature

`app/tidalbridge.jks` est une clé **non secrète** (mot de passe `tidalbridge`) commitée pour que tous les
builds soient signés de la même façon et puissent se mettre à jour mutuellement. Ne l'utilise pas pour autre
chose. **Si tu forkes, génère ta propre clé** :

```bash
keytool -genkeypair -keystore app/tidalbridge.jks -storetype PKCS12 -alias tidalbridge \
  -keyalg RSA -keysize 2048 -validity 10000
```

## Limites connues

- La liste des services proposés par « En écoute » et les intents qu'il envoie dépendent d'Android/Pixel ;
  le journal de debug sert à les observer.
- La résolution du premier résultat utilise l'API web non officielle de YouTube Music : elle peut cesser de
  fonctionner sans préavis (l'app se rabat alors sur la page de recherche).
- Usage personnel : n'utilise pas ces APK pour te faire passer pour une vraie application auprès d'autres personnes.

## Licence

[MIT](LICENSE)
