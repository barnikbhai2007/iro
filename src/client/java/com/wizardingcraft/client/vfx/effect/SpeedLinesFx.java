package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.List;

/** Lines of air that rush past the player while they fly fast. They hang still in the world, and the broom does the rest. */
public final class SpeedLinesFx extends Fx {
    private static final int LIFE = 15;
    private static final double NEAREST = 1.9;
    private static final double WIDEST = 6.0;
    private static final int WHITE = 0xF4FBFF;

    private record Line(Vec3d tail, Vec3d head, double halfWidth, float strength, int born) {
    }

    private final BroomEntity broom;
    private final List<Line> lines = new ArrayList<>();

    public SpeedLinesFx(BroomEntity broom) {
        this.broom = broom;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        lines.removeIf(line -> age - line.born >= LIFE);
        boolean rides = MinecraftClient.getInstance().player != null && MinecraftClient.getInstance().player.getVehicle() == broom;
        float strength = rides ? Ease.smooth(0.8F, 1.45F, (float) broom.speedShare()) : 0.0F;
        if (strength > 0.02F) {
            Vec3d velocity = broom.getVelocity();
            Vec3d way = velocity.normalize();
            Basis around = Basis.facing(way);
            Vec3d middle = broom.getPos().add(0.0, 1.6, 0.0);
            Random random = FxStage.random();
            for (int i = FxStage.count(3.0 * strength); i > 0; i--) {
                double radius = NEAREST + (WIDEST - NEAREST) * random.nextDouble() * random.nextDouble();
                Vec3d head = middle.add(way.multiply(7.0 + 13.0 * random.nextDouble())).add(around.at(random.nextDouble() * Math.PI * 2.0, radius));
                double length = 1.0 + (1.2 + 1.2 * random.nextDouble()) * velocity.length();
                lines.add(new Line(head.subtract(way.multiply(length)), head, 0.006 + 0.008 * random.nextDouble() * radius / NEAREST, strength, age));
            }
        }
        return rides || !lines.isEmpty();
    }

    /** Fades out a line that would pass right in front of the player's eyes. */
    private static float clearOf(Line line, Vec3d eye) {
        Vec3d along = line.head.subtract(line.tail);
        double share = Math.clamp(eye.subtract(line.tail).dotProduct(along) / along.lengthSquared(), 0.0, 1.0);
        return Ease.smooth(0.7F, 1.8F, (float) line.tail.add(along.multiply(share)).distanceTo(eye));
    }

    @Override
    protected void draw(FxCanvas canvas) {
        for (Line line : lines) {
            float t = Ease.clamp((age(canvas) - line.born) / LIFE);
            float alpha = clearOf(line, canvas.eye()) * Ease.smooth(0.0F, 0.25F, t) * (1.0F - Ease.smooth(0.7F, 1.0F, t)) * (0.35F + 0.65F * line.strength);
            canvas.streak(FxTexture.PLAIN, Blend.BODY, line.tail, line.head, line.halfWidth, WHITE, alpha * 0.42F);
            canvas.streak(FxTexture.PLAIN, Blend.GLOW, line.tail, line.head, line.halfWidth, WHITE, alpha * 0.22F);
        }
    }
}
