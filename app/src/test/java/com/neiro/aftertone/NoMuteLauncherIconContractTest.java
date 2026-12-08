package com.neiro.aftertone;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Locale;
import org.junit.Test;

public final class NoMuteLauncherIconContractTest {
    private static final String APPROVED_ICON_SHA256 =
            "1e91c7186e8f7bcdefdcc81cc7a9a7f36dc92c21258f427ae2fc67fd4276c57a";

    private static Path projectRoot() {
        for (Path current = Paths.get("").toAbsolutePath(); current != null; current = current.getParent()) {
            if (Files.isRegularFile(current.resolve("app/build.gradle.kts"))) {
                return current;
            }
        }
        throw new AssertionError("Could not locate the Android project root from the test working directory");
    }

    private static String read(String relativePath) throws IOException {
        return Files.readString(projectRoot().resolve(relativePath));
    }

    private static String sha256(Path path) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path));
        StringBuilder value = new StringBuilder(digest.length * 2);
        for (byte part : digest) {
            value.append(String.format(Locale.ROOT, "%02x", part & 0xff));
        }
        return value.toString();
    }

    private static int[] pngDimensions(Path path) throws IOException {
        byte[] header = new byte[24];
        try (var input = Files.newInputStream(path)) {
            int offset = 0;
            while (offset < header.length) {
                int count = input.read(header, offset, header.length - offset);
                if (count < 0) {
                    throw new AssertionError("PNG header is truncated: " + path);
                }
                offset += count;
            }
        }
        assertArrayEquals("PNG signature must be valid: " + path,
                new byte[] {(byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a},
                new byte[] {header[0], header[1], header[2], header[3], header[4], header[5], header[6], header[7]});
        ByteBuffer dimensions = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        return new int[] {dimensions.getInt(16), dimensions.getInt(20)};
    }

    @Test
    public void reviewBuildUsesTheRequestedNoMuteIdentityAndVersion() throws Exception {
        String appGradle = read("app/build.gradle.kts");
        String strings = read("app/src/main/res/values/strings.xml");

        assertTrue("The NoMute application ID must remain stable", appGradle.contains("?: \"com.neiro.nomute\""));
        assertTrue("Review APK must default to versionCode 57", appGradle.contains("?: 57"));
        assertTrue("Review APK must default to versionName 1.0.57", appGradle.contains("?: \"1.0.57\""));
        assertTrue("Installed app label must remain NoMute", strings.contains("<string name=\"app_name\">NoMute</string>"));
    }

    @Test
    public void approvedArtworkFeedsAllLegacyAndAdaptiveLauncherResources() throws Exception {
        Path root = projectRoot();
        Path approved = root.resolve("docs/assets/NoMute-launcher-icon-approved.png");
        assertTrue("The exact approved source artwork must be included in the source tree", Files.isRegularFile(approved));
        assertEquals("The source artwork must be the exact owner-approved PNG", APPROVED_ICON_SHA256, sha256(approved));
        assertArrayEquals("Approved artwork must remain 2048x2048", new int[] {2048, 2048}, pngDimensions(approved));

        Path foreground = root.resolve("app/src/main/res/drawable-nodpi/ic_launcher_foreground.png");
        Path monochrome = root.resolve("app/src/main/res/drawable-nodpi/ic_launcher_monochrome.png");
        assertTrue("Adaptive launcher foreground image is missing", Files.isRegularFile(foreground));
        assertTrue("Adaptive themed-icon image is missing", Files.isRegularFile(monochrome));
        assertEquals("Adaptive foreground must use the approved artwork unchanged", APPROVED_ICON_SHA256, sha256(foreground));

        String manifest = read("app/src/main/AndroidManifest.xml");
        assertTrue(manifest.contains("android:icon=\"@mipmap/ic_launcher\""));
        assertTrue(manifest.contains("android:roundIcon=\"@mipmap/ic_launcher_round\""));

        String adaptive = read("app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml");
        String adaptiveRound = read("app/src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml");
        for (String iconXml : new String[] {adaptive, adaptiveRound}) {
            assertTrue(iconXml.contains("<adaptive-icon"));
            assertTrue(iconXml.contains("@color/launcher_background"));
            assertTrue(iconXml.contains("@drawable/ic_launcher_foreground"));
            assertTrue(iconXml.contains("@drawable/ic_launcher_monochrome"));
        }

        String[] densities = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};
        int[] sizes = {48, 72, 96, 144, 192};
        for (int index = 0; index < densities.length; index++) {
            Path launcher = root.resolve("app/src/main/res/mipmap-" + densities[index] + "/ic_launcher.png");
            Path round = root.resolve("app/src/main/res/mipmap-" + densities[index] + "/ic_launcher_round.png");
            assertTrue("Launcher density resource is missing: " + launcher, Files.isRegularFile(launcher));
            assertTrue("Round launcher density resource is missing: " + round, Files.isRegularFile(round));
            assertArrayEquals("Unexpected launcher size for " + densities[index],
                    new int[] {sizes[index], sizes[index]}, pngDimensions(launcher));
            assertArrayEquals("Unexpected round launcher size for " + densities[index],
                    new int[] {sizes[index], sizes[index]}, pngDimensions(round));
            assertEquals("Round and regular launcher art should match at " + densities[index], sha256(launcher), sha256(round));
        }

        assertFalse("The obsolete non-versioned adaptive icon must not override legacy density PNGs",
                Files.exists(root.resolve("app/src/main/res/mipmap-anydpi/ic_launcher.xml")));
        assertFalse("The old four-bar foreground must be removed",
                Files.exists(root.resolve("app/src/main/res/drawable/ic_launcher_foreground.xml")));
        assertFalse("The old four-bar monochrome icon must be removed",
                Files.exists(root.resolve("app/src/main/res/drawable/ic_launcher_monochrome.xml")));
    }
}
