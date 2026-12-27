package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.TransientLights;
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
import com.wizardingcraft.entity.spell.LanternWhaleEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** What a Lantern Whale stirs up: pools of light where it breaks through the ground, spray, and a wake behind its fins. */
public final class WhaleFx extends Fx {
    private static final double TAU = Math.PI * 2.0;
    private static final int MOONLIGHT = SpellCatalog.LANTERN_WHALE.primaryColor();
    private static final int LAMPLIGHT = SpellCatalog.LANTERN_WHALE.secondaryColor();
    private static final int WATER = 0x6FC8FF;
    private static final int DEEP = 0x2F8CFF;
    private static final double POOL_RADIUS = 2.9;
    private static final int POOL_TICKS = 24;
    /** When its nose is back at the ground, and when its middle is. */
    private static final int DIVE_AT = LanternWhaleEntity.SWIM_TICKS - 11;
    private static final int BREACH_TICKS = 9;
    private static final int LIGHT_INTERVAL = 5;
    private static final float WAKE_TICKS = 13.0F;
    private static final int WAKE_POINTS = 26;
    private static final double FIN_REACH = 1.75;

    private final LanternWhaleEntity whale;
    private GroundPatch from;
    private GroundPatch to;

    public WhaleFx(LanternWhaleEntity whale) {
        this.whale = whale;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        double size = whale.size();
        if (age == 0) {
            from = GroundPatch.find(world, whale.start(), POOL_RADIUS + 0.3, 1.6);
            ripple(whale.start(), size);
        } else if (age == DIVE_AT) {
            to = GroundPatch.find(world, whale.end(), POOL_RADIUS + 0.3, 1.6);
            ripple(whale.end(), size);
        }
        if (age < BREACH_TICKS) {
            spray(whale.start(), size);
        } else if (age >= DIVE_AT && age < DIVE_AT + BREACH_TICKS) {
            spray(whale.end(), size);
        }
        if (age < LanternWhaleEntity.SWIM_TICKS) {
            Vec3d middle = whale.pathAt(age);
            if (age % LIGHT_INTERVAL == 0) {
                TransientLights.start(world, middle.add(0.0, 0.5, 0.0), 1.0F, LIGHT_INTERVAL * 2 + 2);
            }
            shimmer(middle, size);
        }
        return age < LanternWhaleEntity.SWIM_TICKS + POOL_TICKS;
    }

    private static void ripple(Vec3d spot, double size) {
        FxStage.play(new ShockwaveFx(SpellVfxPayload.builder(VfxType.SHOCKWAVE, spot.add(0.0, 0.1, 0.0))
                .colors(MOONLIGHT, WATER).intensity((float) (5.0 * size)).ticks(16).build()));
    }

    /** Light splashes like water, but falls more slowly. */
    private static void spray(Vec3d spot, double size) {
        Look drop = Look.of(Shape.DROPLET, Blend.GLOW).colors(0xFFFFFF, WATER).size(0.16, 0.06).gravity(0.026F).drag(0.96F).life(18, 34).upright();
        Look mist = Look.smoke(MOONLIGHT).size(0.4, 1.3).alpha(0.4F).life(18, 32).gravity(-0.002F);
        for (int i = FxStage.count(10.0); i > 0; i--) {
            double angle = FxStage.random().nextDouble() * TAU;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            double push = 0.1 + 0.14 * FxStage.random().nextDouble();
            (i % 4 == 0 ? mist : drop).spawn(spot.add(out.multiply(1.5 * size)).add(0.0, 0.1, 0.0), out.multiply(push).add(0.0, (0.2 + 0.28 * FxStage.random().nextDouble()) * size, 0.0));
        }
    }

