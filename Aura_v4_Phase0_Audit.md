# AURA v4 — Phase 0: UI Audit & Root Cause Analysis

## Executive Summary
This audit addresses the visual regressions and inconsistencies that have degraded AURA's "premium industrial hardware" aesthetic. The current UI feels like a collection of standard Compose widgets rather than a cohesive, mechanically engineered physical device. 

After reviewing the core layout components (`LcdDisplay`, `AuraNowPlayingTab`, `AlbumArtDeck`, `DiscographyScreen`, `MainActivity`), I have identified over 20 specific visual inconsistencies across Layout, Typography, Spacing, and Color.

---

## 1. Layout & Proportions (Structural Flaws)
1. **LcdDisplay Proportions**: The `RIGHT INFO HUD` uses a fixed `height(44.dp)` but is nested in a Row alongside a fluid 38.sp Timer. This causes the right HUD to float awkwardly at the bottom.
2. **Text Clipping**: The fixed `44.dp` HUD height causes the 13.sp Title and 9.sp Artist text to clip on devices with scaled-up display/font settings, as they cannot expand vertically.
3. **Transport Button Imbalance**: The central Play/Pause button is a massive `60.dp` circle but contains a tiny `24.dp` icon. Meanwhile, the secondary Prev/Next buttons are smaller (`48.dp`) but contain larger icons (`32.dp`). This completely breaks the visual hierarchy.
4. **System Nav Bar Immersion**: `MainActivity` applies `systemBarsPadding()` to the entire root Column. This pushes the app's dark NavigationBar up, leaving the OS system navigation bar (often bright white) visible at the bottom, breaking the edge-to-edge hardware illusion.
5. **AlbumArtDeck Split Weighting**: The Deck uses `weight(0.32f)` for text and `weight(0.68f)` for the Cassette. Because the Row has `Arrangement.SpaceBetween` (which is nullified by weights) and no explicit spacing between the weights, the text and cassette risk colliding on narrow screens.
6. **Adaptive Grid Sprawling**: `DiscographyScreen` uses `GridCells.Adaptive(minSize = 140.dp)`. On wide screens, this causes album cards to stretch uncontrollably, breaking the rigid, precise mechanical look. 
7. **Artist Row Density**: Artist rows have `.padding(14.dp)` but only contain tiny 12.sp and 8.sp text. The rows feel artificially inflated and empty, lacking the dense "audio matrix" feel.
8. **Seek Bar Scrubber Flaw**: The glowing needle scrubber is drawn over a simple `drawRect` gradient. It feels like a software slider rather than an illuminated mechanical track.

## 2. Typography & Hierarchy (Information Imbalance)
9. **LcdDisplay Bitrate Dominance**: The "1411 kbps // DIRECT FLAC" text is 11.sp and Bold, making it visually heavier than the actual song title (13.sp) and artist (9.sp). Technical metadata is overpowering primary content.
10. **Inconsistent Component Fonts**: Loop/Shuffle toggles use 10.sp text, while `AccessoryToggle` uses 7.sp and 9.sp. The typography scale is highly fragmented across sibling components.
11. **Lyrics HUD Subordination**: Active lyrics are 12.sp, making them smaller than the song title. In a dedicated Lyrics HUD, the lyrics should be the primary focal point, not secondary text.
12. **AlbumArtDeck Placeholder Text**: The "AURA" fallback text for missing album art is 9.sp inside a 54.dp box, leaving massive empty space.
13. **Elapsed/Total Row Disconnect**: The Seek bar text row uses 11.sp for timestamps and 9.sp for the center label, but the colors clash (neon vs dim white), destroying the horizontal alignment.

## 3. Spacing & Alignment (Breathing Room)
14. **Double Padding Squeeze**: `AuraNowPlayingTab` wraps everything in 16.dp padding, but `LcdDisplay` and `AuraFrame` enforce their own internal 10.dp and 12.dp paddings. This double-padding chokes the UI and wastes screen real estate.
15. **Analyzer Canvas Edges**: The EQ Canvas in `LcdDisplay` has no internal padding. Grid lines touch the exact pixel edge of the neon border, feeling like a software chart rather than an inset hardware screen.
16. **AccessoryToggle Cramping**: 6.dp padding on a button with two lines of text (7.sp and 9.sp) results in vertical cramping.
17. **LCD Glass Margins**: The inner LCD Glass column in `LcdDisplay` has equal 10.dp padding on all sides, but the top row feels too close to the bezel compared to the bottom analyzer block.

## 4. Color, Contrast & Skeuomorphism (The Hardware Feel)
18. **Status Indicator Glare**: The "PLAYING / HI-GAIN" chips use solid, bright `neonAccent` backgrounds. These giant blocks of solid color draw the eye away from the critical timer and song info. They should be dark with illuminated text.
19. **Play Button Paint**: The active Play button uses a solid `secondaryAccent` (Red) background. It looks like a flat Material FAB. It should look like a dark physical button with an inset backlit LED.
20. **Unfinished Scrollbar**: The `AlphabetScroller` is just floating text on the side of the screen. Without a track, bezel, or hardware styling, it looks like a debug overlay.
21. **Cassette Tape Contrast**: The cassette tape uses `Color(0xFF1C1C24)` for the shell against a `darkBackground`. On OLED screens, this often muddies together. It needs a stronger bevel/highlight to look 3D.
22. **Component Separation**: The backgrounds of `AuraFrame` components are often the exact same color as the main screen background, making them look like floating borders rather than distinct hardware modules mounted on a chassis.

---

## Root Cause Summary
The degradation of the UI stems from three main architectural habits:
1. **Relying on software primitives** (e.g., solid background colors, standard padding, adaptive grids) instead of building custom physical constraints (e.g., fixed columns, gradient bevels, inner shadows).
2. **Hardcoding heights** (e.g., `height(44.dp)`) without accounting for varying font scales.
3. **Typography inflation**, where every new feature was given `Bold` or a larger `sp` size to make it visible, eventually destroying the baseline hierarchy.
