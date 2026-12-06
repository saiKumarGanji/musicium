# Musicium

Offline, ad-free Android music player plus its landing site. One repo, two parts.

| Path | What | Source |
|---|---|---|
| `android/` | Native Android app (Kotlin, Compose, Media3), package `com.musicium` | was `musicapp/` |
| `site/` | Landing page `musicium.readback.in` + Play Console developer-page assets | was `musify/` |

Product spec: [android/PRD.md](android/PRD.md). Build state: [android/FEATURES.md](android/FEATURES.md).

## Android — build

Prereqs: JDK 17, Android SDK (platforms 34+), Gradle 8.11.1.

```sh
cd android
gradle :app:assembleRelease   # or open in Android Studio
```

The signed release bundle lands at `android/app/build/outputs/bundle/release/app-release.aab`
(versionCode 3, versionName 1.0 at last release).

### Release signing

The upload keystore and its passwords are **never committed**. The release
build reads them from `android/local.properties` (gitignored) or the
environment:

```properties
MUSICI_STORE_FILE=/path/to/musicium-upload.jks
MUSICI_STORE_PASSWORD=...
MUSICI_KEY_ALIAS=upload
MUSICI_KEY_PASSWORD=...
```

Same names work as env vars. On a new machine, copy `musicium-upload.jks` over
securely (USB / encrypted share — never email or chat), point
`MUSICI_STORE_FILE` at it, and fill in the passwords. Without these entries
the release build fails with a message naming the missing key; debug builds
are unaffected.

## Site — deploy

Static page, no build step. `site/dist/` currently mirrors the root
`index.html` / `main.js` / `styles.css` plus assets; Wrangler deploys `dist/`
as-is. If a build step ever lands, generate `dist/` from source instead of
committing it.

```sh
cd site
./deploy.sh   # refreshes Cloudflare OAuth token, deploys to Pages project "musicium"
```

Play developer-page copy and artwork live in `site/play-store/`.

## Publishing notes (Play Console)

- App id `com.musicium`. Category: Music & Audio. Support: `musicium@readback.in`.
- Permissions to declare: `READ_MEDIA_AUDIO`, foreground-service media
  playback, `POST_NOTIFICATIONS`, and Health Connect `READ_HEART_RATE`
  (the Body tab) — the last one needs the Health permissions declaration
  plus Data safety entries.
- No `INTERNET` permission: the app is fully offline.

## What is intentionally not in git

`android/build/`, `android/app/build/`, `.gradle/`, `android/generated_images/`
(byte-identical copies of `android/assets/` masters), `local.properties`,
`*.jks`, Wrangler cache. Regenerate or re-supply locally per above.
