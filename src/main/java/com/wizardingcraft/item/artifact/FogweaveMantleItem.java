package com.wizardingcraft.item.artifact;

import com.wizardingcraft.effect.Grudges;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Equipment;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/** A cloak of woven fog. Whoever wears it cannot be seen: not their armour, not what they hold, not by creatures either. */
public class FogweaveMantleItem extends Item implements Equipment {
    private static final int SILVER = 0xDCE8F5;
    private static final int FOG = 0x9FB4C8;
    /** Creatures this near lose sight of somebody who puts it on. */
    private static final double FORGETS_WITHIN = 64.0;
    private static final SoundMix SHIMMER = SoundMix.of(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0F, 1.0F).and(SoundEvents.ENTITY_PHANTOM_FLAP, 0.5F, 1.6F)
            .and(SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.6F, 1.1F);

    public FogweaveMantleItem(Settings settings) {
        super(settings);
    }

    public static boolean hides(LivingEntity entity) {
        return entity.getEquippedStack(EquipmentSlot.CHEST).isOf(ModItems.FOGWEAVE_MANTLE);
    }

    public static void registerShimmer() {
        ServerEntityEvents.EQUIPMENT_CHANGE.register((entity, slot, previous, current) -> {
            if (slot == EquipmentSlot.CHEST && previous.isOf(ModItems.FOGWEAVE_MANTLE) != current.isOf(ModItems.FOGWEAVE_MANTLE)) {
                shimmer(entity, current.isOf(ModItems.FOGWEAVE_MANTLE));
            }
        });
    }

    private static void shimmer(LivingEntity wearer, boolean vanishes) {
        if (!(wearer.getWorld() instanceof ServerWorld world)) {
            return;
        }
        SHIMMER.playAt(world, wearer.getPos(), vanishes ? 0.9F : 1.3F);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(wearer, 0.0)).colors(SILVER, FOG).intensity(0.75F).ticks(20).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BREW_CLOUD, wearer.getPos().add(0.0, 0.1, 0.0)).colors(FOG, SILVER).intensity(1.3F).ticks(30).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, VfxPoint.on(wearer, wearer.getHeight() * 0.6)).colors(SILVER, FOG).intensity(0.5F).ticks(12).build());
        if (vanishes) {
            world.getEntitiesByClass(MobEntity.class, wearer.getBoundingBox().expand(FORGETS_WITHIN), mob -> mob.getTarget() == wearer).forEach(Grudges::forget);
        }
    }

    @Override
    public EquipmentSlot getSlotType() {
        return EquipmentSlot.CHEST;
    }

    @Override
    public RegistryEntry<SoundEvent> getEquipSound() {
        return SoundEvents.ITEM_ARMOR_EQUIP_ELYTRA;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        return equipAndSwap(this, world, user, hand);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.fogweave_mantle").formatted(Formatting.GRAY));
    }
}
