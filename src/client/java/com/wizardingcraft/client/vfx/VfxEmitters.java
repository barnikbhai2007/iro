package com.wizardingcraft.client.vfx;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.particle.SpellMoteEffect;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

/**
 * One tick of glowing motes for each particle-based effect type.
 *
 * <p>Most effects are drawn twice: a thin core that is nearly white, inside a wide faint halo in the
 * spell's colour. That contrast is what makes them look hot rather than painted.
 */
final class VfxEmitters {
    private static final double TAU = Math.PI * 2.0;
    private static final int WHITE = 0xFFFFFF;
    /** Ticks a one-off beam takes to reach its target. */
    private static final double BEAM_TRAVEL_TICKS = 3.0;
    private static final int ROSE_POINTS = 8;
    private static final double HELIX_HEIGHT = 2.3;
    private static final double HELIX_TURNS = 2.0;
    /** Length of one climb when a helix is kept going by its effect id. */
    private static final int HELIX_LOOP_TICKS = 30;

    private VfxEmitters() {
    }

    /** @param lasting whether the effect is being kept alive, so it should not grow or fade */
    static void emit(ClientWorld world, SpellVfxPayload effect, int age, boolean lasting) {
        float progress = lasting ? 0.0F : (float) age / effect.durationTicks();
        switch (effect.type()) {
            case BEAM -> beam(world, effect, age, progress, lasting);
            case BURST -> {
                if (age == 0) {
                    burst(world, effect);
                }
            }
            case SHOCKWAVE -> shockwave(world, effect, progress);
            case RUNE_RING -> compassRose(world, effect, age);
            case HELIX -> helix(world, effect, lasting ? age % HELIX_LOOP_TICKS : age,
                    lasting ? HELIX_LOOP_TICKS : effect.durationTicks());
            case CLASH -> clash(world, effect);
            case SHAKE, FLASH, LIGHT ->
                    throw new IllegalArgumentException(effect.type() + " is not made of particles");
        }
    }

    private static void beam(ClientWorld world, SpellVfxPayload effect, int age, float progress, boolean lasting) {
        Vec3d path = effect.target().subtract(effect.origin());
        if (path.length() < 0.1) {
            return;
        }
        Random random = world.random;
        double reach = lasting ? 1.0 : Math.min(1.0, (age + 1) / BEAM_TRAVEL_TICKS);
        Vec3d drawn = path.multiply(reach);
        double length = drawn.length();
        float strength = effect.intensity() * (1.0F - progress * progress);
        Plane around = Plane.facing(path);

        line(world, effect.origin(), effect.origin().add(drawn), 0.09,
                new SpellMoteEffect(hot(effect.primaryColor()), effect.primaryColor(), 1.3F * strength, 0.9F, 3));

        SpellMoteEffect halo = new SpellMoteEffect(effect.primaryColor(), effect.secondaryColor(), 2.6F * strength, 0.4F, 7);
        SpellMoteEffect spark = new SpellMoteEffect(hot(effect.secondaryColor()), effect.primaryColor(), 0.55F, 1.0F, 13);
        int points = count(length * 3.5);
        for (int i = 0; i < points; i++) {
            double along = (i + random.nextDouble()) / points;
            double angle = along * length * 1.9 - age * 0.8;
            Vec3d pos = effect.origin().add(drawn.multiply(along)).add(around.at(angle, 0.14 * strength));
            spawn(world, halo, pos, Vec3d.ZERO);
            if (random.nextInt(4) == 0) {
                spawn(world, spark, pos, randomDirection(random).multiply(0.02 + 0.1 * random.nextDouble()));
            }
        }
    }

    private static void burst(ClientWorld world, SpellVfxPayload effect) {
        Random random = world.random;
        float intensity = effect.intensity();
        SpellMoteEffect bloom = new SpellMoteEffect(WHITE, effect.primaryColor(), 6.0F * intensity, 0.45F, 4);
        for (int i = 0; i < count(9); i++) {
            spawn(world, bloom, effect.origin().add(randomDirection(random).multiply(0.25 * intensity)), Vec3d.ZERO);
        }

        SpellMoteEffect spark = new SpellMoteEffect(hot(effect.primaryColor()), effect.secondaryColor(), 1.0F, 1.0F, 20);
        SpellMoteEffect ember = new SpellMoteEffect(effect.primaryColor(), effect.secondaryColor(), 2.4F, 0.5F, 14);
        for (int i = 0; i < count(70.0 * intensity); i++) {
            Vec3d direction = randomDirection(random);
            double speed = intensity * (0.12 + 0.4 * random.nextDouble());
            spawn(world, i % 3 == 0 ? ember : spark, effect.origin(), direction.multiply(speed));
        }
    }

