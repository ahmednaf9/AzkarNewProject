# Azkar Muslim — iOS

Independent iOS port based on the approved Android Project 91 baseline.

## Implemented
- SwiftUI app shell with Arabic right-to-left layout and the green/gold theme.
- Written dhikr list, add/edit/delete, favorites, individual counters and automatic counter restart.
- User-created photo categories, multi-select photo import, photo display and counters.
- Photo favorites and per-photo counter target editing.
- Local JSON persistence for the library and imported image files.
- Undo/redo for library and category edits.
- Portable JSON backup embeds imported photo bytes and restores them with the library.

## Remaining parity work
This is still an early port, not a verified feature-for-feature clone. Full-screen gesture behavior, import-from-folder behavior, bulk photo operations, photo ordering/moving, and visual comparison against every Android screen still need implementation and testing. The iOS portable JSON backup is not yet interoperable with the Android ZIP backup format.

## Build
Open `AzkarMuslim.xcodeproj` in Xcode on macOS, select the `AzkarMuslim` scheme, and run on an iPhone simulator. GitHub Actions builds both the iOS Simulator app and an unsigned physical-device app on pushes to `ios-project91`.

A macOS/Xcode environment is required. No physical iPhone is required for build validation. GitHub Actions also packages the device build as `AzkarMuslim-iOS-Unsigned.ipa` for the later signing step. This IPA is **unsigned**: packaging it does not make it installable on an iPhone. This branch does not yet contain an Apple-signed IPA or TestFlight release.
