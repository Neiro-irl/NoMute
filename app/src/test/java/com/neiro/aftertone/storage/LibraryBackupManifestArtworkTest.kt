package com.neiro.aftertone.storage

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryBackupManifestArtworkTest {
    @Test
    fun manifestV2CarriesPlaylistArtworkAsPortableAsset() {
        val asset = LibraryBackupAsset("playlist-artwork/mix-1.img", 4)

        val encoded = LibraryBackupManifestCodec.encode(versionTwoState, listOf(asset))
        val input = DataInputStream(ByteArrayInputStream(encoded))
        input.skipBytes(MAGIC.size)

        assertEquals(2, input.readInt())
        val stateLength = input.readInt()
        val stateBytes = ByteArray(stateLength)
        input.readFully(stateBytes)
        val restoredState = String(stateBytes, StandardCharsets.UTF_8)
        assertTrue(restoredState.contains("playlist.0.artwork=playlist-artwork/mix-1.img"))
        assertEquals(listOf(asset), LibraryBackupManifestCodec.decode(encoded).assets)
    }

    @Test
    fun manifestV1StillReadsAnExistingVersionOneArchive() {
        val asset = LibraryBackupAsset("audio/track-1.mp3", 4)
        val decoded = LibraryBackupManifestCodec.decode(rawManifest(1, versionOneState, listOf(asset)))

        assertEquals(listOf(asset), decoded.assets)
        assertEquals("Legacy track", decoded.snapshot.tracks.single().title)
    }

    @Test
    fun manifestV1RejectsVersionTwoPlaylistArtwork() {
        val bytes = rawManifest(
            version = 1,
            state = versionTwoState,
            assets = listOf(LibraryBackupAsset("playlist-artwork/mix-1.img", 4)),
        )

        val error = org.junit.Assert.assertThrows(IllegalArgumentException::class.java) {
            LibraryBackupManifestCodec.decode(bytes)
        }

        assertTrue(error.message.orEmpty().contains("playlist artwork", ignoreCase = true))
    }

    private fun rawManifest(
        version: Int,
        state: String,
        assets: List<LibraryBackupAsset>,
    ): ByteArray {
        val stateBytes = state.toByteArray(StandardCharsets.UTF_8)
        return ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).use { output ->
                output.write(MAGIC)
                output.writeInt(version)
                output.writeInt(stateBytes.size)
                output.write(stateBytes)
                output.writeInt(assets.size)
                assets.forEach { asset ->
                    output.writeUTF(asset.entryName)
                    output.writeLong(asset.sizeBytes)
                }
            }
        }.toByteArray()
    }

    private companion object {
        val MAGIC = "AFTRBKUP".toByteArray(StandardCharsets.US_ASCII)

        val versionOneState = """
version=1
tracks.count=1
track.0.id=track-1
track.0.title=Legacy track
track.0.artist=Artist
track.0.album=Album
track.0.duration=1000
track.0.file=audio/track-1.mp3
playlists.count=0
favorites.count=0
""".trimIndent()

        val versionTwoState = """
version=2
tracks.count=0
playlists.count=1
playlist.0.id=mix-1
playlist.0.name=Mix
playlist.0.artwork=playlist-artwork/mix-1.img
playlist.0.tracks.count=0
favorites.count=0
""".trimIndent()
    }
}
