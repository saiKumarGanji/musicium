# PRD — Simple Music (working title)

> Status: v1.0 for handoff · Platform first: Android (native) · Owner decisions locked 2026-11-08
> Locked: Native Android Kotlin · First slice = Tabs + mock player · Fonts = system fonts

## 1. Problem & Goal
Phone music apps mix songs with voice recordings, call recordings, and WhatsApp/Telegram voice notes. Playback is cluttered and ad-heavy. Build a **local-only, ad-free, very simple** player where **songs and recordings never mix by default**.

**Success =** user opens app → taps Songs → sees *only* songs → taps play → music plays. Recordings live in their own tab.

## 2. Non-Goals (v1)
No ads/analytics/trackers/accounts/cloud/streaming/online lyrics/social. No iOS app in v1 (see §10). No equalizer, podcast, radio, video, editing/trimming, or downloading music.

## 3. Users & Jobs
| User | Job |
|---|---|
| Primary: Android learner/owner | Play on-device songs without recordings intruding |
| Secondary | Quickly find & play a voice/call recording on purpose |

## 4. Core Principles
1. **Zero ads, zero tracking** — no ad SDKs, no analytics SDKs, no network permission unless a future feature justifies it.
2. **Simple first** — one screen, three tabs, one mini-player. No drawer, no hamburger menu in v1.
3. **Segregation is the product** — classification (§6) is the highest-risk, highest-value logic; it is pure/testable, UI-independent.
4. **Offline & private** — reads only device audio via MediaStore; nothing leaves the device.

## 5. UI / UX Spec

### 5.0 This is a plan, not a special mode; implementation starts on `go` / Spark handoff (§11).

### 5.1 Single screen
```
┌─────────────────────────────┐
│ Simple Music          🔍 ⋮ │  TopBar: title, Search, Overflow
├─────────────────────────────┤
│ [ Songs | Recordings | All ]│  Primary tabs (segmented / TabRow)
│ [ New • ] [ Favourites ]    │  Filter chips (below tabs)
├─────────────────────────────┤
│ ♪ Song title                │
│   Artist · 3:24             │  LazyColumn rows: title, artist/source,
│ ♪ Song title                │  duration, ♡ favourite, ⋮ overflow
│   Artist · 4:01          ♡  │
├─────────────────────────────┤
│ ▶ Song title — Artist  ━━○─ │  Mini-player (when a track is selected)
└─────────────────────────────┘
```
- **Tabs:** `Songs` (default on launch) | `Recordings` | `All` (both, with a type badge `SONG`/`REC` on each row).
- **Chips (single-select):** `A–Z` (default, full list sorted A–Z) | `New` (added ≤30 days, most-recent first, dot = unseen count) | `Favourites`. Exactly one view is active at a time; tapping the active chip returns to `A–Z`. Sounds/tones (`IS_RINGTONE`/`IS_NOTIFICATION`/`IS_ALARM`) are **excluded from Songs**, shown only under a `Tones` view in `All` — never in Songs.
- **Search** filters current tab+chips by title/artist. **Sort** (overflow menu): Title A–Z (default), Recently added, Duration.
- **Row tap** = play (mock in Slice 1, real in Slice 3). Row ⋮ = Play next, Add/remove favourite, `Move to Recordings`/`Move to Songs` (manual reclassify, §6.3), Details (dialog §7), Delete file (later slice, confirm dialog).
- **Mini-player:** play/pause, next/prev, progress bar, tap expands to Now Playing (Slice 3: seek, shuffle, repeat). In Slice 1 all controls are mock state only.
- **Empty states:** Songs empty → "No songs found. Recordings are in the Recordings tab." + button `View All`. No permission → §7 dialog state, not a blank list.
- **Style:** Material 3, system fonts (`FontFamily.Default` / SansSerif), dynamic color with a calm non-dynamic fallback, dark+light, 48dp touch targets, content descriptions on all icon buttons. No bundled fonts, no custom font downloads in v1.

### 5.2 Navigation
Single Activity, Jetpack Compose, no NavGraph in Slice 1 (tabs are state). Add Navigation Compose only when Now Playing / Settings become separate destinations (Slice 3+).

## 6. Classification — Recordings vs Songs (core logic)

Pure Kotlin object `AudioClassifier.classify(item): AudioKind { SONG, RECORDING, TONE, OTHER }`. No Android/UI deps so it is unit-testable on the JVM.

