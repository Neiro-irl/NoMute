# NoMute

NoMute is a native Android music player for audio you keep on your device. It provides a local library, search, favorites, playlists, offline playback, and a compact player.

## Download and verify

Download the latest APK from [GitHub Releases](https://github.com/Neiro-irl/NoMute/releases/latest/download/NoMute.apk), or choose a version from the [full Releases list](https://github.com/Neiro-irl/NoMute/releases). Releases provide `NoMute.apk` and `NoMute.apk.sha256`.

After downloading both files into the same folder, verify the APK on Linux or macOS:

```bash
sha256sum --check NoMute.apk.sha256
```

On Windows, compare the SHA-256 value printed by this command with the value in the release checksum file:

```powershell
(Get-FileHash .\NoMute.apk -Algorithm SHA256).Hash
```

A matching hash confirms that the APK bytes match the checksum published with that release; it is not an independent security audit. NoMute supports Android 8.0 (API 26) and later. Android may ask you to allow APK installation from the source you chose.

## What the app does

- Imports audio selected by you and stores a private copy in NoMute, leaving the original file unchanged.
- Plays supported local audio offline and exposes playback controls through Android's media notification and session.
- Lets you search tracks, manage favorites and playlists, and remove NoMute's own copy from the device.
- Offers five color palettes. Generated covers use the selected palette; you can also choose a custom cover for a track.
- Supports MP3, M4A, AAC, FLAC, WAV, OGG/OGA, Opus, AMR, and 3GP when the device's Android decoder supports the file.
- Can create and restore a library backup ZIP only when you explicitly choose the backup or restore action.

NoMute does not upload or stream your imported music or selected cover images to a project server. Music and covers stay in the app's private storage on your device. Listening does not require an account or network connection. The manual update action opens the public Releases page in your browser; it does not send your music or artwork. A backup ZIP is written only to the location you select and is not uploaded by NoMute.

The backup includes imported audio copies, artwork, track metadata, favorites, and playlists. Restore checks the archive and shows its contents before you confirm replacing the current library. DRM-protected streams and playlist links are not downloaded or bypassed. Import only audio you own or are allowed to use.

## Version and license

This source snapshot is NoMute **1.0.78** (`versionCode` 78). The application source is licensed under **GNU GPL version 3 only (GPL-3.0-only)**; see [`LICENSE`](LICENSE). Under **Settings → Open licenses**, the app provides the GPL license and warranty notice. Its **Third-party licenses** page includes the full Apache-2.0 notice for AndroidX ExifInterface 1.4.2 at [`third_party_notices.txt`](app/src/main/res/raw/third_party_notices.txt). Third-party libraries retain their own licenses.

## Build and test from source

Requirements: JDK 21, Android SDK Platform 37, and Android Build Tools 37.0.0. The checked-in `gradle.properties` sets the application ID and version for this snapshot. From a clone of this repository, run:

```bash
bash ./gradlew --no-daemon :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. The [`Android verification` workflow](.github/workflows/android-apk.yml) runs tests, lint, and a debug build for pushes to `main`, pull requests targeting `main`, and manual verification runs. **It does not publish a GitHub Release.**

### Publishing the reviewed 1.0.78 APK

The [`Publish approved NoMute 1.0.78 release` workflow](.github/workflows/publish-approved-release.yml) is manual-only and never builds an APK or creates a tag or release. After the repository owner has reviewed and approved the exact release files, create a draft release for tag `v1.0.78` at the verified `main` commit and upload only the approved `NoMute.apk` and `NoMute.apk.sha256`. Before using the workflow, protect `v1.0.78` from tag updates/deletions and ensure no other writer changes any checked release state—tag ref, draft status/association, or assets—while it runs; GitHub does not provide an atomic lock for a draft release. Run it from `main` as the repository owner and check its owner-approval box; both the original actor and any rerun initiator must be the owner. Immediately before publishing, it rechecks the remote tag commit, source manifest and file hashes, draft identity/status, exact asset list, APK/checksum bytes, and GitHub asset digests. Only then does it make the existing draft public. The workflow stops without publishing when any mismatch is observed by these checks.

Do not put signing keys or passwords in source control. Removing NoMute deletes its private audio copies, artwork, playlists, and other local app data. Before uninstalling, export a ZIP backup and verify that the archive opens and passes the app's restore check.
