package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.CameraShake;
import com.wizardingcraft.client.vfx.TransientLights;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Debris;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.BlockState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** A full blast: glare, rolling fire, smoke, flying earth, a shockwave and scorched ground. */
public final class ExplosionFx extends SpellFx {
    private static final int FLASH_TICKS = 9;
    private static final int SMOKE_FROM = 2;
    private static final int SMOKE_UNTIL = 12;

    private final double turn = FxStage.random().nextDouble() * Math.PI;

    public ExplosionFx(SpellVfxPayload effect) {
        super(effect);
    }

    @Override
    protected void act(ClientWorld world) {
        Vec3d at = origin();
        double radius = effect.intensity();
        if (age == 0) {
            ignite(world, at, radius);
            throwEarth(world, at, radius);
        }
        if (age >= SMOKE_FROM && age < SMOKE_UNTIL) {
            Look smoke = Look.smoke(0x4A4244).size(radius * 0.32, radius * 0.95).alpha(0.8F).life(34, 66).gravity(-0.003F).drag(0.88F).fadeIn(0.2F);
            for (int i = FxStage.count(3); i > 0; i--) {
                Vec3d out = FxStage.randomDirection();
                smoke.spawn(at.add(out.multiply(radius * 0.4)), new Vec3d(out.x * 0.09, 0.06 + 0.07 * Math.abs(out.y), out.z * 0.09).multiply(radius * 0.7));
            }
        }
    }

    private void ignite(ClientWorld world, Vec3d at, double radius) {
        Random random = FxStage.random();
        CameraShake.start(at, MathHelper.clamp((float) radius * 0.26F, 0.2F, 1.0F), 22);
        TransientLights.start(world, at, 1.0F, 26);
        FxStage.play(new ShockwaveFx(SpellVfxPayload.builder(VfxType.SHOCKWAVE, at)
                .colors(effect.primaryColor(), effect.secondaryColor()).intensity((float) radius * 1.9F).ticks(15).build()));
        FxStage.play(new ScorchFx(at, radius * 1.05, effect.secondaryColor()));

        Look fire = new Look(FxTexture.FIREBALL, Blend.BODY).size(radius * 0.3, radius * 0.78).life(13, 25).drag(0.8F).gravity(-0.006F).spin(0.04F);
        Look glare = new Look(FxTexture.FIREBALL, Blend.GLOW).size(radius * 0.3, radius * 0.85).life(10, 18).drag(0.8F).alpha(0.55F).spin(0.04F);
        for (int i = FxStage.count(15); i > 0; i--) {
            Vec3d out = FxStage.randomDirection();
            Vec3d spot = at.add(out.x * radius * 0.24, radius * (0.22 + 0.2 * Math.abs(out.y)), out.z * radius * 0.24);
            Vec3d push = new Vec3d(out.x, Math.abs(out.y) * 0.9, out.z).multiply(radius * (0.08 + 0.1 * random.nextDouble()));
            fire.spawn(spot, push);
            if (i % 2 == 0) {
                glare.spawn(spot, push);
            }
        }
        Look spark = Look.spark(0xFFF6DC, effect.secondaryColor()).size(0.06, 0.02).life(18, 44).stretch(2.2F);
        for (int i = FxStage.count(60); i > 0; i--) {
            Vec3d out = FxStage.randomDirection();
            spark.spawn(at, new Vec3d(out.x, Math.abs(out.y) * 1.1 + 0.1, out.z).multiply((0.2 + 0.5 * random.nextDouble()) * Math.sqrt(radius)));
        }
        Look ember = new Look(FxTexture.GLOW, Blend.GLOW).colors(effect.primaryColor(), effect.secondaryColor()).size(0.12, 0.03)
                .gravity(-0.002F).drag(0.93F).swirl(0.03F).life(40, 90).twinkles();
        for (int i = FxStage.count(30); i > 0; i--) {
            ember.spawn(at.add(FxStage.randomDirection().multiply(radius * 0.5)), FxStage.randomDirection().multiply(0.14).add(0.0, 0.1, 0.0));
        }
    }

    private static void throwEarth(ClientWorld world, Vec3d at, double radius) {
        Random random = FxStage.random();
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = FxStage.count(9 * radius); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double away = random.nextDouble() * radius * 0.7;
            double x = at.x + Math.cos(angle) * away;
            double z = at.z + Math.sin(angle) * away;
            for (int down = 0; down < 3; down++) {
                BlockState state = world.getBlockState(pos.set(MathHelper.floor(x), MathHelper.floor(at.y - down), MathHelper.floor(z)));
                if (!state.isAir() && state.getFluidState().isEmpty()) {
                    Vec3d push = new Vec3d(Math.cos(angle) * (0.1 + 0.22 * random.nextDouble()), 0.35 + 0.45 * random.nextDouble(),
                            Math.sin(angle) * (0.1 + 0.22 * random.nextDouble()));
                    Debris.fling(state, new Vec3d(x, pos.getY() + 1.2, z), push.multiply(0.7 + 0.12 * radius), 0.14F + 0.26F * random.nextFloat());
                    break;
                }
            }
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float flash = 1.0F - Ease.smooth(0.0F, FLASH_TICKS, t);
        if (flash <= 0.0F) {
            return;
        }
        Vec3d at = origin(canvas);
        double radius = effect.intensity();
        double grown = 0.55 + 0.45 * Ease.out(t / 5.0F);
        double pull = radius * 0.6;
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, radius * 3.1 * grown, 0.0, effect.secondaryColor(), flash, pull);
        canvas.sprite(FxTexture.GLOW, Blend.GLOW, at, radius * 1.7 * grown, 0.0, 0xFFF2D8, flash, pull);
        canvas.sprite(FxTexture.FLARE, Blend.GLOW, at, radius * 3.0 * grown, turn, 0xFFFFFF, flash, pull);
        canvas.sprite(FxTexture.RING, Blend.GLOW, at, radius * 2.3 * Ease.out(t / FLASH_TICKS), turn, effect.primaryColor(), flash * flash * 0.4F, pull);
    }
}
