package com.example.data

data class Track(
    val id: Int,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val sampleRate: String,
    val bitDepth: String,
    val bitrate: String,
    val fileSize: String,
    val genre: String,
    val codec: String = "PCM", // Added for technical readout
    val contentUri: String = "",
    val albumId: Long? = null,
    val parentFolder: String = "Internal",
    val album: String = "Unknown Album",
) {
    val durationFormatted: String
        get() {
            val minutes = durationSeconds / 60
            val seconds = durationSeconds % 60
            return String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
        }
}

val SampleOfflineTracks = listOf(
    Track(
        id = 1,
        title = "Cosmic Girl",
        artist = "Jamiroquai",
        durationSeconds = 200,
        sampleRate = "192.0 kHz",
        bitDepth = "24 bit",
        bitrate = "5790 kbps",
        fileSize = "138.2 MB",
        genre = "Acid Jazz / Electronic",
        codec = "FLAC",
        album = "Travelling Without Moving"
    ),
    Track(
        id = 2,
        title = "Behind Blue Eyes",
        artist = "Limp Bizkit",
        durationSeconds = 269,
        sampleRate = "96.0 kHz",
        bitDepth = "24 bit",
        bitrate = "2840 kbps",
        fileSize = "91.4 MB",
        genre = "Alternative Rock",
        codec = "FLAC",
        album = "Results May Vary"
    ),
    Track(
        id = 3,
        title = "Stan",
        artist = "Eminem (feat. Dido)",
        durationSeconds = 404,
        sampleRate = "192.0 kHz",
        bitDepth = "24 bit",
        bitrate = "5844 kbps",
        fileSize = "282.6 MB",
        genre = "Classic Hip Hop / Rap",
        codec = "FLAC",
        album = "The Marshall Mathers LP"
    ),
    Track(
        id = 4,
        title = "Numb",
        artist = "Linkin Park",
        durationSeconds = 186,
        sampleRate = "44.1 kHz",
        bitDepth = "16 bit",
        bitrate = "1411 kbps",
        fileSize = "31.3 MB",
        genre = "Alternative Metal / Grunge",
        codec = "CDDA",
        album = "Meteora"
    ),
    Track(
        id = 5,
        title = "Voodoo People",
        artist = "The Prodigy",
        durationSeconds = 387,
        sampleRate = "192.0 kHz",
        bitDepth = "24 bit",
        bitrate = "5920 kbps",
        fileSize = "274.1 MB",
        genre = "Acid House / Electronica",
        codec = "FLAC Master",
        album = "Music for the Jilted Generation"
    ),
    Track(
        id = 6,
        title = "Perfect Blue",
        artist = "AURA Soundscape",
        durationSeconds = 300,
        sampleRate = "192.0 kHz",
        bitDepth = "32 bit Float",
        bitrate = "9216 kbps",
        fileSize = "330.0 MB",
        genre = "Ambient / Synthwave",
        codec = "AURA-LOSLESS",
        album = "AURA Soundscape Vol. 1"
    )
)
