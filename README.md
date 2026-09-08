# AURA 🎧

### A retro-inspired, offline-first Android music player built for people who actually own their music.

AURA is a local music player for Android designed around a simple idea:

> **Your music library should belong to you.**

Instead of centering the experience around streaming services, recommendations, subscriptions, or accounts, AURA focuses on the music already stored on your device — with a UI inspired by the physical music players and audio hardware that made listening to music feel personal.

Built with **Kotlin, Jetpack Compose, Media3, Room, and Android's MediaStore API**, AURA combines a modern Android architecture with a deliberately nostalgic visual identity inspired by **Sony Walkman, PSP, Winamp, and early-2000s audio hardware**.

---

## ✨ Why AURA?

Most modern music applications are designed around streaming.

AURA takes the opposite approach.

It is designed for people who:

* Own their music files
* Listen to FLAC and other lossless formats
* Maintain carefully organized local libraries
* Want control over their music without a subscription
* Prefer album-oriented listening
* Care about the visual experience of a music player
* Want their library to remain available offline

AURA treats a music library as something worth exploring rather than simply a list of tracks.

---

# 🎵 Features

## 📂 Local Music Library

AURA discovers music stored directly on the Android device using the **MediaStore API**.

Supported formats include:

* FLAC
* MP3
* AAC
* WAV
* OGG

Music metadata is processed and organized into a structured local library.

---

## 💿 Album & Artist Browsing

Navigate your collection through:

* Albums
* Artists
* Tracks
* Folders
* Playlists
* Queue

Album-oriented navigation is intentionally prioritized over the typical streaming-service approach of treating every song as an isolated item.

---

## 🎨 Dynamic Album Artwork

Album artwork is extracted from local media and displayed throughout the application.

AURA also uses artwork to influence parts of the visual experience, allowing the player interface to feel connected to the music currently being played.

---

## 🎚️ Audio Player

The playback system is built around **Android Media3**.

The player architecture supports core playback functionality including:

* Play / pause
* Previous / next
* Seek
* Queue management
* Shuffle
* Repeat
* Background playback
* Media session integration
* Persistent playback state

---

## 🎛️ Equalizer Experience

AURA includes a dedicated equalizer-oriented interface designed to make audio controls feel like part of the physical listening experience rather than another settings screen.

The project explores how traditional audio hardware interfaces can be translated into a modern touch interface.

---

## 📋 Playlists

Create and manage playlists from your local music library.

Playlist functionality is designed around local ownership rather than cloud synchronization.

---

## 📁 Folder-Based Browsing

For users who organize their music manually, AURA provides folder-oriented navigation alongside album and artist views.

This allows the application to work with the way users actually structure their personal music collections.

---

## 🔄 Persistent Playback State

AURA maintains important playback information so that the listening experience can survive application lifecycle changes.

The project includes dedicated playback-state and playback-engine components to separate playback logic from the UI.

---

## 🧩 Home Screen Widget

AURA includes an Android lock-screen and notification media widget for interacting with playback without opening the application.

---

# 🖥️ Design Philosophy

AURA deliberately avoids trying to look like Spotify, YouTube Music, or another modern streaming application.

Its visual language is inspired by:

**Sony Walkman** | **Sony PSP** | **Winamp** | **MiniDisc players** | **Early-2000s media players** | **Hi-Fi equipment**

The goal is to make a digital music player feel like a piece of **audio hardware**.

The interface therefore uses concepts such as:

* Deck-like playback controls
* LCD-inspired displays
* Album-art-focused layouts
* Equalizer interfaces
* CRT-inspired visual elements
* Retro-futuristic typography and styling
* Physical-media-inspired interaction patterns

The design philosophy can be summarized as:

> **Modern software. Old-school relationship with music.**

---

# 🏗️ Architecture

AURA is built using a layered Android architecture intended to keep playback, data, and UI responsibilities separated.

```text
┌─────────────────────────────┐
│            UI               │
│      Jetpack Compose        │
├─────────────────────────────┤
│        ViewModels           │
│   State & UI Coordination   │
├─────────────────────────────┤
│        Repositories         │
│ Library / Playlist / EQ     │
├─────────────────────────────┤
│       Data Layer            │
│       Room Database         │
├─────────────────────────────┤
│      Playback Layer         │
│ PlaybackEngine / Media3     │
├─────────────────────────────┤
│      Android Platform       │
│ MediaStore / MediaSession   │
└─────────────────────────────┘
```

