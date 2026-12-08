package com.neiro.aftertone.ui.screens;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

public final class LaunchScreenContinueControlContractTest {
    private static final String SOURCE_RELATIVE_PATH =
            "src/main/java/com/neiro/aftertone/ui/screens/LaunchScreen.kt";

    private static Path launchScreenSource() {
        Path workingDirectory = Paths.get(System.getProperty("user.dir"));
        Path moduleRelative = workingDirectory.resolve(SOURCE_RELATIVE_PATH);
        if (Files.isRegularFile(moduleRelative)) return moduleRelative;

        Path rootRelative = workingDirectory.resolve("app").resolve(SOURCE_RELATIVE_PATH);
        assertTrue("LaunchScreen.kt should exist at the app module source path", Files.isRegularFile(rootRelative));
        return rootRelative;
    }

    @Test
    public void launchScreenDoesNotRenderContinueButtonOrLabel() throws IOException {
        String source = new String(Files.readAllBytes(launchScreenSource()), StandardCharsets.UTF_8);

        assertFalse("The launch screen must not render a Continue TextButton", source.contains("TextButton("));
        assertFalse("The launch screen must not show the approved-removed label", source.contains("Продолжить"));
    }
}
