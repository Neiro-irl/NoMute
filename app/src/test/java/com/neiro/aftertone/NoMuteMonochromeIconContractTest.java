package com.neiro.aftertone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.InflaterInputStream;
import org.junit.Test;

public final class NoMuteMonochromeIconContractTest {
    private static Path projectRoot() {
        for (Path current = Paths.get("").toAbsolutePath(); current != null; current = current.getParent()) {
            if (Files.isRegularFile(current.resolve("app/build.gradle.kts"))) {
                return current;
            }
        }
        throw new AssertionError("Could not locate the Android project root from the test working directory");
    }

    private static void readFully(InflaterInputStream input, byte[] buffer) throws IOException {
        int offset = 0;
        while (offset < buffer.length) {
            int count = input.read(buffer, offset, buffer.length - offset);
            if (count < 0) {
                throw new IOException("PNG image data ended before all scanlines were decoded");
            }
            offset += count;
        }
    }

    private static int paeth(int left, int above, int upperLeft) {
        int estimate = left + above - upperLeft;
        int leftDistance = Math.abs(estimate - left);
        int aboveDistance = Math.abs(estimate - above);
        int upperLeftDistance = Math.abs(estimate - upperLeft);
        if (leftDistance <= aboveDistance && leftDistance <= upperLeftDistance) return left;
        if (aboveDistance <= upperLeftDistance) return above;
        return upperLeft;
    }

    private static int[] alphaSamples(Path path, int[][] points) throws IOException {
        byte[] png = Files.readAllBytes(path);
        ByteBuffer chunks = ByteBuffer.wrap(png).order(ByteOrder.BIG_ENDIAN);
        int width = 0;
        int height = 0;
        int bitDepth = 0;
        int colorType = 0;
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        int offset = 8;
        while (offset + 12 <= png.length) {
            int length = chunks.getInt(offset);
            String type = new String(png, offset + 4, 4, java.nio.charset.StandardCharsets.US_ASCII);
            int data = offset + 8;
            if ("IHDR".equals(type)) {
                width = chunks.getInt(data);
                height = chunks.getInt(data + 4);
                bitDepth = png[data + 8] & 0xff;
                colorType = png[data + 9] & 0xff;
            } else if ("IDAT".equals(type)) {
                compressed.write(png, data, length);
            } else if ("IEND".equals(type)) {
                break;
            }
            offset += length + 12;
        }
        if (bitDepth != 8 || colorType != 6) {
            throw new IOException("Expected an 8-bit RGBA PNG, got depth=" + bitDepth + " colorType=" + colorType);
        }

        int bytesPerPixel = 4;
        int rowLength = width * bytesPerPixel;
        byte[] previous = new byte[rowLength];
        byte[] filtered = new byte[rowLength + 1];
        byte[] row = new byte[rowLength];
        int[] values = new int[points.length];
        try (InflaterInputStream image = new InflaterInputStream(new ByteArrayInputStream(compressed.toByteArray()))) {
            for (int y = 0; y < height; y++) {
                readFully(image, filtered);
                int filter = filtered[0] & 0xff;
                for (int i = 0; i < rowLength; i++) {
                    int raw = filtered[i + 1] & 0xff;
                    int left = i >= bytesPerPixel ? row[i - bytesPerPixel] & 0xff : 0;
                    int above = previous[i] & 0xff;
                    int upperLeft = i >= bytesPerPixel ? previous[i - bytesPerPixel] & 0xff : 0;
                    int predictor;
                    switch (filter) {
                        case 0: predictor = 0; break;
                        case 1: predictor = left; break;
                        case 2: predictor = above; break;
                        case 3: predictor = (left + above) / 2; break;
                        case 4: predictor = paeth(left, above, upperLeft); break;
                        default: throw new IOException("Unsupported PNG filter: " + filter);
                    }
                    row[i] = (byte) (raw + predictor);
                }
                for (int index = 0; index < points.length; index++) {
                    int x = points[index][0];
                    int targetY = points[index][1];
                    if (targetY == y) {
                        values[index] = row[x * bytesPerPixel + 3] & 0xff;
                    }
                }
                byte[] swap = previous;
                previous = row;
                row = swap;
            }
        }
        return values;
    }

    @Test
    public void themedIconKeepsHeadphonesAndDropsPreviewFrameAndBackground() throws IOException {
        Path iconPath = projectRoot().resolve("app/src/main/res/drawable-nodpi/ic_launcher_monochrome.png");
        assertTrue("The themed icon resource must exist", Files.isRegularFile(iconPath));
        int[] alpha = alphaSamples(iconPath, new int[][] {{0, 0}, {1024, 1024}, {500, 1100}});

        assertEquals("The white mockup corner must not become part of the themed icon", 0, alpha[0]);
        assertEquals("The dark center between the headphones must remain transparent", 0, alpha[1]);
        assertTrue("The headphone cup must remain visible in the monochrome layer", alpha[2] > 0);
    }
}
