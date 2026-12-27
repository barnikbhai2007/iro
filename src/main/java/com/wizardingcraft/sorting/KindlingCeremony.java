package com.wizardingcraft.sorting;

import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HouseClothes;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * The lantern thinks for two seconds, to a roll of drums, while its flame tries on the colours of all four Houses. Then it
 * decides: the flame shoots up, rockets rise, and the new member stands there in the robes of the House.
 */
public final class KindlingCeremony {
    public static final int ROLL_TICKS = 44;
    private static final int ROCKETS = 7;
    private static final int EMBLEM_RISES = 22;

    private record Kindling(House house, Vec3d flame, long started) {
    }

    private static final Map<UUID, Kindling> BURNING = new HashMap<>();

    private KindlingCeremony() {
    }

    static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (Iterator<Map.Entry<UUID, Kindling>> each = BURNING.entrySet().iterator(); each.hasNext(); ) {
                Map.Entry<UUID, Kindling> entry = each.next();
                ServerPlayerEntity player = server.getPlayerManager().getPlayer(entry.getKey());
                if (player == null) {
                    each.remove();
                    continue;
                }
                Kindling kindling = entry.getValue();
                int age = (int) (player.getServerWorld().getTime() - kindling.started);
                if (age >= 0 && age < ROLL_TICKS) {
                    think(player, kindling, age);
                } else {
                    each.remove();
                    decide(player, kindling);
                }
            }
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> BURNING.clear());
    }

    static boolean isTaking(ServerPlayerEntity player) {
        return BURNING.containsKey(player.getUuid());
    }

    static void begin(ServerPlayerEntity player, House house, Vec3d flame) {
        BURNING.put(player.getUuid(), new Kindling(house, flame, player.getServerWorld().getTime()));
        SpellVfx.send(player, SpellVfxPayload.builder(VfxType.DIM, flame).intensity(0.55F).ticks(ROLL_TICKS).build());
    }

    private static void think(ServerPlayerEntity player, Kindling kindling, int age) {
        ServerWorld world = player.getServerWorld();
        float share = (float) age / ROLL_TICKS;
        // A roll that swells, with a heavy beat under it that comes faster and faster.
        play(world, kindling.flame, SoundEvents.BLOCK_NOTE_BLOCK_SNARE.value(), 0.25F + 0.9F * share, 0.8F + 0.35F * share + (age % 2) * 0.05F);
        int beat = share < 0.5F ? 8 : 4;
        if (age % beat == 0) {
            play(world, kindling.flame, SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 0.8F + 0.6F * share, 0.6F + 0.3F * share);
            House colors = House.values()[(age / beat) % House.values().length];
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, kindling.flame)
                    .colors(colors.baseColor(), colors.lightColor()).intensity(0.5F + 0.5F * share).ticks(12).build());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, kindling.flame).intensity(0.6F + 0.3F * share).ticks(beat + 4).build());
        }
        if (age == 0) {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(player, 0.0))
                    .colors(0xFFD24A, 0xFFF3C9).intensity(1.0F).ticks(ROLL_TICKS + 6).build());
        }
    }

    private static void decide(ServerPlayerEntity player, Kindling kindling) {
        ServerWorld world = player.getServerWorld();
        House house = kindling.house;
        Vec3d flame = kindling.flame;
        SortingService.joinHouse(player, house);
        HouseClothes.dress(player, house);

        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.EXPLOSION, flame).colors(house.lightColor(), house.baseColor()).intensity(1.0F).ticks(22).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, player.getPos().add(0.0, 0.15, 0.0))
                .colors(house.baseColor(), house.lightColor()).intensity(5.0F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.CONFETTI, VfxPoint.on(player, 1.2)).colors(house.baseColor(), house.trimColor())
                .intensity(1.0F).ticks(40).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, flame).intensity(1.0F).ticks(60).build());
        SpellVfx.send(player, SpellVfxPayload.builder(VfxType.FLASH, flame).colors(house.lightColor(), house.baseColor()).intensity(0.5F).ticks(12).build());

        SoundMix.of(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.4F, 1.3F).and(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 0.8F)
                .and(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.0F).and(SoundEvents.ITEM_FIRECHARGE_USE, 1.0F, 0.6F).playAt(world, flame);
        play(world, flame, SoundEvents.GOAT_HORN_SOUNDS.get(5).value(), 1.6F, 1.0F);
        applaud(world, player.getPos());
        for (int i = 0; i < ROCKETS; i++) {
            SpellTimers.after(world, 4 + i * 7, () -> launch(world, player.getPos(), house));
        }
        SpellTimers.after(world, 10, () -> emblem(world, flame, house));
    }

    /** Cheers and clapping from every side. */
    private static void applaud(ServerWorld world, Vec3d middle) {
        for (int i = 0; i < 30; i++) {
            float pitch = 1.3F + world.random.nextFloat() * 0.6F;
            SpellTimers.after(world, 2 + i * 2, () -> play(world, near(world, middle), SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 0.7F, pitch));
        }
        SoundEvent[] voices = {SoundEvents.ENTITY_VILLAGER_CELEBRATE, SoundEvents.ENTITY_VILLAGER_YES, SoundEvents.ENTITY_ALLAY_AMBIENT_WITH_ITEM};
        for (int i = 0; i < 12; i++) {
            SoundEvent voice = voices[i % voices.length];
            float pitch = 0.8F + world.random.nextFloat() * 0.6F;
            SpellTimers.after(world, 3 + i * 4, () -> play(world, near(world, middle), voice, 0.8F, pitch));
        }
    }

    private static Vec3d near(ServerWorld world, Vec3d middle) {
        return middle.add((world.random.nextDouble() - 0.5) * 14.0, 1.5, (world.random.nextDouble() - 0.5) * 14.0);
    }

    /** Rockets that stay below a ceiling, if there is one. */
    private static void launch(ServerWorld world, Vec3d middle, House house) {
        double angle = world.random.nextDouble() * Math.PI * 2.0;
        double away = 3.0 + world.random.nextDouble() * 5.0;
        Vec3d from = middle.add(Math.cos(angle) * away, 0.5, Math.sin(angle) * away);
        Vec3d to = from.add(0.0, 7.0 + world.random.nextDouble() * 4.0, 0.0);
        int rise = 14 + world.random.nextInt(5);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FIREWORK, from).target(to).colors(house.baseColor(), house.lightColor())
                .intensity(3.0F + world.random.nextFloat() * 1.5F).ticks(rise).build());
        play(world, from, SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0F, 0.9F + world.random.nextFloat() * 0.3F);
        SpellTimers.after(world, rise, () -> play(world, to, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.4F, 0.9F));
        SpellTimers.after(world, rise + 8, () -> play(world, to, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 1.0F, 1.0F));
    }

    private static void emblem(ServerWorld world, Vec3d flame, House house) {
        Vec3d to = flame.add(0.0, 7.5, 0.0);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.EMBLEM, flame).target(to).colors(house.baseColor(), house.lightColor())
                .intensity(3.2F).ticks(EMBLEM_RISES).build());
        SpellTimers.after(world, EMBLEM_RISES, () -> play(world, to, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.4F, 1.5F));
    }

    private static void play(ServerWorld world, Vec3d at, SoundEvent sound, float volume, float pitch) {
        SoundMix.of(sound, volume, pitch).playAt(world, at);
    }
}
