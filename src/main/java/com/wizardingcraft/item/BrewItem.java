package com.wizardingcraft.item;

import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

import java.util.List;

/** A bottle from the stillroom, to drink. */
public class BrewItem extends Item {
    private static final int DRINK_TICKS = 28;
    private static final SoundMix WORKS = SoundMix.of(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.2F).and(SoundEvents.BLOCK_BREWING_STAND_BREW, 0.6F, 1.5F);

    protected final Brew brew;

    public BrewItem(Brew brew, Settings settings) {
        super(settings);
        this.brew = brew;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return ItemUsage.consumeHeldItem(world, user, hand);
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.DRINK;
    }

    @Override
    public int getMaxUseTime(ItemStack stack, LivingEntity user) {
        return DRINK_TICKS;
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        if (world instanceof ServerWorld server) {
            for (StatusEffectInstance effect : brew.effects(user)) {
                StatusEffect kind = effect.getEffectType().value();
                if (kind.isInstant()) {
                    kind.applyInstantEffect(user, user, user, effect.getAmplifier(), 1.0);
                } else {
                    user.addStatusEffect(effect);
                }
            }
            WORKS.playOn(user);
            SpellVfx.broadcast(server, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(user, 0.1)).colors(brew.shine(), brew.color()).intensity(0.7F).ticks(22).build());
        }
        if (!(user instanceof PlayerEntity player)) {
            stack.decrement(1);
            return stack;
        }
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        return ItemUsage.exchangeStack(stack, player, new ItemStack(Items.GLASS_BOTTLE), false);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable(getTranslationKey() + ".does").withColor(brew.shine()));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.brew." + (brew.isThrown() ? "throw" : "drink")).formatted(Formatting.GRAY));
    }
}
