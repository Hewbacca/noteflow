# NoteFlow v1.0

Native Android sight-reading generator built with Kotlin, Jetpack Compose, Material 3, Hilt, KSP, and Navigation Compose.

## Features
- **4-Stage Algorithmic Music Engine:** `HarmonyGenerator`, `RhythmGenerator`, `MelodyGenerator`, `MusicXmlBuilder`, and `MusicGeneratorEngine` supporting Levels 1–8, configurable measure counts, multi-select randomized key signatures and time signatures (`4/4`, `3/4`, `2/4`, `6/8`), and clefs (Treble, Bass, Grand Staff).
- **Offline Sheet Music Rendering:** OpenSheetMusicDisplay (OSMD) inside a local `WebView` (`WebViewAssetLoader`) with playback cursor sync and Disappearing Measures mode.
- **Zero-Dependency Audio & Playback:** `AudioTrack` PCM synthesizer (`SynthesizerEngine`) and coroutine tempo clock (`ScorePlaybackEngine`) with count-in and metronome.

## Tech Stack
- AGP 8.7.3, Kotlin 2.0.21, KSP, Hilt, Jetpack Compose (Material 3), Navigation Compose
- `compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`, JDK 17

## Running Tests
```bash
./gradlew testDebugUnitTest
```
