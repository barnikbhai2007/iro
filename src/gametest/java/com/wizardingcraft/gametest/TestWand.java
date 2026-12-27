package com.wizardingcraft.gametest;

import com.wizardingcraft.spell.SpellCastCallback;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellFocus;
import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** A wand with easily recognised numbers, and a listener that records what was cast with it. */
public final class TestWand implements ModInitializer {
    static final List<SpellCastContext> CASTS = new ArrayList<>();
    static final Item WAND = Registry.register(Registries.ITEM, id("wand"), new FocusItem(SpellCastResult.SUCCESS));
    static final Item DUD_WAND = Registry.register(Registries.ITEM, id("dud_wand"), new FocusItem(SpellCastResult.FIZZLE));

    @Override
    public void onInitialize() {
        SpellCastCallback.EVENT.register(cast -> {
            if (cast.focus() instanceof FocusItem wand) {
                CASTS.add(cast);
                return wand.outcome;
            }
            return SpellCastResult.PASS;
        });
    }

    private static Identifier id(String path) {
        return Identifier.of("wizardingcraft-gametest", path);
    }

    private static final class FocusItem extends Item implements SpellFocus {
        private final SpellCastResult outcome;

        private FocusItem(SpellCastResult outcome) {
            super(new Settings());
            this.outcome = outcome;
        }

        @Override
        public float manaMultiplier(ItemStack stack) {
            return 0.8F;
        }

        @Override
        public float cooldownMultiplier(ItemStack stack, SpellDefinition spell) {
            return 0.5F;
        }

        @Override
        public float velocityMultiplier(ItemStack stack) {
            return 1.0F;
        }

        @Override
        public float powerMultiplier(ItemStack stack, SpellDefinition spell) {
            return 1.0F;
        }
    }
}
