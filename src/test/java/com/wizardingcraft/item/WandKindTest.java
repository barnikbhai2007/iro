package com.wizardingcraft.item;

import com.wizardingcraft.house.House;
import com.wizardingcraft.spell.SpellCatalog;
import net.minecraft.util.math.random.Random;
import org.junit.jupiter.api.Test;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WandKindTest {
    @Test
    void theNumbersAreTheOnesInTheWorldBible() {
        assertNumbers(WandKind.DRIFTWOOD, 1.0F, 1.0F, 1.1F);
        assertNumbers(WandKind.ASHWOOD, 0.9F, 0.85F, 1.0F);
        assertNumbers(WandKind.BLACKTHORN, 1.1F, 1.0F, 1.2F);
        assertNumbers(WandKind.LODESTAR, 0.75F, 0.7F, 1.35F);
    }

    private static void assertNumbers(WandKind wand, float mana, float cooldown, float velocity) {
        assertEquals(mana, wand.mana(), wand + " mana");
        assertEquals(cooldown, wand.cooldown(), wand + " cooldown");
        assertEquals(velocity, wand.velocity(), wand + " velocity");
    }

    @Test
    void eachWoodHasItsGift() {
        assertEquals(1.2F, WandKind.DRIFTWOOD.powerFor(SpellCatalog.UNHAND));
        assertEquals(1.0F, WandKind.DRIFTWOOD.powerFor(SpellCatalog.THRESHER));
        assertEquals(1.25F, WandKind.BLACKTHORN.powerFor(SpellCatalog.THRESHER));
        assertEquals(1.25F, WandKind.BLACKTHORN.powerFor(SpellCatalog.SQUALL));
        assertEquals(1.0F, WandKind.BLACKTHORN.powerFor(SpellCatalog.MENDLIGHT));
        assertTrue(WandKind.ASHWOOD.cooldownFor(SpellCatalog.MIRRORWARD) < WandKind.ASHWOOD.cooldownFor(SpellCatalog.UNHAND));
        assertEquals(40, WandKind.ASHWOOD.extraHoldTicks(SpellCatalog.MIRRORWARD));
        assertEquals(0, WandKind.ASHWOOD.extraHoldTicks(SpellCatalog.DRIFTGRASP));
    }

    @Test
    void aBoxLeansTowardsTheHouseOfItsOwner() {
        assertEquals(WandKind.BLACKTHORN, mostCommonFor(House.KILN));
        assertEquals(WandKind.DRIFTWOOD, mostCommonFor(House.BRIAR));
        assertEquals(WandKind.ASHWOOD, mostCommonFor(House.COMET));
    }

    private static WandKind mostCommonFor(House house) {
        Random random = Random.create(7L);
        Map<WandKind, Integer> counts = new EnumMap<>(WandKind.class);
        for (int i = 0; i < 600; i++) {
            counts.merge(WandKind.suiting(Optional.of(house), random), 1, Integer::sum);
        }
        assertNull(counts.get(WandKind.LODESTAR), "the Lodestar is never for sale");
        assertEquals(3, counts.size(), "every other wood should turn up");
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }
}
