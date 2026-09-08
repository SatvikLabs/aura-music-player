# Phase 2 Regression Fixes Tasks

- [ ] Fix Equalizer (Non-functional)
	- [ ] Restore EQ slider interactivity in `EqualizerDeck.kt`
	- [ ] Fix real-time engine updates in `PlaybackEngine.kt`
	- [ ] Ensure bidirectional state sync between UI and Engine
- [ ] Fix Folder Song Loading
	- [ ] Fix `selectFolder` logic in `AuraPlayerViewModel.kt`
	- [ ] Ensure `selectedFolderSongs` updates reactively
- [ ] Fix Playlist Album Art
	- [ ] Verify metadata flow for playlist items
	- [ ] Fix artwork binding in `PlaylistScreen.kt`
- [ ] Restore Dynamic Color System
	- [ ] Fix artwork resolution in `ColorExtractor.kt`
	- [ ] Ensure track changes trigger color updates reliably
- [ ] Final Build & Verification
	- [ ] Verify EQ slider audio impact
	- [ ] Verify folder-specific track lists
	- [ ] Verify playlist thumbnails
	- [ ] Verify color transitions
