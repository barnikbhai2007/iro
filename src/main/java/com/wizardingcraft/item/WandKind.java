package com.wizardingcraft.item;

import com.wizardingcraft.house.House;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellPage;
import net.minecraft.util.Rarity;
import net.minecraft.util.math.random.Random;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The four woods a wand can be made of, and what each is good at. */
public enum WandKind {
    /** Kind to its owner's friends. Strong at lantern whales and at disarming. */
    DRIFTWOOD("driftwood", 1.0F, 1.0F, 1.1F, 1.0F, Rarity.UNCOMMON),
    /** Careful. Wards come back sooner and last longer. */
    ASHWOOD("ashwood", 0.9F, 0.85F, 1.0F, 1.0F, Rarity.UNCOMMON),
    /** Quick to anger. Fights harder and drinks more. */
    BLACKTHORN("blackthorn", 1.1F, 1.0F, 1.2F, 1.0F, Rarity.UNCOMMON),
    /** There is only one, and it was not made by anybody. */
    LODESTAR("lodestar", 0.75F, 0.7F, 1.35F, 1.3F, Rarity.EPIC);

    private static final Set<SpellDefinition> FRIENDLY = Set.of(SpellCatalog.LANTERN_WHALE, SpellCatalog.UNHAND);
    private static final Set<SpellDefinition> WARDS = Set.of(SpellCatalog.MIRRORWARD, SpellCatalog.SAFE_HARBOR);
    private static final Set<SpellDefinition> ELEMENTAL = Set.of(SpellCatalog.BREAKWATER, SpellCatalog.SQUALL);
    private static final float FRIENDLY_POWER = 1.2F;
    private static final float FIERCE_POWER = 1.25F;
    private static final float WARD_REST = 0.8F;
    private static final int EXTRA_WARD_TICKS = 40;
    /** As many as a quick finger, so whoever holds it wins a clash without lifting one. */
    private static final float LODESTAR_PUSHES = 8.0F;

    private final String id;
    private final float mana;
    private final float cooldown;
    private final float velocity;
    private final float brilliance;
    private final Rarity rarity;

    WandKind(String id, float mana, float cooldown, float velocity, float brilliance, Rarity rarity) {
        this.id = id;
        this.mana = mana;
        this.cooldown = cooldown;
        this.velocity = velocity;
        this.brilliance = brilliance;
        this.rarity = rarity;
    }

    public String id() {
        return id;
    }

    public Rarity rarity() {
        return rarity;
    }

    public float mana() {
        return mana;
    }

    /** The cooldown multiplier it is known for. Some spells do better still. */
    public float cooldown() {
        return cooldown;
    }

    public float cooldownFor(SpellDefinition spell) {
        return this == ASHWOOD && WARDS.contains(spell) ? cooldown * WARD_REST : cooldown;
    }

    public float velocity() {
        return velocity;
    }

    public float powerFor(SpellDefinition spell) {
        return switch (this) {
            case DRIFTWOOD -> FRIENDLY.contains(spell) ? FRIENDLY_POWER : 1.0F;
            case BLACKTHORN -> spell.page() == SpellPage.DUEL && !WARDS.contains(spell) || ELEMENTAL.contains(spell) ? FIERCE_POWER : 1.0F;
            case ASHWOOD, LODESTAR -> 1.0F;
        };
    }

    public float brilliance() {
        return brilliance;
    }

    public float clashPushes() {
        return this == LODESTAR ? LODESTAR_PUSHES : 0.0F;
    }

    public int extraHoldTicks(SpellDefinition spell) {
        return this == ASHWOOD && spell == SpellCatalog.MIRRORWARD ? EXTRA_WARD_TICKS : 0;
    }

    /**
     * Picks a wand for somebody. Each House leans towards one wood, but no wood is out of the question.
     * The Lodestar is never for sale.
     */
    public static WandKind suiting(Optional<House> house, Random random) {
        List<WandKind> chances = house.map(home -> switch (home) {
            case KILN -> List.of(BLACKTHORN, BLACKTHORN, BLACKTHORN, DRIFTWOOD, ASHWOOD);
            case BRIAR -> List.of(DRIFTWOOD, DRIFTWOOD, DRIFTWOOD, BLACKTHORN, ASHWOOD);
            case COMET -> List.of(ASHWOOD, ASHWOOD, ASHWOOD, DRIFTWOOD, BLACKTHORN);
            case TIDE -> List.of(DRIFTWOOD, DRIFTWOOD, ASHWOOD, ASHWOOD, BLACKTHORN);
        }).orElse(List.of(DRIFTWOOD, ASHWOOD, BLACKTHORN));
        return chances.get(random.nextInt(chances.size()));
    }
}
