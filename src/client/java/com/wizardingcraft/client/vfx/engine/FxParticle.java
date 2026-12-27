package com.wizardingcraft.client.vfx.engine;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.LightType;

/** One loose speck, puff or spark. Made through a {@link Look}, which describes a whole kind of them. */
public final class FxParticle {
    private static final float DARKEST = 0.16F;

    private final Look look;
    private final int life;
    private final double angle;
    private final double spin;
    private final float scale;
    private final float brightness;
    private Vec3d previous;
    private Vec3d pos;
    private Vec3d velocity;
    private int age;

    private FxParticle(Look look, Vec3d pos, Vec3d velocity, float brightness) {
        Random random = FxStage.random();
        this.look = look;
        this.pos = pos;
        this.previous = pos;
        this.velocity = velocity;
        this.life = MathHelper.nextBetween(random, look.minLife, look.maxLife);
        this.angle = look.upright ? 0.0 : random.nextDouble() * Math.PI * 2.0;
        this.spin = look.spin * (random.nextDouble() * 2.0 - 1.0);
        this.scale = 0.75F + 0.5F * random.nextFloat();
        this.brightness = brightness;
    }

    boolean tick() {
        previous = pos;
        velocity = velocity.multiply(look.drag).add(0.0, -look.gravity, 0.0);
        if (look.swirl > 0.0F) {
            Random random = FxStage.random();
            velocity = velocity.add((random.nextDouble() - 0.5) * look.swirl, (random.nextDouble() - 0.5) * look.swirl,
                    (random.nextDouble() - 0.5) * look.swirl);
        }
        Vec3d next = pos.add(velocity);
        if (look.bounces && velocity.y < 0.0 && isInsideGround(next)) {
            velocity = new Vec3d(velocity.x * 0.7, velocity.y * -0.45, velocity.z * 0.7);
            next = pos.add(velocity);
        }
        pos = next;
        return ++age < life;
    }