### 6.1 Inputs per MediaStore item
`RELATIVE_PATH`/`DATA` path, folder/bucket name, title, MIME, durationMs, `IS_MUSIC`, `IS_RECORDING` (API 30+ when present), `IS_RINGTONE`/`IS_NOTIFICATION`/`IS_ALARM`, `DATE_ADDED`.

### 6.2 Rules — first match wins
| # | Condition | Kind |
|---|---|---|
| 1 | User manual override exists (§6.3) | override kind |
| 2 | `IS_RINGTONE` or `IS_NOTIFICATION` or `IS_ALARM` true | `TONE` |
| 3 | Path/folder (case-insensitive) contains `record`, `call rec`, `voice rec`, `recorder`, `whatsapp`, `telegram`, `signal`, or title starts with `rec`, `voice`, `call_`/`call-`, `ptt-`, or matches `^\d{8}_\d{6}` (timestamp names) | `RECORDING` |
| 4 | `IS_RECORDING` true (API 30+) | `RECORDING` |
| 5 | `IS_MUSIC` true **and** duration ≥ 30s | `SONG` |
| 6 | Duration < 30s and not music-flagged | `RECORDING` if path suggests voice, else `OTHER` |
| 7 | Default | `SONG` if `IS_MUSIC`, else `OTHER` |

`OTHER` appears only in `All` (badge `OTHER`), never in Songs/Recordings. `TONE` appears only via the `Tones` chip in `All`.
Known limit: mis-tagged files exist — §6.3 is the escape hatch, so rules stay conservative: **when unsure, prefer RECORDING/OTHER over polluting Songs.**

### 6.3 Manual reclassify (escape hatch)
Row ⋮ → `Move to Songs` / `Move to Recordings`. Persists `contentUri/id → AudioKind` override (Room, Slice 2; in-memory/`StateFlow` in Slice 1). Override beats every heuristic (Rule 1) and survives rescan. Settings → "Reset classifications" clears overrides.

## 7. Dialogues (exact inventory)
| Dialog | Trigger | Content / actions |
|---|---|---|
| Permission rationale | First launch, no `READ_MEDIA_AUDIO` | "Simple Music needs access to your audio files to show your songs. Nothing leaves your device." [Allow] [Not now] |
| Permission denied | Denied / "Not now" | "Without permission the library is empty." [Open Settings] [Continue without] |
| Track details | Row ⋮ → Details | Title, artist, album, duration, format, path, kind (+how classified: "Classified as Recording — folder contains 'record'") [Close] [Move to Songs/Recordings] |
| Delete confirm (Slice 4) | Row ⋮ → Delete | "Delete '<title>'? This removes the file from your device." [Cancel] [Delete] |
| Reclassify confirm | — | **None** — reclassify is instant + Snackbar with [Undo]. No modal friction. |
| Rescan result | Overflow → Rescan library | Snackbar: "Found N songs, M recordings." No dialog. |
Dialogs use Material 3 `AlertDialog`; all dismissible except while a delete is in flight (Slice 4).

## 8. Data & Architecture
- **Stack:** Kotlin, Jetpack Compose + Material 3, Media3 ExoPlayer+Session (Slice 3), Room (overrides/favourites, Slice 2), Coroutines/Flow. Min SDK 26, target latest stable. System fonts only.
- **Layers:** `data/` (MediaStore reader, Room) → `domain/` (`AudioClassifier`, `AudioItem`, `LibraryFilter`) → `ui/` (Compose screens, `LibraryViewModel` with `StateFlow`).
- **Model:** `AudioItem(id, uri, title, artist, album, durationMs, dateAddedSec, path, kind, isFavourite)`.
- **Filter (pure, tested):** `filter(items, tab, chips, query)` — tab selects kind-set (Songs=`SONG`, Recordings=`RECORDING`, All=all kinds), chips narrow (`New`: `now-dateAdded ≤ 30d`; `Favourites`: `isFavourite`; `Tones`: All-tab only, kind=`TONE`), query matches title/artist. Sort applied last.
- **Playback (Slice 3):** foreground `MediaSessionService` + ExoPlayer so playback survives screen-off; audio focus + becoming-noisy handled. Slice 1: `MockPlayer` state (selected track, isPlaying, progress tick) behind the same interface the real player will implement.
- **Permissions:** `READ_MEDIA_AUDIO` (API 33+), `READ_EXTERNAL_STORAGE` maxSdk 32. Request in context with §7 rationale; handle partial/denied gracefully.

