package com.wizardingcraft.client.vfx.sky;

import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.showcase.CinematicMood;
import com.wizardingcraft.showcase.CinematicSky;
import com.wizardingcraft.world.SkerryRealm;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Makes evenings golden and nights full of stars, over the Skerry always a little and wherever a sky is held for a
 * shot completely. It only colours what the game draws anyway, so shader packs keep the last word.
 */
public final class SkyLook {
    private static final float EASES = 1.0F / CinematicSky.GLIDE_TICKS;
    private static final float WARM_ON_THE_SKERRY = 0.6F;
    private static final float STARS_OVER_THE_SKERRY = 0.75F;

    private static final Vec3d GOLDEN_SKY = Vec3d.unpackRgb(0xFFA08C);
    private static final Vec3d GOLDEN_CLOUDS = Vec3d.unpackRgb(0xFFB47A);
    private static final Vec3d GOLDEN_HAZE = Vec3d.unpackRgb(0xFFB262);
    private static final Vec3d NIGHT_SKY = Vec3d.unpackRgb(0x0A1030);
    private static final Vec3d NIGHT_CLOUDS = Vec3d.unpackRgb(0x26305C);
    private static final Vec3d NIGHT_HAZE = Vec3d.unpackRgb(0x141D48);

    private static @Nullable CinematicMood mood;
    private static float warmBefore;
    private static float warm;
    private static float starryBefore;
    private static float starry;

    private SkyLook() {
    }

    public static void hold(Optional<CinematicMood> next) {
        mood = next.orElse(null);
    }

    public static void tick(ClientWorld world) {
        boolean isSkerry = world.getRegistryKey().equals(SkerryRealm.WORLD);
        warmBefore = warm;
        starryBefore = starry;
        warm = MathHelper.stepTowards(warm, mood == CinematicMood.GOLDEN_HOUR ? 1.0F : isSkerry ? WARM_ON_THE_SKERRY : 0.0F, EASES);
        starry = MathHelper.stepTowards(starry, mood == CinematicMood.STARRY_NIGHT ? 1.0F : isSkerry ? STARS_OVER_THE_SKERRY : 0.0F, EASES);
        NightSky.tick(world, stars(world, 1.0F));
    }

    public static void reset() {
        mood = null;
        warmBefore = 0.0F;
        warm = 0.0F;
        starryBefore = 0.0F;
        starry = 0.0F;
        NightSky.reset();
    }

    /** How golden everything is right now: most while the sun is low, and not at all in the rain. */
    public static float warmth(ClientWorld world, float tickDelta) {
        float height = heightOfSun(world, tickDelta);
        return MathHelper.lerp(tickDelta, warmBefore, warm) * Ease.smooth(0.62F, 0.26F, height) * Ease.smooth(-0.3F, 0.0F, height) * dryness(world, tickDelta);
    }

    /** How many of the stars are out. */
    public static float stars(ClientWorld world, float tickDelta) {
        return MathHelper.lerp(tickDelta, starryBefore, starry) * Ease.smooth(-0.08F, -0.42F, heightOfSun(world, tickDelta)) * dryness(world, tickDelta);
    }

    /** 1 at noon, 0 at the horizon and -1 at midnight. */
    private static float heightOfSun(ClientWorld world, float tickDelta) {
        return MathHelper.cos(world.getSkyAngle(tickDelta) * MathHelper.TAU);
    }

    private static float dryness(ClientWorld world, float tickDelta) {
        return 1.0F - world.getRainGradient(tickDelta);
    }

    public static Vec3d sky(ClientWorld world, Vec3d color, float tickDelta) {
        return color.lerp(GOLDEN_SKY, 0.36 * warmth(world, tickDelta)).lerp(NIGHT_SKY, stars(world, tickDelta));
    }

    public static Vec3d clouds(ClientWorld world, Vec3d color, float tickDelta) {
        return color.lerp(GOLDEN_CLOUDS, 0.75 * warmth(world, tickDelta)).lerp(NIGHT_CLOUDS, 0.8 * stars(world, tickDelta));
    }

    /** The haze far away, into which the land fades. */
    public static Vec3d haze(ClientWorld world, Vec3d color, float tickDelta) {
        return color.lerp(GOLDEN_HAZE, 0.72 * warmth(world, tickDelta)).lerp(NIGHT_HAZE, stars(world, tickDelta));
    }

    /**
     * Light from the sky turns golden with a low sun, and brighter and blue under the stars.
     *
     * @param sky  how much light comes from the sky, from 0 to 15
     * @param abgr the colour that things with this light have
     */
    public static int light(int sky, int abgr) {
        ClientWorld world = MinecraftClient.getInstance().world;
        if (world == null || sky == 0) {
            return abgr;
        }
        float gold = warmth(world, 1.0F) * sky / 15.0F;
        float night = stars(world, 1.0F) * sky / 15.0F;
        if (gold < 0.01F && night < 0.01F) {
            return abgr;
        }
        int red = tint(abgr & 0xFF, 1.0F + 0.14F * gold + 0.12F * night);
        int green = tint(abgr >> 8 & 0xFF, 1.0F - 0.04F * gold + 0.3F * night);
        int blue = tint(abgr >> 16 & 0xFF, 1.0F - 0.34F * gold + 0.5F * night);
        return abgr & 0xFF000000 | blue << 16 | green << 8 | red;
    }

    private static int tint(int channel, float times) {
        return Math.min(255, Math.round(channel * times));
    }
}
