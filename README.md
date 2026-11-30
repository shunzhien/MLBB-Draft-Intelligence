# MLBB Draft Intelligence

Android companion and PWA prototype for Mobile Legends: Bang Bang. Scope: **Original Server only**.

## Android Companion v0.6.0

- Explicit Android MediaProjection consent each session; OCR and image matching run locally on the device.
- Persistent draft roster: detected allied/enemy bans and picks are merged across frames and retained as the draft phase changes.
- Reads own-team ban announcements from visible in-game team chat when OCR can read the hero name.
- Uses corrected left/right team portrait crops for picks and top-row crops for bans. A portrait match must persist across consecutive frames before it is saved; central preview text is not treated as a confirmed pick.
- Loads a bundled 133-hero icon reference pack at build time and combines it with visible hero-gallery templates and the original seed templates.
- Recommends counter picks from enemy picks, next-pick options, priority bans excluding already-used heroes, and situational/core items.
- Shows compact local hero/item icon rows instead of a long text report. The floating panel is narrower, scrollable, draggable, minimizable with **—**, and closable with **×**.
- Masks the panel area before OCR so its own recommendations are not read back as game text.

## Build APK

1. Open the repository's **Actions** tab.
2. Select **Build Android Companion APK**.
3. Open a successful run and download the `mlbb-draft-companion-debug` artifact.
4. Extract the ZIP and install `app-debug.apk` on Android.

The workflow downloads icon assets at build time from the pinned community dataset revision below; the images are not committed to this repository.

## Asset attribution

Hero and equipment icons are fetched during the APK build from [Ceplin03/database-mlbb.Mobile-Legends-Bang-Bang](https://github.com/Ceplin03/database-mlbb.Mobile-Legends-Bang-Bang), pinned to commit `29f98d037a70a0ce03908562c5be9cab333eedff`. This is a community-maintained reference dataset, not an official Moonton API or official MLBB client package. All game names and artwork remain the property of their respective rights holders.

## Important limitations

- Portrait matching is still a local visual-matching system, not a trained production-grade vision model. This build corrects the ban/pick crop centers, adds a tighter portrait comparison, clears stale one-frame candidates, and confirms matches across consecutive frames. It can miss heroes when the game changes portrait art, layout, effects, or slot geometry.
- Confirmed roster entries persist for the draft session. If a portrait is misidentified after repeated matching, stop and restart capture before the next draft; report the screenshot so the relevant crop/template can be calibrated.
- Chat-based ban capture currently identifies announcements readable from the user's team chat; enemy bans rely on visual recognition.
- Ban percentages and draft priority are a dated repository snapshot, not live opponent behavior or guaranteed current-patch meta. Validate recommendations against the current Original Server patch.
- The app does not automate taps, bans, picks, or purchases. It only displays suggestions.
