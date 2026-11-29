# MLBB Draft Intelligence

Android companion and PWA prototype for Mobile Legends: Bang Bang. The project is scoped to **Original Server**.

## Repository contents

- `android-companion/`: Android app that requests Android MediaProjection consent and runs local on-device OCR with Google ML Kit.
- `pwa/`: mobile-friendly draft-board prototype with a small illustrative hero ruleset.
- `.github/workflows/android-apk.yml`: GitHub Actions workflow to compile a debug APK and upload it as an artifact.

## Build the APK

1. Open the repository's **Actions** tab.
2. Select **Build Android Companion APK**.
3. Open a successful run and download the `mlbb-draft-companion-debug` artifact.
4. Extract the ZIP on your Android phone and install `app-debug.apk`.

The workflow also runs when Android source files change on `main`.

## Android capture behavior

The app asks the user to approve Android screen capture for each session. A foreground notification remains visible while capture is active. OCR runs locally on the device; captured frames are not uploaded by this prototype. Stop capture from the app or Android's active screen-sharing controls.

## Current MVP limitations

- OCR currently extracts visible text and shows a short sample in the ongoing notification. It does **not yet reliably identify hero portraits or distinguish pick slots from ban slots**.
- The PWA includes a small example roster and heuristic draft suggestions. Its scores are illustrative rules, not validated win rates, live meta statistics, or guaranteed counters.
- Full hero roster, current item catalog, lane/role data, draft-order logic, enemy-pick prediction, and item/emblem/spell recommendations still need to be researched, implemented, and tested against the current Original Server patch.
- No floating overlay over MLBB is included yet.

This repository is an early prototype, not a finished competitive draft assistant.
