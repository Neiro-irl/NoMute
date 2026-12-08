package com.neiro.aftertone.model

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MAX_SUPPORTED_STATE_CHARS = 5 * 1024 * 1024

class LibraryPersistenceTest {
    @Test
    fun codecRoundTripsNonAsciiMetadataAndCollections() {
        val track = Track(
            id = "track-1",
            title = "Тёплый вечер: side A",
            artist = "Mira & North",
            album = "First Light",
            durationMs = 182_250,
            filePath = "/private/audio/track-1.mp3",
            artworkPath = "/private/audio/track-1.img",
        )
        val snapshot = LibrarySnapshot(
            tracks = listOf(track),
            playlists = listOf(Playlist("mix-1", "Evening set", listOf("track-1"))),
            favoriteTrackIds = setOf("track-1"),
        )

        assertEquals(snapshot, LibraryStateCodec.decode(LibraryStateCodec.encode(snapshot)))
    }

    @Test
    fun codecPersistsRequestIdAndCompletedHandoffForRetryAfterProcessRecreation() {
        val requestId = "f1557c4e-6670-4bc1-a595-914433c9a8d3"
        val snapshot = LibrarySnapshot(
            tracks = listOf(
                Track(
                    id = "track-1",
                    title = "External track",
                    artist = "Test artist",
                    filePath = "/private/audio/track-1.mp3",
                    externalImportRequestId = requestId,
                    externalImportHandoffDispatchStarted = true,
                    externalImportHandoffCompleted = true,
                ),
            ),
        )

        assertEquals(snapshot, LibraryStateCodec.decode(LibraryStateCodec.encode(snapshot)))
    }

    @Test
    fun codecPersistsExplicitNotDispatchedClaimForSafeRetry() {
        val requestId = "0f37c3a3-0d9a-49c8-9f3d-10de8a548f11"
        val snapshot = LibrarySnapshot(
            tracks = listOf(
                Track(
                    id = "track-claimed",
                    title = "Claimed external track",
                    artist = "Test artist",
                    filePath = "/private/audio/track-claimed.mp3",
                    externalImportRequestId = requestId,
                    externalImportHandoffClaimed = true,
                    externalImportHandoffDispatchStarted = false,
                ),
            ),
        )

        assertEquals(snapshot, LibraryStateCodec.decode(LibraryStateCodec.encode(snapshot)))
    }

    @Test
    fun codecLeavesMissingDispatchMarkerUnknownForLegacyClaimedTrack() {
        val requestId = "0f37c3a3-0d9a-49c8-9f3d-10de8a548f11"
        val legacySnapshot = LibrarySnapshot(
            tracks = listOf(
                Track(
                    id = "track-legacy-claim",
                    title = "Claimed before dispatch state existed",
                    artist = "Test artist",
                    filePath = "/private/audio/track-legacy-claim.mp3",
                    externalImportRequestId = requestId,
                    externalImportHandoffClaimed = true,
                ),
            ),
        )

        val decoded = LibraryStateCodec.decode(LibraryStateCodec.encode(legacySnapshot)).tracks.single()

        assertTrue(decoded.externalImportHandoffClaimed)
        assertNull(decoded.externalImportHandoffDispatchStarted)
    }

    @Test
    fun codecDefaultsMissingClaimMarkerToFalseForOlderLibraryStates() {
        val requestId = "f1557c4e-6670-4bc1-a595-914433c9a8d3"
        val previousVersionSnapshot = LibrarySnapshot(
            tracks = listOf(
                Track(
                    id = "track-legacy",
                    title = "Previously completed external track",
                    artist = "Test artist",
                    filePath = "/private/audio/track-legacy.mp3",
                    externalImportRequestId = requestId,
                    externalImportHandoffCompleted = true,
                ),
            ),
        )

        val decoded = LibraryStateCodec.decode(LibraryStateCodec.encode(previousVersionSnapshot))
        assertFalse(decoded.tracks.single().externalImportHandoffClaimed)
        assertTrue(decoded.tracks.single().externalImportHandoffCompleted)
    }

