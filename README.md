# MLBB Draft Intelligence

Android companion and PWA prototype for Mobile Legends: Bang Bang. Scope: **Original Server only**. The current built-in reference snapshot is patch 2.2.23, using published all-rank ban-rate data dated 29 November 2026.

## Android Companion

- Requests explicit Android MediaProjection consent each session.
- Uses on-device Google ML Kit text recognition; screen frames are processed locally by this prototype.
- Shows a floating panel above MLBB.
- Drag the panel by its title.
- Tap **—** to collapse/expand it.
- Tap **×** to hide the panel while capture continues.
- Reopen a hidden panel by returning to the companion and tapping **TAMPILKAN PANEL LAGI**.
- Stop the capture session from the companion app.

## Draft helper status

The Android panel currently:
- Detects some draft/match phases from visible text.
- Lists a small set of ban-priority suggestions from a dated all-rank snapshot (not Mythic-only statistics).
- Shows heuristic counter and situational item ideas when hero names are present as readable text.

Important limitations:
- It does **not yet recognize hero portraits**. Many MLBB draft slots show only portraits, so OCR alone cannot identify those picks.
- It does not yet infer draft order, predict individual opponents, or read the live in-game scoreboard/item inventory reliably.
- Counter and item suggestions are heuristic prompts, not verified win-rate guarantees. Verify them against the actual match and current patch.
- The ban snapshot is all-rank data; it must not be represented as Mythic 10-ban-specific statistics.
- The PWA remains a manual draft board with an illustrative subset of heroes.

## Build APK

1. Open the repository's **Actions** tab.
2. Select **Build Android Companion APK**.
3. Open a successful run and download the `mlbb-draft-companion-debug` artifact.
4. Extract the ZIP and install `app-debug.apk` on Android.

The workflow runs when Android source files change on `main`.
