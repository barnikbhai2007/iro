package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.effect.MirrorwardSpell;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Mirrorward: a pane of cut sea-glass that hangs in front of its caster. Clear in the middle, bright round the edge. */
public final class PaneFx extends SpellFx {
    /** Corners as shares of its half width and half height, going round. The rim leans back a little, which is what catches the light. */
    private static final double[][] OUTER = {{-0.42, 1.0}, {0.42, 1.0}, {1.0, 0.5}, {1.0, -0.5}, {0.42, -1.0}, {-0.42, -1.0}, {-1.0, -0.5}, {-1.0, 0.5}};
    private static final double INNER = 0.66;
    private static final double LEAN = 0.16;
    private static final float SWEEP_TICKS = 46.0F;

    public PaneFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (ticksLeft() == 1) {
            Look shard = Look.of(Shape.SHARD, Blend.GLOW).colors(effect.secondaryColor(), effect.primaryColor())
                    .size(0.12, 0.05).gravity(0.03F).life(12, 24).spin(0.2F);
            Vec3d middle = target();
            for (int i = FxStage.count(16); i > 0; i--) {
                Vec3d out = FxStage.randomDirection();
                shard.spawn(middle.add(out.multiply(0.8)), out.multiply(0.05));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        Entity caster = originEntity();
        Vec3d aim = caster == null ? target(canvas).subtract(origin(canvas)).normalize() : caster.getRotationVec(canvas.tickDelta());
        float yaw = caster == null ? 0.0F : caster.getYaw(canvas.tickDelta()) * MathHelper.RADIANS_PER_DEGREE;
        Vec3d right = caster == null
                ? Basis.facing(aim).right()
                : new Vec3d(-MathHelper.cos(yaw), 0.0, -MathHelper.sin(yaw));
        Vec3d up = right.crossProduct(aim).normalize();
        Vec3d middle = origin(canvas).add(aim.multiply(MirrorwardSpell.DISTANCE));

        float t = age(canvas);
        float presence = presence(canvas, 3.0F, 4.0F);
        double grown = 0.35 + 0.65 * Ease.outBack(t / 6.0F);
        int primary = effect.primaryColor();
        int secondary = effect.secondaryColor();
        int corners = OUTER.length;
        Vec3d[] rim = new Vec3d[corners];
        Vec3d[] face = new Vec3d[corners];
        for (int i = 0; i < corners; i++) {
            Vec3d reach = right.multiply(OUTER[i][0] * MirrorwardSpell.HALF_WIDTH * grown).add(up.multiply(OUTER[i][1] * MirrorwardSpell.HALF_HEIGHT * grown));
            rim[i] = middle.add(reach).subtract(aim.multiply(LEAN));
            face[i] = middle.add(reach.multiply(INNER));
        }

        // A gleam wanders across it from the lower left to the upper right.
        float sweep = (t % SWEEP_TICKS) / SWEEP_TICKS * 3.2F - 1.6F;
        for (int i = 0; i < corners; i++) {
            int next = (i + 1) % corners;
            float side = (float) (OUTER[i][0] + OUTER[next][0] + OUTER[i][1] + OUTER[next][1]) / 4.0F;
            float gleam = Ease.clamp(1.0F - Math.abs(side - sweep) * 2.2F);
            // Neighbours differ a little, like panes that were cut and set one by one.
            float cut = i % 2 == 0 ? 1.0F : 0.7F;
            int rgb = Ease.mix(primary, secondary, i % 3 * 0.25F);
            canvas.facet(Blend.BODY, rim[i], rim[next], face[next], face[i], rgb, presence * 0.36F * cut);
            canvas.facet(Blend.GLOW, rim[i], rim[next], face[next], face[i], rgb, presence * (0.16F * cut + 0.35F * gleam));
            canvas.facet(Blend.BODY, face[i], face[next], middle, middle, rgb, presence * 0.1F * cut);
            canvas.facet(Blend.GLOW, face[i], face[next], middle, middle, rgb, presence * (0.04F * cut + 0.12F * gleam));
            canvas.line(rim[i], rim[next], 0.014, secondary, presence * 0.9F);
            canvas.line(face[i], face[next], 0.006, secondary, presence * 0.5F);
            canvas.line(rim[i], face[i], 0.008, secondary, presence * 0.6F);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, rim[i], 0.13, 0.0, primary, presence * 0.7F);
        }
        float flash = 1.0F - Ease.smooth(0.0F, 8.0F, t);
        canvas.disc(FxTexture.RING, Blend.GLOW, middle, aim, 0.4 + 1.5 * Ease.out(t / 8.0F), 0.0, secondary, flash);
        canvas.disc(FxTexture.CIRCLE_WARD, Blend.GLOW, middle, aim, 0.62 * grown, t * 0.02, primary, presence * 0.16F + flash * 0.6F);
    }
}
