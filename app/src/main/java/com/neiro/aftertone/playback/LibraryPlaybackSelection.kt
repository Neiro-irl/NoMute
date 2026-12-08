package com.neiro.aftertone.playback

import com.neiro.aftertone.model.Track

internal data class LibraryPlaybackSelection(
    val tracks: List<Track>,
    val startIndex: Int,
)

internal fun fullLibraryPlaybackSelection(
    libraryTracks: List<Track>,
    selectedTrackId: String,
): LibraryPlaybackSelection? {
    val startIndex = libraryTracks.indexOfFirst { it.id == selectedTrackId }
    if (startIndex < 0) return null
    return LibraryPlaybackSelection(tracks = libraryTracks, startIndex = startIndex)
}
