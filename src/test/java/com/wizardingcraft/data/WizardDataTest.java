package com.wizardingcraft.data;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.order.MagicOrder;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellCooldown;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WizardDataTest {
    private static final Identifier UNHAND = SpellCatalog.UNHAND.id();

    private static WizardData seasoned() {
        return new WizardData(Optional.of(MagicOrder.COMET), 61.5F, 180.0F, SpellCatalog.allIds(), UNHAND,
                List.of(UNHAND, SpellCatalog.FOGSTEP.id()), Map.of(UNHAND, new SpellCooldown(1_000L, 40)),
                Optional.of(UUID.randomUUID()), Optional.of(UUID.randomUUID()),
                Set.of(UUID.randomUUID(), UUID.randomUUID()), 1_000L);
    }

    @Test
    void savesAndLoadsEveryField() {
        WizardData data = seasoned();
        NbtElement saved = WizardData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
        assertEquals(data, WizardData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void loadsDataSavedBeforeAFieldExisted() {
        assertEquals(WizardData.createDefault(), WizardData.CODEC.parse(NbtOps.INSTANCE, new NbtCompound()).getOrThrow());
    }

    @Test
    void newStudentsKnowOnlyTheStarterSpells() {
        WizardData data = WizardData.createDefault();
        assertEquals(100.0F, data.mana());
        assertEquals(100.0F, data.maxMana());
        assertEquals(Optional.empty(), data.order());
        assertEquals(5, data.knownSpells().size());
        assertTrue(data.knows(data.selectedSpell()));
        assertFalse(data.knows(SpellCatalog.ECLIPSE_LANCE.id()));
    }

    @Test
    void manaStaysWithinItsLimits() {
        WizardData data = WizardData.createDefault();
        assertEquals(100.0F, data.withMana(500.0F).mana());
        assertEquals(0.0F, data.withMana(-5.0F).mana());
        assertEquals(100.0F, data.withMana(Float.NaN).mana());
        assertEquals(100.0F, data.withMaxMana(150.0F).mana());
        assertEquals(40.0F, data.withMaxMana(40.0F).mana());
    }

    @Test
    void castingSpendsManaAndStartsACooldown() {
        WizardData data = WizardData.createDefault().afterCast(UNHAND, 15.0F, 40, 200L);
        assertEquals(85.0F, data.mana());
        assertEquals(200L, data.lastCastAt());
        assertTrue(data.isOnCooldown(UNHAND, 239L));
        assertFalse(data.isOnCooldown(UNHAND, 240L));

        WizardData later = data.afterCast(SpellCatalog.LODECALL.id(), 12.0F, 40, 300L);
        assertEquals(Set.of(SpellCatalog.LODECALL.id()), later.cooldowns().keySet());
    }

    @Test
    void respawningRestoresManaButKeepsProgress() {
        WizardData data = seasoned();
        WizardData after = data.refreshed();
        assertEquals(180.0F, after.mana());
        assertTrue(after.cooldowns().isEmpty());
        assertEquals(data.order(), after.order());
        assertEquals(data.knownSpells(), after.knownSpells());
        assertEquals(data.boundBroom(), after.boundBroom());
    }

    @Test
    void forgetsSpellsThatNoLongerExist() {
        Identifier removed = WizardingCraft.id("removed_spell");
        WizardData data = WizardData.createDefault()
                .withSpellLearned(removed)
                .withSelectedSpell(removed)
                .withFavoriteSpells(List.of(removed, UNHAND, UNHAND))
                .sanitized();
        assertFalse(data.knows(removed));
        assertEquals(SpellCatalog.WICKLIGHT.id(), data.selectedSpell());
        assertEquals(List.of(UNHAND), data.favoriteSpells());
    }
}
