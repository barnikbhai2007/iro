package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Cords that lie crosswise around somebody, pulled tight every time they struggle, until the knots give way. */
public final class NetFx extends SpellFx {
    private static final double TAU = Math.PI * 2.0;
    private static final int CORDS = 7;
    private static final int STEPS = 9;
    private static final float WRAP_TICKS = 6.0F;
    private static final int TEAR_TICKS = 8;
    private static final double HALF_WIDTH = 0.035;
    private static final int CORD = 0xD8C08A;
    private static final int SHADED = 0x8C6B3E;
    private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
    /** From inside it hangs further away and is finer, so that whoever is caught can still see something. */
    private static final double ROOMIER_INSIDE = 2.1;
    private static final double FINER_INSIDE = 0.45;

    private final double turn = FxStage.random().nextDouble() * TAU;

    public NetFx(SpellVfxPayload effect) {
        super(effect);
    }

    private double height() {
        return (originEntity() == null ? 1.8 : originEntity().getHeight()) * (isSeenFromInside() ? 1.25 : 1.0);
    }

    private boolean isSeenFromInside() {
        MinecraftClient client = MinecraftClient.getInstance();
        return originEntity() != null && originEntity() == client.getCameraEntity() && client.options.getPerspective().isFirstPerson();
    }

    @Override
    protected void act(ClientWorld world) {
        if (originEntity() instanceof LivingEntity held && held.isDead()) {
            endWithin(TEAR_TICKS);
        }
        if (ticksLeft() == TEAR_TICKS) {
            Random random = FxStage.random();
            Look scrap = Look.of(Shape.CURL, Blend.BODY).colors(CORD, SHADED).size(0.14, 0.09).gravity(0.035F).life(18, 34).spin(0.2F).bounces();
            for (int i = FxStage.count(18.0); i > 0; i--) {
                Vec3d out = Basis.facing(UP).at(random.nextDouble() * TAU, 1.0);
                scrap.spawn(origin().add(out.multiply(effect.intensity())).add(0.0, height() * random.nextDouble(), 0.0), out.multiply(0.05 + 0.08 * random.nextDouble()).add(0.0, 0.08, 0.0));
            }
        }
    }

    /** From the feet on one side, over the head, bulging out in the middle. */
    private Vec3d onNet(Vec3d foot, Basis around, double angle, double share, double tight) {
        double radius = effect.intensity() * tight * Math.sqrt(Math.max(0.0, 1.0 - Math.pow(share, 3.0)));
        return foot.add(around.at(angle, radius)).add(0.0, height() * 1.05 * share, 0.0);
    }

    @Override
    protected void draw(FxCanvas canvas) {
        float t = age(canvas);
        float left = ticksLeft() - canvas.tickDelta();
        double falls = Ease.smooth(0.0F, WRAP_TICKS, t);
        float torn = 1.0F - Ease.clamp(left / TEAR_TICKS);
        // It is pulled tight again and again.
        double tight = (1.0 + 0.7 * (1.0 - Ease.outBack((float) falls))) * (1.0 + 0.05 * Math.sin(t * 0.7) * Math.sin(t * 0.23)) + torn * 0.5;
        float alpha = (float) falls * (1.0F - torn);
        boolean isInside = isSeenFromInside();
        if (isInside) {
            tight *= ROOMIER_INSIDE;
        }
        Vec3d foot = origin(canvas);
        Basis around = Basis.facing(UP);
        for (int cord = 0; cord < CORDS; cord++) {
            for (int way = -1; way <= 1; way += 2) {
                Vec3d[] path = new Vec3d[STEPS];
                for (int step = 0; step < STEPS; step++) {
                    double share = step / (STEPS - 1.0);
                    path[step] = onNet(foot, around, turn + TAU * cord / CORDS + way * share * 1.9, share * 0.97, tight);
                }
                canvas.ribbon(FxTexture.PLAIN, Blend.BODY, path, HALF_WIDTH * (isInside ? FINER_INSIDE : 1.0), Taper.NONE, way > 0 ? CORD : SHADED, CORD, alpha, 0.0, 1.0);
            }
        }
        // Lead weights hold it down.
        for (int cord = 0; cord < CORDS; cord++) {
            Vec3d weight = onNet(foot, around, turn + TAU * cord / CORDS, 0.02, tight).add(0.0, 0.06, 0.0);
            Solids.ball(canvas, Blend.BODY, weight, UP, 0.07, cord, effect.primaryColor(), alpha);
        }
    }
}
