package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.entity.spell.SafeHarborEntity;
import com.wizardingcraft.spell.SpellCatalog;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Safe Harbor: a lamp-house of light, with panes between bright ribs and a lamp that turns under its top. */
public final class DomeFx extends Fx {
    private static final double TAU = Math.PI * 2.0;
    private static final double RADIUS = SafeHarborEntity.RADIUS;
    private static final int SIDES = 12;
    private static final int LEVELS = 4;
    private static final float RISE_TICKS = 12.0F;
    private static final double LAMP_HEIGHT = RADIUS * 0.82;
    private static final int LAMP = 0xFFE9B0;
    /** Narrow at the lamp and wide at the far end. */
    private static final Taper LAMP_SPREAD = t -> 0.15F + 0.85F * t;
    private static final int BLUE = SpellCatalog.SAFE_HARBOR.primaryColor();
    private static final int PALE = SpellCatalog.SAFE_HARBOR.secondaryColor();

    private final SafeHarborEntity harbor;
    /** Older than a moment when it was first seen, so it does not rise again for latecomers. */
    private final boolean standing;
    private GroundPatch ground;

    public DomeFx(SafeHarborEntity harbor) {
        this.harbor = harbor;
        this.standing = harbor.ticksLeft() > 0 && harbor.ticksLeft() < SafeHarborEntity.LIFETIME - 10;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (harbor.isRemoved()) {
            return false;
        }
        if (age % 20 == 0) {
            ground = GroundPatch.find(world, harbor.getPos(), RADIUS + 0.5, 3.0);
        }
        Look mote = Look.of(Shape.SPARKLE, Blend.GLOW).colors(PALE, BLUE).size(0.12, 0.04).gravity(-0.0015F).drag(0.98F).life(26, 48).twinkles();
        for (int i = FxStage.count(3); i > 0; i--) {
            double angle = FxStage.random().nextDouble() * TAU;
            double reach = RADIUS * Math.sqrt(FxStage.random().nextDouble());
            mote.spawn(harbor.getPos().add(Math.cos(angle) * reach, 0.2 + 2.0 * FxStage.random().nextDouble(), Math.sin(angle) * reach), new Vec3d(0.0, 0.03, 0.0));
        }
        return true;
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float left = Ease.clamp((harbor.ticksLeft() - canvas.tickDelta()) / SafeHarborEntity.FADE_TICKS);
        float risen = standing ? 1.0F : Ease.out(t / RISE_TICKS);
        float strength = left * Ease.smooth(0.0F, 4.0F, standing ? 4.0F : t);
        Vec3d foot = harbor.getPos();
        drawShell(canvas, foot, t, risen, strength);
        drawLamp(canvas, foot.add(0.0, LAMP_HEIGHT * risen, 0.0), t, strength * risen);
        if (ground != null && !ground.isEmpty()) {
            double size = RADIUS * (0.4 + 0.6 * risen);
            canvas.decal(ground, FxTexture.CIRCLE_HARBOR, Blend.BODY, size, t * 0.004, BLUE, strength * 0.55F);
            canvas.decal(ground, FxTexture.CIRCLE_HARBOR, Blend.GLOW, size, t * 0.004, PALE, strength * 0.45F);
        }
        canvas.curtain(foot, RADIUS, RADIUS, 1.3 * risen, t * 0.002, 12, BLUE, BLUE, strength * 0.55F);
    }

    private static Vec3d onShell(Vec3d foot, double level, double side, float risen) {
        double lift = Math.PI / 2.0 * level / LEVELS;
        double angle = TAU * side / SIDES;
        // It grows upward out of a ring on the ground.
        return foot.add(Math.cos(angle) * Math.cos(lift) * RADIUS, Math.sin(lift) * RADIUS * risen, Math.sin(angle) * Math.cos(lift) * RADIUS);
    }

    private static void drawShell(FxCanvas canvas, Vec3d foot, float t, float risen, float strength) {
        for (int level = 0; level < LEVELS; level++) {
            for (int side = 0; side < SIDES; side++) {
                Vec3d a = onShell(foot, level, side, risen);
                Vec3d b = onShell(foot, level, side + 1, risen);
                Vec3d c = onShell(foot, level + 1, side + 1, risen);
                Vec3d d = onShell(foot, level + 1, side, risen);
                // Light wanders round the panes, and neighbours never look quite the same.
                float wave = 0.5F + 0.5F * (float) Math.sin(side * TAU / SIDES * 2.0 + level * 1.3 - t * 0.09);
                float pane = (side + level) % 2 == 0 ? 1.0F : 0.6F;
                canvas.facet(Blend.BODY, a, b, c, d, Ease.mix(BLUE, PALE, wave * 0.5F), strength * 0.13F * pane);
                canvas.facet(Blend.GLOW, a, b, c, d, BLUE, strength * (0.05F + 0.09F * wave) * pane);
                canvas.line(a, d, 0.045, PALE, strength * (0.35F + 0.25F * wave));
                canvas.line(a, b, level == 0 ? 0.06 : 0.03, level == 0 ? PALE : BLUE, strength * 0.6F);
            }
        }
    }

    private static void drawLamp(FxCanvas canvas, Vec3d lamp, float t, float strength) {
        Vec3d up = new Vec3d(0.0, 1.0, 0.0);
        Solids.crystal(canvas, Blend.BODY, lamp, up, 0.42, 0.26, t * 0.05, LAMP, strength);
        Solids.crystal(canvas, Blend.GLOW, lamp, up, 0.55, 0.36, -t * 0.05, LAMP, strength * 0.4F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, lamp, 1.5, 0.0, LAMP, strength * 0.9F);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, lamp, 1.1, 0.0, 0xFFFFFF, strength);
        for (int beam = 0; beam < 2; beam++) {
            double angle = t * 0.055 + beam * Math.PI;
            Vec3d way = new Vec3d(Math.cos(angle), -0.62, Math.sin(angle)).normalize();
            Vec3d[] shaft = {lamp, lamp.add(way.multiply(RADIUS * 0.45)), lamp.add(way.multiply(RADIUS * 0.95))};
            canvas.ribbon(FxTexture.SOFT, Blend.GLOW, shaft, 0.9, LAMP_SPREAD, LAMP, LAMP, strength * 0.3F, 0.5, 1.0E6);
        }
    }
}
