# Azkar Muslim — iOS port

This folder is the independent iOS implementation track for the Android app's approved Project 91 baseline.

- Android source remains unchanged on its existing branches.
- Baseline inspected: `feature/project91-signed-release`.
- Android implementation currently uses Kotlin + Jetpack Compose, with Arabic RTL UI, green/gold palette, written and photo dhikr, user-created photo categories, favorites, counters, undo/redo, and ZIP backup/restore.
- iOS implementation target: Swift + SwiftUI, preserving the visible design, Arabic content, screen order, and user-facing behavior.

## Current status

This is the initial source scaffold only. It is not yet a complete Xcode app project and is not ready to build, distribute, or submit to App Store. Next work is to map the Android screens and persistence/backup behavior, then add the Xcode project and implement each feature with parity tests.

## Build requirements

A macOS environment with Xcode is required to build and sign an iOS app. A physical iPhone is not required for the initial simulator build, but real-device testing is still recommended before release.
