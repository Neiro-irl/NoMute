package com.neiro.aftertone.ui.screens;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

import java.lang.reflect.Method;
import org.junit.Test;

/** Contract tests for the responsive, enlarged Settings splash preview. */
public final class LaunchAnimationPreviewLayoutContractTest {
    private static final String LAYOUT_CLASS =
        "com.neiro.aftertone.ui.screens.LaunchAnimationPreviewLayout";

    private static Class<?> requireLayout() {
        try {
            return Class.forName(LAYOUT_CLASS);
        } catch (ClassNotFoundException missing) {
            fail("Settings preview should expose a responsive layout contract");
            return null;
        }
    }

    private static float invokeFloat(Class<?> type, String methodName, float value)
        throws ReflectiveOperationException {
        Method method = type.getMethod(methodName, float.class);
        return ((Number) method.invoke(null, value)).floatValue();
    }

    @Test
    public void previewArtworkScalesWithCardWidthAndCapsAtTheApprovedSize() throws Exception {
        Class<?> layout = requireLayout();
        assertEquals(84f, invokeFloat(layout, "artworkWidthDp", 240f), 0.001f);
        assertEquals(105f, invokeFloat(layout, "artworkWidthDp", 300f), 0.001f);
        assertEquals(112f, invokeFloat(layout, "artworkWidthDp", 400f), 0.001f);
    }

    @Test
    public void previewArtworkPreservesTheApprovedNineByTwentySplashRatio() throws Exception {
        Class<?> layout = requireLayout();
        assertEquals(112f / (9f / 20f), invokeFloat(layout, "artworkHeightDp", 112f), 0.001f);
        assertEquals(84f / (9f / 20f), invokeFloat(layout, "artworkHeightDp", 84f), 0.001f);
    }
}
