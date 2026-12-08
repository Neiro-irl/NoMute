package com.neiro.aftertone.ui.screens;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

import java.util.concurrent.atomic.AtomicInteger;
import kotlin.Unit;
import kotlin.jvm.functions.Function0;

public final class LaunchScreenGateContractTest {
    private static final String GATE_CLASS = "com.neiro.aftertone.ui.screens.LaunchScreenGate";

    private static Class<?> requireGate() {
        try {
            return Class.forName(GATE_CLASS);
        } catch (ClassNotFoundException missing) {
            fail("LaunchScreenGate should define the launch and external-audio routing contract");
            return null;
        }
    }

    private static boolean invoke(Class<?> type, String method, boolean continued, boolean externalRequest)
            throws ReflectiveOperationException {
        return (boolean) type.getMethod(method, boolean.class, boolean.class)
                .invoke(null, continued, externalRequest);
    }

    private static boolean invokeAnimationCompletion(long elapsedMs, Function0<Unit> openPlayer) throws Exception {
        try {
            return (boolean) requireGate().getMethod("completeIfAnimationFinished", long.class, Function0.class)
                    .invoke(null, elapsedMs, openPlayer);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGate should open the player when the launch animation reaches its final frame");
            return false;
        }
    }

    private static boolean shouldOpenNowPlaying(String currentTrackId) throws Exception {
        try {
            return (boolean) requireGate().getMethod("shouldOpenNowPlaying", String.class)
                    .invoke(null, currentTrackId);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGate should decide whether a current track exists before opening Now Playing");
            return false;
        }
    }

    private static boolean shouldContinueAnimation(long elapsedMs, boolean isExiting) throws Exception {
        try {
            return (boolean) requireGate().getMethod("shouldContinueAnimation", long.class, boolean.class)
                    .invoke(null, elapsedMs, isExiting);
        } catch (NoSuchMethodException missing) {
            fail("LaunchScreenGate should keep advancing launch artwork while the upward exit is in progress");
            return false;
        }
    }

    @Test
    public void launchAnimationKeepsAdvancingDuringUpwardSwipeExit() throws Exception {
        assertTrue("The launch artwork should keep advancing after a swipe starts exit",
                shouldContinueAnimation(2_400L, true));
        assertTrue("The final launch frames should continue until the exit finishes",
                shouldContinueAnimation(6_000L, true));
        assertFalse("The timeline should stop once complete and no exit is active",
                shouldContinueAnimation(6_000L, false));
    }

    @Test
    public void launchOpensNowPlayingOnlyWhenCurrentTrackExists() throws Exception {
        assertTrue(shouldOpenNowPlaying("track-1"));
        assertFalse(shouldOpenNowPlaying(null));
        assertFalse(shouldOpenNowPlaying(""));
    }

    @Test
    public void launchAnimationAutomaticallyOpensPlayerAtItsCompletionBoundary() throws Exception {
        AtomicInteger openCount = new AtomicInteger();
        Function0<Unit> openPlayer = () -> {
            openCount.incrementAndGet();
            return Unit.INSTANCE;
        };

        assertFalse(invokeAnimationCompletion(5_999L, openPlayer));
        assertEquals(0, openCount.get());
        assertTrue(invokeAnimationCompletion(6_000L, openPlayer));
        assertEquals(1, openCount.get());
    }

    @Test
    public void normalColdStartShowsLaunchScreenUntilContinue() throws Exception {
        assertTrue(invoke(requireGate(), "shouldShowLaunchScreen", false, false));
        assertFalse(invoke(requireGate(), "shouldShowLaunchScreen", true, false));
    }

    @Test
    public void externalAudioRequestBypassesLaunchScreen() throws Exception {
        assertFalse(invoke(requireGate(), "shouldShowLaunchScreen", false, true));
    }

    @Test
    public void externalAudioRequestMarksLaunchAsDismissedForWhenQueueClears() throws Exception {
        assertTrue(invoke(requireGate(), "rememberDismissed", false, true));
        assertTrue(invoke(requireGate(), "rememberDismissed", true, false));
        assertFalse(invoke(requireGate(), "rememberDismissed", false, false));
    }
}
