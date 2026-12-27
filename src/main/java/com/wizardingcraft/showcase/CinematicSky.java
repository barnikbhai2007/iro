package com.wizardingcraft.showcase;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.payload.SkyMoodPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.datafixer.DataFixTypes;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.WorldTimeUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.minecraft.world.PersistentState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/** Lets sun, stars and weather glide to where a shot needs them, and holds them there until it is over. */
public final class CinematicSky extends PersistentState {
    public static final int GLIDE_TICKS = 160;

    private static final String STORAGE_ID = WizardingCraft.MOD_ID + "_cinematic_sky";
    private static final Type<CinematicSky> TYPE = new Type<>(CinematicSky::new, CinematicSky::fromNbt, (DataFixTypes) null);
    private static final String MOOD_KEY = "mood";
    private static final String DAYLIGHT_KEY = "daylight_before";
    private static final String WEATHER_KEY = "weather_before";

    private static final int DAY = 24_000;
    /** Weather that nobody ends lasts for ever, but the game wants a number. */
    private static final int LONG = 1_000_000;
    private static final int SHORTEST_CALM = 45;
    private static final int LONGEST_CALM = 150;
    private static final double NEAREST_FLASH = 28.0;
    private static final double FARTHEST_FLASH = 80.0;

    private @Nullable CinematicMood mood;
    private boolean daylightBefore = true;
    private boolean weatherBefore = true;

    private long start;
    private long way;
    private int glided = GLIDE_TICKS;
    private int calm;

    public static CinematicSky get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, STORAGE_ID);
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(server -> get(server).tick(server));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> get(server).tell(List.of(handler.player)));
    }

    public @Nullable CinematicMood mood() {
        return mood;
    }

    public void begin(MinecraftServer server, CinematicMood next) {
        ServerWorld world = server.getOverworld();
        GameRules rules = world.getGameRules();
        if (mood == null) {
            daylightBefore = rules.getBoolean(GameRules.DO_DAYLIGHT_CYCLE);
            weatherBefore = rules.getBoolean(GameRules.DO_WEATHER_CYCLE);
        }
        rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(false, server);
        rules.get(GameRules.DO_WEATHER_CYCLE).set(false, server);
        world.setWeather(next.isStormy() ? 0 : LONG, next.isStormy() ? LONG : 0, next.isStormy(), next.isStormy());
        start = world.getTimeOfDay();
        way = shortestWay(start, next.timeOfDay());
        glided = 0;
        calm = SHORTEST_CALM;
        mood = next;
        markDirty();
        tell(server.getPlayerManager().getPlayerList());
    }

    /** Time goes on from where it is, and the weather clears up. @return whether there was anything to end */
    public boolean end(MinecraftServer server) {
        if (mood == null) {
            return false;
        }
        ServerWorld world = server.getOverworld();
        world.getGameRules().get(GameRules.DO_DAYLIGHT_CYCLE).set(daylightBefore, server);
        world.getGameRules().get(GameRules.DO_WEATHER_CYCLE).set(weatherBefore, server);
        if (mood.isStormy()) {
            world.setWeather(0, 0, false, false);
        }
        mood = null;
        glided = GLIDE_TICKS;
        markDirty();
        tell(server.getPlayerManager().getPlayerList());
        return true;
    }

    private void tell(List<ServerPlayerEntity> viewers) {
        SkyMoodPayload news = new SkyMoodPayload(Optional.ofNullable(mood));
        viewers.stream().filter(viewer -> ServerPlayNetworking.canSend(viewer, SkyMoodPayload.ID)).forEach(viewer -> ServerPlayNetworking.send(viewer, news));
    }

    /** Forward or back, whichever is nearer, but never to before the first day. */
    static long shortestWay(long from, int timeOfDay) {
        long ahead = Math.floorMod(timeOfDay - from, DAY);
        return ahead > DAY / 2 && from + ahead >= DAY ? ahead - DAY : ahead;
    }

    private void tick(MinecraftServer server) {
        if (mood == null) {
            return;
        }
        if (glided < GLIDE_TICKS) {
            glided++;
            float share = glided / (float) GLIDE_TICKS;
            server.getOverworld().setTimeOfDay(start + Math.round(way * (double) (share * share * (3.0F - 2.0F * share))));
            for (ServerWorld world : server.getWorlds()) {
                server.getPlayerManager().sendToDimension(new WorldTimeUpdateS2CPacket(world.getTime(), world.getTimeOfDay(), false), world.getRegistryKey());
            }
        }
        if (mood.isStormy() && --calm <= 0) {
            Random random = server.getOverworld().random;
            calm = MathHelper.nextInt(random, SHORTEST_CALM, LONGEST_CALM);
            for (ServerWorld world : server.getWorlds()) {
                if (world.getDimension().hasSkyLight() && !world.getPlayers().isEmpty()) {
                    flash(world, world.getPlayers().get(random.nextInt(world.getPlayers().size())), random);
                }
            }
        }
    }

    /** Lightning that only looks like it: it sets nothing on fire and hurts nobody. */
    private static void flash(ServerWorld world, ServerPlayerEntity viewer, Random random) {
        float around = random.nextFloat() * MathHelper.TAU;
        double distance = MathHelper.lerp(random.nextDouble(), NEAREST_FLASH, FARTHEST_FLASH);
        BlockPos spot = BlockPos.ofFloored(viewer.getPos().add(distance * MathHelper.cos(around), 0.0, distance * MathHelper.sin(around)));
        LightningEntity bolt = world.canSetBlock(spot) ? EntityType.LIGHTNING_BOLT.create(world) : null;
        if (bolt != null) {
            bolt.setCosmetic(true);
            bolt.refreshPositionAfterTeleport(Vec3d.ofBottomCenter(world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, spot)));
            world.spawnEntity(bolt);
        }
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        if (mood != null) {
            nbt.putString(MOOD_KEY, mood.asString());
            nbt.putBoolean(DAYLIGHT_KEY, daylightBefore);
            nbt.putBoolean(WEATHER_KEY, weatherBefore);
        }
        return nbt;
    }

    private static CinematicSky fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        CinematicSky sky = new CinematicSky();
        sky.mood = CinematicMood.CODEC.byId(nbt.getString(MOOD_KEY));
        sky.daylightBefore = nbt.getBoolean(DAYLIGHT_KEY);
        sky.weatherBefore = nbt.getBoolean(WEATHER_KEY);
        return sky;
    }
}
