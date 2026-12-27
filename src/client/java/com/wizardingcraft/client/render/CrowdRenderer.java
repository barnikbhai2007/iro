package com.wizardingcraft.client.render;

import com.wizardingcraft.client.render.mesh.Mesh;
import com.wizardingcraft.client.render.mesh.Meshes;
import com.wizardingcraft.client.state.BallWatch;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.galeball.GaleballField;
import com.wizardingcraft.galeball.Gate;
import com.wizardingcraft.galeball.ai.Steering;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.CrowdPayload;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GraphicsMode;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The spectators of a Galeball match. They are not entities: only drawn, in the colours of the House whose stand they
 * sit in, so that a full house costs the server nothing.
 */
public final class CrowdRenderer {
    private static final String SHAPE = "spectator";
    private static final double SEAT_HEIGHT = 9.0 / 16.0;
    private static final float TAKEN = 0.78F;
    private static final float TAKEN_WHEN_FAST = 0.42F;
    private static final double FARTHEST = 150.0;
    /** Beyond this nobody can make out a face or a scarf. */
    private static final double DETAILED = 30.0;
    /** The crowd goes home if the server has not mentioned it for this long. */
    private static final int SILENCE = 60;
    /** They do not all come and go at the same moment. */
    private static final float ARRIVING = 26.0F;
    private static final float SETTLING = 8.0F;
    private static final int LIGHT_EVERY = 20;

    private static final int[] SKIN = {0xF6D3B3, 0xE8B58C, 0xC98B5E, 0x9A6240, 0x6B4129};
    private static final int[] HAIR = {0x3A2618, 0x6E4524, 0xC98A3A, 0xE8C36A, 0xA83C1E, 0x2A2A33, 0xD9D4CC};

    /** One spectator and everything about them that never changes. */
    private static final class Fan {
        private final Vec3d seat;
        private final BlockPos block;
        private final float seed;
        private final int robe;
        private final int skin;
        private final int hair;
        private final boolean wearsHat;
        private final boolean hasFlag;
        private int light;

        private Fan(Vec3d seat, House house, Random random) {
            this.seat = seat;
            this.block = BlockPos.ofFloored(seat.add(0.0, 0.6, 0.0));
            this.seed = random.nextFloat();
            this.robe = Ease.mix(house.baseColor(), random.nextBoolean() ? house.shadowColor() : house.lightColor(), 0.35F * random.nextFloat());
            this.skin = SKIN[random.nextInt(SKIN.length)];
            this.hair = HAIR[random.nextInt(HAIR.length)];
            this.wearsHat = random.nextInt(5) < 2;
            this.hasFlag = random.nextInt(4) == 0;
        }
    }

    private static final Map<House, List<Fan>> STANDS = new EnumMap<>(House.class);
    private static final Map<House, Box> BOUNDS = new EnumMap<>(House.class);
    /** For how many more ticks each House cheers. */
    private static final Map<House, Integer> CHEERS = new EnumMap<>(House.class);
    private static @Nullable GaleballField field;
    private static List<Gate> gates = List.of();
    private static House home = House.KILN;
    private static House away = House.TIDE;
    private static int age;
    private static int silence;
    private static int leaving;

    private CrowdRenderer() {
    }

    public static void accept(CrowdPayload payload) {
        if (payload.leaving()) {
            if (payload.field().equals(field) && leaving == 0) {
                leaving = 1;
            }
            return;
        }
        if (!payload.field().equals(field) || leaving > 0) {
            fill(payload.field());
        }
        home = payload.home();
        away = payload.away();
        silence = 0;
        payload.cheering().ifPresent(house -> CHEERS.merge(house, payload.ticks(), Math::max));
    }

