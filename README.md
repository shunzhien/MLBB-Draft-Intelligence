# MLBB Draft Intelligence

Android companion and PWA prototype for Mobile Legends: Bang Bang. Scope: **Original Server only**.

## Android Companion v0.4.0

- Requests explicit Android MediaProjection consent each session.
- Uses on-device Google ML Kit OCR and local bitmap processing.
- Adds a lightweight perceptual-hash portrait matcher for draft ban/pick slots.
- Builds temporary hero portrait templates from OCR-readable names and portrait icons in the central hero gallery. This extends recognition beyond the bundled seed set when the hero gallery is visible.
- Includes a seed portrait-template set calibrated from user-provided Original Server screenshots.
- Shows a floating panel above MLBB. Drag by the title, collapse with **—**, close with **×**, and reopen from the companion app.
- The recommendations panel is scrollable to reduce obstruction.

## Draft behavior

During the visible draft phases:
- Reads phase labels such as **Fase Ban Pertama**, **Tim Lawan Memilih**, and **Timmu Memilih**.
- Scans the five top ban slots on each side.
- Scans the five player portrait regions on each side during pick phases.
- Shows only portrait candidates that pass a conservative visual-distance threshold and ambiguity-margin check.
- Uses detected enemy pick candidates to produce counter-pick suggestions; if none pass the threshold, it says the pick is not confidently identified.
- Does not treat hero names in the central selection gallery as already-selected heroes.
- Excludes already-recognized bans from the suggested ban shortlist.

## Important limitations

- Portrait matching is **beta**, not a trained ML model. It uses perceptual hashes and fixed screen regions calibrated to the supplied 1536×716 Original Server screenshots.
- The initial static template pack covers only a subset of heroes. When OCR can read a hero name in the central gallery, the app attempts to build a temporary portrait template from the icon above that name.
- Ban icons with overlays, alternate skins, visual effects, unusual aspect ratios, or different UI layouts may not match. Ambiguous matches are deliberately omitted.
- Player pick cards use splash-style portraits that can differ substantially from the gallery icon. Pick-slot recognition may therefore remain empty until a dedicated reference set or trained model is added.
- The current ban percentages and lane suggestions are a dated reference snapshot in the code, not a live opponent prediction or guaranteed current-patch meta.
- The app does not automate taps, bans, picks, or purchases. It only displays suggestions.

## Build APK

1. Open the repository's **Actions** tab.
2. Select **Build Android Companion APK**.
3. Open a successful run and download the `mlbb-draft-companion-debug` artifact.
4. Extract the ZIP and install `app-debug.apk` on Android.

The workflow runs when Android source files change on `main`.
