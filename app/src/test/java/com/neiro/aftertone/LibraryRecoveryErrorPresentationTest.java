package com.neiro.aftertone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public final class LibraryRecoveryErrorPresentationTest {
    private static final String PRESENTATION_CLASS =
            "com.neiro.aftertone.LibraryRecoveryErrorPresentation";

    private static Class<?> requirePresentation() {
        try {
            return Class.forName(PRESENTATION_CLASS);
        } catch (ClassNotFoundException missing) {
            fail("The recovery error screen should expose retry results after an attempt finishes.");
            return null;
        }
    }

    private static Object create(Class<?> type, boolean busy, String statusMessage)
            throws ReflectiveOperationException {
        return type.getMethod("create", boolean.class, String.class)
                .invoke(null, busy, statusMessage);
    }

    private static Object property(Class<?> type, Object value, String getter)
            throws ReflectiveOperationException {
        return type.getMethod(getter).invoke(value);
    }

    @Test
    public void completedRetryDisplaysItsStatusOnTheRecoveryErrorScreen() throws Exception {
        Class<?> type = requirePresentation();
        String retryFailure = "Не удалось проверить или восстановить архив.";

        Object presentation = create(type, false, retryFailure);

        assertEquals(retryFailure, property(type, presentation, "getStatusMessage"));
        assertEquals("Повторить восстановление", property(type, presentation, "getButtonLabel"));
        assertEquals(Boolean.TRUE, property(type, presentation, "getActionEnabled"));
    }

    @Test
    public void busyRetryShowsProgressAndHidesThePreviousStatus() throws Exception {
        Class<?> type = requirePresentation();

        Object presentation = create(type, true, "Предыдущая попытка не удалась.");

        assertNull(property(type, presentation, "getStatusMessage"));
        assertEquals("Проверяю восстановление…", property(type, presentation, "getButtonLabel"));
        assertEquals(Boolean.FALSE, property(type, presentation, "getActionEnabled"));
    }
}