## 9. Success Criteria (testable)
1. No ad/analytics/network SDK in dependencies; app works fully in airplane mode.
2. Given a mixed fixture library, Songs tab shows 0 recordings/tones; Recordings tab shows 0 songs (unit tests on `AudioClassifier`+`filter`, §6.2 rules each covered).
3. Manual reclassify moves an item between tabs immediately and after rescan/restart.
4. Tab+chip+search+sort compose correctly (pure filter tests, incl. `New` boundary at exactly 30 days).
5. Play/pause/next/prev/seek work with screen off (Slice 3, manual + instrumentation).
6. App launches to Songs tab, usable in ≤2 taps to playing a song.

## 10. iOS Path (later, explicit)
v1 is Android-native. iOS, when funded: SwiftUI app reusing this PRD's product spec (§5–7) and classification *rules* reimplemented against `MPMediaQuery`/file import — MediaStore/Media3 code does not port, so keep `domain/` logic conceptually platform-free (pure rules, no Android types in `AudioClassifier` inputs beyond plain fields). No shared-code framework (KMP/Flutter) in v1 — revisit only if iOS is actually scheduled.

## 11. Implementation Slices (for Spark)
| Slice | Scope | Done when |
|---|---|---|
| **1 (start here)** | Gradle/Compose skeleton, single screen: tabs+chips+search, `LazyColumn`, mini-player with **MockPlayer**, sample fixture data (≥6 songs, ≥4 recordings, ≥2 tones, 1 manual-reclassify demo), pure `AudioClassifier`+`filter` with JVM unit tests, §7 permission/details dialogs (permission simulated on mock data) | `./gradlew test` green; app runs, tabs segregate fixtures, no recordings under Songs |
| 2 | Real MediaStore scan + permission flow, Room overrides/favourites | Real device library segregates; overrides persist |
| 3 | Media3 playback service, Now Playing, seek/shuffle/repeat | Background playback works screen-off |
| 4 | Polish: delete file, settings (reset classifications, rescan), tones chip in All, empty/error states | §9 all green on a real device |

**Spark kickoff prompt:** "Read PRD.md. Implement Slice 1 only. Native Kotlin + Jetpack Compose Material 3, system fonts, min SDK 26. Keep AudioClassifier and the library filter as pure Kotlin with JVM unit tests covering every rule in §6.2 and filter case in §8. No ads, analytics, or network code/permission. Stop after Slice 1 and report test results."

## 12. Risks / Open Questions
| Risk / Q | Handling |
|---|---|
| Mis-classified songs (live recordings, voice memos named as songs) | Conservative rules (§6.2) + instant reclassify + Undo (§6.3) |
| Android version differences (`IS_RECORDING` API 30+, scoped storage) | Path/folder heuristics are primary; flags are only one signal |
| Gradle/JDK not installed on this machine (no Java runtime found 2026-11-08) | Slice 1 executor must install JDK 17 + Android SDK first; not a product blocker |
| Fonts from other projects mentioned by owner | Not located (empty workspace); v1 uses system fonts per locked decision — revisit only if owner supplies files |
| "Different sounds and tones" scope | Read as ringtone/notification/alarm tones segregated in All (§5.1); confirm if owner meant instrument sounds |

## 13. Body tab (primary differentiator, real data)

Status: public 5th tab, no flag. Health Connect historical `HeartRateRecord` only; no Fitbit/Garmin/HealthKit/streaming SDKs; no INTERNET permission; no real-time HR.

- Data: playback start/end timestamps logged to Room (`play_log`) and joined with HR windows; pure `BodyResponse` calculator (baseline median, per-song mean delta, session summary, daily state lines, cross-day pattern); skips <30s ignored.
- UI: Body tab with day chips, energy state line, per-song deltas, calmest/most-energizing pattern card, disclaimer. Language is energy association only, never character, diagnosis, or advice.
- Sample data is debug-only ("Preview with sample data"); release builds never show mock data.
- Tests: `SampleBodySession` (1 + 3 mock days) + `BodyResponseTest` (10 tests) + `AppShareTest`.

## Sources
- https://developer.android.com/develop/ui/compose/documentation
- https://developer.android.com/media/implement/playback-app
- https://developer.android.com/health-and-fitness/health-connect/read-data
