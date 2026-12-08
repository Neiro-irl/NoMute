package com.neiro.aftertone.playback

import com.neiro.aftertone.model.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryPlaybackQueueTest {
    @Test
    fun libraryPlaybackKeepsFullLibraryOrderAndStartsAtSelectedTrack() {
        val libraryTracks = listOf(
            track("track-a"),
            track("track-b"),
            track("track-c"),
            track("track-d"),
        )

        val selection = fullLibraryPlaybackSelection(libraryTracks, selectedTrackId = "track-c")

        assertEquals(listOf("track-a", "track-b", "track-c", "track-d"), selection?.tracks?.map(Track::id))
        assertEquals(2, selection?.startIndex)
    }

    @Test
    fun libraryPlaybackDoesNotStartWhenSelectedTrackIsNotInLibrary() {
        val libraryTracks = listOf(track("track-a"), track("track-b"))

        assertNull(fullLibraryPlaybackSelection(libraryTracks, selectedTrackId = "not-in-library"))
    }

    private fun track(id: String) = Track(
        id = id,
        title = id,
        artist = "Artist",
        filePath = "/music/$id.mp3",
    )
}