    private static void shockwave(ClientWorld world, SpellVfxPayload effect, float progress) {
        // Fast at first and slowing as it spreads, like a real pressure wave.
        double eased = 1.0 - Math.pow(1.0 - progress, 2.5);
        double radius = 0.4 + (effect.intensity() - 0.4) * eased;
        float strength = 1.0F - progress;
        SpellMoteEffect front = new SpellMoteEffect(hot(effect.primaryColor()), effect.primaryColor(), 0.8F + strength, 0.9F, 4);
        SpellMoteEffect wake = new SpellMoteEffect(effect.primaryColor(), effect.secondaryColor(), 1.5F + 2.0F * strength, 0.45F, 9);

        int points = count(Math.max(16.0, radius * TAU * 3.0));
        for (int i = 0; i < points; i++) {
            double angle = TAU * i / points;
            Vec3d outward = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
            Vec3d pos = effect.origin().add(outward.multiply(radius)).add(0.0, 0.15, 0.0);
            spawn(world, front, pos, outward.multiply(0.12));
            if (i % 2 == 0) {
                spawn(world, wake, pos, new Vec3d(outward.x * 0.05, 0.03, outward.z * 0.05));
            }
        }
    }

    /** Skerrywick's magic circle: an eight-point compass rose turning inside two counter-turning rings. */
    private static void compassRose(ClientWorld world, SpellVfxPayload effect, int age) {
        Vec3d facing = effect.target().subtract(effect.origin());
        Plane plane = Plane.facing(facing.lengthSquared() < 1.0E-4 ? new Vec3d(0.0, 1.0, 0.0) : facing);
        Vec3d center = effect.origin();
        double radius = effect.intensity();
        double turn = age * 0.06;
        SpellMoteEffect ring = new SpellMoteEffect(effect.primaryColor(), effect.primaryColor(), 0.8F, 0.85F, 2);
        SpellMoteEffect star = new SpellMoteEffect(hot(effect.primaryColor()), effect.primaryColor(), 0.75F, 0.9F, 2);
        SpellMoteEffect node = new SpellMoteEffect(WHITE, effect.primaryColor(), 2.2F, 0.8F, 4);

        circle(world, center, plane, radius, -turn, ring);
        circle(world, center, plane, radius * 0.86, turn, ring);
        for (int point = 0; point < ROSE_POINTS; point++) {
            // Long points at the four cardinal directions, short ones between them.
            double tipRadius = radius * (point % 2 == 0 ? 0.8 : 0.5);
            double angle = TAU * point / ROSE_POINTS + turn;
            double notch = TAU / ROSE_POINTS / 2.0;
            Vec3d tip = center.add(plane.at(angle, tipRadius));
            line(world, center.add(plane.at(angle - notch, radius * 0.22)), tip, 0.06, star);
            line(world, tip, center.add(plane.at(angle + notch, radius * 0.22)), 0.06, star);
            if (point % 2 == 0) {
                spawn(world, node, center.add(plane.at(angle, radius * 0.93)), Vec3d.ZERO);
            }
        }
    }

    private static void helix(ClientWorld world, SpellVfxPayload effect, int age, int climbTicks) {
        SpellMoteEffect core = new SpellMoteEffect(hot(effect.primaryColor()), effect.secondaryColor(), 0.9F, 0.95F, 14);
        SpellMoteEffect halo = new SpellMoteEffect(effect.primaryColor(), effect.secondaryColor(), 2.6F, 0.35F, 9);
        int steps = count(5);
        for (int step = 0; step < steps; step++) {
            double climbed = (age + (double) step / steps) / climbTicks;
            double angle = climbed * TAU * HELIX_TURNS;
            double radius = effect.intensity() * (1.0 - 0.35 * climbed);
            for (int strand = 0; strand < 2; strand++) {
                double strandAngle = angle + strand * Math.PI;
                Vec3d pos = effect.origin().add(
                        Math.cos(strandAngle) * radius, climbed * HELIX_HEIGHT, Math.sin(strandAngle) * radius);
                spawn(world, core, pos, new Vec3d(0.0, 0.012, 0.0));
                if (step % 2 == 0) {
                    spawn(world, halo, pos, Vec3d.ZERO);
                }
            }
        }
    }

