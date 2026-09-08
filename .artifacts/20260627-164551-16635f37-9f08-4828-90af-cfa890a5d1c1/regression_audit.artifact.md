# AURA Phase 2: Deep Regression Audit & Hidden Issue Discovery

This document details the findings from a deep audit of the Phase 2 implementation, identifying critical desyncs, data integrity risks, and UX weaknesses.

## 🔴 Critical Issues (Must Fix Immediately)

### 1. Equalizer: Non-Functional Interaction Layer
- **Issue**: `EqVerticalSlider` in `EqualizerDeck.kt` uses a static `Box` without any drag/gesture detection. The `onValueChange` callback is never triggered.
- **Impact**: The UI is a "fake" readout; user input has zero effect on the DSP engine.
- **Risk**: High desync between perceived state and actual audio processing.

### 2. Data Pipeline: Broken Folder Discovery
- **Issue**: `AuraPlayerViewModel.selectFolder` only updates the `selectedFolder` string. It does **not** populate `selectedFolderSongs` in the `PlayerUiState`.
- **Impact**: Opening a folder in the "FILES" tab results in an empty list.
- **Risk**: Data visibility failure.

### 3. Data Pipeline: Playlist Metadata Degradation
- **Issue**: `playlistRepository.getSongsForPlaylist` returns `SongEntity` which is mapped to `Track` in `ViewModel`. However, Phase 2 refactoring in `PlaybackEngine` heavily relies on `context: List<Track>` for queue management. If the initial mapping misses `albumId` or `codec`, artwork and technical readouts break.
- **Impact**: Missing album art in playlist detail views.

## 🟡 Hidden Bugs / Likely Future Failures

### 1. MediaSession: State Jitter during Fades
- **Discovery**: `PlaybackEngine` updates `MediaSession` state *before* and *after* fades. Rapid play/pause cycles can cause the system notification to show "Paused" while audio is still ramping down, or vice versa.
- **Risk**: Notification UI flickers or becomes unresponsive to rapid input.

### 2. Queue: Backlog Duplication
- **Discovery**: When `playTrack` is called with a context (backlog), if that same song is already in the `upNextQueue`, the engine doesn't explicitly deduplicate.
- **Risk**: The user might hear the same song twice in a row if they manually queued it and then played the playlist it belongs to.

### 3. Audio Focus: Persistent Resume
- **Discovery**: `AuraMediaService` handles focus loss by pausing, but the `AUDIOFOCUS_GAIN` logic is empty.
- **Risk**: Music doesn't resume after a short notification sound (ducking/transient loss), forcing manual user intervention.

## 🟢 Observations (Design Weaknesses)

### 1. Performance: Redundant Palette Extraction
- **Observation**: `AuraPlayerViewModel` triggers `ColorExtractor.getPaletteForTrack` inside a `collectLatest` block. If `currentProgSeconds` updates frequently (every 250ms), the palette might be re-calculated unnecessarily if not properly memoized.
- **Recommendation**: Move palette trigger to a dedicated `currentTrack` observer rather than the unified `playbackState` flow.

### 2. UX: Empty Queue State
- **Observation**: If both `upNext` and `backlog` are empty, `skipNext` fails silently.
- **Recommendation**: Show a "End of Sequence" HUD message or automatically return to the first song of the last known context.

---

## Audit Checklist for Implementation
- [ ] Implement `pointerInput` for `EqVerticalSlider`.
- [ ] Add `filter { it.parentFolder == name }` to `selectFolder`.
- [ ] Verify `Track` mapping in `PlaylistRepository`.
- [ ] Add `AUDIOFOCUS_GAIN` resume logic.
- [ ] Memoize color extraction in `AuraPlayerViewModel`.
