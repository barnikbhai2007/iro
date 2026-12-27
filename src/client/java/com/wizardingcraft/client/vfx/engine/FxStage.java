package com.wizardingcraft.client.vfx.engine;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.vfx.WandTip;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LightType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs every effect and loose particle, and draws them after the clouds and the weather. Drawn any
 * earlier they would be covered by both, because light leaves no trace in the depth buffer.
 */
public final class FxStage {
    /** Far more than any duel needs. They stop a flood of packets from stalling the client. */
    private static final int MAX_EFFECTS = 192;
    private static final int MAX_PARTICLES = 6000;

    private static final Random RANDOM = Random.create();
    private static final FxCanvas CANVAS = new FxCanvas();
    private static final List<Fx> EFFECTS = new ArrayList<>();
    private static final List<FxParticle> PARTICLES = new ArrayList<>();
    private static final Map<Object, Sketch> SKETCHES = new LinkedHashMap<>();
    private static int age;

    private FxStage() {
    }

    public static void play(Fx effect) {
        if (EFFECTS.size() < MAX_EFFECTS) {
            EFFECTS.add(effect);
        } else {
            effect.stop();
        }
    }

    /** Something that is drawn for a single frame. */
    @FunctionalInterface
    public interface Sketch {
        void draw(FxCanvas canvas);
    }

    /**
     * Draws something in this frame only, for blocks and creatures that glow. A shader pack may draw
     * the world twice, once from the sun for the shadows, so each owner gets one sketch per frame.
     */
    public static void sketch(Object owner, Sketch sketch) {
        SKETCHES.put(owner, sketch);
    }

    static void add(FxParticle particle) {
        if (PARTICLES.size() < MAX_PARTICLES) {
            PARTICLES.add(particle);
        }
    }

    public static void tick(ClientWorld world) {
        age++;
        // Backwards, because an effect may start another one, which goes on the end of the list.
        for (int i = EFFECTS.size() - 1; i >= 0; i--) {
            if (!EFFECTS.get(i).advance(world)) {
                EFFECTS.remove(i);
            }
        }
        PARTICLES.removeIf(particle -> !particle.tick());
        Debris.tick(world);
    }

    public static void render(WorldRenderContext context) {
        WandTip.setWorldViewScale(context.projectionMatrix().m11());
        if (EFFECTS.isEmpty() && PARTICLES.isEmpty() && SKETCHES.isEmpty()) {
            return;
        }
        float tickDelta = context.tickCounter().getTickDelta(false);
        CANVAS.begin(context.camera(), tickDelta, age + tickDelta, daylight(context));
        SKETCHES.values().forEach(sketch -> sketch.draw(CANVAS));
        SKETCHES.clear();
        EFFECTS.forEach(effect -> effect.draw(CANVAS));
        PARTICLES.forEach(particle -> particle.draw(CANVAS));
        CANVAS.finish();
    }

    private static float daylight(WorldRenderContext context) {
        ClientWorld world = context.world();
        int sky = world.getLightLevel(LightType.SKY, BlockPos.ofFloored(context.camera().getPos()));
        return sky / 15.0F * MathHelper.clamp((world.getSkyBrightness(1.0F) - 0.3F) / 0.7F, 0.0F, 1.0F);
    }

    public static void reset() {
        EFFECTS.clear();
        PARTICLES.clear();
        SKETCHES.clear();
        Debris.clear();
    }

    public static Random random() {
        return RANDOM;
    }

    /** Scales a particle count by the mod's density setting and the game's own Particles option. */
    public static int count(double fullCount) {
        ParticlesMode mode = MinecraftClient.getInstance().options.getParticles().getValue();
        double allowed = switch (mode) {
            case ALL -> fullCount;
            case DECREASED -> fullCount * 0.6;
            case MINIMAL -> fullCount * 0.25;
        };
        return WizardingCraft.config().spellParticleDensity().scale(MathHelper.ceil(allowed));
    }

    public static Vec3d randomDirection() {
        return randomDirection(RANDOM);
    }

    public static Vec3d randomDirection(Random random) {
        Vec3d direction = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        return direction.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 1.0, 0.0) : direction.normalize();
    }
}