Key components include:

### `PlaybackEngine`

Responsible for coordinating the underlying audio playback system and keeping playback logic separate from UI components.

### `PlaybackController`

Provides a higher-level interface for controlling playback from different parts of the application.

### `LibraryRepository`

Handles interaction with the user's local music library.

### `PlaylistRepository`

Handles playlist-related operations and persistence.

### `EqualizerRepository`

Provides the data/control layer for the equalizer experience.

### `Room`

Used for local persistence of application data and cached metadata.

### `MediaStore`

Used to discover music already stored on the Android device.

---

# 🛠️ Tech Stack

| Technology               | Purpose                      |
| ------------------------ | ---------------------------- |
| **Kotlin**               | Primary programming language |
| **Jetpack Compose**      | Declarative UI               |
| **Material 3**           | Android UI foundation        |
| **Media3 / ExoPlayer**   | Audio playback               |
| **Room**                 | Local database               |
| **MediaStore API**       | Local music discovery        |
| **Coil**                 | Album artwork loading        |
| **Android MediaSession** | System playback integration  |
| **Gradle / Kotlin DSL**  | Build system                 |

---

# 🚀 Getting Started

## Requirements

You will need:

* Android Studio
* Android SDK
* JDK
* An Android device or emulator

A physical Android device is recommended because AURA is primarily designed around accessing a device's local music library.

---

## Clone the repository

```bash
git clone https://github.com/SatvikLabs/aura-music-player.git
cd aura-music-player
```

Open the project in **Android Studio** and allow Gradle to finish syncing.

Then connect an Android device or start an emulator and run the application.

---

# 🎧 Using AURA

After installation, grant the application the required permissions to access local media.

AURA will scan the device's music library and organize discovered media into its library.

From there you can:

1. Browse your music
2. Open albums or artists
3. Play tracks
4. Build queues
5. Create playlists
6. Browse folders
7. Control playback from the player interface
8. Use the home-screen playback widget

---

# 🧠 Engineering Challenges

AURA was not built simply as a UI exercise.

Some of the more interesting engineering problems involved:

### Playback State

Keeping playback state consistent between:

* Compose UI
* ViewModels
* Media3
* MediaSession
* Background playback
* Android lifecycle events

required separating playback responsibilities from the UI.

### Local Library Management

Unlike a streaming service, the application has to discover and interpret whatever music the user already has on their device.

This means dealing with:

* MediaStore queries
* Missing metadata
* Album artwork
* Different file formats
* Folder structures
* Duplicate tracks
* Library refreshes

### Persistent Application State

The application needs to remember relevant information even when the UI is recreated or the process lifecycle changes.

Room is used to provide persistent local storage for this layer.

### Designing Hardware-Inspired Interfaces

AURA also explores a less conventional Android design problem:

**How do you make a touch-screen music player feel like a physical music device?**

This led to interfaces inspired by LCD displays, decks, equalizers, album artwork systems, and retro audio hardware.

---

# 🧪 Project Status

AURA is an **independent personal project** and an ongoing exploration of Android development, audio software, UI engineering, and digital music ownership.

The core application architecture and major playback/library systems have been implemented, while some features and interactions may continue to evolve.

---

# 🗺️ Future Development

Potential areas for future development include:

* Improved gapless playback
* Crossfade improvements
* More advanced equalizer functionality
* Better playlist management
* Additional audio visualizations
* Improved metadata editing
* More sophisticated album-art generation
* Expanded widget functionality
* Performance optimization for very large libraries
* More robust playback-state persistence
* Additional accessibility improvements

---

# 🎯 What I Learned Building AURA

AURA started as an Android music-player project but became an exercise in understanding how a relatively complex application is structured.

Through the project, I worked with:

* Kotlin
* Jetpack Compose
* Android application architecture
* ViewModels
* Repository patterns
* Room databases
* MediaStore
* Media3
* MediaSession
* Background services
* Android widgets
* State management
* UI architecture
* Audio playback
* Local-first application design

More importantly, the project taught me that building an application is not just about making individual features work.

The difficult part is making all of those systems **work together without the application becoming impossible to maintain.**

---

# 👨‍💻 Author

**Sai Satvik**

Built as an independent Android project.

GitHub: [@SatvikLabs](https://github.com/SatvikLabs)

---

<p align="center">
  <b>AURA</b><br>
  <i>Your music. Your library. Your device.</i>
</p>
