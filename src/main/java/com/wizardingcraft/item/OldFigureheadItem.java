package com.wizardingcraft.item;

import com.wizardingcraft.entity.OldFigureheadEntity;
import com.wizardingcraft.registry.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.item.Item;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.List;

/** An Old Figurehead to put up somewhere. It faces whoever puts it up. */
public class OldFigureheadItem extends Item {
    private static final float TURN_STEP = 22.5F;

    public OldFigureheadItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getSide() == Direction.DOWN) {
            return ActionResult.FAIL;
        }
        World world = context.getWorld();
        BlockPos pos = new ItemPlacementContext(context).getBlockPos();
        Vec3d foot = Vec3d.ofBottomCenter(pos);
        Box body = ModEntities.OLD_FIGUREHEAD.getDimensions().getBoxAt(foot);
        if (!world.isSpaceEmpty(null, body) || !world.getOtherEntities(null, body).isEmpty()) {
            return ActionResult.FAIL;
        }
        ItemStack stack = context.getStack();
        if (world instanceof ServerWorld serverWorld) {
            OldFigureheadEntity figurehead = ModEntities.OLD_FIGUREHEAD.create(serverWorld,
                    EntityType.copier(serverWorld, stack, context.getPlayer()), pos, SpawnReason.SPAWN_EGG, true, true);
            if (figurehead == null) {
                return ActionResult.FAIL;
            }
            figurehead.face(MathHelper.floor((context.getPlayerYaw() + 180.0F) / TURN_STEP + 0.5F) * TURN_STEP);
            serverWorld.spawnEntityAndPassengers(figurehead);
            world.playSound(null, pos, SoundEvents.ENTITY_ARMOR_STAND_PLACE, SoundCategory.BLOCKS, 0.75F, 0.7F);
            figurehead.emitGameEvent(GameEvent.ENTITY_PLACE, context.getPlayer());
        }
        stack.decrement(1);
        return ActionResult.success(world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.old_figurehead.story").formatted(Formatting.GRAY, Formatting.ITALIC));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.old_figurehead.use").formatted(Formatting.GOLD));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.old_figurehead.take").formatted(Formatting.GOLD));
    }
}
