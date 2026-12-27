package com.wizardingcraft.spell.effect;

import com.wizardingcraft.block.Latched;
import com.wizardingcraft.mixin.ContainerLockAccessor;
import com.wizardingcraft.mixin.TrapdoorInvoker;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import com.wizardingcraft.spell.SpellTargeting;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.LockableContainerBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.ContainerLock;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

/** Latchlift: turns the tumblers of anything that is shut. Cast on something open, it shuts it again. */
public final class LatchliftSpell implements SpellEffect.Tap {
    private static final double RANGE = 10.0;
    /** The rings have to turn once before the latch gives. */
    private static final int TURNING_TICKS = 6;

    private static final SoundMix TURN = SoundMix.of(SoundEvents.BLOCK_VAULT_INSERT_ITEM, 1.0F, 1.2F)
            .and(SoundEvents.BLOCK_TRIPWIRE_CLICK_ON, 0.9F, 1.4F)
            .and(SoundEvents.ITEM_SPYGLASS_USE, 1.0F, 1.3F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6F, 1.2F);
    private static final SoundMix GIVE = SoundMix.of(SoundEvents.BLOCK_VAULT_OPEN_SHUTTER, 0.9F, 1.3F)
            .and(SoundEvents.BLOCK_CHAIN_BREAK, 0.8F, 1.5F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.7F, 1.4F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        BlockHitResult hit = SpellTargeting.findOutline(cast.caster(), cast.from(), cast.ahead(RANGE), RaycastContext.FluidHandling.NONE);
        ServerWorld world = cast.world();
        BlockPos pos = hit.getBlockPos();
        if (hit.getType() == HitResult.Type.MISS || !hasLatch(world.getBlockState(pos), world, pos) || !cast.caster().canModifyAt(world, pos)) {
            return SpellCastResult.FIZZLE;
        }

        Vec3d outward = Vec3d.of(hit.getSide().getVector());
        Vec3d front = hit.getPos().add(outward.multiply(0.12));
        TURN.playAt(world, front);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BEAM, VfxPoint.wandOf(cast.caster()))
                .target(front).colorsOf(cast.spell()).intensity(0.35F).ticks(6).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.UNLATCH, front).target(front.add(outward))
                .colorsOf(cast.spell()).intensity(0.55F * cast.brilliance()).ticks(22).build());
        SpellTimers.after(world, TURNING_TICKS, () -> {
            // Somebody may have dug it up in the meantime.
            if (hasLatch(world.getBlockState(pos), world, pos)) {
                GIVE.playAt(world, front);
                turn(cast.caster(), world, pos);
            }
        });
        return SpellCastResult.SUCCESS;
    }

    /** Whether there is anything here to unlock. The block entity may be missing on a client. */
    public static boolean hasLatch(BlockState state, World world, BlockPos pos) {
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapdoorBlock || state.getBlock() instanceof Latched
                || world.getBlockEntity(pos) instanceof LockableContainerBlockEntity;
    }

    private static void turn(ServerPlayerEntity caster, ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof Latched latched) {
            latched.lift(caster, world, pos, state);
        } else if (state.getBlock() instanceof DoorBlock door) {
            door.setOpen(caster, world, state, pos, !door.isOpen(state));
        } else if (state.getBlock() instanceof TrapdoorBlock trapdoor) {
            BlockState turned = state.cycle(TrapdoorBlock.OPEN);
            world.setBlockState(pos, turned, Block.NOTIFY_LISTENERS);
            if (turned.get(TrapdoorBlock.WATERLOGGED)) {
                world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
            }
            ((TrapdoorInvoker) trapdoor).wizardingcraft$playToggleSound(null, world, pos, turned.get(TrapdoorBlock.OPEN));
        } else {
            unlock(world, pos, state);
            show(caster, world, pos, state);
        }
    }

    private static void unlock(ServerWorld world, BlockPos pos, BlockState state) {
        removeLock(world.getBlockEntity(pos));
        if (state.getBlock() instanceof ChestBlock && state.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
            removeLock(world.getBlockEntity(pos.offset(ChestBlock.getFacing(state))));
        }
    }

    private static void removeLock(BlockEntity container) {
        if (container instanceof LockableContainerBlockEntity) {
            ((ContainerLockAccessor) container).wizardingcraft$setLock(ContainerLock.EMPTY);
            container.markDirty();
        }
    }

    /** Opens the lid, if the caster stands close enough to look inside. */
    private static void show(ServerPlayerEntity caster, ServerWorld world, BlockPos pos, BlockState state) {
        NamedScreenHandlerFactory inside = state.createScreenHandlerFactory(world, pos);
        if (inside != null && caster.isAlive() && world.getBlockEntity(pos) instanceof LockableContainerBlockEntity container
                && container.canPlayerUse(caster)) {
            caster.openHandledScreen(inside);
        }
    }
}
