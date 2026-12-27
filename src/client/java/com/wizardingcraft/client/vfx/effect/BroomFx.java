package com.wizardingcraft.client.vfx.effect;

import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.client.input.BroomControls;
import com.wizardingcraft.client.sound.WindSound;
import com.wizardingcraft.client.vfx.TransientLights;
import com.wizardingcraft.client.vfx.engine.Basis;
import com.wizardingcraft.client.vfx.engine.Blend;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.Fx;
import com.wizardingcraft.client.vfx.engine.FxCanvas;
import com.wizardingcraft.client.vfx.engine.FxParticle.Look;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.client.vfx.engine.FxTexture;
import com.wizardingcraft.client.vfx.engine.Shape;
import com.wizardingcraft.client.vfx.engine.Taper;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/** What a broom leaves in the air: ribbons of wind, glitter and loose straw, a comet's tail, and spray over water. */
public final class BroomFx extends Fx {
    private static final int POINTS = 15;
    /** The ends of its tail, in blocks from the middle of the stick. */
    private static final double TAIL_SIDE = 0.26;
    private static final double TAIL_BACK = -1.36;
    private static final int WIND = 0xEAF6FF;
    private static final int STRAW = 0xE2BD4A;
    private static final int GOLD = 0xFFD46A;
    private static final int EMBER = 0xFF7A1E;
    private static final int PALE_GOLD = 0xFFF3C4;
    private static final int FOAM = 0xD9F2FF;
    private static final int WATER = 0x7CC6F2;
    private static final int RING_TICKS = 10;
    private static final double SKIMS_BELOW = 1.9;
    private static final double SKIMS_FROM = 0.32;
    private static final double WHOOSH_WITHIN = 7.0;

    /** Where both ends of its tail were on each of the last few ticks. */
    private record Tail(Vec3d left, Vec3d right, Vec3d middle) {
    }

    private final BroomEntity broom;
    private final Deque<Tail> path = new ArrayDeque<>();
    private WindSound[] winds;
    private @Nullable SpeedLinesFx lines;
    private float wind;
    private float previousWind;
    private float fire;
    private float previousFire;
    private boolean boosted;
    private int sinceBoost = RING_TICKS;
    private Vec3d ringSpot = Vec3d.ZERO;
    private Vec3d ringWay = Vec3d.ZERO;
    private double distance = Double.MAX_VALUE;
    private boolean comesCloser;

    public BroomFx(BroomEntity broom) {
        this.broom = broom;
    }

    @Override
    protected boolean tick(ClientWorld world) {
        if (broom.isRemoved()) {
            return false;
        }
        double speed = broom.speedShare();
        boolean boosts = broom.isBoosting();
        previousWind = wind;
        previousFire = fire;
        wind += ((boosts ? 1.0F : 0.55F * Ease.smooth(0.55F, 1.0F, (float) speed)) - wind) * 0.2F;
        fire += ((boosts && broom.kind() == BroomKind.PEREGRINE ? 1.0F : 0.0F) - fire) * 0.18F;
        path.addLast(tailAt(1.0F));
        while (path.size() > POINTS) {
            path.removeFirst();
        }
        sinceBoost++;
        if (boosts && !boosted) {
            startBoost(world);
        }
        boosted = boosts;
        if ((lines == null || !lines.isAlive()) && BroomControls.broomOf(MinecraftClient.getInstance()) == broom) {
            lines = new SpeedLinesFx(broom);
            FxStage.play(lines);
        }
        blow(speed);
        whoosh(world, speed);
        shed(world, speed);
        skim(world);
        return true;
    }

    private Tail tailAt(float tickDelta) {
        return new Tail(pointOf(broom, tickDelta, -TAIL_SIDE, 0.0, TAIL_BACK), pointOf(broom, tickDelta, TAIL_SIDE, 0.0, TAIL_BACK),
                pointOf(broom, tickDelta, 0.0, 0.0, TAIL_BACK));
    }

