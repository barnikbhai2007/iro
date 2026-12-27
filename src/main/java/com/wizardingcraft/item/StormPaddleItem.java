package com.wizardingcraft.item;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.house.House;
import com.wizardingcraft.spell.SpellTargeting;
import net.minecraft.block.BlockState;
import net.minecraft.component.type.AttributeModifierSlot;
import net.minecraft.component.type.AttributeModifiersComponent;
import net.minecraft.entity.Entity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.Comparator;
import java.util.List;

/** A bat made of an oar. It sends Thunderheads off to somebody else. */
public class StormPaddleItem extends Item {
    private static final double REACH = 5.5;
    private static final double HALF_ANGLE = Math.toRadians(48.0);
    private static final int REST_TICKS = 7;
    private static final int COPPER = 0xFF9E5A;

    public StormPaddleItem(Settings settings) {
        super(settings);
    }

    /** It hits like a wooden sword, only slower. */
    public static AttributeModifiersComponent createAttributeModifiers() {
        return AttributeModifiersComponent.builder()
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE,
                        new EntityAttributeModifier(BASE_ATTACK_DAMAGE_MODIFIER_ID, 3.0, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
                .add(EntityAttributes.GENERIC_ATTACK_SPEED,
                        new EntityAttributeModifier(BASE_ATTACK_SPEED_MODIFIER_ID, -2.8, EntityAttributeModifier.Operation.ADD_VALUE), AttributeModifierSlot.MAINHAND)
                .build();
    }

    /** Every swing counts, whether or not the crosshair was on the ball. */
    public static void swing(ServerPlayerEntity player) {
        if (!(player.getMainHandStack().getItem() instanceof StormPaddleItem paddle) || player.getItemCooldownManager().isCoolingDown(paddle)) {
            return;
        }
        Vec3d eyes = player.getEyePos();
        List<ThunderheadEntity> near = SpellTargeting.findInCone(player, ThunderheadEntity.class, eyes.subtract(player.getRotationVector()),
                player.getRotationVector(), REACH + 1.0, HALF_ANGLE, storm -> true);
        near.stream().min(Comparator.comparingDouble(storm -> storm.middle().squaredDistanceTo(eyes))).ifPresent(storm -> {
            player.getItemCooldownManager().set(paddle, REST_TICKS);
            storm.bat(player.getServerWorld(), player, WizardDataManager.get(player).house().map(House::baseColor).orElse(COPPER));
        });
    }

    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return !miner.isCreative();
    }

    @Override
    public void inventoryTick(ItemStack stack, World world, Entity entity, int slot, boolean selected) {
        if (!world.isClient && CinderItem.isLeftover(stack)) {
            stack.setCount(0);
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.storm_paddle").formatted(Formatting.GRAY, Formatting.ITALIC));
    }
}
