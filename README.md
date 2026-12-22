# Earth Explorer

Native Android application transforming **MapCrunch** into a polished AMOLED Street View exploration experience, complete with an OpenAI-compatible AI Location Guide.

## Features
- **Immersive Exploration**: Full-bleed MapCrunch Street View in a hardened, lifecycle-aware WebView with AMOLED glass floating controls (`Random`, `Back`, `Refresh`, `Favorite`, `Fullscreen`).
- **AI Location Guide (OpenAI-Compatible API)**: Supports **NVIDIA NIM**, **OpenAI**, **OpenRouter**, **Groq**, and custom HTTPS `/v1/chat/completions` endpoints. Explains geography, culture, surroundings, and real extracted metadata (coordinates, capture date/copyright when shown on page, POV, View of the Day) with follow-up Q&A.
- **Discovery Sheet**: Searchable country discovery across 83 MapCrunch countries, Urban/Indoor/Stealth mode toggles, and quick carousels for favorites and recent visits.
- **Favorites & History**: Local DataStore persistence with search, deduplication, and grouped timestamps.
- **Settings & Privacy**: AMOLED theme toggle, landscape preference, start fullscreen, keep screen awake, haptic/sound feedback, local-only storage, and no analytics or unrestricted JS bridges.
- **R8 Optimization**: `isMinifyEnabled = true` and `isShrinkResources = true` (release APK ~2.2 MB).

## Stack
- Kotlin `2.2.20` · Jetpack Compose (BOM `2025.10.01`) · Material 3
- MVVM · Coroutines & `StateFlow` · Navigation Compose · DataStore Preferences
- Minimum SDK `26` · Compile/Target SDK `36` · AGP `8.13.2` · Gradle `8.14.3`

## Build
```bash
./gradlew assembleRelease
```
Or open the project in Android Studio and run directly on a device or emulator with internet access.
