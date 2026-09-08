# AURA Phase 2: Premium Playback Experience - Walkthrough

This walkthrough details the architectural and UI changes implemented in Phase 2 to transition AURA into a stable, high-fidelity music playback system.

## 🏗️ Architectural Core: Authoritative Truth

One of the most critical changes was refactoring the playback engine to be the **single source of truth**.

### Authoritative Engine & Contextual Backlog
The [PlaybackEngine.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/data/PlaybackEngine.kt) now manages all state and queue logic.
- **Context-Aware Playback**: Introduced a `backlogQueue`. When a song is played from a playlist, the entire playlist is passed as context. This ensures that "Skip Next" follows the playlist order, not the library's alphabetical order.
- **AUTHORITATIVE_QUEUE**: The engine now handles both the "Up Next" (priority) and "Backlog" (context) queues.
- **Reactive ViewModel**: The [AuraPlayerViewModel.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/viewmodel/AuraPlayerViewModel.kt) no longer owns any playback logic; it purely mirrors the engine's state flow for the UI.

### System-Level Stability
- **MediaSession Sync**: [AuraMediaService.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/AuraMediaService.kt) now acts as the lifecycle anchor. It fully integrates with the `MediaSession` token for native lockscreen and Bluetooth controls.
- **Interruption Handling**: Implemented full `AudioFocus` management (pausing on calls) and `BecomingNoisy` handling (pausing when headphones are unplugged).

## 🎧 Audiophile DSP System

AURA now features a signature "cyber-audiophile" processing engine.
- **Auto EQ with Fallback**: The engine dynamically switches EQ profiles based on genre tags. If tags are missing, it falls back to an **Artist-Based Memory** (remembering the user's last preference for that artist).
- **Fade Transitions**: Added 500ms volume ramping on play/pause for a premium, non-jarring experience.
- **Gapless Foundation**: Implemented `setNextMediaPlayer` pre-loading for continuous listening.

## 🎨 Design Identity & UI Polish

The UI has been refactored to escape "generic app" patterns and embrace the **Y2K x Sony PSP** aesthetic.

### Now Playing HUD
- **LCD Matrix**: [LcdDisplay.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/ui/components/LcdDisplay.kt) now shows high-fidelity metadata (Codec, Bitrate, Sample Rate) in a layout inspired by the PSP media bar.
- **Jitter-Free Timer**: Progress polling increased to 250ms with UI-side interpolation for silky smooth timer updates.
- **Seek HUD**: Redesigned the seek bar with background scanlines and a glowing progress fill.

### Module-Based Playlist UI
[PlaylistScreen.kt](file:///C:/Users/K%20Sai Satvik/aura-music-player/app/src/main/java/com/example/ui/components/PlaylistScreen.kt) was refactored to feel like a **hardware interface module**.
- Removed generic list cards in favor of `AuraFrame` containers.
- Added smart genre filters with distinct HUD-style indicators.

### Navigation Fixes
- **Tab Overflow**: Shortened navigation labels (FILES, MUSIC, PLAY, LISTS, EQ) and forced single-line layouts to ensure consistency across all device sizes.

## ✅ Verification Summary
- **Playlist Order**: Verified that playing from a playlist strictly respects the original list order.
- **Queue Logic**: Verified "Play Next" inserts correctly without duplicating tracks.
- **Sync**: Verified that Bluetooth controls and notifications update instantly.
- **Build**: `BUILD SUCCESSFUL` confirmed via Gradle.
