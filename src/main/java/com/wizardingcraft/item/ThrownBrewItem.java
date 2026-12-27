package com.wizardingcraft.item;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.entity.ThrownBrewEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

/** A bottle that is meant to break where it lands. */
public class ThrownBrewItem extends BrewItem {
    private static final float LIFT = -18.0F;
    private static final float SPEED = 0.75F;

    public ThrownBrewItem(Brew brew, Settings settings) {
        super(brew, settings);
    }

    public Brew brew() {
        return brew;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        world.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.ENTITY_SPLASH_POTION_THROW, SoundCategory.PLAYERS, 0.6F, 0.8F + world.random.nextFloat() * 0.2F);
        if (!world.isClient) {
            ThrownBrewEntity bottle = new ThrownBrewEntity(world, user);
            bottle.setItem(stack);
            bottle.setVelocity(user, user.getPitch(), user.getYaw(), LIFT, SPEED, 0.6F);
            world.spawnEntity(bottle);
        }
        user.incrementStat(Stats.USED.getOrCreateStat(this));
        stack.decrementUnlessCreative(1, user);
        return TypedActionResult.success(stack, world.isClient());
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.NONE;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return 0;
    }
}
