package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.block.MagicalCauldronBlock.Contents;
import com.wizardingcraft.block.entity.MagicalCauldronBlockEntity;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.Shape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/** Bubbles and coloured steam over a magical cauldron, for as long as it stands there. */
public final class CauldronFx extends Fx {
    private static final double SEEN_FROM = 40.0;
    private static final double RIM = 0.3;

    private final MagicalCauldronBlockEntity cauldron;

    public CauldronFx(MagicalCauldronBlockEntity cauldron) {
        this.cauldron = cauldron;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (cauldron.isRemoved() || cauldron.getWorld() != world) {
            return false;
        }
        Vec3d surface = cauldron.surface();
        Contents contents = cauldron.getCachedState().get(MagicalCauldronBlock.CONTENTS);
        if (contents == Contents.NOTHING || !MinecraftClient.getInstance().gameRenderer.getCamera().getPos().isInRange(surface, SEEN_FROM)) {
            return true;
        }
        int rgb = cauldron.shownColor(1.0F);
        int pale = Ease.mix(rgb, 0xFFFFFF, cauldron.isPlainWater() ? 0.75F : 0.3F);
        if (cauldron.isBoiling()) {
            simmer(surface, rgb, pale);
        }
        float swirl = cauldron.swirl(1.0F);
        if (swirl > 0.15F) {
            stir(surface, rgb, swirl);
        }
        if (contents == Contents.BREW && age % 5 == 0) {
            Look.of(Shape.SPARKLE, Blend.GLOW).colors(Ease.hot(rgb), rgb).size(0.09, 0.02).gravity(-0.002F).drag(0.97F).life(24, 40).twinkles()
                    .spawn(surface.add(somewhere(0.9)), new Vec3d(0.0, 0.025, 0.0));
        }
        return true;
    }

    private void simmer(Vec3d surface, int rgb, int pale) {
        if (age % 3 == 0) {
            Look.smoke(pale).size(0.11, 0.42).alpha(0.36F).life(22, 38).gravity(-0.0012F).drag(0.97F).swirl(0.004F)
                    .spawn(surface.add(somewhere(0.7)), new Vec3d(0.0, 0.028, 0.0));
        }
        for (int i = FxStage.count(1.2); i > 0; i--) {
            Look.of(Shape.BUBBLE, Blend.BODY).colors(Ease.mix(rgb, 0xFFFFFF, 0.55F), Ease.mix(rgb, 0xFFFFFF, 0.8F)).size(0.025, 0.065).alpha(0.9F).life(6, 12).drag(0.9F)
                    .gravity(-0.001F).spawn(surface.add(somewhere(0.95)).add(0.0, 0.01, 0.0), new Vec3d(0.0, 0.006, 0.0));
        }
    }

    /** Sparks that are carried round with the liquid and fly off over the rim. */
    private void stir(Vec3d surface, int rgb, float swirl) {
        Random random = FxStage.random();
        for (int i = FxStage.count(4.0 * swirl); i > 0; i--) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            Vec3d out = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Look.of(i % 3 == 0 ? Shape.STAR : Shape.SPARKLE, Blend.GLOW).colors(Ease.hot(rgb), Ease.deep(rgb)).size(0.12, 0.03).life(14, 28).drag(0.95F).gravity(0.0006F).twinkles()
                    .spawn(surface.add(out.multiply(RIM)).add(0.0, 0.05, 0.0), new Vec3d(-out.z * 0.09, 0.045 + 0.04 * random.nextDouble(), out.x * 0.09).multiply(0.5 + 0.5 * swirl));
        }
    }

    private static Vec3d somewhere(double share) {
        double angle = FxStage.random().nextDouble() * Math.PI * 2.0;
        double out = RIM * share * Math.sqrt(FxStage.random().nextDouble());
        return new Vec3d(Math.cos(angle) * out, 0.0, Math.sin(angle) * out);
    }

    @Override
    protected void draw(FxCanvas canvas) {
        // The liquid itself is drawn by the cauldron's own renderer, and steam draws itself.
    }
}