    @Test
    fun corruptedStateIsRejectedInsteadOfBecomingAnEmptyLibrary() {
        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.decode("not a library file")
        }
    }

    @Test
    fun blankStoredStateIsRejectedInsteadOfBecomingAnEmptyLibrary() {
        listOf("", " \t\n").forEach { encoded ->
            assertThrows(IllegalArgumentException::class.java) {
                LibraryStateCodec.decode(encoded)
            }
        }
    }

    @Test
    fun oversizedStateIsRejectedInsteadOfBecomingAnEmptyLibrary() {
        val oversized = "x".repeat(MAX_SUPPORTED_STATE_CHARS + 1)

        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.decode(oversized)
        }
    }

    @Test
    fun oversizedSnapshotCannotBeEncodedForPersistence() {
        val oversizedTitle = "x".repeat(MAX_SUPPORTED_STATE_CHARS + 1)
        val snapshot = LibrarySnapshot(
            tracks = listOf(
                Track(
                    id = "track-1",
                    title = oversizedTitle,
                    artist = "Artist",
                    filePath = "/private/audio/track-1.mp3",
                ),
            ),
        )

        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.encode(snapshot)
        }
    }

    @Test
    fun pathGuardAllowsOnlyDirectChildrenOfThePrivateAudioDirectory() {
        val root = Files.createTempDirectory("aftertone-audio-").toFile()
        try {
            assertTrue(PrivateAudioPath.isDirectChild(root, File(root, "track.mp3")))
            assertFalse(PrivateAudioPath.isDirectChild(root, File(root, "nested/track.mp3")))
            assertFalse(PrivateAudioPath.isDirectChild(root, File(root, "../outside.mp3")))
            assertFalse(PrivateAudioPath.isDirectChild(root, root))
            val realFile = File(root, "owned.mp3").apply { writeText("audio") }
            val link = File(root, "claimed.mp3")
            Files.createSymbolicLink(link.toPath(), realFile.toPath())
            assertFalse(PrivateAudioPath.isDirectChild(root, link))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun decoderRejectsDuplicateTrackRecordsInsteadOfDroppingOne() {
        val track = Track("track-1", "First", "Artist", filePath = "/private/audio/track-1.mp3")
        val damaged = LibrarySnapshot(tracks = listOf(track, track.copy(title = "Second copy")))

        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.decode(LibraryStateCodec.encode(damaged))
        }
    }

    @Test
    fun decoderRejectsDanglingPlaylistReferenceInsteadOfDroppingIt() {
        val track = Track("track-1", "First", "Artist", filePath = "/private/audio/track-1.mp3")
        val damaged = LibrarySnapshot(
            tracks = listOf(track),
            playlists = listOf(Playlist("mix", "Mix", listOf("missing-track"))),
        )

        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.decode(LibraryStateCodec.encode(damaged))
        }
    }

    @Test
    fun decoderRejectsFavoriteReferenceWithoutAnAudioTrack() {
        val damaged = LibrarySnapshot(favoriteTrackIds = setOf("missing-track"))

        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.decode(LibraryStateCodec.encode(damaged))
        }
    }

    @Test
    fun refusesNormalizationThatWouldDiscardAStoredTrack() {
        val stored = LibrarySnapshot(
            tracks = listOf(Track("track-1", "First", "Artist", filePath = "/private/audio/track-1.mp3")),
        )

        assertThrows(IllegalArgumentException::class.java) {
            LibraryStateCodec.requireNoDataLoss(stored, LibrarySnapshot())
        }
    }

    @Test
    fun codecReadsHistoricalVersionTwoAndPreservesPlaylistArtwork() {
        val artworkPath = "/private/audio/mix-1-playlist-artwork-00000000-0000-0000-0000-000000000001.img"
        val encoded = listOf(
            "version=2",
            "tracks.count=1",
            "track.0.id=track-1",
            "track.0.title=Track",
            "track.0.artist=Artist",
            "track.0.album=Album",
            "track.0.duration=1234",
            "track.0.file=/private/audio/track-1.mp3",
            "playlists.count=1",
            "playlist.0.id=mix-1",
            "playlist.0.name=Mix",
            "playlist.0.artwork=$artworkPath",
            "playlist.0.tracks.count=1",
            "playlist.0.track.0=track-1",
            "favorites.count=1",
            "favorite.0=track-1",
        ).joinToString("\n")

        val decoded = LibraryStateCodec.decode(encoded)
        val reencoded = LibraryStateCodec.encode(decoded)

        assertTrue(reencoded.contains("version=2"))
        assertTrue(reencoded.contains("playlist.0.artwork=$artworkPath"))
        assertEquals(listOf("track-1"), decoded.playlists.single().trackIds)
        assertEquals(setOf("track-1"), decoded.favoriteTrackIds)
    }

    @Test
    fun codecRejectsUnknownFieldsInHistoricalVersionTwo() {
        val encoded = listOf(
            "version=2",
            "tracks.count=0",
            "playlists.count=0",
            "favorites.count=0",
            "future.collectionMetadata=must-not-be-dropped",
        ).joinToString("\n")

        val error = assertThrows(LibraryStateDecodeException::class.java) {
            LibraryStateCodec.decode(encoded)
        }

        assertEquals(LibraryStateDecodeFailure.MALFORMED_FORMAT, error.failure)
    }

    @Test
    fun codecRejectsDuplicateSerializedFieldsInsteadOfKeepingTheLastValue() {
        val encoded = listOf(
            "version=1",
            "tracks.count=0",
            "tracks.count=0",
            "playlists.count=0",
            "favorites.count=0",
        ).joinToString("\n")

        val error = assertThrows(LibraryStateDecodeException::class.java) {
            LibraryStateCodec.decode(encoded)
        }

        assertEquals(LibraryStateDecodeFailure.MALFORMED_FORMAT, error.failure)
    }

    @Test
    fun codecRejectsPlaylistArtworkFieldInVersionOne() {
        val encoded = listOf(
            "version=1",
            "tracks.count=0",
            "playlists.count=1",
            "playlist.0.id=mix-1",
            "playlist.0.name=Mix",
            "playlist.0.artwork=/private/audio/mix-1-playlist-artwork-00000000-0000-0000-0000-000000000001.img",
            "playlist.0.tracks.count=0",
            "favorites.count=0",
        ).joinToString("\n")

        val error = assertThrows(LibraryStateDecodeException::class.java) {
            LibraryStateCodec.decode(encoded)
        }

        assertEquals(LibraryStateDecodeFailure.MALFORMED_FORMAT, error.failure)
    }

    @Test
    fun codecReadsVersionOneAndWritesCurrentVersionTwo() {
        val encoded = listOf(
            "version=1",
            "tracks.count=1",
            "track.0.id=track-1",
            "track.0.title=Legacy track",
            "track.0.artist=Legacy artist",
            "track.0.album=Legacy album",
            "track.0.duration=2345",
            "track.0.file=/private/audio/track-1.mp3",
            "playlists.count=1",
            "playlist.0.id=mix-1",
            "playlist.0.name=Legacy mix",
            "playlist.0.tracks.count=1",
            "playlist.0.track.0=track-1",
            "favorites.count=1",
            "favorite.0=track-1",
        ).joinToString("\n")

        val decoded = LibraryStateCodec.decode(encoded)
        val reencoded = LibraryStateCodec.encode(decoded)

        assertEquals("Legacy track", decoded.tracks.single().title)
        assertEquals(listOf("track-1"), decoded.playlists.single().trackIds)
        assertEquals(setOf("track-1"), decoded.favoriteTrackIds)
        assertTrue(reencoded.contains("version=2"))
    }

    @Test
    fun codecContinuesToRejectUnknownStateVersions() {
        val encoded = "version=3\ntracks.count=0\nplaylists.count=0\nfavorites.count=0"

        val error = assertThrows(LibraryStateDecodeException::class.java) {
            LibraryStateCodec.decode(encoded)
        }

        assertEquals(LibraryStateDecodeFailure.UNSUPPORTED_VERSION, error.failure)
    }
}
