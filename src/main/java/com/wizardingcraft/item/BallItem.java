package com.wizardingcraft.item;

import com.wizardingcraft.entity.galeball.BallEntity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;

/** A ball with a will of its own. Using it lets it go. */
public class BallItem<T extends BallEntity> extends Item {
    private static final double AHEAD = 1.4;
    private static final double SPEED = 0.6;

    private final EntityType<T> kind;

    public BallItem(EntityType<T> kind, Settings settings) {
        super(settings);
        this.kind = kind;
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world instanceof ServerWorld server) {
            T ball = kind.create(server);
            if (ball == null) {
                return TypedActionResult.fail(stack);
            }
            Vec3d aim = user.getRotationVector();
            Vec3d from = user.getEyePos().add(aim.multiply(AHEAD)).add(0.0, -ball.getHeight() / 2.0, 0.0);
            ball.setPosition(server.isSpaceEmpty(ball, ball.getDimensions(ball.getPose()).getBoxAt(from)) ? from : user.getEyePos());
            ball.setVelocity(aim.multiply(SPEED));
            server.spawnEntity(ball);
            server.playSound(null, user.getX(), user.getEyeY(), user.getZ(), SoundEvents.ENTITY_BREEZE_JUMP, SoundCategory.PLAYERS, 0.8F, 1.3F);
            user.incrementStat(Stats.USED.getOrCreateStat(this));
            stack.decrementUnlessCreative(1, user);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft." + Registries.ENTITY_TYPE.getId(kind).getPath()).formatted(Formatting.GRAY, Formatting.ITALIC));
    }
}
