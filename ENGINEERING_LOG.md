# AURA Engineering Log

Living log for implementation and verification work. Each completed task should append an entry with the required review fields so future agents can inherit the project without reconstructing context.

## 2026-06-28 - Context Inheritance And Initial Risk Triage

### What changed
- Established `C:\Users\K Sai Satvik\aura-music-player` as the canonical active Android Studio project folder.
- Read the attached ChatGPT review and AURA inheritance brief.
- Inspected the visible Claude review/coordinator window.
- Confirmed there was no existing engineering log, and created this file.

### Why it changed
- The project is being reviewed by multiple AI agents, so Codex needs a durable project-local handoff record.
- The inherited guidance requires stabilization-first engineering, evidence-based fixes, and log updates after each completed task.

### Files modified
- `ENGINEERING_LOG.md`

### Regression risks
- None. This task only added documentation and did not alter app code, Gradle config, resources, database schema, or runtime behavior.

### Tests performed
- Read the two attached context briefs supplied in Codex.
- Confirmed the active project identity from prior Android Studio/window inspection and targeted source reads.
- Read key source files for initial triage:
  - `app/src/main/java/com/example/data/PlaybackEngine.kt`
  - `app/src/main/java/com/example/viewmodel/AuraPlayerViewModel.kt`

### Remaining issues
- Critical confirmed audit items still need implementation or verification:
  - Repeat mode is still represented by a Boolean `isRepeat`; this cannot distinguish Off, Repeat One, and Repeat All.
  - Custom EQ preset loading appears suspicious: `loadCustomPreset()` passes only the preset name into `selectEqPreset()`, while `PlaybackEngine.getSlidersForPreset()` only knows built-in presets.
  - Coroutine collector leaks are likely in playlist/folder drilldowns where new `collect` jobs are launched without cancelling earlier jobs.
  - `PlaybackEngine.updateTrackArt()` performs bitmap decode and content resolver IO synchronously on the engine's main-thread scope path.
  - `scanDeviceTracks()` still uses deprecated `MediaStore.Audio.Media.DATA`.
  - Seek bar drag support, queue button wiring, and preamp slider effect still need targeted verification.

### Newly discovered issues
- `PlaybackEngine.playTrack()` and `playTrackInternal()` hold `playbackLock` and call `playTrackReal()`, which also enters `synchronized(playbackLock)`. Kotlin/JVM monitors are reentrant, so this is not an immediate deadlock, but it makes playback command flow harder to reason about.
- `prepareNextTrack()` currently preloads the next backlog item using modulo wrap regardless of repeat/shuffle/end-of-queue semantics. This matches the inherited audit concern that gapless preparation may not respect repeat mode.
- Android Studio/Claude context indicates the current live review focus is playback threading, specifically what thread `playTrack` runs on.

### Technical debt created or removed
- Created documentation debt intentionally: this log now needs to be updated after every completed task.
- No code debt removed yet.

## 2026-06-28 - Custom EQ Preset Load Investigation

### What changed
- Investigated the confirmed audit claim that custom EQ presets appear to load but do not apply their saved band values.
- No app code was changed.

### Why it changed
- The inherited ChatGPT/Claude audit identified custom EQ as a high-confidence correctness issue where the UI can imply success while the DSP engine silently applies neutral sliders.

### Files modified
- `ENGINEERING_LOG.md`

### Regression risks
- None from this investigation. Runtime behavior is unchanged.

### Tests performed
- Searched EQ preset references across `app/src/main/java`.
- Read:
  - `app/src/main/java/com/example/ui/components/EqualizerDeck.kt`
  - `app/src/main/java/com/example/viewmodel/AuraPlayerViewModel.kt`
  - `app/src/main/java/com/example/data/PlaybackEngine.kt`
  - `app/src/main/java/com/example/data/EqualizerRepository.kt`

### Remaining issues
- Custom preset loading is confirmed broken:
  - `EqualizerDeck` correctly passes the full `CustomEqPreset` to `onLoadCustomPreset`.
  - `AuraPlayerViewModel.loadCustomPreset(preset)` discards the stored band values and calls `playbackEngine.selectEqPreset(preset.name)`.
  - `PlaybackEngine.selectEqPreset(name)` calls `getSlidersForPreset(name)`.
  - `getSlidersForPreset(name)` only knows factory presets and returns neutral sliders for unknown names.
- Recommended fix: add an engine path that accepts explicit slider values, then have `loadCustomPreset()` pass the custom preset's saved bands into that path.

### Newly discovered issues
- The factory preset list in `EqualizerDeck` includes `Studio`, `Warm`, and `Bass Boost`, but `PlaybackEngine.getSlidersForPreset()` does not define those names. Selecting them also falls back to neutral.
- The preamp slider at index `0` updates UI state but is not applied in `setEqSlider()` or `applySlidersToEqualizer()`.

### Technical debt created or removed
- No code debt removed yet.
- Investigation reduced uncertainty around the EQ subsystem and identified a small, contained first implementation target.
