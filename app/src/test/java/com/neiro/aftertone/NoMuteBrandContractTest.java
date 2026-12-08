package com.neiro.aftertone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

public final class NoMuteBrandContractTest {
    private static Path projectRoot() {
        for (Path current = Paths.get("").toAbsolutePath(); current != null; current = current.getParent()) {
            if (Files.isRegularFile(current.resolve("app/src/main/res/values/strings.xml"))) {
                return current;
            }
        }
        throw new AssertionError("Could not locate the Android project root from the test working directory");
    }

    private static String read(String relativePath) throws IOException {
        return Files.readString(projectRoot().resolve(relativePath));
    }

    @Test
    public void installedLabelAndStringResourcesUseNoMute() throws Exception {
        String strings = read("app/src/main/res/values/strings.xml");
        Matcher appName = Pattern.compile("<string name=\"app_name\">([^<]+)</string>").matcher(strings);

        assertTrue("The app_name resource must be present", appName.find());
        assertEquals("NoMute", appName.group(1));
        assertFalse("User-facing string resources must not show the retired brand", strings.contains("Aftertone"));
    }

    @Test
    public void visibleScreensAndBackupCopyUseNoMute() throws Exception {
        String app = read("app/src/main/java/com/neiro/aftertone/AftertoneApp.kt");
        String library = read("app/src/main/java/com/neiro/aftertone/ui/screens/LibraryScreen.kt");
        String settings = read("app/src/main/java/com/neiro/aftertone/ui/screens/SettingsScreen.kt");
        String home = read("app/src/main/java/com/neiro/aftertone/ui/screens/HomeScreen.kt");
        String search = read("app/src/main/java/com/neiro/aftertone/ui/screens/SearchScreen.kt");
        String dialogs = read("app/src/main/java/com/neiro/aftertone/ui/dialogs/LibraryDialogs.kt");
        String backupCodec = read("app/src/main/java/com/neiro/aftertone/storage/LibraryBackupManifestCodec.kt");
        String restore = read("app/src/main/java/com/neiro/aftertone/storage/LibraryRestoreTransaction.kt");

        assertTrue("New backup exports should use the NoMute filename", app.contains("NoMute_backup.zip"));
        assertFalse(app.contains("Aftertone_backup.zip"));
        assertFalse(app.contains("Не удаляй Aftertone."));
        assertTrue(library.contains("note = \"При удалении NoMute"));
        assertFalse(library.contains("note = \"При удалении Aftertone"));
        assertTrue(settings.contains("text = \"Выбери цветовую тему NoMute."));
        assertTrue(settings.contains("text = \"Тема хранится только в NoMute"));
        assertFalse(settings.contains("цветовую тему Aftertone"));
        assertTrue(home.contains("Text(\"NoMute\""));
        assertTrue(home.contains("NoMute сохранит приватную копию"));
        assertFalse(home.contains("Aftertone сохранит приватную копию"));
        assertTrue(search.contains("импортировал в NoMute"));
        assertFalse(search.contains("импортировал в Aftertone"));
        assertTrue(dialogs.contains("NoMute удалит свою копию"));
        assertFalse(dialogs.contains("Aftertone удалит свою копию"));
        assertTrue(backupCodec.contains("This is not a NoMute backup archive."));
        assertFalse(backupCodec.contains("not an Aftertone backup archive"));
        assertTrue(restore.contains("not owned by NoMute"));
        assertFalse(restore.contains("not owned by Aftertone"));
    }

    @Test
    public void documentationAndVerificationWorkflowUseNoMuteNames() throws Exception {
        String readme = read("README.md");
        String productSpec = read("docs/mobile-audio-player-spec.md");
        String workflow = read(".github/workflows/android-apk.yml");

        assertTrue(readme.contains("NoMute.apk"));
        assertTrue(readme.contains("NoMute.apk.sha256"));
        assertFalse(readme.contains("Aftertone"));
        assertFalse(productSpec.contains("Aftertone"));
        assertTrue(workflow.contains("name: nomute-debug-"));
        assertFalse(workflow.contains("Aftertone.apk"));
        assertFalse(workflow.contains("Installable Aftertone APK"));
    }
}
