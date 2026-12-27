package com.wizardingcraft.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.World;

/** A brass bowl of burning coals. A shovel or water puts it out, flint and steel lights it again. */
public class BrazierBlock extends PropBlock {
    public static final BooleanProperty LIT = Properties.LIT;

    public BrazierBlock(VoxelShape shape, Settings settings) {
        super(shape, settings);
        setDefaultState(getStateManager().getDefaultState().with(LIT, true));
    }

    public static int luminance(BlockState state) {
        return state.get(LIT) ? 15 : 0;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    public static void setLit(World world, BlockPos pos, BlockState state, boolean lit) {
        if (state.get(LIT) == lit) {
            return;
        }
        world.setBlockState(pos, state.with(LIT, lit), Block.NOTIFY_ALL_AND_REDRAW);
        world.playSound(null, pos, lit ? SoundEvents.ITEM_FIRECHARGE_USE : SoundEvents.BLOCK_FIRE_EXTINGUISH,
                SoundCategory.BLOCKS, lit ? 0.7F : 0.5F, lit ? 0.85F : 1.4F);
    }

    @Override
    protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                             Hand hand, BlockHitResult hit) {
        boolean lights = !state.get(LIT) && (stack.isOf(Items.FLINT_AND_STEEL) || stack.isOf(Items.FIRE_CHARGE));
        boolean douses = state.get(LIT) && (stack.isIn(ItemTags.SHOVELS) || stack.isOf(Items.WATER_BUCKET));
        if (!lights && !douses) {
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!world.isClient) {
            setLit(world, pos, state, lights);
            if (stack.isDamageable()) {
                stack.damage(1, player, LivingEntity.getSlotForHand(hand));
            } else if (stack.isOf(Items.FIRE_CHARGE)) {
                stack.decrementUnlessCreative(1, player);
            }
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override
    protected void onProjectileHit(World world, BlockState state, BlockHitResult hit, ProjectileEntity projectile) {
        if (!world.isClient && projectile.isOnFire() && projectile.canModifyAt(world, hit.getBlockPos())) {
            setLit(world, hit.getBlockPos(), state, true);
        }
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (state.get(LIT) && entity instanceof LivingEntity) {
            entity.damage(world.getDamageSources().campfire(), 1.0F);
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(LIT)) {
            return;
        }
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        world.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.5, z, 0.0, 0.05, 0.0);
        if (random.nextInt(4) == 0) {
            world.addParticle(ParticleTypes.LAVA, x, pos.getY() + 0.9, z, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(6) == 0) {
            world.playSound(x, pos.getY() + 0.8, z, SoundEvents.BLOCK_CAMPFIRE_CRACKLE, SoundCategory.BLOCKS,
                    0.6F + random.nextFloat() * 0.4F, 0.7F + random.nextFloat() * 0.5F, false);
        }
    }
}
