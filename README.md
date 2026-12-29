# Patch Sync

Loads a bank of four patches onto a **Blackstar Beam Mini** over Bluetooth, from an Android phone, a PC or Mac, or an iPhone. A bank is a small text file. The Claude skill in here writes them: ask for "a Green Day bank" and it looks up the gear and makes the file.

Unofficial hobby project. Not made, approved or supported by Blackstar. It contains no Blackstar code. The control messages were worked out by studying the Beam app and firmware and testing on an amp. Use it at your own risk. The app and skill were written with Claude (AI).

| You have | Use |
|---|---|
| Android phone | The app, `PatchSync-1.4.apk` |
| Windows PC or Mac | The web page (`index.html`) in Chrome or Edge |
| iPhone or iPad | The same web page in the free Bluefy browser. Safari and Chrome on iPhone can't use Bluetooth from a web page |

Three banks to try: `beam-bank-green-day.json`, `beam-bank-oasis.json` and `beam-bank-sum-41.json`.

## Before you use it
- **Tested on one Beam Mini and one Android phone.** The web page has only been run against a simulated amp so far, and nobody has tried it on an iPhone or Mac. It has not been tried on a Beam Solo or any other amp, and only looks for a Beam Mini. An amp firmware update could break it.
- Loading a bank **replaces slots 1 to 4**. Slot 5 is left alone. The app saves what was there first, and "Undo last load" puts it back.
- "Back up amp and share" keeps your own copy. Do that first.
- Patches that use a NAM capture can't be copied or restored. The app refuses to overwrite one.
- Settings above 10 are refused. Sending one crashed the test amp, which then needed restarting.

## Web page
Open it, open a bank file, press **Load onto amp** and choose BEAM MINI BLE. Close the Beam app first. Banks stay in your browser and nothing is uploaded. On an iPhone the page has to be opened from a web address, not a saved file.

## Install the Android app
1. Needs Android 12 or later. Download `PatchSync-1.4.apk` and open it. Android will warn you because it isn't from the Play Store.
2. Fully close the Beam app. The amp only takes one connection at a time.
3. Download a bank, open Patch Sync, tap **Load onto amp**.
4. Reopen the Beam app if you use the Beam Control pedal.

**Permissions:** Nearby devices, to reach the amp. "All files access" is optional: it lets the app pick up bank files from Downloads by itself. Without it, use Open file or share the file to Patch Sync. The app has no internet permission.

**If it won't connect:** turn the amp off and on, check the Beam app is closed, and try again. "Share log" under Tools shows what happened. It includes your phone model.

## Add the skill to Claude
Add `patch-sync-bank.skill` in Claude's skills settings. Code execution must be on. Then ask for a bank by band, song or player, and say which guitar you have. Claude can't hear the result, so treat every bank as a starting point.

## Build it yourself
The source is in `patch-sync-code.zip`: the Android app in `app`, the skill in `skill`. The web page is just `index.html`. `build.sh` needs a JDK, plus `aapt2`, `r8.jar`, `apksig.jar` and `android.jar` (API 34) in a `tools` folder next to `app`. It makes its own signing key, so your build won't install over this one without uninstalling first.

Band names are only used to describe the sounds. No connection with any artist.
