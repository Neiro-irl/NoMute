package com.neiro.aftertone.ui.screens;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

/** Contract tests avoid compile-time coupling so missing motion behavior fails as an assertion. */
public final class LaunchMotionSpecContractTest {
    private static final String SPEC_CLASS = "com.neiro.aftertone.ui.screens.LaunchMotionSpec";

    private static Class<?> requireSpec() {
        try {
            return Class.forName(SPEC_CLASS);
        } catch (ClassNotFoundException missing) {
            fail("LaunchMotionSpec should define the approved launch motion contract");
            return null;
        }
    }

    private static long constantLong(Class<?> type, String name) throws ReflectiveOperationException {
        return type.getField(name).getLong(null);
    }

    private static float constantFloat(Class<?> type, String name) throws ReflectiveOperationException {
        return type.getField(name).getFloat(null);
    }

    private static float valueAt(Class<?> type, String methodName, long elapsedMs) throws ReflectiveOperationException {
        return (float) type.getMethod(methodName, long.class).invoke(null, elapsedMs);
    }

    private static boolean visibleAt(Class<?> type, String methodName, long elapsedMs) throws ReflectiveOperationException {
        return (boolean) type.getMethod(methodName, long.class).invoke(null, elapsedMs);
    }

    private static float optionalConstantFloat(Class<?> type, String name) {
        try {
            return constantFloat(type, name);
        } catch (ReflectiveOperationException missing) {
            fail("LaunchMotionSpec should expose the approved " + name + " launch geometry");
            return Float.NaN;
        }
    }

    private static float fanHalfHeightAt(Class<?> type, float distance, float maximum, float phase) {
        try {
            return (float) type.getMethod("fanHalfHeightAt", float.class, float.class, float.class)
                .invoke(null, distance, maximum, phase);
        } catch (ReflectiveOperationException missing) {
            fail("LaunchMotionSpec should provide the bounded undulating fan profile used by the artwork");
            return Float.NaN;
        }
    }

    private static float fanLayerProgressAt(Class<?> type, long elapsedMs, int layerIndex) {
        try {
            return (float) type.getMethod("fanLayerRevealProgressAt", long.class, int.class)
                .invoke(null, elapsedMs, layerIndex);
        } catch (ReflectiveOperationException missing) {
            fail("LaunchMotionSpec should expose independent per-layer fan reveal progress");
            return Float.NaN;
        }
    }

    @Test
    public void headphonesAppearBeforeTheCharacterAndRiseThenDropAsOneFixedShape() throws Exception {
        Class<?> spec = requireSpec();
        assertEquals(6000L, constantLong(spec, "ANIMATION_DURATION_MS"));
        assertTrue(visibleAt(spec, "headphonesVisibleAt", 0L));
        assertTrue(visibleAt(spec, "headphonesVisibleAt", 100L));
        assertFalse(visibleAt(spec, "characterVisibleAt", 450L));
        assertTrue(visibleAt(spec, "characterVisibleAt", 500L));

        float low = valueAt(spec, "headphoneOffsetYAt", 100L);
        float rising = valueAt(spec, "headphoneOffsetYAt", 300L);
        float floating = valueAt(spec, "headphoneOffsetYAt", 500L);
        assertTrue("Headphones rise before the character appears", low > rising && rising > floating);
        assertEquals(floating, valueAt(spec, "headphoneOffsetYAt", 650L), 0.0001f);
        float dropping = valueAt(spec, "headphoneOffsetYAt", 850L);
        assertTrue("The same headset moves down toward the head", dropping > floating && dropping < 0f);
        assertTrue("The 0.85-second storyboard frame still shows the headset just above the head", dropping < -80f);
        assertEquals(0f, valueAt(spec, "headphoneOffsetYAt", 980L), 0.0001f);
    }

