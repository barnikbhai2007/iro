package com.wizardingcraft.item.artifact;

import com.wizardingcraft.light.CaughtLight;
import com.wizardingcraft.light.Lamps;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;

/** Uncork it, and the light of every lamp nearby flies into it. Uncork it again, and it flies home. */
public class GlimjarItem extends Item {
    private static final int REACH = 10;
    private static final int MOST = 24;
    /** So far from its lamps the light no longer finds the way back. */
    private static final double HOME = 64.0;
    private static final int FLIGHT_TICKS = 14;
    private static final int COOLDOWN_TICKS = 30;
    private static final int MOST_ORBS = 8;
    private static final double JAR_HEIGHT = 1.25;
    private static final int GOLD = 0xFFC23C;
    private static final int GLOW = 0xFFF0B8;
    private static final SoundMix UNCORK = SoundMix.of(SoundEvents.ITEM_BOTTLE_EMPTY, 1.0F, 1.3F).and(SoundEvents.BLOCK_BEACON_ACTIVATE, 0.5F, 1.7F);
    private static final SoundMix SNATCH = SoundMix.of(SoundEvents.BLOCK_CANDLE_EXTINGUISH, 0.9F, 1.0F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8F, 0.8F);
    private static final SoundMix CATCH_FIRE = SoundMix.of(SoundEvents.ITEM_FIRECHARGE_USE, 0.35F, 1.6F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.2F);

    public GlimjarItem(Settings settings) {
        super(settings);
    }

    public static boolean isFull(ItemStack stack) {
        return stack.contains(ModComponents.CAUGHT_LIGHT);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity player)) {
            return TypedActionResult.success(stack);
        }
        CaughtLight light = stack.get(ModComponents.CAUGHT_LIGHT);
        if (light == null && !gather(player, stack)) {
            player.sendMessage(Text.translatable("message.wizardingcraft.glimjar.nothing"), true);
            return TypedActionResult.fail(stack);
        }
        if (light != null) {
            stack.remove(ModComponents.CAUGHT_LIGHT);
            pour(player, light);
        }
        UNCORK.playOn(player);
        player.getItemCooldownManager().set(this, COOLDOWN_TICKS);
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        return TypedActionResult.success(stack);
    }

    private static boolean gather(ServerPlayerEntity player, ItemStack jar) {
        ServerWorld world = player.getServerWorld();
        BlockPos middle = BlockPos.ofFloored(player.getEyePos());
        List<BlockPos> lamps = BlockPos.stream(middle.add(-REACH, -REACH, -REACH), middle.add(REACH, REACH, REACH))
                .filter(pos -> pos.isWithinDistance(middle, REACH) && Lamps.burns(world.getBlockState(pos)) && SpellTargeting.mayChange(player, pos))
                .map(BlockPos::toImmutable).sorted(Comparator.comparingDouble(middle::getSquaredDistance)).limit(MOST).toList();
        if (lamps.isEmpty()) {
            return false;
        }
        jar.set(ModComponents.CAUGHT_LIGHT, new CaughtLight(world.getRegistryKey(), lamps));
        for (int i = 0; i < lamps.size(); i++) {
            BlockPos lamp = lamps.get(i);
            float pitch = 0.8F + 0.8F * i / lamps.size();
            SpellTimers.after(world, 1 + i, () -> {
                Vec3d flame = Lamps.flameOf(world, lamp);
                if (Lamps.putOut(world, lamp)) {
                    SNATCH.playAt(world, flame, pitch);
                    fly(world, VfxPoint.at(flame), VfxPoint.on(player, JAR_HEIGHT));
                }
            });
        }
        return true;
    }

    private static void pour(ServerPlayerEntity player, CaughtLight light) {
        ServerWorld world = player.getServerWorld();
        boolean near = light.world().equals(world.getRegistryKey()) && light.lamps().stream().anyMatch(lamp -> lamp.isWithinDistance(player.getPos(), HOME));
        if (!near) {
            hangUp(player, Math.min(MOST_ORBS, light.lamps().size()));
            return;
        }
        for (int i = 0; i < light.lamps().size(); i++) {
            BlockPos lamp = light.lamps().get(i);
            if (!world.canSetBlock(lamp)) {
                continue;
            }
            float pitch = 0.8F + 0.8F * i / light.lamps().size();
            SpellTimers.after(world, 1 + i, () -> fly(world, VfxPoint.on(player, JAR_HEIGHT), VfxPoint.at(Lamps.flameOf(world, lamp))));
            SpellTimers.after(world, 1 + i + FLIGHT_TICKS, () -> {
                if (Lamps.rekindle(world, lamp)) {
                    arrive(world, Lamps.flameOf(world, lamp), pitch);
                }
            });
        }
    }

    /** Far from home the light stays with whoever poured it out, in a ring of orbs overhead. */
    private static void hangUp(ServerPlayerEntity player, int orbs) {
        ServerWorld world = player.getServerWorld();
        for (int i = 0; i < orbs; i++) {
            BlockPos spot = findSpot(player, Math.PI * 2.0 * i / orbs, i % 2);
            float pitch = 0.9F + 0.1F * i;
            if (spot == null) {
                continue;
            }
            SpellTimers.after(world, 1 + i * 2, () -> fly(world, VfxPoint.on(player, JAR_HEIGHT), VfxPoint.at(spot.toCenterPos())));
            SpellTimers.after(world, 1 + i * 2 + FLIGHT_TICKS, () -> {
                if (world.getBlockState(spot).isAir()) {
                    world.setBlockState(spot, ModBlocks.GLIMLIGHT.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
                    arrive(world, spot.toCenterPos(), pitch);
                }
            });
        }
    }

    /** In a small room the ring is drawn closer. */
    private static BlockPos findSpot(ServerPlayerEntity player, double angle, int up) {
        for (double out = 3.4; out > 0.8; out -= 0.8) {
            BlockPos spot = BlockPos.ofFloored(player.getX() + Math.cos(angle) * out, player.getEyeY() + 1.0 + up, player.getZ() + Math.sin(angle) * out);
            if (player.getWorld().getBlockState(spot).isAir() && SpellTargeting.mayChange(player, spot)) {
                return spot;
            }
        }
        return null;
    }

    private static void fly(ServerWorld world, VfxPoint from, VfxPoint to) {
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.ARC, from).target(to).colors(GOLD, GLOW).intensity(0.8F).ticks(FLIGHT_TICKS + 4).build());
    }

    private static void arrive(ServerWorld world, Vec3d pos, float pitch) {
        CATCH_FIRE.playAt(world, pos, pitch);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, pos).colors(GLOW, GOLD).intensity(0.45F).ticks(10).build());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        CaughtLight light = stack.get(ModComponents.CAUGHT_LIGHT);
        tooltip.add(light == null ? Text.translatable("tooltip.wizardingcraft.glimjar").formatted(Formatting.GRAY)
                : Text.translatable("tooltip.wizardingcraft.glimjar.full", light.lamps().size()).withColor(GOLD));
    }
}