    /** Lets people into the stands. The same field always has the same regulars. */
    private static void fill(GaleballField next) {
        reset();
        field = next;
        gates = next.gates();
        boolean isFast = MinecraftClient.getInstance().options.getGraphicsMode().getValue() == GraphicsMode.FAST;
        float taken = isFast ? TAKEN_WHEN_FAST : TAKEN;
        Random random = Random.create(next.center().asLong());
        for (House house : House.values()) {
            List<Fan> fans = new ArrayList<>();
            for (int row = 0; row < GaleballField.BENCH_ROWS; row++) {
                for (int aside = GaleballField.BENCH_FROM; aside <= GaleballField.BENCH_TO; aside++) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vec3d seat = next.inStand(house, side * (aside + (random.nextDouble() - 0.5) * 0.2), GaleballField.FIRST_BENCH_HEIGHT + row + SEAT_HEIGHT,
                                GaleballField.FIRST_BENCH_BACK + 2.0 * row);
                        Fan fan = new Fan(seat, house, random);
                        if (random.nextFloat() < taken) {
                            fans.add(fan);
                        }
                    }
                }
            }
            STANDS.put(house, fans);
            Vec3d front = next.inStand(house, -9.0, GaleballField.FIRST_BENCH_HEIGHT, 0.0);
            Vec3d back = next.inStand(house, 9.0, GaleballField.FIRST_BENCH_HEIGHT + 7.0, 10.0);
            BOUNDS.put(house, new Box(front, back));
        }
    }

    /** The gates of the field where a match goes on, if there is one around. */
    public static List<Gate> gates() {
        return gates;
    }

    public static void tick(ClientWorld world) {
        if (field == null) {
            return;
        }
        age++;
        CHEERS.replaceAll((house, ticks) -> Math.max(0, ticks - 1));
        if (leaving > 0 && ++leaving > ARRIVING + SETTLING) {
            reset();
            return;
        }
        if (++silence > SILENCE && leaving == 0) {
            leaving = 1;
        }
        int turn = 0;
        for (List<Fan> fans : STANDS.values()) {
            for (Fan fan : fans) {
                if (age == 1 || (age + turn++) % LIGHT_EVERY == 0) {
                    fan.light = WorldRenderer.getLightmapCoordinates(world, fan.block);
                }
            }
        }
    }

    public static void reset() {
        STANDS.clear();
        BOUNDS.clear();
        CHEERS.clear();
        field = null;
        gates = List.of();
        age = 0;
        silence = 0;
        leaving = 0;
    }

    public static void render(WorldRenderContext context) {
        MatrixStack matrices = context.matrixStack();
        VertexConsumerProvider layers = context.consumers();
        if (field == null || matrices == null || layers == null) {
            return;
        }
        float tickDelta = context.tickCounter().getTickDelta(false);
        Vec3d eye = context.camera().getPos();
        Vec3d ball = BallWatch.placeOfCinder(tickDelta).orElseGet(() -> field.at(0.0, 9.0, 0.0));
        STANDS.forEach((house, fans) -> {
            Box bounds = BOUNDS.get(house);
            if (bounds.squaredMagnitude(eye) > FARTHEST * FARTHEST || context.frustum() != null && !context.frustum().isVisible(bounds)) {
                return;
            }
            float yaw = Steering.yawOf(field.inStand(house, 0.0, 0.0, 0.0).subtract(field.inStand(house, 0.0, 0.0, 1.0)));
            for (Fan fan : fans) {
                draw(fan, house, yaw, ball, eye, tickDelta, matrices, layers);
            }
        });
    }

    private static void draw(Fan fan, House house, float yaw, Vec3d ball, Vec3d eye, float tickDelta, MatrixStack matrices, VertexConsumerProvider layers) {
        float time = age + tickDelta;
        float size = Ease.outBack((time - fan.seed * ARRIVING) / SETTLING);
        if (leaving > 0) {
            size *= 1.0F - Ease.clamp((leaving + tickDelta - fan.seed * ARRIVING) / SETTLING);
        }
        if (size <= 0.01F) {
            return;
        }
        float joy = joyOf(fan, house, tickDelta);
        float beat = time * (0.38F + 0.1F * fan.seed) + fan.seed * 40.0F;
        double jump = joy * 0.42 * Math.abs(MathHelper.sin(beat));
        boolean isClose = fan.seat.squaredDistanceTo(eye) < DETAILED * DETAILED;

        Mesh mesh = Meshes.get(SHAPE).rest();
        dress(mesh, fan, house, isClose || joy > 0.05F, isClose);
        look(mesh, fan, yaw, ball, joy, beat);
        wave(mesh, fan, joy, beat, time);

        matrices.push();
        matrices.translate(fan.seat.x - eye.x, fan.seat.y + jump - eye.y, fan.seat.z - eye.z);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F - yaw));
        matrices.scale(size, size, size);
        mesh.draw(matrices, layers, fan.light, OverlayTexture.DEFAULT_UV, 0xFFFFFFFF);
        matrices.pop();
    }

    /** How much there is to cheer about, from 0 to 1. Those whose own House does not play pick a side for the day. */
    private static float joyOf(Fan fan, House house, float tickDelta) {
        boolean plays = house == home || house == away;
        House roots = plays ? house : fan.seed < 0.5F ? home : away;
        float left = CHEERS.getOrDefault(roots, 0) - tickDelta;
        return left <= 0.0F ? 0.0F : Ease.smooth(0.0F, 14.0F, left - fan.seed * 8.0F) * (plays ? 1.0F : 0.6F);
    }

    private static void dress(Mesh mesh, Fan fan, House house, boolean hasArms, boolean isClose) {
        int robe = 0xFF000000 | fan.robe;
        int trim = 0xFF000000 | house.trimColor();
        mesh.part("robe").tint = robe;
        mesh.part("scarf").tint = over(trim, robe);
        mesh.part("head").tint = 0xFF000000 | fan.skin;
        mesh.part("hair").tint = over(0xFF000000 | fan.hair, 0xFF000000 | fan.skin);
        mesh.part("hair").visible = !fan.wearsHat;
        mesh.part("hat").tint = over(robe, 0xFF000000 | fan.skin);
        mesh.part("hat").visible = fan.wearsHat;
        mesh.part("band").tint = over(trim, robe);
        mesh.part("band").visible = isClose;
        mesh.part("eyes").tint = over(0xFF2A2430, 0xFF000000 | fan.skin);
        mesh.part("eyes").visible = isClose;
        mesh.part("left_arm").visible = hasArms;
        mesh.part("right_arm").visible = hasArms || fan.hasFlag;
        mesh.part("flag").visible = fan.hasFlag;
        mesh.part("cloth").tint = over(fan.seed < 0.5F ? trim : 0xFF000000 | house.lightColor(), robe);
    }

    /** Parts are multiplied with the colour of what they hang on, so theirs is divided by it first. */
    private static int over(int wanted, int under) {
        int mixed = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            mixed = mixed << 8 | Math.min(255, (wanted >> shift & 0xFF) * 255 / Math.max(1, under >> shift & 0xFF));
        }
        return mixed;
    }

    private static void look(Mesh mesh, Fan fan, float yaw, Vec3d ball, float joy, float beat) {
        Vec3d way = ball.subtract(fan.seat.add(0.0, 1.2, 0.0));
        float aside = MathHelper.wrapDegrees(Steering.yawOf(way) - yaw);
        float up = (float) MathHelper.atan2(way.y, way.horizontalLength());
        mesh.part("head").turn(MathHelper.clamp(up, -0.6F, 0.7F) + 0.12F * joy * MathHelper.sin(beat * 2.0F),
                -MathHelper.clamp(aside, -75.0F, 75.0F) * MathHelper.RADIANS_PER_DEGREE, 0.05F * MathHelper.sin(beat * 0.13F));
    }

    private static void wave(Mesh mesh, Fan fan, float joy, float beat, float time) {
        float sway = MathHelper.sin(beat * 2.0F);
        float raised = 2.55F * joy;
        mesh.part("left_arm").turn(raised, 0.0F, joy * (0.25F + 0.3F * sway));
        float flag = fan.hasFlag ? Math.max(raised, 0.9F + 0.25F * MathHelper.sin(time * 0.05F + fan.seed * 20.0F)) : raised;
        mesh.part("right_arm").turn(flag, 0.0F, joy * (-0.25F - 0.3F * MathHelper.sin(beat * 2.0F + 0.8F)));
        if (fan.hasFlag) {
            mesh.part("cloth").turn(0.0F, 0.35F * MathHelper.sin(time * (0.2F + 0.4F * joy) + fan.seed * 9.0F), 0.0F);
        }
    }
}