    private static void shimmer(Vec3d middle, double size) {
        Look mote = Look.of(Shape.SPARKLE, Blend.GLOW).colors(LAMPLIGHT, MOONLIGHT).size(0.18, 0.04).gravity(0.002F).drag(0.93F).life(18, 40).twinkles();
        Look mist = Look.smoke(MOONLIGHT).size(0.5, 1.4).alpha(0.22F).life(16, 28);
        for (int i = FxStage.count(7.0); i > 0; i--) {
            Vec3d out = FxStage.randomDirection().multiply(1.9 * size, 1.1 * size, 1.9 * size);
            (i % 4 == 0 ? mist : mote).spawn(middle.add(out), out.multiply(0.015));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        double size = whale.size();
        drawPool(canvas, from, whale.start(), t, size);
        drawPool(canvas, to, whale.end(), t - DIVE_AT, size);
        if (whale.isRemoved()) {
            return;
        }
        float swum = whale.age - 1.0F + canvas.tickDelta();
        Vec3d middle = whale.pathAt(swum);
        float shown = Ease.smooth(0.0F, 5.0F, swum) * Ease.smooth(0.0F, 6.0F, LanternWhaleEntity.SWIM_TICKS - swum);
        canvas.sprite(FxTexture.SOFT, Blend.GLOW, middle, 5.2 * size, 0.0, DEEP, shown * 0.45F, -1.5);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, middle, 1.5 * size, 0.0, 0xFFB45A, shown * 0.45F, 1.2);
        for (int side = -1; side <= 1; side += 2) {
            Vec3d[] wake = new Vec3d[WAKE_POINTS + 1];
            for (int i = 0; i <= WAKE_POINTS; i++) {
                float then = Math.max(0.0F, swum - WAKE_TICKS * (1.0F - (float) i / WAKE_POINTS));
                Vec3d here = whale.pathAt(then);
                Vec3d way = whale.pathAt(then + 0.5F).subtract(whale.pathAt(then - 0.5F)).multiply(1.0, 0.0, 1.0).normalize();
                double flap = 0.25 * Math.sin(then * 0.35);
                wake[i] = here.add(new Vec3d(-way.z, 0.0, way.x).multiply(side * FIN_REACH * size)).add(way.multiply(0.7 * size)).add(0.0, (flap - 0.35) * size, 0.0);
            }
            canvas.ribbon(FxTexture.WISP, Blend.GLOW, wake, 0.3 * size, Taper.TAIL, WATER, MOONLIGHT, shown * 0.8F, -t * 0.08, 2.4);
            canvas.ribbon(FxTexture.STRAND, Blend.GLOW, wake, 0.06 * size, Taper.TAIL, MOONLIGHT, 0xFFFFFF, shown, 0.0, 2.0);
        }
    }

    /** The ground turns to lit water where the whale goes through it. */
    private static void drawPool(FxCanvas canvas, GroundPatch ground, Vec3d spot, float since, double size) {
        float shown = Ease.smooth(0.0F, 2.0F, since) * (1.0F - Ease.smooth(POOL_TICKS * 0.45F, POOL_TICKS, since));
        if (ground == null || ground.isEmpty() || shown <= 0.0F) {
            return;
        }
        double radius = POOL_RADIUS * size * (0.3 + 0.7 * Ease.out(since / 6.0F));
        canvas.decal(ground, FxTexture.SOFT, Blend.BODY, radius * 1.1, 0.0, 0x2A78C8, shown * 0.9F);
        canvas.decal(ground, FxTexture.CIRCLE_TIDE, Blend.BODY, radius, since * 0.02, WATER, shown * 0.8F);
        canvas.decal(ground, FxTexture.CIRCLE_TIDE, Blend.GLOW, radius, since * 0.02, MOONLIGHT, shown);
        canvas.decal(ground, FxTexture.GLOW, Blend.GLOW, radius * 1.2, 0.0, WATER, shown);
        canvas.curtain(spot.add(0.0, 0.05, 0.0), radius * 0.92, radius * 1.05, 1.5 * size * shown, since * 0.01, 10, WATER, MOONLIGHT, shown * 0.8F);
    }
}
