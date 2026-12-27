package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.block.Blocks;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** A short stone range to try spells on: the caster at one end, the target at the other and a wall behind it. */
final class SpellRange {
    static final int SIZE = 8;
    static final BlockPos TARGET = new BlockPos(1, 2, 5);

    private SpellRange() {
    }

    /** Builds the range and puts a player on it who knows every spell. */
    static ServerPlayerEntity join(TestContext context, WandKind wand) {
        for (int x = 0; x < SIZE; x++) {
            for (int across = 0; across < SIZE; across++) {
                context.setBlockState(new BlockPos(x, 1, across), Blocks.STONE);
                context.setBlockState(new BlockPos(x, across, SIZE - 1), Blocks.STONE);
            }
        }
        return equip(TestPlayers.join(context), wand);
    }

    static ServerPlayerEntity equip(ServerPlayerEntity player, WandKind wand) {
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ModItems.WANDS.get(wand)));
        WizardDataManager.update(player, data -> data.withSpellsLearned(SpellCatalog.allIds()));
        return player;
    }

    static void castAt(TestContext context, ServerPlayerEntity player, SpellDefinition spell, Vec3d target) {
        player.lookAt(EntityAnchor.EYES, context.getAbsolute(target));
        SpellCastTests.cast(player, spell);
    }

    /** Husks do not mind the sun. */
    static MobEntity standHusk(TestContext context) {
        MobEntity husk = context.spawnMob(EntityType.HUSK, TARGET);
        husk.setAiDisabled(true);
        return husk;
    }

    static Vec3d chestOf(TestContext context, LivingEntity target) {
        return context.getRelative(target.getPos()).add(0.0, target.getHeight() * 0.6, 0.0);
    }

    static void finish(TestContext context, ServerPlayerEntity... players) {
        for (ServerPlayerEntity player : players) {
            TestPlayers.leave(player);
        }
        context.complete();
    }
}
