# Phase 2 Regression Fixes Implementation Plan

This plan addresses the regressions identified in Phase 2, focusing on restoring Equalizer functionality, Folder music loading, Playlist artwork, and the Dynamic Color system.

## User Review Required

- **EQ Slider Interaction**: I will implement a custom drag-and-drop logic for the vertical sliders since standard Material 3 sliders don't fit the vertical Y2K aesthetic well.
- **Folder Filtering**: I will ensure the MediaStore query specifically targets the `parentFolder` property established in Phase 1.

## Proposed Changes

### [Equalizer & DSP]
Fix real-time audio processing and UI responsiveness.

#### [PlaybackEngine.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/data/PlaybackEngine.kt)
- Ensure `equalizer` is correctly released and re-initialized when `mediaPlayer` session ID changes.
- Fix `setEqSlider` to correctly map UI indices to hardware bands.
- Ensure `applySlidersToEqualizer` is called whenever a new track starts.

#### [EqualizerDeck.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/ui/components/EqualizerDeck.kt)
- Update `EqVerticalSlider` to use `pointerInput` with `detectDragGestures` for real-time responsiveness.
- Link the `onValueChange` callback correctly to the engine.

---

### [Data & Loading]
Fix folder-based song filtering and playlist metadata.

#### [AuraPlayerViewModel.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/viewmodel/AuraPlayerViewModel.kt)
- Fix `selectFolder` to update `selectedFolderSongs` in the UI state by filtering `tracksList`.
- Ensure `playlistSongs` are properly loaded with full metadata (including `albumId` for art resolution).

---

### [UI & Aesthetic]
Restore dynamic colors and album art binding.

#### [ColorExtractor.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/util/ColorExtractor.kt)
- Debug `getPaletteForTrack` to ensure it resolves the correct URIs and cache files for art extraction.

#### [PlaylistScreen.kt](file:///C:/Users/K%20Sai%20Satvik/aura-music-player/app/src/main/java/com/example/ui/components/PlaylistScreen.kt)
- Ensure the track rows in the playlist detail view correctly resolve and display album art.

## Verification Plan

### Automated Tests
- `./gradlew compileDebugKotlin`
- `./gradlew assembleDebug`

### Manual Verification
1.  **EQ Responsiveness**: Open EQ tab, play music, move sliders and verify immediate change in audio frequency (e.g., Bass Boost).
2.  **Folder Loading**: Navigate to "FILES" tab, open a folder, and verify only songs from that folder are listed.
3.  **Playlist Art**: Open a playlist and verify every song has its corresponding album art thumbnail.
4.  **Dynamic Colors**: Play songs from different albums and verify the background glow and neon accents update to match the cover art.