    @Test
    public void headDipsSlightlyOnceAndReturnsWithoutASecondBounce() throws Exception {
        Class<?> spec = requireSpec();
        float maxDip = constantFloat(spec, "HEAD_DIP_MAX_OFFSET_Y");
        assertTrue("The impact dip must remain subtle", maxDip > 0f && maxDip <= 10f);
        assertEquals(0f, valueAt(spec, "headDipOffsetYAt", 979L), 0.0001f);
        assertEquals(maxDip, valueAt(spec, "headDipOffsetYAt", 1030L), 0.0001f);
        float returning = valueAt(spec, "headDipOffsetYAt", 1200L);
        assertTrue("The head returns monotonically", returning > 0f && returning < maxDip);
        assertEquals(0f, valueAt(spec, "headDipOffsetYAt", 1350L), 0.0001f);
        assertEquals(0f, valueAt(spec, "headDipOffsetYAt", 1600L), 0.0001f);
        assertEquals(maxDip, valueAt(spec, "headphoneOffsetYAt", 1030L), 0.0001f);
    }

    @Test
    public void sineLinesWaitUntilFansAreFullyFormed() throws Exception {
        Class<?> spec = requireSpec();
        long fanEndMs = constantLong(spec, "FAN_OPEN_END_MS");
        long lineStartMs = constantLong(spec, "LINE_REVEAL_START_MS");

        assertTrue("Sine lines must start only after the last fan layer has formed", lineStartMs > fanEndMs);
        assertEquals(0f, valueAt(spec, "lineRevealProgressAt", fanEndMs), 0.0001f);
        assertTrue(valueAt(spec, "lineRevealProgressAt", lineStartMs + 100) > 0f);
    }

    @Test
    public void leftAndRightFansTravelOutwardFromTheirEarCupsToTheirOwnEdges() throws Exception {
        Class<?> spec = requireSpec();
        java.lang.reflect.Method fanXAt;
        try {
            fanXAt = spec.getMethod("fanXAt", int.class, float.class, float.class);
        } catch (NoSuchMethodException missing) {
            fail("Fan geometry should have a fixed outward x-coordinate independent of its reveal progress");
            return;
        }
        java.lang.reflect.Method revealEdgeAt;
        try {
            revealEdgeAt = spec.getMethod("fanRevealEdgeXAt", int.class, float.class, float.class);
        } catch (NoSuchMethodException missing) {
            fail("Fan reveal progress should move a clip edge outward, not scale the wave geometry");
            return;
        }

        float designWidth = constantFloat(spec, "DESIGN_WIDTH");
        float leftOrigin = designWidth * (constantFloat(spec, "LEFT_CUP_OUTER_EDGE_FRACTION") +
            constantFloat(spec, "LEFT_CUP_INNER_EDGE_FRACTION")) / 2f;
        float rightOrigin = designWidth * (constantFloat(spec, "RIGHT_CUP_INNER_EDGE_FRACTION") +
            constantFloat(spec, "RIGHT_CUP_OUTER_EDGE_FRACTION")) / 2f;

        float leftMidpoint = (float) fanXAt.invoke(null, -1, leftOrigin, 0.5f);
        float rightMidpoint = (float) fanXAt.invoke(null, 1, rightOrigin, 0.5f);
        assertEquals(leftOrigin / 2f, leftMidpoint, 0.001f);
        assertEquals((rightOrigin + designWidth) / 2f, rightMidpoint, 0.001f);
        assertEquals(leftOrigin, (float) revealEdgeAt.invoke(null, -1, leftOrigin, 0f), 0.001f);
        assertEquals(leftMidpoint, (float) revealEdgeAt.invoke(null, -1, leftOrigin, 0.5f), 0.001f);
        assertEquals(0f, (float) revealEdgeAt.invoke(null, -1, leftOrigin, 1f), 0.001f);
        assertEquals(rightOrigin, (float) revealEdgeAt.invoke(null, 1, rightOrigin, 0f), 0.001f);
        assertEquals(rightMidpoint, (float) revealEdgeAt.invoke(null, 1, rightOrigin, 0.5f), 0.001f);
        assertEquals(designWidth, (float) revealEdgeAt.invoke(null, 1, rightOrigin, 1f), 0.001f);
    }

