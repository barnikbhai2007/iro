package com.wizardingcraft.spell.effect;

import com.wizardingcraft.block.WicklightBlock;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellCastService;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Wicklight: a flame off the wand tip and a light that follows its caster, until they pinch it out. */
public final class Wicklights implements SpellEffect.Tap {
    private static final SoundMix KINDLE = SoundMix.of(SoundEvents.ITEM_FLINTANDSTEEL_USE, 0.5F, 1.7F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.3F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.35F, 1.6F);
    private static final SoundMix PINCH = SoundMix.of(SoundEvents.BLOCK_CANDLE_EXTINGUISH, 1.0F, 1.1F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.7F, 0.7F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.35F, 0.8F);

    private static final int RENEW_TICKS = 20;
    /** Longer than the wait for the next one, so that a late packet does not make the flame blink. */
    private static final int EFFECT_TICKS = 34;
    private static final int FADE_TICKS = 5;
    /** The light only moves once its caster is this far from it, which spares everybody's lighting engine. */
    private static final double FOLLOW_DISTANCE = 1.6;
    /** Changes nothing next to it: no redstone, no falling sand, no observers. */
    private static final int QUIETLY = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static final Map<UUID, Flame> FLAMES = new HashMap<>();

    private static final class Flame {
        private @Nullable ServerWorld world;
        private @Nullable BlockPos lamp;
        private int ticks;

        private void moveTo(ServerWorld to, @Nullable BlockPos pos) {
            ServerWorld from = world;
            BlockPos old = lamp;
            world = to;
            lamp = pos;
            if (pos != null) {
                boolean wet = to.getFluidState(pos).isOf(Fluids.WATER);
                to.setBlockState(pos, ModBlocks.WICKLIGHT.getDefaultState().with(WicklightBlock.WATERLOGGED, wet), QUIETLY);
            }
            if (from != null && old != null) {
                douse(from, old);
            }
        }
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(Wicklights::tick);
        // Before the world is saved, so that no light is left behind in it.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            for (Flame flame : FLAMES.values()) {
                if (flame.world != null) {
                    flame.moveTo(flame.world, null);
                }
            }
            FLAMES.clear();
        });
    }

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        ServerPlayerEntity caster = cast.caster();
        if (isBurning(caster)) {
            pinchOut(caster);
            return SpellCastResult.FREE;
        }
        KINDLE.playOn(caster);
        FLAMES.put(caster.getUuid(), new Flame());
        show(caster, EFFECT_TICKS);
        return SpellCastResult.SUCCESS;
    }

    public static boolean isBurning(Entity caster) {
        return FLAMES.containsKey(caster.getUuid());
    }

    public static void pinchOut(ServerPlayerEntity caster) {
        Flame flame = FLAMES.remove(caster.getUuid());
        if (flame != null) {
            goOut(caster, flame);
        }
    }

    private static void goOut(ServerPlayerEntity caster, Flame flame) {
        if (flame.world != null) {
            flame.moveTo(flame.world, null);
        }
        PINCH.playOn(caster);
        show(caster, FADE_TICKS);
    }

    public static boolean isLitBySomeone(ServerWorld world, BlockPos pos) {
        return FLAMES.values().stream().anyMatch(flame -> flame.world == world && pos.equals(flame.lamp));
    }

    /** Takes a light away and leaves what was there: air or water. */
    public static void douse(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isOf(ModBlocks.WICKLIGHT)) {
            world.setBlockState(pos, state.getFluidState().getBlockState(), QUIETLY);
        }
    }

    private static void tick(MinecraftServer server) {
        for (Iterator<Map.Entry<UUID, Flame>> flames = FLAMES.entrySet().iterator(); flames.hasNext(); ) {
            Map.Entry<UUID, Flame> entry = flames.next();
            Flame flame = entry.getValue();
            ServerPlayerEntity caster = server.getPlayerManager().getPlayer(entry.getKey());
            if (caster == null) {
                flames.remove();
                if (flame.world != null) {
                    flame.moveTo(flame.world, null);
                }
            } else if (!caster.isAlive() || caster.isSpectator() || SpellCastService.heldFocus(caster).isEmpty()) {
                flames.remove();
                goOut(caster, flame);
            } else {
                follow(caster, flame);
                if (++flame.ticks % RENEW_TICKS == 0) {
                    show(caster, EFFECT_TICKS);
                }
            }
        }
    }

    private static void follow(ServerPlayerEntity caster, Flame flame) {
        ServerWorld world = caster.getServerWorld();
        boolean stillThere = flame.world == world && flame.lamp != null && world.getBlockState(flame.lamp).isOf(ModBlocks.WICKLIGHT);
        if (stillThere && flame.lamp.toCenterPos().squaredDistanceTo(caster.getEyePos()) < FOLLOW_DISTANCE * FOLLOW_DISTANCE) {
            return;
        }
        BlockPos eyes = BlockPos.ofFloored(caster.getEyePos());
        for (BlockPos spot : new BlockPos[] {eyes, eyes.up(), caster.getBlockPos()}) {
            if (canHang(world, spot)) {
                flame.moveTo(world, spot);
                return;
            }
        }
        // Nowhere to hang it here. The old one stays where it is until there is, unless that is another world.
        if (!stillThere) {
            flame.moveTo(world, null);
        }
    }

    private static boolean canHang(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return world.isInBuildLimit(pos) && (state.isAir() || state.isOf(Blocks.WATER) && state.getFluidState().isStill());
    }

    private static void show(ServerPlayerEntity caster, int ticks) {
        SpellVfx.broadcast(caster.getServerWorld(), SpellVfxPayload.builder(VfxType.WICK, VfxPoint.wandOf(caster))
                .colorsOf(SpellCatalog.WICKLIGHT).effectId(SpellVfx.lastingId(caster, VfxType.WICK))
                .intensity(SpellCastService.brillianceOf(caster)).ticks(ticks).build());
    }
}
