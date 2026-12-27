package com.wizardingcraft.item;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** A wandwright's box. The wand inside has already made up its mind. */
public class WandwrightBoxItem extends Item {
    private static final int GOLD = 0xFFC94A;
    private static final int PALE_GOLD = 0xFFF3C9;
    /** Semitones above F sharp: a rising arpeggio that ends an octave up. */
    private static final int[] FANFARE = {1, 5, 8, 13, 17, 20};
    private static final int TICKS_PER_NOTE = 3;
    private static final int REST_TICKS = 40;

    public WandwrightBoxItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack box = user.getStackInHand(hand);
        if (user instanceof ServerPlayerEntity player) {
            ItemStack wand = chooseFor(player);
            player.incrementStat(Stats.USED.getOrCreateStat(this));
            box.decrementUnlessCreative(1, player);
            // The key is still down, and nobody means to open two.
            player.getItemCooldownManager().set(this, REST_TICKS);
            celebrate(player);
            player.sendMessage(Text.translatable("wand.wizardingcraft.chosen", wand.getName()).formatted(Formatting.GOLD), true);
            if (box.isEmpty()) {
                return TypedActionResult.success(wand);
            }
            player.getInventory().offerOrDrop(wand);
        }
        return TypedActionResult.success(box, world.isClient);
    }

    private static ItemStack chooseFor(ServerPlayerEntity player) {
        WandKind kind = WandKind.suiting(WizardDataManager.get(player).house(), player.getRandom());
        ItemStack wand = new ItemStack(ModItems.WANDS.get(kind));
        UUID id = UUID.randomUUID();
        wand.set(ModComponents.WAND_BOND, new WandBond(id, player.getUuid(), player.getGameProfile().getName()));
        WizardDataManager.update(player, data -> data.withBoundWand(Optional.of(id)));
        return wand;
    }

    private static void celebrate(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(player, 0.0))
                .colors(GOLD, PALE_GOLD).intensity(1.1F).ticks(44).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, player.getEyePos()).intensity(0.9F).ticks(40).build());
        play(player, SoundEvents.BLOCK_WOODEN_TRAPDOOR_OPEN, 0.8F, 1.5F);
        play(player, SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, 0.5F, 1.6F);
        for (int i = 0; i < FANFARE.length; i++) {
            float pitch = (float) Math.pow(2.0, (FANFARE[i] - 12) / 12.0);
            SpellTimers.after(world, 4 + i * TICKS_PER_NOTE, () -> {
                play(player, SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 0.9F, pitch);
                play(player, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), 0.4F, pitch);
            });
        }
        SpellTimers.after(world, 4 + FANFARE.length * TICKS_PER_NOTE, () -> {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, VfxPoint.on(player, player.getHeight() * 0.75))
                    .colors(GOLD, PALE_GOLD).intensity(1.1F).ticks(18).build());
            play(player, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.5F, 1.5F);
            play(player, SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0F, 1.2F);
        });
    }

    private static void play(ServerPlayerEntity player, SoundEvent sound, float volume, float pitch) {
        player.getWorld().playSound(null, player.getX(), player.getBodyY(0.6), player.getZ(), sound, SoundCategory.PLAYERS, volume, pitch);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.wandwrights_box").formatted(Formatting.GRAY));
    }
}