    @Test
    public void eachFanLayerHasAnOutwardTravellingWavePhase() throws Exception {
        Class<?> spec = requireSpec();
        java.lang.reflect.Method phaseAt;
        try {
            phaseAt = spec.getMethod("fanLayerWavePhaseAt", long.class, int.class);
        } catch (NoSuchMethodException missing) {
            fail("Each fan layer should have a time-varying phase for its outward-moving wave");
            return;
        }

        float earlyPhase = (float) phaseAt.invoke(null, 2400L, 0);
        float laterPhase = (float) phaseAt.invoke(null, 3400L, 0);
        float earlyCrestDistance = -earlyPhase / (4f * (float) Math.PI);
        float laterCrestDistance = -laterPhase / (4f * (float) Math.PI);
        assertTrue("A traveling crest moves toward the outer edge over time", laterCrestDistance > earlyCrestDistance);
        assertTrue("The crest remains within the fan during the reveal", earlyCrestDistance > 0f && laterCrestDistance < 1f);
        assertTrue("Layers begin with distinct phases", (float) phaseAt.invoke(null, 2400L, 1) != earlyPhase);
    }

    @Test
    public void fanContoursRemainInTheApprovedHorizontalBandAndUndulate() throws Exception {
        Class<?> spec = requireSpec();
        float centerY = optionalConstantFloat(spec, "FAN_CENTER_Y");
        float maximum = optionalConstantFloat(spec, "FAN_MAX_HALF_HEIGHT");

        assertEquals(535f, centerY, 0.001f);
        assertTrue("The fan height must stay within the approved middle band", maximum > 150f && maximum <= 190f);
        assertTrue(centerY - maximum >= 340f && centerY + maximum <= 730f);
        assertEquals(0f, fanHalfHeightAt(spec, 0f, maximum, 0f), 0.001f);
        float openedEdgeHeight = fanHalfHeightAt(spec, 1f, maximum, 0f);
        assertTrue("The fully opened fan should cover the storyboard's soft horizontal band",
            openedEdgeHeight >= 145f && openedEdgeHeight <= 170f);
        assertTrue("The outer fan contour should have a visible soft ridge",
            fanHalfHeightAt(spec, 0.5f, maximum, 0f) > fanHalfHeightAt(spec, 0.625f, maximum, 0f));
    }

    @Test
    public void characterArtworkMatchesTheCompactBustLengthReference() throws Exception {
        Class<?> spec = requireSpec();
        assertEquals(468f, optionalConstantFloat(spec, "CHARACTER_FACE_TOP"), 0.001f);
        assertEquals(114f, optionalConstantFloat(spec, "CHARACTER_FACE_SIZE"), 0.001f);
        assertEquals(578f, optionalConstantFloat(spec, "CHARACTER_BUST_TOP"), 0.001f);
        assertEquals(752f, optionalConstantFloat(spec, "CHARACTER_BUST_BOTTOM"), 0.001f);
    }

    @Test
    public void sineLineUsesTheFineLowAmplitudeApprovedStroke() throws Exception {
        Class<?> spec = requireSpec();
        float amplitude = optionalConstantFloat(spec, "SINE_LINE_AMPLITUDE");
        float strokeWidth = optionalConstantFloat(spec, "SINE_LINE_STROKE_WIDTH");
        assertTrue("The approved line stays gently wavy", amplitude > 0f && amplitude <= 6f);
        assertTrue("The approved wave is a single fine stroke", strokeWidth > 0f && strokeWidth <= 1.5f);
    }

    @Test
    public void sineLinesStartAtTheMidpointOfEachCup() throws Exception {
        Class<?> spec = requireSpec();
        float leftOuter = constantFloat(spec, "LEFT_CUP_OUTER_EDGE_FRACTION");
        float leftInner = constantFloat(spec, "LEFT_CUP_INNER_EDGE_FRACTION");
        float rightInner = constantFloat(spec, "RIGHT_CUP_INNER_EDGE_FRACTION");
        float rightOuter = constantFloat(spec, "RIGHT_CUP_OUTER_EDGE_FRACTION");
        float leftStart = constantFloat(spec, "LEFT_SINE_START_FRACTION");
        float rightStart = constantFloat(spec, "RIGHT_SINE_START_FRACTION");

        assertEquals((leftOuter + leftInner) / 2f, leftStart, 0.001f);
        assertEquals((rightInner + rightOuter) / 2f, rightStart, 0.001f);
    }

