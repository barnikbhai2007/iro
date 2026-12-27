package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.GroundPatch;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;

/** Fogstep: somebody made of fog, who stands where the caster is about to be. */
public final class SilhouetteFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final double HEIGHT = 1.8;
    /** The parts of a player: middle to the right, middle up, half width, half height and half depth, in sixteenths. */
    private static final double[][] BODY = {
            {0.0, 28.0, 4.0, 4.0, 4.0}, {0.0, 18.0, 4.0, 6.0, 2.0},
            {-6.0, 18.0, 1.9, 6.0, 2.0}, {6.0, 18.0, 1.9, 6.0, 2.0},
            {-2.0, 6.0, 1.9, 6.0, 1.9}, {2.0, 6.0, 1.9, 6.0, 1.9}};
    private static final double UNIT = HEIGHT / 32.0;
    private static final int WISPS = 3;
    private static final int WISP_POINTS = 20;

    private GroundPatch ground;

    public SilhouetteFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        ground = GroundPatch.find(world, origin(), 1.3, 1.0);
        Look pale = Look.smoke(effect.primaryColor()).size(0.12, 0.38).alpha(0.4F).life(12, 22).gravity(-0.004F);
        Look dark = Look.smoke(effect.secondaryColor()).size(0.12, 0.42).alpha(0.5F).life(12, 22).gravity(-0.004F);
        for (int i = FxStage.count(3.0); i > 0; i--) {
            double angle = FxStage.random().nextDouble() * TAU;
            Vec3d spot = origin().add(Math.cos(angle) * 0.35, HEIGHT * FxStage.random().nextDouble(), Math.sin(angle) * 0.35);
            (i % 2 == 0 ? pale : dark).spawn(spot, new Vec3d(-Math.sin(angle) * 0.03, 0.02, Math.cos(angle) * 0.03));
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float shown = presence(canvas, 4.0F, 2.0F);
        Vec3d foot = origin(canvas);
        Vec3d front = target(canvas).subtract(foot).multiply(1.0, 0.0, 1.0).normalize();
        Vec3d right = new Vec3d(-front.z, 0.0, front.x);
        Vec3d up = new Vec3d(0.0, 1.0, 0.0);
        int pale = effect.primaryColor();
        int dark = effect.secondaryColor();

        for (int part = 0; part < BODY.length; part++) {
            double[] box = BODY[part];
            // Fog does not hold still, so every part drifts a little on its own.
            double drift = Math.sin(t * 0.21 + part * 1.7) * 0.012;
            Vec3d middle = foot.add(right.multiply(box[0] * UNIT + drift)).add(0.0, box[1] * UNIT, 0.0).add(front.multiply(drift));
            float solid = 0.62F + 0.1F * (float) Math.sin(t * 0.17 + part);
            Solids.box(canvas, Blend.BODY, middle, right.multiply(box[2] * UNIT), up.multiply(box[3] * UNIT), front.multiply(box[4] * UNIT), dark, shown * solid * 0.6F);
            Solids.box(canvas, Blend.GLOW, middle, right.multiply(box[2] * UNIT * 1.07), up.multiply(box[3] * UNIT * 1.02), front.multiply(box[4] * UNIT * 1.07), pale, shown * 0.16F);
        }
        for (int wisp = 0; wisp < WISPS; wisp++) {
            Vec3d[] path = new Vec3d[WISP_POINTS + 1];
            for (int i = 0; i <= WISP_POINTS; i++) {
                double climbed = (double) i / WISP_POINTS;
                double angle = climbed * 5.0 + wisp * TAU / WISPS - t * 0.16;
                double reach = 0.5 - 0.12 * climbed;
                path[i] = foot.add(Math.cos(angle) * reach, 0.05 + climbed * HEIGHT * 1.08, Math.sin(angle) * reach);
            }
            int color = wisp % 2 == 0 ? pale : dark;
            canvas.ribbon(FxTexture.WISP, Blend.BODY, path, 0.13, Taper.ENDS, color, color, shown * 0.7F, -t * 0.06, 1.2);
        }
        if (ground != null && !ground.isEmpty()) {
            canvas.decal(ground, FxTexture.CIRCLE_COMPASS, Blend.BODY, 1.05, t * 0.03, dark, shown * 0.7F);
            canvas.decal(ground, FxTexture.CIRCLE_COMPASS, Blend.GLOW, 1.05, t * 0.03, pale, shown * 0.8F);
        }
    }
}
