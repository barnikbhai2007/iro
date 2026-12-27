package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** A roaring fan of furnace flame. Intensity is how many blocks it reaches. */
public final class FlameFanFx extends SpellFx {
    private static final double HALF_WIDTH = Math.toRadians(27.0);
    private static final double HALF_HEIGHT = Math.toRadians(9.0);
    private static final float DRAG = 0.92F;
    /** Blocks covered by a flame that starts at one block per tick, before drag and age stop it. */
    private static final double TRAVEL = 8.6;
    private static final float LAST_TICKS = 6.0F;

    public FlameFanFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        if (!isLasting() && age > effect.durationTicks() - LAST_TICKS) {
            return;
        }
        Vec3d from = origin();
        Vec3d direction = target().subtract(from).normalize();
        Basis across = Basis.facing(direction);
        Random random = FxStage.random();
        double reach = effect.intensity();
        double speed = reach / TRAVEL;

        Look body = new Look(FxTexture.FIREBALL, Blend.BODY).size(0.1, reach * 0.14).life(11, 18).drag(DRAG).gravity(-0.006F).spin(0.09F).fadeIn(0.12F);
        Look glare = new Look(FxTexture.FIREBALL, Blend.GLOW).size(0.1, reach * 0.13).life(9, 15).drag(DRAG).gravity(-0.006F).alpha(0.6F).spin(0.09F);
        Look smoke = Look.smoke(0x3E383A).size(0.2, reach * 0.15).alpha(0.45F).life(22, 38).drag(DRAG).gravity(-0.007F).fadeIn(0.45F);
        Look spark = Look.spark(0xFFF1C4, effect.primaryColor()).life(12, 26).gravity(0.012F).drag(0.95F);
        for (int i = FxStage.count(13); i > 0; i--) {
            double yaw = (random.nextDouble() * 2.0 - 1.0) * HALF_WIDTH;
            double pitch = (random.nextDouble() * 2.0 - 1.0) * HALF_HEIGHT;
            Vec3d way = direction.add(across.right().multiply(Math.tan(yaw))).add(across.up().multiply(Math.tan(pitch))).normalize();
            Vec3d push = way.multiply(speed * (0.72 + 0.38 * random.nextDouble()));
            Vec3d start = from.add(way.multiply(0.15 + 0.5 * random.nextDouble()));
            body.spawn(start, push);
            if (i % 2 == 0) {
                glare.spawn(start, push);
            }
            if (i % 4 == 0) {
                smoke.spawn(start, push.multiply(1.05));
                spark.spawn(start, push.multiply(1.35).add(FxStage.randomDirection().multiply(0.06)));
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float shown = presence(canvas, 1.5F, LAST_TICKS);
        Vec3d from = origin(canvas);
        Vec3d direction = target(canvas).subtract(from).normalize();
        double reach = effect.intensity();
        float flicker = Ease.flicker(t * 2.0F, 1.0F);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, from.add(direction.multiply(0.1)), 0.65 * flicker, 0.0, effect.secondaryColor(), shown);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, from, 0.55 * flicker, t * 0.1, 0xFFF6DC, shown);
        canvas.sprite(FxTexture.SOFT, Blend.GLOW, from.add(direction.multiply(reach * 0.45)), reach * 0.5, 0.0, effect.primaryColor(), shown * 0.4F * flicker);
    }
}
