package com.wizardingcraft.client.vfx;

import com.wizardingcraft.client.input.BallReach;
import com.wizardingcraft.client.render.CrowdRenderer;
import com.wizardingcraft.client.state.BallWatch;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.entity.galeball.BallEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.galeball.Gate;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Help that only the player themself sees: the way the Cinder would fly if they let go now, and a ring around what is in reach. */
public final class AimGuide {
    private static final int LONGEST = 70;
    private static final double BEADS_APART = 1.5;
    private static final double NEAR = 2.2;
    private static final int GOLD = 0xFFC93E;
    private static final int PALE = 0xFFF3C4;
    private static final int EMBER = 0xFF7A1E;
    private static final int GOOD = 0x7DF26B;

    private AimGuide() {
    }

    /** Called once per frame, before the effects are drawn. */
    public static void prepare(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden) {
            return;
        }
        if (player.isUsingItem() && Carrying.isCinder(player.getActiveItem())) {
            FxStage.sketch(AimGuide.class, canvas -> drawThrow(canvas, player));
        } else {
            BallReach.target(player).ifPresent(target -> FxStage.sketch(AimGuide.class, canvas -> drawReach(canvas, target)));
        }
    }

    private static void drawReach(FxCanvas canvas, Entity target) {
        Vec3d middle = BallWatch.middleOf(target, canvas.tickDelta());
        Basis facing = Basis.facing(canvas.eye().subtract(middle));
        double radius = (target instanceof StraystarEntity ? 0.42 : target instanceof BallEntity ? 0.62 : 1.15) * (1.0 + 0.09 * MathHelper.sin(canvas.time() * 0.7F));
        canvas.hoop(Blend.BODY, middle, facing, radius, 0.14, PALE, 0.8F);
        canvas.hoop(Blend.GLOW, middle, facing, radius, 0.3, GOLD, 0.8F);
    }

    private static void drawThrow(FxCanvas canvas, ClientPlayerEntity player) {
        float power = CinderFlight.powerAfter(player.getItemUseTime() + canvas.tickDelta());
        Vec3d aim = player.getRotationVec(canvas.tickDelta());
        Vec3d at = CinderFlight.handOf(player.getCameraPosVec(canvas.tickDelta()), aim);
        Vec3d speed = CinderFlight.launch(aim, BallEntity.speedOf(player), power);
        List<Vec3d> way = new ArrayList<>();
        way.add(at);
        @Nullable Gate through = null;
        @Nullable BlockHitResult wall = null;
        for (int tick = 0; tick < LONGEST && through == null && wall == null; tick++) {
            speed = CinderFlight.step(speed);
            Vec3d next = at.add(speed);
            Vec3d from = at;
            through = CrowdRenderer.gates().stream().filter(gate -> gate.crossedBy(from, next)).findFirst().orElse(null);
            BlockHitResult hit = player.getWorld().raycast(new RaycastContext(at, next, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            wall = hit.getType() == HitResult.Type.MISS ? null : hit;
            at = wall != null ? wall.getPos() : next;
            way.add(at);
        }
        int color = through != null ? GOOD : Ease.mix(GOLD, EMBER, power);
        drawArc(canvas, way.toArray(Vec3d[]::new), color);
        if (through != null) {
            Vec3d outwards = through.outwards();
            canvas.hoop(Blend.BODY, through.middle(), Basis.facing(outwards), through.kind().radius(), 0.12, GOOD, 0.9F);
            canvas.hoop(Blend.GLOW, through.middle(), Basis.facing(outwards), through.kind().radius() * 1.05, 0.3, GOOD, 0.9F);
        } else if (wall != null) {
            Vec3d normal = Vec3d.of(wall.getSide().getVector());
            Vec3d spot = wall.getPos().add(normal.multiply(0.06));
            double radius = 0.55 + 0.05 * MathHelper.sin(canvas.time() * 0.6F);
            canvas.hoop(Blend.BODY, spot, Basis.facing(normal), radius, 0.25, PALE, 0.8F);
            canvas.hoop(Blend.GLOW, spot, Basis.facing(normal), radius, 0.4, color, 0.8F);
        }
    }

    /** A thin line with beads of light that run along it, in the direction of the throw. */
    private static void drawArc(FxCanvas canvas, Vec3d[] way, int color) {
        canvas.ribbon(FxTexture.PLAIN, Blend.BODY, way, 0.035, Taper.START, PALE, color, 0.55F, 0.0, 1.0);
        double next = canvas.time() * 0.16 % 1.0 * BEADS_APART;
        double travelled = 0.0;
        for (int i = 1; i < way.length; i++) {
            double length = way[i].distanceTo(way[i - 1]);
            while (next < travelled + length) {
                Vec3d bead = way[i - 1].lerp(way[i], (next - travelled) / length);
                double distance = bead.distanceTo(canvas.eye());
                float visible = Ease.smooth((float) (NEAR * 0.4), (float) NEAR, (float) distance);
                double size = 0.075 + distance * 0.0045;
                canvas.sprite(FxTexture.PLAIN, Blend.BODY, bead, size, Math.PI / 4.0, Ease.mix(color, 0xFFFFFF, 0.35F), visible);
                canvas.sprite(FxTexture.GLOW, Blend.GLOW, bead, size * 3.4, 0.0, color, visible * 0.6F);
                next += BEADS_APART;
            }
            travelled += length;
        }
    }
}
