package dev.fungus.hearts.ui;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import static org.junit.jupiter.api.Assertions.*;

class SettingsTextTest {
    @Test void removedHelperMessagesAreAbsentFromTheUiTranslations() throws Exception {
        try (var stream = getClass().getResourceAsStream("/assets/fungus_heart_indicator/lang/en_us.json")) {
            assertNotNull(stream);
            var translations = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(translations.has("fungus_hearts.auto_saved"));
            assertFalse(translations.has("fungus_hearts.entity_hint"));
            for (String key : List.of("save_problem", "save_recovery", "retry", "discard_exit")) {
                assertTrue(translations.has("fungus_hearts." + key));
            }
        }
    }

    @Test void knownWrongLanguageBundlesUseTheEnglishFallbackInstead() {
        String folder = "/assets/fungus_heart_indicator/lang/";
        for (String language : List.of("bg_bg", "ca_es", "da_dk", "hr_hr", "ms_my", "nb_no",
                "nn_no", "sk_sk", "sr_sp", "th_th")) {
            assertNull(getClass().getResource(folder + language + ".json"), language);
        }
        assertNotNull(getClass().getResource(folder + "en_us.json"));
        assertNotNull(getClass().getResource(folder + "fr_fr.json"));
    }

    @Test void everyPackagedLanguageProvidesTheSaveRecoveryDialog() throws Exception {
        var english = getClass().getResource("/assets/fungus_heart_indicator/lang/en_us.json");
        assertNotNull(english);
        try (var entries = Files.list(Path.of(english.toURI()).getParent())) {
            var languages = entries.filter(path -> path.toString().endsWith(".json")).toList();
            assertTrue(languages.size() > 1);
            for (Path language : languages) {
                try (var reader = Files.newBufferedReader(language, StandardCharsets.UTF_8)) {
                    var translations = JsonParser.parseReader(reader).getAsJsonObject();
                    for (String key : List.of("save_problem", "save_recovery", "retry", "discard_exit")) {
                        assertTrue(translations.has("fungus_hearts." + key), language + ": " + key);
                        assertFalse(translations.get("fungus_hearts." + key).getAsString().isBlank(),
                                language + ": " + key);
                    }
                    assertFalse(translations.has("fungus_hearts.save_failed"), language.toString());
                }
            }
        }
    }

    @Test void neitherSettingsScreenCanRenderTheRemovedHelperMessages() throws Exception {
        for (Class<?> type : List.of(HeartSettingsScreen.class, EntitySelectionScreen.class, EntitySettingsScreen.class)) {
            try (var stream = type.getResourceAsStream("/" + type.getName().replace('.', '/') + ".class")) {
                assertNotNull(stream);
                ClassNode node = new ClassNode();
                new ClassReader(stream).accept(node, 0);
                for (var method : node.methods) {
                    for (var instruction : method.instructions) {
                        if (instruction instanceof LdcInsnNode literal && literal.cst instanceof String text) {
                            assertNotEquals("auto_saved", text, type.getSimpleName());
                            assertNotEquals("entity_hint", text, type.getSimpleName());
                            assertNotEquals("fungus_hearts.auto_saved", text, type.getSimpleName());
                            assertNotEquals("fungus_hearts.entity_hint", text, type.getSimpleName());
                        }
                    }
                }
            }
        }
    }
}
