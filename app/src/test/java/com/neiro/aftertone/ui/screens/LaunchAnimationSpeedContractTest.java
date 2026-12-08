package com.neiro.aftertone.ui.screens;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;

/** Reflection keeps the test compilable before the missing production contract is implemented. */
public final class LaunchAnimationSpeedContractTest {
    private static final String SPEED_CLASS = "com.neiro.aftertone.ui.screens.LaunchAnimationSpeed";
    private static final String REPOSITORY_CLASS = "com.neiro.aftertone.ui.screens.LaunchAnimationSpeedRepository";
    private static final String STORAGE_CLASS = "com.neiro.aftertone.ui.screens.LaunchAnimationSpeedStorage";

    private static Class<?> requireClass(String name, String description) {
        try {
            return Class.forName(name);
        } catch (ClassNotFoundException missing) {
            fail(description);
            return null;
        }
    }

    @Test
    public void exposesOnlyTheFiveApprovedSpeedsAndDefaultsToOneTimes() throws Exception {
        Class<?> speed = requireClass(SPEED_CLASS, "LaunchAnimationSpeed should define the approved speed choices");
        Field optionsField = speed.getField("OPTIONS");
        Field defaultField = speed.getField("DEFAULT");
        assertEquals(Arrays.asList(0.5f, 0.75f, 1.0f, 1.25f, 1.5f), optionsField.get(null));
        assertEquals(1.0f, defaultField.getFloat(null), 0.0001f);
    }

    @Test
    public void formatsEverySpeedWithRussianDecimalCommaAndNeverUsesUsuallyLabel() throws Exception {
        Class<?> speed = requireClass(SPEED_CLASS, "LaunchAnimationSpeed should format the approved slider labels");
        Method label = speed.getMethod("label", float.class);
        List<String> actual = Arrays.asList(
            (String) label.invoke(null, 0.5f),
            (String) label.invoke(null, 0.75f),
            (String) label.invoke(null, 1.0f),
            (String) label.invoke(null, 1.25f),
            (String) label.invoke(null, 1.5f)
        );
        assertEquals(Arrays.asList("0,5×", "0,75×", "1,0×", "1,25×", "1,5×"), actual);
        assertFalse(actual.toString().toLowerCase(Locale.ROOT).contains("обычно"));
    }

    @Test
    public void invalidSpeedValuesFallBackToTheOneTimesDefault() throws Exception {
        Class<?> speed = requireClass(SPEED_CLASS, "LaunchAnimationSpeed should constrain persisted values");
        Method normalize = speed.getMethod("normalize", float.class);
        assertEquals(1.0f, (float) normalize.invoke(null, Float.NaN), 0.0001f);
        assertEquals(1.0f, (float) normalize.invoke(null, Float.POSITIVE_INFINITY), 0.0001f);
        assertEquals(1.0f, (float) normalize.invoke(null, 0.76f), 0.0001f);
        assertEquals(1.0f, (float) normalize.invoke(null, 8.0f), 0.0001f);
        assertEquals(0.75f, (float) normalize.invoke(null, 0.75f), 0.0001f);
    }

    @Test
    public void scalesAnimationElapsedTimeWithoutChangingItsConfiguredDuration() throws Exception {
        Class<?> speed = requireClass(SPEED_CLASS, "LaunchAnimationSpeed should scale elapsed time independently of artwork geometry");
        Method scale = speed.getMethod("scaleElapsedMs", long.class, float.class, long.class);
        assertEquals(1000L, scale.invoke(null, 2000L, 0.5f, 6000L));
        assertEquals(3000L, scale.invoke(null, 3000L, 1.0f, 6000L));
        assertEquals(6000L, scale.invoke(null, 4000L, 1.5f, 6000L));
        assertEquals(0L, scale.invoke(null, -50L, 1.0f, 6000L));
        assertEquals(900L, scale.invoke(null, 2000L, 0.5f, 900L));
    }

    @Test
    public void savedSpeedLoadsInANewRepositoryAndInvalidStorageFallsBackToDefault() throws Exception {
        Class<?> storage = requireClass(STORAGE_CLASS, "LaunchAnimationSpeedStorage should make persistence testable");
        Class<?> repository = requireClass(REPOSITORY_CLASS, "LaunchAnimationSpeedRepository should persist the chosen speed");
        AtomicReference<Float> stored = new AtomicReference<>();
        Object storageProxy = Proxy.newProxyInstance(
            storage.getClassLoader(),
            new Class<?>[] { storage },
            (proxy, method, args) -> {
                if (method.getName().equals("readSpeed")) return stored.get();
                if (method.getName().equals("writeSpeed")) {
                    stored.set((Float) args[0]);
                    return null;
                }
                return null;
            }
        );
        Constructor<?> constructor = repository.getConstructor(storage);
        Object first = constructor.newInstance(storageProxy);
        Method load = repository.getMethod("load");
        Method save = repository.getMethod("save", float.class);
        assertEquals(1.0f, (float) load.invoke(first), 0.0001f);
        save.invoke(first, 0.75f);
        Object afterRestart = constructor.newInstance(storageProxy);
        assertEquals(0.75f, (float) load.invoke(afterRestart), 0.0001f);
        stored.set(0.76f);
        assertTrue("Unapproved values must not survive loading", (float) load.invoke(afterRestart) == 1.0f);
    }
}
