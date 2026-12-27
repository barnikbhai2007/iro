package com.wizardingcraft.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wizardingcraft.order.MagicOrder;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellCooldown;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Everything the mod remembers about one player. Immutable: change it with
 * {@link WizardDataManager#update}, which also tells the client.
 *
 * <p>Every saved field is optional, so worlds saved by an older version still load after a field is
 * added.
 *
 * @param favoriteSpells   spells the quick-cycle key steps through, empty for all known spells
 * @param cooldowns        spells at rest, keyed by spell id
 * @param boundBroom       the broom entity or item that answers when called
 * @param boundWand        the wand that chose this player
 * @param knownTidewells   tidewells this player has visited and may travel to
 * @param lastCastAt       world time of the last cast, which delays mana regeneration
 */
public record WizardData(
        Optional<MagicOrder> order,
        float mana,
        float maxMana,
        Set<Identifier> knownSpells,
        Identifier selectedSpell,
        List<Identifier> favoriteSpells,
        Map<Identifier, SpellCooldown> cooldowns,
        Optional<UUID> boundBroom,
        Optional<UUID> boundWand,
        Set<UUID> knownTidewells,
        long lastCastAt) {

    public static final float BASE_MAX_MANA = 100.0F;

    private static final Identifier DEFAULT_SPELL = SpellCatalog.WICKLIGHT.id();
    private static final Codec<Set<Identifier>> ID_SET_CODEC = setOf(Identifier.CODEC);
    private static final Codec<Set<UUID>> UUID_SET_CODEC = setOf(Uuids.INT_STREAM_CODEC);

    public static final Codec<WizardData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MagicOrder.CODEC.optionalFieldOf("order").forGetter(WizardData::order),
            Codec.FLOAT.optionalFieldOf("mana", BASE_MAX_MANA).forGetter(WizardData::mana),
            Codec.FLOAT.optionalFieldOf("max_mana", BASE_MAX_MANA).forGetter(WizardData::maxMana),
            ID_SET_CODEC.optionalFieldOf("known_spells", SpellCatalog.starterIds()).forGetter(WizardData::knownSpells),
            Identifier.CODEC.optionalFieldOf("selected_spell", DEFAULT_SPELL).forGetter(WizardData::selectedSpell),
            Identifier.CODEC.listOf().optionalFieldOf("favorite_spells", List.of()).forGetter(WizardData::favoriteSpells),
            Codec.unboundedMap(Identifier.CODEC, SpellCooldown.CODEC).optionalFieldOf("cooldowns", Map.of())
                    .forGetter(WizardData::cooldowns),
            Uuids.INT_STREAM_CODEC.optionalFieldOf("bound_broom").forGetter(WizardData::boundBroom),
            Uuids.INT_STREAM_CODEC.optionalFieldOf("bound_wand").forGetter(WizardData::boundWand),
            UUID_SET_CODEC.optionalFieldOf("known_tidewells", Set.of()).forGetter(WizardData::knownTidewells),
            Codec.LONG.optionalFieldOf("last_cast_at", 0L).forGetter(WizardData::lastCastAt)
    ).apply(instance, WizardData::new));

    public WizardData {
        maxMana = Float.isFinite(maxMana) ? Math.max(1.0F, maxMana) : BASE_MAX_MANA;
        mana = Float.isFinite(mana) ? MathHelper.clamp(mana, 0.0F, maxMana) : maxMana;
        knownSpells = Set.copyOf(knownSpells);
        favoriteSpells = List.copyOf(favoriteSpells);
        cooldowns = Map.copyOf(cooldowns);
        knownTidewells = Set.copyOf(knownTidewells);
    }

    /** A first-year student: unsorted, full mana, starter spells. */
    public static WizardData createDefault() {
        return new WizardData(Optional.empty(), BASE_MAX_MANA, BASE_MAX_MANA, SpellCatalog.starterIds(),
                DEFAULT_SPELL, List.of(), Map.of(), Optional.empty(), Optional.empty(), Set.of(), 0L);
    }

    public boolean knows(Identifier spell) {
        return knownSpells.contains(spell);
    }

    public boolean isOnCooldown(Identifier spell, long now) {
        SpellCooldown cooldown = cooldowns.get(spell);
        return cooldown != null && cooldown.isActive(now);
    }

    public WizardData withOrder(MagicOrder order) {
        return edit(draft -> draft.order(Optional.of(order)));
    }

    public WizardData withoutOrder() {
        return edit(draft -> draft.order(Optional.empty()));
    }

    /** Clamped to the player's maximum. */
    public WizardData withMana(float mana) {
        return edit(draft -> draft.mana(mana));
    }

    /** Raising the maximum leaves current mana alone. Lowering it drains any excess. */
    public WizardData withMaxMana(float maxMana) {
        return edit(draft -> draft.maxMana(maxMana));
    }

    public WizardData withSpellLearned(Identifier spell) {
        return withSpellsLearned(Set.of(spell));
    }

    public WizardData withSpellsLearned(Set<Identifier> spells) {
        Set<Identifier> combined = new HashSet<>(knownSpells);
        combined.addAll(spells);
        return edit(draft -> draft.knownSpells(combined));
    }

    public WizardData withSelectedSpell(Identifier spell) {
        return edit(draft -> draft.selectedSpell(spell));
    }

    public WizardData withFavoriteSpells(List<Identifier> spells) {
        return edit(draft -> draft.favoriteSpells(spells));
    }

    public WizardData withBoundBroom(Optional<UUID> broom) {
        return edit(draft -> draft.boundBroom(broom));
    }

    public WizardData withBoundWand(Optional<UUID> wand) {
        return edit(draft -> draft.boundWand(wand));
    }

    public WizardData withTidewell(UUID well) {
        Set<UUID> combined = new HashSet<>(knownTidewells);
        combined.add(well);
        return edit(draft -> draft.knownTidewells(combined));
    }

    /** Pays for a cast, starts its cooldown and drops cooldowns that have run out. */
    public WizardData afterCast(Identifier spell, float manaSpent, int cooldownTicks, long now) {
        Map<Identifier, SpellCooldown> active = new HashMap<>();
        cooldowns.forEach((id, cooldown) -> {
            if (cooldown.isActive(now)) {
                active.put(id, cooldown);
            }
        });
        if (cooldownTicks > 0) {
            active.put(spell, new SpellCooldown(now, cooldownTicks));
        }
        return edit(draft -> draft.mana(mana - manaSpent).cooldowns(active).lastCastAt(now));
    }

    /** Full mana and no cooldowns, as after a respawn. */
    public WizardData refreshed() {
        return edit(draft -> draft.mana(maxMana).cooldowns(Map.of()));
    }

    /** Forgets spells that no longer exist, which can linger in worlds saved by another version. */
    public WizardData sanitized() {
        Set<Identifier> known = new HashSet<>(knownSpells);
        known.retainAll(SpellCatalog.allIds());
        known.addAll(SpellCatalog.starterIds());
        return edit(draft -> draft
                .knownSpells(known)
                .selectedSpell(known.contains(selectedSpell) ? selectedSpell : DEFAULT_SPELL)
                .favoriteSpells(favoriteSpells.stream().filter(known::contains).distinct().toList()));
    }

    private WizardData edit(UnaryOperator<Draft> change) {
        return change.apply(new Draft(this)).build();
    }

    private static <T> Codec<Set<T>> setOf(Codec<T> element) {
        return element.listOf().xmap(Set::copyOf, List::copyOf);
    }

    /** Mutable copy used to change a few fields without repeating all eleven. */
    private static final class Draft {
        private Optional<MagicOrder> order;
        private float mana;
        private float maxMana;
        private Set<Identifier> knownSpells;
        private Identifier selectedSpell;
        private List<Identifier> favoriteSpells;
        private Map<Identifier, SpellCooldown> cooldowns;
        private Optional<UUID> boundBroom;
        private Optional<UUID> boundWand;
        private Set<UUID> knownTidewells;
        private long lastCastAt;

        private Draft(WizardData source) {
            this.order = source.order;
            this.mana = source.mana;
            this.maxMana = source.maxMana;
            this.knownSpells = source.knownSpells;
            this.selectedSpell = source.selectedSpell;
            this.favoriteSpells = source.favoriteSpells;
            this.cooldowns = source.cooldowns;
            this.boundBroom = source.boundBroom;
            this.boundWand = source.boundWand;
            this.knownTidewells = source.knownTidewells;
            this.lastCastAt = source.lastCastAt;
        }

        private Draft order(Optional<MagicOrder> value) {
            this.order = value;
            return this;
        }

        private Draft mana(float value) {
            this.mana = value;
            return this;
        }

        private Draft maxMana(float value) {
            this.maxMana = value;
            return this;
        }

        private Draft knownSpells(Set<Identifier> value) {
            this.knownSpells = value;
            return this;
        }

        private Draft selectedSpell(Identifier value) {
            this.selectedSpell = value;
            return this;
        }

        private Draft favoriteSpells(List<Identifier> value) {
            this.favoriteSpells = value;
            return this;
        }

        private Draft cooldowns(Map<Identifier, SpellCooldown> value) {
            this.cooldowns = value;
            return this;
        }

        private Draft boundBroom(Optional<UUID> value) {
            this.boundBroom = value;
            return this;
        }

        private Draft boundWand(Optional<UUID> value) {
            this.boundWand = value;
            return this;
        }

        private Draft knownTidewells(Set<UUID> value) {
            this.knownTidewells = value;
            return this;
        }

        private Draft lastCastAt(long value) {
            this.lastCastAt = value;
            return this;
        }

        private WizardData build() {
            return new WizardData(order, mana, maxMana, knownSpells, selectedSpell, favoriteSpells, cooldowns,
                    boundBroom, boundWand, knownTidewells, lastCastAt);
        }
    }
}
