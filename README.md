# MLBB Draft Intelligence

Android companion and PWA prototype for Mobile Legends: Bang Bang. Scope: **Original Server only**. The current reference snapshot is patch 2.2.23, dated 29 November 2026.

## Android Companion

- Requests explicit Android MediaProjection consent each session.
- Uses on-device Google ML Kit text recognition; captured frames are processed locally by this prototype.
- Shows a floating panel above MLBB.
- Drag the panel using its title bar.
- Tap **—** to collapse/expand it.
- Tap **×** to hide the panel while capture continues.
- Reopen a hidden panel by returning to the companion and tapping **TAMPILKAN PANEL LAGI**.
- Stop the capture session from the companion app.

## Draft helper status

The panel currently:
- Detects some draft/match phases from visible text.
- Displays a Mythic-ranked ban-priority snapshot: Estes (68.9%), Belerick (62.4%), Obsidia (50.1%), Gloo (47.1%), and Sun (46.8%).
- Shows a lane-based pick shortlist from the same dated Mythic meta snapshot.
- Shows heuristic counter suggestions and a few core-build references when hero names are present as readable text.
- Suggests situational item categories such as anti-heal, physical defense, magic defense, and penetration.

Meta data source: MLBBDex Mythic statistics and tier list, patch 2.2.23, measured 29 November 2026. These are ranked-match statistics, not a prediction of a specific opponent's next action.

## Important limitations

- It does **not yet recognize hero portraits**. Many MLBB draft slots show only portraits, so OCR alone cannot identify those picks.
- It does not yet infer the exact draft order, identify which side a detected hero belongs to, or predict an individual opponent's choices.
- It does not yet read the live in-game scoreboard or item inventory reliably. Build references are not yet tailored to the player's exact hero, role, gold, or enemy damage breakdown.
- Counter and item suggestions are heuristic prompts, not guaranteed counters or win-rate predictions. Verify them against the actual match and current patch.
- The PWA remains a manual draft board with an illustrative subset of heroes.

## Build APK

1. Open the repository's **Actions** tab.
2. Select **Build Android Companion APK**.
3. Open a successful run and download the `mlbb-draft-companion-debug` artifact.
4. Extract the ZIP and install `app-debug.apk` on Android.

The workflow runs when Android source files change on `main`.
