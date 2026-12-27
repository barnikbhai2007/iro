package com.wizardingcraft.spell;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wizardingcraft.house.House;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static com.wizardingcraft.spell.CastMode.CHANNEL;
import static com.wizardingcraft.spell.CastMode.CHARGE;
import static com.wizardingcraft.spell.CastMode.TAP;
import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpellCatalogTest {
    /** The numbers requested for the mod: cast mode, mana, upkeep per second and cooldown in seconds. */
    private static final Map<String, Numbers> SPECIFICATION = Map.ofEntries(
            entry("wicklight", new Numbers(TAP, 5, 0, 0.5F)),
            entry("unhand", new Numbers(TAP, 15, 0, 2.0F)),
            entry("bellstrike", new Numbers(TAP, 18, 0, 2.5F)),
            entry("driftgrasp", new Numbers(CHANNEL, 0, 8, 0.5F)),
            entry("mirrorward", new Numbers(CHANNEL, 12, 6, 1.5F)),
            entry("safe_harbor", new Numbers(TAP, 45, 0, 15.0F)),
            entry("hearthroar", new Numbers(TAP, 16, 0, 2.0F)),
            entry("breakwater", new Numbers(TAP, 14, 0, 1.5F)),
            entry("latchlift", new Numbers(TAP, 10, 0, 1.5F)),
            entry("stonestill", new Numbers(TAP, 25, 0, 6.0F)),
            entry("lantern_whale", new Numbers(CHARGE, 40, 0, 10.0F)),
            entry("shoreshatter", new Numbers(TAP, 35, 0, 6.0F)),
            entry("fogstep", new Numbers(CHARGE, 22, 0, 3.5F)),
            entry("lodecall", new Numbers(TAP, 12, 0, 2.0F)),
            entry("squall", new Numbers(TAP, 18, 0, 3.0F)),
            entry("rimebind", new Numbers(TAP, 24, 0, 5.0F)),
            entry("mendlight", new Numbers(TAP, 28, 0, 8.0F)),
            entry("tomfoolery", new Numbers(TAP, 20, 0, 7.0F)),
            entry("thresher", new Numbers(TAP, 30, 0, 5.0F)),
            entry("eclipse_lance", new Numbers(TAP, 80, 0, 18.0F)));

    private record Numbers(CastMode mode, float mana, float upkeep, float cooldownSeconds) {
    }

    @Test
    void matchesTheSpecification() {
        for (SpellDefinition spell : SpellCatalog.all()) {
            Numbers actual = new Numbers(spell.mode(), spell.manaCost(), spell.manaPerSecond(), spell.cooldownTicks() / 20.0F);
            assertEquals(SPECIFICATION.get(spell.id().getPath()), actual, spell.id().getPath());
            assertEquals(spell.mode() == CHARGE, spell.maxChargeTicks() > 0, spell.id().getPath());
        }
    }

    @Test
    void twentySpellsOnTwoEvenPages() {
        assertEquals(20, SpellCatalog.all().size());
        assertEquals(10, SpellCatalog.onPage(SpellPage.DUEL).size());
        assertEquals(10, SpellCatalog.onPage(SpellPage.CRAFT).size());
    }

    @Test
    void onlyTheEclipseLanceIsForbiddenAndItWindsUp() {
        assertEquals(1, SpellCatalog.all().stream().filter(SpellDefinition::forbidden).count());
        assertTrue(SpellCatalog.ECLIPSE_LANCE.forbidden());
        assertEquals(8, SpellCatalog.ECLIPSE_LANCE.windupTicks());
    }

    @Test
    void everyNameAndMessageIsTranslated() throws IOException {
        JsonObject language;
        try (InputStream file = getClass().getResourceAsStream("/assets/wizardingcraft/lang/en_us.json")) {
            language = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (SpellDefinition spell : SpellCatalog.all()) {
            assertTranslated(language, spell.displayName());
            assertTranslated(language, spell.description());
            assertTranslated(language, spell.costLine());
            assertTranslated(language, spell.cooldownLine());
        }
        for (SpellPage page : SpellPage.values()) {
            assertTranslated(language, page.displayName());
        }
        for (House house : House.values()) {
            assertTranslated(language, house.displayName());
        }
        for (CastRefusal refusal : CastRefusal.values()) {
            assertTranslated(language, refusal.message(SpellCatalog.WICKLIGHT));
        }
    }

    private static void assertTranslated(JsonObject language, Text text) {
        String key = ((TranslatableTextContent) text.getContent()).getKey();
        assertTrue(language.has(key), "en_us.json is missing " + key);
    }
}