    @Test
    public void artworkUsesTheApprovedNineByTwentyAspectRatio() throws Exception {
        Class<?> spec = requireSpec();
        assertEquals(9f / 20f, constantFloat(spec, "DESIGN_ASPECT_RATIO"), 0.0001f);
    }

    @Test
    public void fanLayersRevealOneAfterAnotherInIndependentTwoHundredMillisecondStages() throws Exception {
        Class<?> spec = requireSpec();
        long fanStartMs = constantLong(spec, "FAN_OPEN_START_MS");
        long fanDurationMs = constantLong(spec, "FAN_OPEN_DURATION_MS");
        long layerDurationMs = 200L;

        assertEquals("Four sequential stages must fit the existing fan interval", fanDurationMs, 4L * layerDurationMs);

        for (int layer = 0; layer < 4; layer++) {
            long layerStartMs = fanStartMs + layer * layerDurationMs;
            long layerMidpointMs = layerStartMs + layerDurationMs / 2L;
            assertEquals("A fan layer starts hidden", 0f, fanLayerProgressAt(spec, layerStartMs, layer), 0.0001f);
            float partialProgress = fanLayerProgressAt(spec, layerMidpointMs, layer);
            assertTrue("The active fan layer should be partially revealed", partialProgress > 0f && partialProgress < 1f);
            assertEquals("The active layer finishes before the next starts", 1f,
                fanLayerProgressAt(spec, layerStartMs + layerDurationMs, layer), 0.0001f);

            for (int laterLayer = layer + 1; laterLayer < 4; laterLayer++) {
                assertEquals("Later layers must remain hidden until their own phase", 0f,
                    fanLayerProgressAt(spec, layerMidpointMs, laterLayer), 0.0001f);
            }
            if (layer > 0) {
                assertEquals("The previous layer remains fully formed", 1f,
                    fanLayerProgressAt(spec, layerStartMs, layer - 1), 0.0001f);
            }
        }
    }

    @Test
    public void fanLayersUseApprovedBlueVioletColorsFromOuterToInner() throws Exception {
        Class<?> spec = requireSpec();
        java.lang.reflect.Method colorAt;
        try {
            colorAt = spec.getMethod("fanLayerColorArgbAt", int.class);
        } catch (NoSuchMethodException missing) {
            fail("LaunchMotionSpec should expose the approved fixed fan-layer palette");
            return;
        }

        long[] expected = {0xFF5056ADL, 0xFF6F65C6L, 0xFF947BD8L, 0xFFBA90DAL};
        for (int layer = 0; layer < expected.length; layer++) {
            long actual = ((Number) colorAt.invoke(null, layer)).longValue();
            assertEquals("Fan colors should progress from blue outer to lavender inner", expected[layer], actual);
        }
    }

    @Test
    public void fansOpenProgressivelyAfterTheHeadsetHasSettled() throws Exception {
        Class<?> spec = requireSpec();
        long headReturnEndMs = constantLong(spec, "HEAD_DIP_RETURN_END_MS");
        long fanStartMs = constantLong(spec, "FAN_OPEN_START_MS");

        assertTrue("Fans must wait until the head has returned", fanStartMs >= headReturnEndMs);
        assertEquals(0f, valueAt(spec, "fanOpenProgressAt", 1700L), 0.0001f);
        float earlyReveal = valueAt(spec, "fanOpenProgressAt", 1900L);
        float laterReveal = valueAt(spec, "fanOpenProgressAt", 2300L);
        assertTrue("The first visible fan stage should remain partial", earlyReveal > 0f && earlyReveal < 0.5f);
        assertTrue("The fan should visibly advance before its final state", laterReveal > earlyReveal && laterReveal < 1f);
        assertEquals(1f, valueAt(spec, "fanOpenProgressAt", 2550L), 0.0001f);
    }

