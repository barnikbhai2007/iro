package com.wizardingcraft.spell;

import net.minecraft.util.Identifier;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.wizardingcraft.spell.SpellPage.CRAFT;
import static com.wizardingcraft.spell.SpellPage.DUEL;

/**
 * Every spell in the mod. Declaration order is wheel order.
 *
 * <p>Numbers and colours follow the table in {@code docs/WORLD_BIBLE.md}.
 */
public final class SpellCatalog {
    private static final Map<Identifier, SpellDefinition> SPELLS = new LinkedHashMap<>();

    public static final SpellDefinition WICKLIGHT = add(SpellDefinition.builder("wicklight", CRAFT)
            .mana(5).cooldown(0.5F).colors(0xFFE7A8, 0xFFB347).starter());
    public static final SpellDefinition UNHAND = add(SpellDefinition.builder("unhand", DUEL)
            .mana(15).cooldown(2.0F).colors(0xFF9D3C, 0xFFE1A6).starter());
    public static final SpellDefinition BELLSTRIKE = add(SpellDefinition.builder("bellstrike", DUEL)
            .mana(18).cooldown(2.5F).colors(0xE9B44C, 0xFFF3C9));
    public static final SpellDefinition DRIFTGRASP = add(SpellDefinition.builder("driftgrasp", CRAFT)
            .channel(8).cooldown(0.5F).colors(0xC7B2FF, 0x8F6BFF));
    public static final SpellDefinition MIRRORWARD = add(SpellDefinition.builder("mirrorward", DUEL)
            .mana(12).channel(6).cooldown(1.5F).colors(0x8CF0DC, 0xE6FFFA).starter());
    public static final SpellDefinition SAFE_HARBOR = add(SpellDefinition.builder("safe_harbor", DUEL)
            .mana(45).cooldown(15.0F).colors(0x57B8FF, 0xD7F0FF));
    public static final SpellDefinition HEARTHROAR = add(SpellDefinition.builder("hearthroar", DUEL)
            .mana(16).cooldown(2.0F).colors(0xFF6F2C, 0xFFC857).starter());
    public static final SpellDefinition BREAKWATER = add(SpellDefinition.builder("breakwater", CRAFT)
            .mana(14).cooldown(1.5F).colors(0x2C8DFF, 0xBFE6FF));
    public static final SpellDefinition LATCHLIFT = add(SpellDefinition.builder("latchlift", CRAFT)
            .mana(10).cooldown(1.5F).colors(0xE3C567, 0xFFF6D1));
    public static final SpellDefinition STONESTILL = add(SpellDefinition.builder("stonestill", CRAFT)
            .mana(25).cooldown(6.0F).colors(0xAEBBC7, 0xEDF3F7));
    public static final SpellDefinition LANTERN_WHALE = add(SpellDefinition.builder("lantern_whale", DUEL)
            .mana(40).charge(1.0F).cooldown(10.0F).colors(0xD9F4FF, 0xFFEFC2));
    public static final SpellDefinition SHORESHATTER = add(SpellDefinition.builder("shoreshatter", DUEL)
            .mana(35).cooldown(6.0F).colors(0xFFF1D6, 0xFF7B3A));
    public static final SpellDefinition FOGSTEP = add(SpellDefinition.builder("fogstep", CRAFT)
            .mana(22).charge(2.0F).cooldown(3.5F).colors(0xC3CFDA, 0x3A4654));
    public static final SpellDefinition LODECALL = add(SpellDefinition.builder("lodecall", CRAFT)
            .mana(12).cooldown(2.0F).colors(0xFFC94A, 0xFFF0B8).starter());
    public static final SpellDefinition SQUALL = add(SpellDefinition.builder("squall", CRAFT)
            .mana(18).cooldown(3.0F).colors(0xDDF1F4, 0x9CC9D1));
    public static final SpellDefinition RIMEBIND = add(SpellDefinition.builder("rimebind", DUEL)
            .mana(24).cooldown(5.0F).colors(0x9FE3FF, 0xF2FCFF));
    public static final SpellDefinition MENDLIGHT = add(SpellDefinition.builder("mendlight", CRAFT)
            .mana(28).cooldown(8.0F).colors(0xFFB4C9, 0xFFE9C2));
    public static final SpellDefinition TOMFOOLERY = add(SpellDefinition.builder("tomfoolery", CRAFT)
            .mana(20).cooldown(7.0F).colors(0xFF6FB5, 0x5EE0C4));
    public static final SpellDefinition THRESHER = add(SpellDefinition.builder("thresher", DUEL)
            .mana(30).cooldown(5.0F).colors(0xDCE3EC, 0xA3213F));
    public static final SpellDefinition ECLIPSE_LANCE = add(SpellDefinition.builder("eclipse_lance", DUEL)
            .mana(80).windup(0.4F).cooldown(18.0F).colors(0xFFF4D6, 0x1B1430).forbidden());

    private SpellCatalog() {
    }

    public static Optional<SpellDefinition> find(Identifier id) {
        return Optional.ofNullable(SPELLS.get(id));
    }

    public static boolean contains(Identifier id) {
        return SPELLS.containsKey(id);
    }

    public static Collection<SpellDefinition> all() {
        return Collections.unmodifiableCollection(SPELLS.values());
    }

    public static List<SpellDefinition> onPage(SpellPage page) {
        return SPELLS.values().stream().filter(spell -> spell.page() == page).toList();
    }

    public static Set<Identifier> allIds() {
        return Collections.unmodifiableSet(SPELLS.keySet());
    }

    public static Set<Identifier> starterIds() {
        return SPELLS.values().stream()
                .filter(SpellDefinition::starter)
                .map(SpellDefinition::id)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static SpellDefinition add(SpellDefinition.Builder builder) {
        SpellDefinition spell = builder.build();
        if (SPELLS.put(spell.id(), spell) != null) {
            throw new IllegalStateException("Spell declared twice: " + spell.id());
        }
        return spell;
    }
}