    private static boolean isInsideGround(Vec3d point) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) {
            return false;
        }
        BlockPos block = BlockPos.ofFloored(point);
        VoxelShape shape = world.getBlockState(block).getCollisionShape(world, block);
        return !shape.isEmpty() && point.y < block.getY() + shape.getMax(Direction.Axis.Y);
    }

    void draw(FxCanvas canvas) {
        float t = MathHelper.clamp((age + canvas.tickDelta()) / life, 0.0F, 1.0F);
        Vec3d at = previous.lerp(pos, canvas.tickDelta());
        double size = scale * MathHelper.lerp(look.easeSize ? 1.0F - (1.0F - t) * (1.0F - t) : t, look.startSize, look.endSize);
        float alpha = look.alpha * Math.min(1.0F, t / look.fadeIn) * (look.lingers ? 1.0F - t * t * t : (1.0F - t) * (1.0F + t));
        if (look.twinkles) {
            alpha *= 0.55F + 0.45F * MathHelper.sin((age + canvas.tickDelta()) * 1.3F + (float) angle * 5.0F);
        }
        int rgb = shade(ColorHelper.Argb.lerp(t, look.startRgb, look.endRgb));

        if (look.stretch > 0.0F) {
            double length = Math.max(size * 1.5, velocity.length() * look.stretch);
            Vec3d along = velocity.lengthSquared() < 1.0E-9 ? new Vec3d(0.0, 1.0E-3, 0.0) : velocity.normalize();
            canvas.streak(look.texture, look.blend, at.subtract(along.multiply(length)), at, size, rgb, alpha);
            return;
        }
        double turn = angle + spin * (age + canvas.tickDelta());
        if (look.frame >= 0) {
            canvas.sprite(look.texture, look.blend, look.frame, at, size, turn, rgb, alpha);
            return;
        }
        // Clouds are round, but they are drawn flat. Bringing them forward by about their own depth
        // stops the ground from cutting a straight line through them.
        Vec3d toEye = canvas.eye().subtract(at);
        double distance = toEye.length();
        double pull = Math.min(size * 0.8, distance * 0.4);
        at = at.add(toEye.multiply(pull / Math.max(distance, 1.0E-4)));
        size *= 1.0 - pull / Math.max(distance, 1.0E-4);
        // Two neighbouring frames are mixed, so sixteen drawings play back as smooth motion.
        float frame = t * (look.texture.frames() - 1);
        int first = (int) frame;
        float into = frame - first;
        canvas.sprite(look.texture, look.blend, first, at, size, turn, rgb, alpha * (1.0F - into));
        canvas.sprite(look.texture, look.blend, Math.min(first + 1, look.texture.frames() - 1), at, size, turn, rgb, alpha * into);
    }

    private int shade(int rgb) {
        return brightness >= 1.0F ? rgb : ColorHelper.Argb.getArgb(0,
                (int) (ColorHelper.Argb.getRed(rgb) * brightness),
                (int) (ColorHelper.Argb.getGreen(rgb) * brightness),
                (int) (ColorHelper.Argb.getBlue(rgb) * brightness));
    }

    /** How bright an unlit surface looks at a spot, from 0 to 1. */
    private static float brightnessAt(Vec3d pos) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null) {
            return 1.0F;
        }
        BlockPos block = BlockPos.ofFloored(pos);
        float sky = world.getLightLevel(LightType.SKY, block) / 15.0F * world.getSkyBrightness(1.0F);
        float lamps = world.getLightLevel(LightType.BLOCK, block) / 15.0F;
        return MathHelper.lerp(Math.max(sky, lamps), DARKEST, 1.0F);
    }

    /** A kind of particle. Build one, then spawn as many as needed from it. */
    public static final class Look {
        private final FxTexture texture;
        private final Blend blend;
        private int frame = -1;
        private int minLife = 10;
        private int maxLife = 20;
        private float startSize = 0.1F;
        private float endSize;
        private int startRgb = 0xFFFFFF;
        private int endRgb = 0xFFFFFF;
        private float alpha = 1.0F;
        private float fadeIn = 0.08F;
        private float gravity;
        private float drag = 0.92F;
        private float stretch;
        private float spin = 0.05F;
        private float swirl;
        private boolean bounces;
        private boolean lit;
        private boolean lingers;
        private boolean twinkles;
        private boolean upright;
        private boolean easeSize;

        public Look(FxTexture texture, Blend blend) {
            this.texture = texture;
            this.blend = blend;
            if (texture.frames() == 1) {
                this.frame = 0;
            }
        }

        /** A single picture from the shapes sheet. */
        public static Look of(Shape shape, Blend blend) {
            Look look = new Look(FxTexture.SHAPES, blend);
            look.frame = shape.ordinal();
            return look;
        }

        /** A hot fleck that stretches along the way it flies. */
        public static Look spark(int startRgb, int endRgb) {
            return new Look(FxTexture.SPARK, Blend.GLOW).colors(startRgb, endRgb).size(0.07F, 0.02F).stretch(2.6F)
                    .gravity(0.035F).drag(0.93F).life(10, 22).bounces();
        }

        /** A puff of smoke, mist or dust that takes on the light around it. */
        public static Look smoke(int rgb) {
            Look look = new Look(FxTexture.SMOKE, Blend.BODY).colors(rgb, rgb).size(0.35F, 1.0F).drag(0.9F).life(22, 38);
            look.lit = true;
            look.easeSize = true;
            look.gravity = -0.0015F;
            look.spin = 0.02F;
            return look;
        }

        public Look life(int min, int max) {
            this.minLife = min;
            this.maxLife = max;
            return this;
        }

        /** Half-sizes in blocks, at the start and end of life. */
        public Look size(double start, double end) {
            this.startSize = (float) start;
            this.endSize = (float) end;
            return this;
        }

        public Look colors(int start, int end) {
            this.startRgb = start;
            this.endRgb = end;
            return this;
        }

        public Look alpha(float alpha) {
            this.alpha = alpha;
            return this;
        }

        /** Share of its life spent appearing. */
        public Look fadeIn(float share) {
            this.fadeIn = share;
            return this;
        }

        /** Blocks per tick gained downward each tick. Negative rises. */
        public Look gravity(float gravity) {
            this.gravity = gravity;
            return this;
        }

        /** Share of its speed kept each tick. */
        public Look drag(float drag) {
            this.drag = drag;
            return this;
        }

        /** Draws it as a streak this many ticks of travel long. */
        public Look stretch(float ticks) {
            this.stretch = ticks;
            return this;
        }

        public Look spin(float radiansPerTick) {
            this.spin = radiansPerTick;
            return this;
        }

        /** Wanders at random, by up to this much each tick. */
        public Look swirl(float amount) {
            this.swirl = amount;
            return this;
        }

        /** Bounces off the ground instead of falling through it. */
        public Look bounces() {
            this.bounces = true;
            return this;
        }

        /** Darkens with its surroundings instead of glowing. */
        public Look lit() {
            this.lit = true;
            return this;
        }

        public Look lingers() {
            this.lingers = true;
            return this;
        }

        public Look twinkles() {
            this.twinkles = true;
            return this;
        }

        public Look upright() {
            this.upright = true;
            return this;
        }

        public void spawn(Vec3d pos, Vec3d velocity) {
            FxStage.add(new FxParticle(this, pos, velocity, lit ? brightnessAt(pos) : 1.0F));
        }
    }
}
