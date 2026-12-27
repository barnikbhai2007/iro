package com.wizardingcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.wizardingcraft.clockwork.ClockworkStairs;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class EntityMixin {
    /** The turning flights of the Clockwork Stair are no blocks, but everybody can stand on them. */
    @ModifyReturnValue(method = "adjustMovementForCollisions(Lnet/minecraft/util/math/Vec3d;)Lnet/minecraft/util/math/Vec3d;", at = @At("RETURN"))
    private Vec3d wizardingcraft$climbStairs(Vec3d step) {
        return ClockworkStairs.guide((Entity) (Object) this, step);
    }

    @ModifyReturnValue(method = "isInvisible", at = @At("RETURN"))
    private boolean wizardingcraft$wearFog(boolean invisible) {
        return invisible || (Object) this instanceof LivingEntity wearer && FogweaveMantleItem.hides(wearer);
    }
}