    /** A point of a broom as it is drawn: blocks to its right, above its stick, and ahead of its middle. */
    static Vec3d pointOf(BroomEntity broom, float tickDelta, double right, double up, double ahead) {
        float yaw = broom.yaw(tickDelta);
        Vec3d heading = Vec3d.fromPolar(broom.pitch(tickDelta), yaw);
        Vec3d side = Vec3d.fromPolar(0.0F, yaw + 90.0F);
        Vec3d top = side.crossProduct(heading);
        float roll = broom.roll(tickDelta) * MathHelper.RADIANS_PER_DEGREE;
        double cos = MathHelper.cos(roll);
        double sin = MathHelper.sin(roll);
        Vec3d leaningSide = side.multiply(cos).subtract(top.multiply(sin));
        Vec3d leaningTop = top.multiply(cos).add(side.multiply(sin));
        return broom.getLerpedPos(tickDelta).add(0.0, BroomEntity.SHAFT_HEIGHT + broom.bob(tickDelta), 0.0)
                .add(leaningSide.multiply(right)).add(leaningTop.multiply(up)).add(heading.multiply(ahead));
    }

    private void startBoost(ClientWorld world) {
        sinceBoost = 0;
        ringSpot = pointOf(broom, 0.0F, 0.0, 0.0, TAIL_BACK);
        ringWay = Vec3d.fromPolar(broom.getPitch(), broom.getYaw());
        play(world, SoundEvents.ITEM_TRIDENT_RIPTIDE_1.value(), 0.5F, 1.35F);
        play(world, SoundEvents.ENTITY_BREEZE_JUMP, 0.8F, 1.1F);
        if (broom.kind() == BroomKind.PEREGRINE) {
            play(world, SoundEvents.ENTITY_BLAZE_SHOOT, 0.4F, 1.5F);
            play(world, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 0.6F, 1.2F);
        }
        Look straw = Look.of(Shape.CHIP, Blend.BODY).colors(STRAW, STRAW).size(0.07, 0.05).gravity(0.02F).drag(0.93F).life(18, 34).spin(0.3F).lit();
        for (int i = FxStage.count(8.0); i > 0; i--) {
            straw.spawn(ringSpot, ringWay.multiply(-0.12).add(FxStage.randomDirection().multiply(0.12)));
        }
    }

    private void play(ClientWorld world, SoundEvent sound, float volume, float pitch) {
        world.playSound(broom.getX(), broom.getY() + 1.0, broom.getZ(), sound, SoundCategory.PLAYERS, volume, pitch * (0.96F + 0.08F * FxStage.random().nextFloat()), false);
    }

    /** Starts the sound of the wind again whenever it has died down before. */
    private void blow(double speed) {
        if (speed > 0.06 && (winds == null || winds[0].isDone())) {
            winds = WindSound.around(broom);
            for (WindSound layer : winds) {
                MinecraftClient.getInstance().getSoundManager().play(layer);
            }
        }
    }

    /** Somebody else's broom is loudest as it goes by. */
    private void whoosh(ClientWorld world, double speed) {
        MinecraftClient client = MinecraftClient.getInstance();
        double now = client.gameRenderer.getCamera().getPos().distanceTo(broom.getPos());
        if (comesCloser && now > distance && distance < WHOOSH_WITHIN && speed > 0.4 && BroomControls.broomOf(client) != broom) {
            play(world, SoundEvents.ENTITY_PHANTOM_SWOOP, 0.7F, 1.25F);
        }
        comesCloser = now < distance;
        distance = now;
    }

