package com.wizardingcraft.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigManagerTest {
    @TempDir
    Path dir;

    private Path file() {
        return dir.resolve(ConfigManager.FILE_NAME);
    }

    private WizardingConfig loadFrom(String json) throws IOException {
        Files.writeString(file(), json);
        return ConfigManager.load(dir);
    }

    @Test
    void firstRunWritesEveryOption() throws IOException {
        assertEquals(WizardingConfig.DEFAULT, ConfigManager.load(dir));

        JsonObject json = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        assertFalse(json.getAsJsonObject("shoreshatterBlockDamage").get("insideAcademy").getAsBoolean());
        assertTrue(json.getAsJsonObject("shoreshatterBlockDamage").get("outsideAcademy").getAsBoolean());
        assertTrue(json.get("allowForbiddenSpellsInSurvival").getAsBoolean());
        assertEquals("high", json.get("spellParticleDensity").getAsString());
        assertTrue(json.get("enableSpellClash").getAsBoolean());
        assertEquals(300, json.get("galeballMatchDurationSeconds").getAsInt());
        assertEquals(5, json.size());
    }

    @Test
    void readsBackWhatItWrote() {
        ConfigManager.load(dir);
        assertEquals(WizardingConfig.DEFAULT, ConfigManager.load(dir));
    }

    @Test
    void keepsEditsAndFillsInMissingOptions() throws IOException {
        WizardingConfig config = loadFrom("""
                {"spellParticleDensity": "LOW", "galeballMatchDurationSeconds": 120, "note": "mine",
                 "shoreshatterBlockDamage": {"outsideAcademy": false}}""");

        assertEquals(ParticleDensity.LOW, config.spellParticleDensity());
        assertEquals(120, config.galeballMatchDurationSeconds());
        assertEquals(new WizardingConfig.BlockDamage(false, false), config.shoreshatterBlockDamage());

        JsonObject saved = JsonParser.parseString(Files.readString(file())).getAsJsonObject();
        assertEquals("LOW", saved.get("spellParticleDensity").getAsString());
        assertEquals("mine", saved.get("note").getAsString());
        assertTrue(saved.has("enableSpellClash"));
        assertTrue(saved.getAsJsonObject("shoreshatterBlockDamage").has("insideAcademy"));
    }

    @Test
    void badValuesFallBackOneByOneAndStayInTheFile() throws IOException {
        String json = """
                {"shoreshatterBlockDamage": "yes", "allowForbiddenSpellsInSurvival": "maybe",
                 "spellParticleDensity": "ultra", "enableSpellClash": false, "galeballMatchDurationSeconds": 5}""";
        WizardingConfig config = loadFrom(json);

        assertEquals(WizardingConfig.DEFAULT.shoreshatterBlockDamage(), config.shoreshatterBlockDamage());
        assertTrue(config.allowForbiddenSpellsInSurvival());
        assertEquals(ParticleDensity.HIGH, config.spellParticleDensity());
        assertFalse(config.enableSpellClash());
        assertEquals(300, config.galeballMatchDurationSeconds());
        assertEquals(json, Files.readString(file()));
    }

    @Test
    void brokenJsonIsSetAside() throws IOException {
        assertEquals(WizardingConfig.DEFAULT, loadFrom("{\"enableSpellClash\": fal"));
        assertEquals("{\"enableSpellClash\": fal", Files.readString(dir.resolve(ConfigManager.FILE_NAME + ".broken")));
        assertEquals(WizardingConfig.DEFAULT, ConfigManager.load(dir));
    }

    @Test
    void emptyFileIsReplacedWithDefaults() throws IOException {
        assertEquals(WizardingConfig.DEFAULT, loadFrom(""));
        assertTrue(Files.size(file()) > 0);
    }

    @Test
    void densityNeverRemovesAnEffect() {
        for (ParticleDensity density : ParticleDensity.values()) {
            assertEquals(1, density.scale(1));
            assertEquals(0, density.scale(0));
        }
        assertEquals(35, ParticleDensity.LOW.scale(100));
        assertEquals(100, ParticleDensity.HIGH.scale(100));
    }
}
