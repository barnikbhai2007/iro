package com.wizardingcraft.client.state;

import com.wizardingcraft.client.vfx.effect.CinderFx;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.galeball.Carrying;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Where the balls are, as far as this client can see. Of each kind it watches the closest one. */
public final class BallWatch {
    private static final double BELOW_MIDDLE = 0.2;
    /** For so many ticks nobody can take back what they have just thrown. */
    private static final int LETS_GO = 14;

    private static @Nullable CinderEntity cinder;
    private static @Nullable LivingEntity carrier;
    private static @Nullable StraystarEntity star;
    private static boolean hadCinder;
    private static int lettingGo;

    private BallWatch() {
    }

    public static void tick(MinecraftClient client) {
        cinder = null;
        carrier = null;
        star = null;
        if (client.world == null || client.player == null) {
            return;
        }
        boolean hasCinder = Carrying.has(client.player);
        lettingGo = hadCinder && !hasCinder ? LETS_GO : Math.max(0, lettingGo - 1);
        hadCinder = hasCinder;
        double closestCinder = Double.MAX_VALUE;
        double closestStar = Double.MAX_VALUE;
        for (Entity entity : client.world.getEntities()) {
            double distance = entity.squaredDistanceTo(client.player);
            if (entity instanceof StraystarEntity shy && distance < closestStar) {
                closestStar = distance;
                star = shy;
            } else if (entity instanceof CinderEntity free && distance < closestCinder) {
                closestCinder = distance;
                cinder = free;
                carrier = null;
            } else if (entity instanceof LivingEntity body && Carrying.has(body)) {
                CinderFx.smoulder(body);
                if (distance < closestCinder) {
                    closestCinder = distance;
                    cinder = null;
                    carrier = body;
                }
            }
        }
    }

    /** The Cinder itself, while nobody has it. */
    public static Optional<CinderEntity> cinder() {
        return Optional.ofNullable(cinder).filter(free -> !free.isRemoved());
    }

    /** Whether the player had the Cinder a moment ago. */
    public static boolean hasJustLetGo() {
        return lettingGo > 0;
    }

    /** Whoever holds the Cinder in their hand. */
    public static Optional<LivingEntity> carrier() {
        return Optional.ofNullable(carrier).filter(body -> !body.isRemoved());
    }

    public static Optional<StraystarEntity> star() {
        return Optional.ofNullable(star).filter(shy -> !shy.isRemoved());
    }

    /** Where the Cinder is, whoever has it. */
    public static Optional<Vec3d> placeOfCinder(float tickDelta) {
        return cinder().map(free -> middleOf(free, tickDelta))
                .or(() -> carrier().map(body -> middleOf(body, tickDelta).add(0.0, -BELOW_MIDDLE, 0.0)));
    }

    public static Vec3d middleOf(Entity entity, float tickDelta) {
        return entity.getLerpedPos(tickDelta).add(0.0, entity.getHeight() / 2.0, 0.0);
    }

    public static void reset() {
        cinder = null;
        carrier = null;
        star = null;
        hadCinder = false;
        lettingGo = 0;
    }
}
