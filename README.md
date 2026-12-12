# AudioForge (Android)

Standalone Android application built with Kotlin, Jetpack Compose (Material 3), `yt-dlp`, and `FFmpeg` to extract audio directly on your Android device.

## Features
- **Local Extraction:** Runs `yt-dlp` and `FFmpeg` on-deviceâ€”no PC, Termux, or external server required.
- **Formats & Bitrates:** Supports MP3 (128, 192, 320 kbps), M4A, and WAV.
- **Scoped Storage:** Saves files directly to `Downloads/Audio` via Android `MediaStore`.
- **Built-in Library:** Play, pause, share, or delete extracted audio files inside the app.

## Building APKs Without Android Studio (GitHub Actions)
1. Create a new GitHub repository and push all project files to `main` (or `master`).
2. Open the **Actions** tab in your GitHub repository.
3. Select **Build AudioForge APKs** and wait for the build to complete (or trigger manually via **Run workflow**).
4. Download the split APK artifacts from the workflow summary:
   - `AudioForge-arm64-v8a` (physical Android phones/tablets)
   - `AudioForge-x86_64` (Android emulators / x86 devices)
5. *(Optional)* Push a tag such as `git tag v1.0.0 && git push origin v1.0.0` to automatically attach the APKs to a GitHub Release.

## Installation on Android
1. Extract the downloaded ZIP artifact to get the `.apk` file.
2. Open the `.apk` on your Android device and allow **Install unknown apps** if prompted.
3. Launch **AudioForge**, paste a YouTube URL you are authorized to download, pick a format, and tap **Extract Audio**.

## Version & Changelog
- **v1.0.6** (ersionCode 7): Added splash screen with launcher icon and updated UI tokens to a light green and white theme.
- **v1.0.5** (ersionCode 6): Added incoming video URL sharing (ACTION_SEND) into the Extract screen and added search + format filter chips (All, MP3, M4A, WAV) in the Audio Library.
- **v1.0.4** (ersionCode 5): Fixed YoutubeDL/FFmpeg initialization across extraction and yt-dlp updates, updated to a deeper full-fill emerald launcher icon, and added scrubber/time controls to the audio player.
- **v1.0.3** (ersionCode 4): Full light-theme UI (#F8FAFC background, #059669 emerald accent), Media3 ExoPlayer playback, WorkManager extraction, runtime yt-dlp updates, and gh CLI release publishing.
- **v1.0.2** (ersionCode 3): Added complete Media3 AudioPlayerManager, fixed LibraryScreen playback state binding, and refined light theme surfaces.
- **v1.0.1** (`versionCode 2`): Added adaptive and legacy launcher icons (`AudioForge` dark navy + emerald waveform), runtime `yt-dlp` updates, and a manual **Update yt-dlp Engine** control in **Settings**.
- **v1.0.0** (`versionCode 1`): Initial standalone Android release with Jetpack Compose (Material 3), MP3/M4A/WAV extraction, `MediaStore` storage under `Downloads/Audio`, built-in library playback, and split `arm64-v8a` / `x86_64` GitHub Actions builds.