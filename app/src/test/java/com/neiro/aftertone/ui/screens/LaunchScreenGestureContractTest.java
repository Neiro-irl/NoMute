package com.neiro.aftertone.ui.screens;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public final class LaunchScreenGestureContractTest {
    private static final String GESTURE_CLASS = "com.neiro.aftertone.ui.screens.LaunchScreenGesture";
    private static final String GATE_CLASS = "com.neiro.aftertone.ui.screens.LaunchScreenGate";

    private static Class<?> requireGesture() {
        try {
            return Class.forName(GESTURE_CLASS);
        } catch (ClassNotFoundException missing) {
            fail("LaunchScreenGesture should provide a live bidirectional drag contract");
            return null;
        }
    }

    private static Object beginDrag(float currentOffsetYpx) throws Exception {
        try {
            return requireGesture().getMethod("beginDrag", float.class).invoke(null, currentOffsetYpx);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGesture should begin from the current transition offset");
            return null;
        }
    }

    private static Object dragBy(Object frame, float deltaYpx, float screenHeightPx) throws Exception {
        try {
            return requireGesture().getMethod("dragBy", frame.getClass(), float.class, float.class)
                    .invoke(null, frame, deltaYpx, screenHeightPx);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGesture should apply each vertical delta to the visible screen position");
            return null;
        }
    }

    private static Object finishDrag(Object frame, boolean currentExitTarget, float minimumDistancePx,
            float screenHeightPx) throws Exception {
        try {
            return requireGesture().getMethod("finishDrag", frame.getClass(), boolean.class, float.class, float.class)
                    .invoke(null, frame, currentExitTarget, minimumDistancePx, screenHeightPx);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGesture should select an exit or reverse target from the drag direction");
            return null;
        }
    }

    private static Object cancelDrag(Object frame, boolean currentExitTarget, float screenHeightPx) throws Exception {
        try {
            return requireGesture().getMethod("cancelDrag", frame.getClass(), boolean.class, float.class)
                    .invoke(null, frame, currentExitTarget, screenHeightPx);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGesture should settle and clear an interrupted pointer drag");
            return null;
        }
    }

    private static float floatProperty(Object target, String property) throws Exception {
        return (float) target.getClass().getMethod(property).invoke(target);
    }

    private static boolean booleanProperty(Object target, String property) throws Exception {
        return (boolean) target.getClass().getMethod(property).invoke(target);
    }

    private static boolean shouldContinueAnimation(long elapsedMs, boolean isExiting, boolean isDragging)
            throws Exception {
        try {
            return (boolean) Class.forName(GATE_CLASS)
                    .getMethod("shouldContinueAnimation", long.class, boolean.class, boolean.class)
                    .invoke(null, elapsedMs, isExiting, isDragging);
        } catch (ClassNotFoundException | NoSuchMethodException missing) {
            fail("LaunchScreenGate should keep the storyboard frame loop active while a vertical drag is held");
            return false;
        }
    }

    @Test
    public void dragTracksTheFingerInBothDirectionsAtEarlyAndLateTransitionPositions() throws Exception {
        Object early = beginDrag(0f);
        early = dragBy(early, -120f, 1_000f);
        assertEquals(-120f, floatProperty(early, "getScreenOffsetYpx"), 0.01f);
        early = dragBy(early, 40f, 1_000f);
        assertEquals(-80f, floatProperty(early, "getScreenOffsetYpx"), 0.01f);

        Object late = beginDrag(-600f);
        late = dragBy(late, 100f, 1_000f);
        assertEquals(-500f, floatProperty(late, "getScreenOffsetYpx"), 0.01f);
        assertEquals(100f, floatProperty(late, "getTotalDragYpx"), 0.01f);
    }

    @Test
    public void upwardSwipeAdvancesAndDownwardSwipeReversesFromTheCurrentProgress() throws Exception {
        Object upward = dragBy(beginDrag(0f), -80f, 1_000f);
        Object advance = finishDrag(upward, false, 72f, 1_000f);
        assertTrue(booleanProperty(advance, "getTargetExiting"));
        assertEquals(0.08f, floatProperty(advance, "getExitProgress"), 0.001f);

        Object downward = dragBy(beginDrag(-700f), 80f, 1_000f);
        Object reverse = finishDrag(downward, true, 72f, 1_000f);
        assertFalse(booleanProperty(reverse, "getTargetExiting"));
        assertEquals(0.62f, floatProperty(reverse, "getExitProgress"), 0.001f);
    }

    @Test
    public void subThresholdDragKeepsTheExistingTransitionTarget() throws Exception {
        Object shortUpward = dragBy(beginDrag(0f), -71f, 1_000f);
        Object result = finishDrag(shortUpward, false, 72f, 1_000f);
        assertFalse(booleanProperty(result, "getTargetExiting"));

        Object shortDownward = dragBy(beginDrag(-500f), 71f, 1_000f);
        result = finishDrag(shortDownward, true, 72f, 1_000f);
        assertTrue(booleanProperty(result, "getTargetExiting"));
    }

    @Test
    public void downwardSwipesReturnTowardStartWithoutMovingScreenBelowItsOrigin() throws Exception {
        Object atOrigin = dragBy(beginDrag(0f), 120f, 1_000f);
        assertEquals(0f, floatProperty(atOrigin, "getScreenOffsetYpx"), 0.01f);

        Object movingHome = dragBy(beginDrag(-300f), 180f, 1_000f);
        assertEquals(-120f, floatProperty(movingHome, "getScreenOffsetYpx"), 0.01f);
        Object clampedAtOrigin = dragBy(movingHome, 500f, 1_000f);
        assertEquals(0f, floatProperty(clampedAtOrigin, "getScreenOffsetYpx"), 0.01f);

        Object release = finishDrag(clampedAtOrigin, true, 72f, 1_000f);
        assertFalse(booleanProperty(release, "getTargetExiting"));
        assertEquals(0f, floatProperty(release, "getScreenOffsetYpx"), 0.01f);
    }

    @Test
    public void cancelledDragClearsActiveStateAndKeepsThePriorTransitionTarget() throws Exception {
        Object exiting = dragBy(beginDrag(-400f), 120f, 1_000f);
        Object cancelledExit = cancelDrag(exiting, true, 1_000f);
        assertFalse(booleanProperty(cancelledExit, "isDragging"));
        assertTrue(booleanProperty(cancelledExit, "getTargetExiting"));
        assertEquals(-280f, floatProperty(cancelledExit, "getScreenOffsetYpx"), 0.01f);

        Object returning = dragBy(beginDrag(0f), 100f, 1_000f);
        Object cancelledReturn = cancelDrag(returning, false, 1_000f);
        assertFalse(booleanProperty(cancelledReturn, "isDragging"));
        assertFalse(booleanProperty(cancelledReturn, "getTargetExiting"));
        assertEquals(0f, floatProperty(cancelledReturn, "getScreenOffsetYpx"), 0.01f);
    }

    @Test
    public void storyboardLoopKeepsAdvancingDuringEarlyAndLateGestures() throws Exception {
        assertTrue(shouldContinueAnimation(250L, false, true));
        assertTrue(shouldContinueAnimation(5_900L, false, true));
        assertTrue(shouldContinueAnimation(6_000L, false, true));
        assertTrue(shouldContinueAnimation(6_000L, true, false));
        assertFalse(shouldContinueAnimation(6_000L, false, false));
    }
}
