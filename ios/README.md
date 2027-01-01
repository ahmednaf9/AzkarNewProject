# Azkar Muslim — iOS

Independent iOS port based on the approved Android Project 91 baseline.

## Implemented in this initial port
- SwiftUI app shell with Arabic right-to-left layout and the green/gold theme.
- Written dhikr list, add/edit/delete, favorites, individual counters and automatic counter restart.
- User-created photo categories, multi-select photo import, photo display and counters.
- Local JSON persistence for the library and imported image files.
- Undo/redo for library and category edits.
- Complete JSON backup containing the library plus photo bytes, and restore.

## Current parity gaps
This is an early port, not yet a verified feature-for-feature clone. Photo target editing, photo favorites, full-screen gesture behavior, import-from-folder behavior, and visual comparison against every Android screen still need implementation and testing. The Android ZIP backup format is not yet interoperable with this iOS backup format.

## Build
Open `AzkarMuslim.xcodeproj` in Xcode on macOS, select the `AzkarMuslim` scheme, and run on an iPhone simulator. GitHub Actions also attempts a simulator build on pushes to `ios-project91`.

A macOS/Xcode environment is required. No physical iPhone is required for the initial simulator build. This branch does not yet contain an App Store-signed IPA or TestFlight release.