    /** Lightning from each caster to the knot, each half in that caster's own colour. */
    private static void clash(ClientWorld world, SpellVfxPayload effect) {
        Vec3d path = effect.target().subtract(effect.origin());
        if (path.length() < 0.1) {
            return;
        }
        Random random = world.random;
        float intensity = effect.intensity();
        Vec3d knot = effect.origin().add(path.multiply(effect.balance()));
        Plane around = Plane.facing(path);
        lightning(world, effect.origin(), knot, around, effect.primaryColor(), intensity);
        lightning(world, effect.target(), knot, around, effect.secondaryColor(), intensity);

        for (int i = 0; i < count(4); i++) {
            int color = i % 2 == 0 ? effect.primaryColor() : effect.secondaryColor();
            float size = intensity * (2.5F + 3.0F * random.nextFloat());
            spawn(world, new SpellMoteEffect(WHITE, color, size, 0.45F, 3),
                    knot.add(randomDirection(random).multiply(0.22 * intensity)), Vec3d.ZERO);
        }
        for (int i = 0; i < count(9.0 * intensity); i++) {
            int color = i % 2 == 0 ? effect.primaryColor() : effect.secondaryColor();
            SpellMoteEffect spark = new SpellMoteEffect(WHITE, color, 0.8F, 1.0F, 12);
            spawn(world, spark, knot, randomDirection(random).multiply(0.12 + 0.3 * random.nextDouble()));
        }
    }

    /** A jagged line that is redrawn at random every tick, which is what makes it crackle. */
    private static void lightning(ClientWorld world, Vec3d from, Vec3d to, Plane around, int color, float intensity) {
        Random random = world.random;
        SpellMoteEffect core = new SpellMoteEffect(hot(color), color, 0.8F * intensity, 1.0F, 2);
        SpellMoteEffect halo = new SpellMoteEffect(color, color, 2.6F * intensity, 0.3F, 4);
        int joints = Math.max(2, MathHelper.ceil(from.distanceTo(to) / 0.9));
        Vec3d previous = from;
        for (int joint = 1; joint <= joints; joint++) {
            Vec3d next = from.lerp(to, (double) joint / joints);
            if (joint < joints) {
                next = next.add(around.at(random.nextDouble() * TAU, 0.12 + 0.28 * random.nextDouble()));
            }
            line(world, previous, next, 0.08, core);
            line(world, previous, next, 0.4, halo);
            previous = next;
        }
    }

    private static void line(ClientWorld world, Vec3d from, Vec3d to, double spacing, SpellMoteEffect mote) {
        int points = count(from.distanceTo(to) / spacing);
        for (int i = 0; i < points; i++) {
            spawn(world, mote, from.lerp(to, (double) i / points), Vec3d.ZERO);
        }
    }

    private static void circle(ClientWorld world, Vec3d center, Plane plane, double radius, double turn, SpellMoteEffect mote) {
        int points = count(Math.max(12.0, radius * TAU / 0.08));
        for (int i = 0; i < points; i++) {
            spawn(world, mote, center.add(plane.at(TAU * i / points + turn, radius)), Vec3d.ZERO);
        }
    }

    /** Applies the player's particle density setting. */
    private static int count(double fullCount) {
        return WizardingCraft.config().spellParticleDensity().scale(MathHelper.ceil(fullCount));
    }

    /** The colour as it looks at its brightest: nearly white, with a hint of the original. */
    private static int hot(int color) {
        return mix(color, WHITE, 0.7F);
    }

    private static int mix(int from, int to, float amount) {
        return ColorHelper.Argb.lerp(amount, from, to);
    }

    private static Vec3d randomDirection(Random random) {
        Vec3d direction = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian());
        return direction.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 1.0, 0.0) : direction.normalize();
    }

    /** Spawned even at a distance, since duels and matches are watched from far away. */
    private static void spawn(ClientWorld world, SpellMoteEffect mote, Vec3d pos, Vec3d velocity) {
        world.addParticle(mote, true, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
    }

    /** Two unit vectors at right angles to a direction, for drawing circles that face along it. */
    private record Plane(Vec3d right, Vec3d up) {
        private static Plane facing(Vec3d direction) {
            Vec3d forward = direction.normalize();
            Vec3d reference = Math.abs(forward.y) > 0.95 ? new Vec3d(1.0, 0.0, 0.0) : new Vec3d(0.0, 1.0, 0.0);
            Vec3d right = forward.crossProduct(reference).normalize();
            return new Plane(right, right.crossProduct(forward));
        }

        private Vec3d at(double angle, double radius) {
            return right.multiply(Math.cos(angle) * radius).add(up.multiply(Math.sin(angle) * radius));
        }
    }
}
