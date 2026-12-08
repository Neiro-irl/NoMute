package com.neiro.aftertone.model

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateAudioPathTest {
    @Test
    fun rejectsDirectChildWhenPrivateRootIsRedirectedThroughSymlink() {
        val root = Files.createTempDirectory("aftertone-private-root-").toFile()
        try {
            val redirectedTarget = File(root, "redirected-target").apply { mkdir() }
            val privateRootLink = File(root, "app-private-audio-link")
            Files.createSymbolicLink(privateRootLink.toPath(), redirectedTarget.toPath())
            val redirectedAudio = File(privateRootLink, "track-01.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }

            assertFalse(PrivateAudioPath.isDirectChild(privateRootLink, redirectedAudio))
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun acceptsCanonicalChildPathWhenAudioDirectoryUsesSymlinkedParentAlias() {
        val root = Files.createTempDirectory("aftertone-private-parent-alias-").toFile()
        try {
            val realParent = File(root, "real-parent").apply { mkdir() }
            val parentAlias = File(root, "parent-alias")
            Files.createSymbolicLink(parentAlias.toPath(), realParent.toPath())
            val aliasedAudioDirectory = File(parentAlias, "audio")
            assertTrue(aliasedAudioDirectory.mkdir())

            val importedAudio = File(aliasedAudioDirectory, "a1b2c3d4-e5f6-4789-8123-abcdef012345.mp3")
                .apply { writeBytes(byteArrayOf(1, 2, 3)) }
            val persistedCanonicalPath = File(importedAudio.canonicalPath)

            assertTrue(
                "A canonical imported-file path must remain owned when the app-private parent has an equivalent alias.",
                PrivateAudioPath.isDirectChild(aliasedAudioDirectory, persistedCanonicalPath),
            )
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun rejectsDirectChildWhenCandidateIsSymlinkToOutsideFile() {
        val root = Files.createTempDirectory("aftertone-private-child-link-").toFile()
        try {
            val audioDirectory = File(root, "audio").apply { mkdir() }
            val outsideAudio = File(root, "outside.mp3").apply { writeBytes(byteArrayOf(4, 5, 6)) }
            val linkedAudio = File(audioDirectory, "inside.mp3")
            Files.createSymbolicLink(linkedAudio.toPath(), outsideAudio.toPath())

            assertFalse(PrivateAudioPath.isDirectChild(audioDirectory, linkedAudio))
        } finally {
            root.deleteRecursively()
        }
    }
}
