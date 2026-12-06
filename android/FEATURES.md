# Musicium — session context (PRD features + build state)

> Read this first in a new session. Source of truth for product: [PRD.md](PRD.md).
> App: native Android (Kotlin + Compose Material 3), package `com.simplemusic`,
> minSdk 26, target/compile 34. Ad-free, offline, system fonts.

## Locked decisions
- Platform: native Android first (owner studies Android); iOS later, SwiftUI.
- Player engine: Google Media3 ExoPlayer bundled in-app (not a third-party app).
- Fonts: system fonts. Theme: warm-paper + deep-green custom scheme, dark supported.
- Name: **Musicium**. Icon: play-triangle + notes on deep green (original art, `assets/icon-master-play-1024.png`), densities in `res/mipmap-*`.

## PRD feature status (§ references to PRD.md)
- §5.1 Single screen, tabs Songs (default) | Recordings | All + Playlists (added later).
- §5.1 Chips (single-select): A–Z (default) | New (≤30d, recent-first) | Favourites, + Tones (All-tab only). Search per tab.
- §5.1 Row tap = play; row ⋯ = bottom sheet (Play, Add to queue, Add to playlist,
  Like/Unlike, Move to Songs/Recordings, Rename, Delete).
- §5.1 Mini-player: prev/play/next, queue button, tappable + swipe-up to Now Playing,
  scrubbable seek slider. Now Playing page: big art, seek slider + times, prev/play/next,
  Like, slow drifting waves, expandable song-details card.
- §5.1 Empty states, "Your library" + rescan counts line.
- §6 Classification: pure `AudioClassifier` — tones > path hints > IS_RECORDING >
  IS_MUSIC+≥30s > short/other > default. Manual reclassify persists (Room), beats rules.
- §7 Dialogues: permission rationale/denied, track details (now bottom sheet + details
  card), delete confirm (+ Android consent), reclassify = instant + no modal.
- §8 Architecture: MediaStoreReader, Room (overrides/favourites/playlists/tracks),
  LibraryFilter (pure), LibraryViewModel (StateFlow), ExoPlayer service MusicService.
- §9 Criteria: airplane-mode OK (no INTERNET perm); unit tests 9/9 green
  (AudioClassifierTest 4, LibraryFilterTest 5); rescan counts; 2-tap playback.
- §10 iOS: not started.
- §11 Slices 1–3 done (skeleton, real scan, playback). Slice 4 polish partial.

## Added after PRD
Playlists tab (create/open/delete, add/remove/play, persisted); song Delete
(MediaStore + RecoverableSecurityException consent + retry) and Rename
(DISPLAY_NAME keep-extension + consent + retry); queue (QueueLogic pure rules:
row tap replaces queue, Add to queue appends only — plays only when idle,
jump/remove, survives tab switches); single-line tab labels with ellipsis;
favourites persisted.

## Active bug / verification backlog (updated 2026-11-08)
1. Search-box overlap — fixed: static header; only list scrolls.
2. Queue dialog rows — restyled (larger rows + dividers).
3. Bottom-sheet / swipe-up player / waves / icon — built, installed, verified launch.
4. `__verify__.wav` + test favourite — removed from device.
5. Tab-tap anomaly — unconfirmed; no code change (needs device repro).
6. Added: Reset classifications (overflow menu) + cleared deprecation warning.

## UX pass (2026-11-08, deployed)
- Search opens focused with keyboard; closing it clears the filter.
- Lists reset to top on tab/view/search change (also removes stale-scroll confusion).
- Empty states now explain the active filter (New / Favourites / Tones) instead of saying the whole tab is empty.
- "New" chip count is per-tab and hidden when zero; demo-library banner when access is not granted.
- Top bar always shows "Musicium"; the section's own name (Songs / Recordings / All audio /
  Playlists, or the open playlist's name) is a heading in the body, so it changes with the tab.
  Tapping another tab while inside a playlist closes the playlist; playlist delete asks for confirmation.
- Creating a playlist from "Add to playlist" now also adds that track.
- Mini-player respects the navigation-bar inset; Now Playing uses safe-drawing insets.
- File-info action uses an info icon and says "Hide info" when expanded.
- Mini-player now has prev/play/next and a scrubbable seek slider.
- Sort menu has every key in both directions: Title A–Z / Title Z–A / Recently added /
  Oldest first / Shortest first / Longest first (New defaults to recently added).
- Repeat cycle in Now Playing: off → all → one.
- Queue sheet has "Clear" for everything after the current track.
- Playlist picker marks playlists that already contain the track and disables re-adding.
- Durations over an hour format H:MM:SS.
- Still open as product gap: shuffle (owner said skip).

## Body tab (primary differentiator, real data)
- 5th tab `Body`: playback events logged to Room (`play_log`, v3) → Health Connect
  `HeartRateRecord` reads → `BodyResponse` summaries. Energy wording only
  ("Slow wind-down", "High-energy"), never character labels.
- Debug-only "Preview with sample data" (3 mock days); release users without HR
  data get empty/permission states, never mock data.
- Toolchain: AGP 8.9.1, Gradle 8.11.1, compileSdk 36 (target stays 34),
  `androidx.health.connect:connect-client:1.1.0`, `READ_HEART_RATE`. No INTERNET.

## Environment (this laptop, macOS arm64)
- JDK 17 (`/opt/homebrew/opt/openjdk@17`), adb 1.0.41, SDK `~/Library/Android/sdk`
  (platforms 34+35+36, build-tools 34), Gradle 8.11.1 at `/tmp/gradle-dist/gradle-8.11.1/bin/gradle`,
  AGP 8.9.1, compileSdk 36 (target 34).
- Phone: realme RMX3771 Android 15 via `adb connect 192.168.1.8:46761`
  (Wireless debugging; Tailscale SSH `ssh android` works, no adb on phone).
  Two adb entries appear for one phone (IP + mDNS) — always pass `-s 192.168.1.8:46761`.
- UI probing: `uiautomator dump` + pull + bounds math; screenshots to /tmp + read back.
- Skills installed: `mobile-android-design` (wshobson), `frontend-design` (anthropic),
  `animate` (motion rules). android/skills repo has NO animation skill.
- Design tokens: green #2E6B4F, cream #FAF7F0. Icon master: `assets/icon-master-1024.png`.
- Brief for designer: [ICON_TASK.md](ICON_TASK.md) (says "Alag" — rename to Musicium).
