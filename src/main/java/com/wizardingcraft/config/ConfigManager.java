package com.wizardingcraft.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.config.WizardingConfig.BlockDamage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Loads {@code wizardingcraft.json}, creating it on first run.
 *
 * <p>A hand-edited file is treated with care: missing options are added with their defaults, an
 * option with a bad value falls back to its default in memory while the file is left as written, and
 * a file that is not valid JSON is set aside as {@code wizardingcraft.json.broken}.
 */
public final class ConfigManager {
    public static final String FILE_NAME = WizardingCraft.MOD_ID + ".json";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {
    }

    public static WizardingConfig load(Path configDir) {
        Path file = configDir.resolve(FILE_NAME);
        if (Files.notExists(file)) {
            return writeDefaults(file);
        }

        JsonObject root;
        try {
            root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException e) {
            WizardingCraft.LOGGER.error("Could not read {}, using default settings", file, e);
            return WizardingConfig.DEFAULT;
        } catch (JsonParseException | IllegalStateException e) {
            return replaceBroken(file, e);
        }

        JsonObject asWritten = root.deepCopy();
        OptionReader options = new OptionReader(root);
        WizardingConfig defaults = WizardingConfig.DEFAULT;
        OptionReader damage = options.section("shoreshatterBlockDamage");
        WizardingConfig config = new WizardingConfig(
                new BlockDamage(
                        damage.bool("insideAcademy", defaults.shoreshatterBlockDamage().insideAcademy()),
                        damage.bool("outsideAcademy", defaults.shoreshatterBlockDamage().outsideAcademy())),
                options.bool("allowForbiddenSpellsInSurvival", defaults.allowForbiddenSpellsInSurvival()),
                options.density("spellParticleDensity", defaults.spellParticleDensity()),
                options.bool("enableSpellClash", defaults.enableSpellClash()),
                options.integer("galeballMatchDurationSeconds", defaults.galeballMatchDurationSeconds(),
                        WizardingConfig.MIN_MATCH_SECONDS, WizardingConfig.MAX_MATCH_SECONDS));

        if (!root.equals(asWritten)) {
            write(file, root);
        }
        return config;
    }

    private static WizardingConfig writeDefaults(Path file) {
        write(file, toJson(WizardingConfig.DEFAULT));
        return WizardingConfig.DEFAULT;
    }

    private static WizardingConfig replaceBroken(Path file, RuntimeException cause) {
        Path backup = file.resolveSibling(FILE_NAME + ".broken");
        WizardingCraft.LOGGER.error("{} is not valid JSON ({}). Keeping it as {} and starting from defaults",
                file, cause.getMessage(), backup.getFileName());
        try {
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            WizardingCraft.LOGGER.error("Could not set the broken file aside, leaving it in place", e);
            return WizardingConfig.DEFAULT;
        }
        return writeDefaults(file);
    }

    private static JsonObject toJson(WizardingConfig config) {
        JsonObject damage = new JsonObject();
        damage.addProperty("insideAcademy", config.shoreshatterBlockDamage().insideAcademy());
        damage.addProperty("outsideAcademy", config.shoreshatterBlockDamage().outsideAcademy());

        JsonObject root = new JsonObject();
        root.add("shoreshatterBlockDamage", damage);
        root.addProperty("allowForbiddenSpellsInSurvival", config.allowForbiddenSpellsInSurvival());
        root.addProperty("spellParticleDensity", config.spellParticleDensity().configName());
        root.addProperty("enableSpellClash", config.enableSpellClash());
        root.addProperty("galeballMatchDurationSeconds", config.galeballMatchDurationSeconds());
        return root;
    }

    /** Writes through a temporary file, so a crash mid-write cannot leave half a config behind. */
    private static void write(Path file, JsonObject json) {
        Path temporary = file.resolveSibling(FILE_NAME + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(temporary, GSON.toJson(json) + System.lineSeparator());
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            WizardingCraft.LOGGER.error("Could not save {}", file, e);
        }
    }

    /** Reads options out of one JSON object, filling in the ones that are missing. */
    private record OptionReader(JsonObject json) {
        private OptionReader section(String key) {
            JsonElement value = json.get(key);
            if (value instanceof JsonObject section) {
                return new OptionReader(section);
            }
            JsonObject section = new JsonObject();
            if (value == null) {
                json.add(key, section);
            } else {
                warnInvalid(key, value, "a group of options");
            }
            return new OptionReader(section);
        }

        private boolean bool(String key, boolean fallback) {
            JsonPrimitive value = primitive(key, new JsonPrimitive(fallback));
            if (value != null && value.isBoolean()) {
                return value.getAsBoolean();
            }
            warnInvalid(key, json.get(key), "true or false");
            return fallback;
        }

        private int integer(String key, int fallback, int min, int max) {
            JsonPrimitive value = primitive(key, new JsonPrimitive(fallback));
            if (value != null && value.isNumber()) {
                double number = value.getAsDouble();
                if (number == Math.rint(number) && number >= min && number <= max) {
                    return (int) number;
                }
            }
            warnInvalid(key, json.get(key), "a whole number from " + min + " to " + max);
            return fallback;
        }

        private ParticleDensity density(String key, ParticleDensity fallback) {
            JsonPrimitive value = primitive(key, new JsonPrimitive(fallback.configName()));
            if (value != null && value.isString()) {
                ParticleDensity parsed = ParticleDensity.byConfigName(value.getAsString()).orElse(null);
                if (parsed != null) {
                    return parsed;
                }
            }
            warnInvalid(key, json.get(key), "low, medium or high");
            return fallback;
        }

        /** The value for a key, adding the default if absent. Null when it is an array or object. */
        private JsonPrimitive primitive(String key, JsonPrimitive fallback) {
            if (!json.has(key)) {
                json.add(key, fallback);
            }
            return json.get(key) instanceof JsonPrimitive value ? value : null;
        }

        private static void warnInvalid(String key, JsonElement value, String expected) {
            WizardingCraft.LOGGER.warn("Ignoring {} = {} in {}: expected {}", key, value, FILE_NAME, expected);
        }
    }
}