    /** Glitter from the tail, and sparks and light from a Peregrine that burns through the sky. */
    private void shed(ClientWorld world, double speed) {
        Random random = FxStage.random();
        // It is still being drawn on its way through this tick, so everything starts from where it was a tick ago.
        Vec3d along = broom.getVelocity();
        Vec3d tail = pointOf(broom, 1.0F, 0.0, 0.0, TAIL_BACK + 0.2).subtract(along);
        int[] colors = switch (broom.kind()) {
            case SANDPIPER -> new int[] {0xDDFBF2, 0x4AE3CC};
            case STORMPETREL -> new int[] {0xEAF6FF, 0x5AA8F0};
            case PEREGRINE -> new int[] {PALE_GOLD, 0xFFB52E};
        };
        double glitter = broom.hasPassengers() || broom.isOnErrand() ? 0.12 + 0.75 * Math.min(1.0, speed) : 0.05;
        if (random.nextDouble() < glitter) {
            Look.of(Shape.SPARKLE, Blend.GLOW).colors(colors[0], colors[1]).size(0.13, 0.02).gravity(0.003F).drag(0.9F).life(14, 30).twinkles()
                    .spawn(tail.add(FxStage.randomDirection().multiply(0.2)).subtract(along.multiply(random.nextDouble())), along.multiply(0.12).add(FxStage.randomDirection().multiply(0.02)));
        }
        if (fire < 0.3F) {
            return;
        }
        Look ember = Look.spark(PALE_GOLD, EMBER).size(0.06, 0.02).gravity(0.012F).drag(0.95F).life(14, 30);
        Look star = Look.of(Shape.STAR, Blend.GLOW).colors(PALE_GOLD, 0xFF9A2E).size(0.17, 0.03).gravity(0.006F).drag(0.93F).life(16, 32).twinkles().spin(0.15F);
        for (int i = FxStage.count(5.0); i > 0; i--) {
            (i % 3 == 0 ? star : ember).spawn(tail.subtract(along.multiply(random.nextDouble())).add(FxStage.randomDirection().multiply(0.16)),
                    along.multiply(0.3).add(FxStage.randomDirection().multiply(0.09)));
        }
        if (age % 4 == 0 && distance < 48.0) {
            TransientLights.start(world, tail, 0.75F, 9);
        }
    }

    /** Close above water it throws up spray, and close above the ground it stirs up dust. */
    private void skim(ClientWorld world) {
        Vec3d velocity = broom.getVelocity();
        double speed = velocity.horizontalLength();
        if (speed < SKIMS_FROM || distance > 64.0) {
            return;
        }
        BlockPos.Mutable below = new BlockPos.Mutable();
        for (double depth = 0.0; depth <= SKIMS_BELOW; depth++) {
            below.set(broom.getX(), broom.getY() - depth, broom.getZ());
            if (world.getFluidState(below).isIn(FluidTags.WATER)) {
                spray(below.getY() + 0.92, velocity, speed);
                return;
            }
            BlockState ground = world.getBlockState(below);
            if (ground.isSolidBlock(world, below)) {
                if (age % 2 == 0) {
                    int color = Ease.mix(ground.getMapColor(world, below).color, 0xD8D2C4, 0.45F);
                    Look.smoke(color).size(0.22, 0.85).alpha(0.3F).life(14, 26)
                            .spawn(new Vec3d(broom.getX(), below.getY() + 1.1, broom.getZ()).add(velocity.multiply(-1.0 - FxStage.random().nextDouble())), velocity.multiply(0.12).add(0.0, 0.03, 0.0));
                }
                return;
            }
        }
    }