    private static float exitProgressAt(Class<?> type, long elapsedMs) {
        try {
            return (float) type.getMethod("exitProgressAt", long.class).invoke(null, elapsedMs);
        } catch (NoSuchMethodException missing) {
            fail("LaunchMotionSpec should expose exitProgressAt for the approved upward launch exit");
            return Float.NaN;
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static float exitScreenOffsetYAt(Class<?> type, long elapsedMs, float screenHeightPx) {
        try {
            return (float) type.getMethod("exitScreenOffsetYAt", long.class, float.class)
                .invoke(null, elapsedMs, screenHeightPx);
        } catch (NoSuchMethodException missing) {
            fail("LaunchMotionSpec should move the complete intro screen upward by its viewport height");
            return Float.NaN;
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    private static float exitArtworkLagOffsetYAt(Class<?> type, long elapsedMs) {
        try {
            return (float) type.getMethod("exitArtworkLagOffsetYAt", long.class).invoke(null, elapsedMs);
        } catch (NoSuchMethodException missing) {
            fail("LaunchMotionSpec should keep the intact artwork lag within the approved 60 px");
            return Float.NaN;
        } catch (ReflectiveOperationException error) {
            throw new AssertionError(error);
        }
    }

    @Test
    public void upwardExitMovesTheWholeScreenAndCapsArtworkLagAtSixtyPixels() throws Exception {
        Class<?> spec = requireSpec();
        assertEquals(0f, exitProgressAt(spec, 0L), 0.0001f);
        long durationMs = constantLong(spec, "EXIT_DURATION_MS");
        assertEquals(900L, durationMs);
        assertEquals(0.5f, exitProgressAt(spec, durationMs / 2L), 0.0001f);
        assertEquals(1f, exitProgressAt(spec, durationMs), 0.0001f);
        assertEquals(1f, exitProgressAt(spec, durationMs + 100L), 0.0001f);

        assertEquals(0f, exitScreenOffsetYAt(spec, 0L, 1_000f), 0.0001f);
        assertEquals(-500f, exitScreenOffsetYAt(spec, durationMs / 2L, 1_000f), 0.0001f);
        assertEquals(-1_000f, exitScreenOffsetYAt(spec, durationMs, 1_000f), 0.0001f);

        assertEquals(0f, exitArtworkLagOffsetYAt(spec, 0L), 0.0001f);
        assertEquals(60f, exitArtworkLagOffsetYAt(spec, durationMs / 3L), 0.0001f);
        assertEquals(60f, exitArtworkLagOffsetYAt(spec, durationMs), 0.0001f);
        for (long elapsedMs = 0L; elapsedMs <= durationMs; elapsedMs += 25L) {
            float lagPx = exitArtworkLagOffsetYAt(spec, elapsedMs);
            assertTrue("Artwork lag must never become negative", lagPx >= 0f);
            assertTrue("Artwork lag must not exceed the approved 60 px", lagPx <= 60f);
        }
    }

    @Test
    public void sineLinesRemainRevealedThroughTheFinalLaunchFrame() throws Exception {
        Class<?> spec = requireSpec();
        long fanEndMs = constantLong(spec, "FAN_OPEN_END_MS");
        long lineStartMs = constantLong(spec, "LINE_REVEAL_START_MS");
        long lineDurationMs = constantLong(spec, "LINE_REVEAL_DURATION_MS");

        assertTrue("Sine lines must wait until the fan is fully open", lineStartMs > fanEndMs);
        assertEquals(0f, valueAt(spec, "lineRevealProgressAt", 2900L), 0.0001f);
        float partialLine = valueAt(spec, "lineRevealProgressAt", 3100L);
        assertTrue("Sine lines should be visible at the 3.1-second storyboard stage", partialLine > 0f && partialLine < 1f);
        assertEquals(1f, valueAt(spec, "lineRevealProgressAt", lineStartMs + lineDurationMs), 0.0001f);
        assertEquals(1f, valueAt(spec, "lineRevealProgressAt", 5900L), 0.0001f);
    }
}