    private void spray(double surface, Vec3d velocity, double speed) {
        Random random = FxStage.random();
        Vec3d way = new Vec3d(velocity.x, 0.0, velocity.z).normalize();
        Vec3d side = new Vec3d(-way.z, 0.0, way.x);
        Look drop = Look.of(Shape.DROPLET, Blend.BODY).colors(0xFFFFFF, WATER).size(0.09, 0.05).gravity(0.045F).drag(0.96F).life(12, 24).alpha(0.9F).upright().lit();
        Look mist = Look.smoke(FOAM).size(0.18, 0.8).alpha(0.4F).life(10, 20);
        for (int i = FxStage.count(7.0 * Math.min(1.5, speed)); i > 0; i--) {
            int to = random.nextBoolean() ? 1 : -1;
            Vec3d from = new Vec3d(broom.getX(), surface, broom.getZ()).add(velocity.multiply(-1.0 - random.nextDouble())).add(side.multiply(to * 0.25));
            Vec3d push = side.multiply(to * (0.05 + 0.1 * random.nextDouble())).add(way.multiply(speed * 0.35)).add(0.0, 0.12 + 0.16 * random.nextDouble(), 0.0);
            (i % 3 == 0 ? mist : drop).spawn(from, i % 3 == 0 ? push.multiply(0.5) : push);
        }
    }

    @Override
    protected void draw(FxCanvas canvas) {
        if (path.size() < 3) {
            return;
        }
        float tickDelta = canvas.tickDelta();
        float strength = MathHelper.lerp(tickDelta, previousWind, wind);
        float heat = MathHelper.lerp(tickDelta, previousFire, fire);
        if (sinceBoost < RING_TICKS) {
            float t = Ease.clamp((sinceBoost + tickDelta) / RING_TICKS);
            int color = broom.kind() == BroomKind.PEREGRINE ? GOLD : WIND;
            canvas.hoop(Blend.GLOW, ringSpot, Basis.facing(ringWay), 0.3 + 2.0 * Ease.out(t), 0.5, color, (1.0F - t) * 0.9F);
        }
        if (strength < 0.03F && heat < 0.03F) {
            return;
        }
        Tail now = tailAt(tickDelta);
        Tail[] past = path.toArray(Tail[]::new);
        Vec3d[] left = new Vec3d[past.length];
        Vec3d[] right = new Vec3d[past.length];
        Vec3d[] middle = new Vec3d[past.length];
        for (int i = 0; i < past.length; i++) {
            // The newest point is where the tail is drawn right now.
            Tail tail = i == past.length - 1 ? now : past[i];
            left[i] = tail.left;
            right[i] = tail.right;
            middle[i] = tail.middle;
        }
        for (Vec3d[] line : new Vec3d[][] {left, right}) {
            canvas.ribbon(FxTexture.PLAIN, Blend.BODY, line, 0.035, Taper.TAIL, WIND, 0xFFFFFF, strength * 0.5F, 0.0, 1.0);
            canvas.ribbon(FxTexture.PLAIN, Blend.GLOW, line, 0.035, Taper.TAIL, WIND, 0xFFFFFF, strength * 0.2F, 0.0, 1.0);
        }
        if (heat > 0.03F) {
            float flicker = Ease.flicker(age + tickDelta, broom.getId());
            double scroll = -(age + tickDelta) * 0.12;
            // Painted first and lit second: light alone would turn white against a bright sky.
            canvas.ribbon(FxTexture.WISP, Blend.BODY, middle, 0.46, Taper.TAIL, EMBER, 0xFFB42E, heat * 0.9F, scroll, 2.6);
            canvas.ribbon(FxTexture.PLAIN, Blend.BODY, middle, 0.12, Taper.TAIL, 0xFFA21E, 0xFFE27A, heat * 0.9F, 0.0, 1.0);
            canvas.ribbon(FxTexture.WISP, Blend.GLOW, middle, 0.6, Taper.TAIL, 0xFF3A08, 0xFF7A10, heat * 0.5F, scroll * 0.7, 3.4);
            canvas.sprite(FxTexture.GLOW, Blend.GLOW, now.middle, 0.85 * flicker, 0.0, 0xFF8A1E, heat * 0.6F);
            canvas.sprite(FxTexture.FLARE, Blend.GLOW, now.middle, 0.6 * flicker, (age + tickDelta) * 0.03, 0xFFC45A, heat * 0.55F);
        }
    }
}
