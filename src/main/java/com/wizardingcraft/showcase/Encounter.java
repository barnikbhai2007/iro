package com.wizardingcraft.showcase;

import com.wizardingcraft.entity.creature.SaltwyrmEntity;
import com.wizardingcraft.entity.creature.SnufferEntity;
import com.wizardingcraft.entity.creature.WreckerEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import com.wizardingcraft.spell.effect.FogstepSpell;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.TypeFilter;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** A fight that begins at once, with an entrance to match. */
public enum Encounter implements StringIdentifiable {
    /** It steps out of the fog. */
    WRECKER("wrecker") {
        @Override
        public void begin(ServerPlayerEntity player) {
            ServerWorld world = player.getServerWorld();
            Vec3d spot = Stage.before(player, 13.0, 0.0F);
            gloom(world, spot, 0.6F, 44);
            THUNDER.playAt(world, spot);
            SpellTimers.after(world, 14, () -> {
                WreckerEntity wrecker = new WreckerEntity(ModEntities.WRECKER, world);
                enter(world, wrecker, spot, player);
                FogstepSpell.showStep(world, wrecker, spot.add(spot.subtract(player.getPos()).multiply(1.0, 0.0, 1.0).normalize().multiply(7.0)), spot);
            });
        }
    },
    /** The light goes, and one bell after another comes down. */
    SNUFFERS("snuffers") {
        @Override
        public void begin(ServerPlayerEntity player) {
            ServerWorld world = player.getServerWorld();
            gloom(world, player.getPos(), 0.5F, 100);
            TOLL.playAt(world, player.getPos());
            for (int number = 0; number < SWARM; number++) {
                float aside = (number - (SWARM - 1) / 2.0F) * 32.0F;
                double distance = 12.0 + 2.5 * (number % 2);
                SpellTimers.after(world, 12 + 10 * number, () -> {
                    Vec3d spot = Stage.before(player, distance, aside).add(0.0, 1.6, 0.0);
                    enter(world, new SnufferEntity(ModEntities.SNUFFER, world), spot, player);
                    TOLL.playAt(world, spot);
                    SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.MIST, spot.add(0.0, 1.0, 0.0)).colors(0x5A527C, 0xA39BC0).intensity(1.6F).ticks(40).build());
                    SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, spot.add(0.0, 1.4, 0.0)).colors(0xA9C7F2, 0xFFFFFF).intensity(1.1F).ticks(16).build());
                });
            }
        }
    },
    /** The ground trembles, and something comes closer underneath. */
    SALTWYRM("saltwyrm") {
        @Override
        public void begin(ServerPlayerEntity player) {
            ServerWorld world = player.getServerWorld();
            Vec3d spot = Stage.before(player, 24.0, 0.0F);
            gloom(world, spot, 0.35F, 60);
            SaltwyrmEntity wyrm = new SaltwyrmEntity(ModEntities.SALTWYRM, world);
            enter(world, wyrm, spot.subtract(0.0, SaltwyrmEntity.DEPTH, 0.0), player);
            wyrm.turn(SaltwyrmEntity.Mood.BURROWS);
        }
    };

    private static final int SWARM = 5;
    /** So far away {@link #dismissAll} still finds them. */
    private static final double DISMISSES_WITHIN = 192.0;
    private static final SoundMix THUNDER = SoundMix.of(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 3.0F, 0.6F).and(SoundEvents.BLOCK_BELL_RESONATE, 2.0F, 0.5F);
    private static final SoundMix TOLL = SoundMix.of(SoundEvents.BLOCK_BELL_USE, 2.0F, 0.5F).and(SoundEvents.BLOCK_BELL_RESONATE, 1.6F, 0.6F);

    private final String name;

    Encounter(String name) {
        this.name = name;
    }

    public abstract void begin(ServerPlayerEntity player);

    private static void gloom(ServerWorld world, Vec3d at, float amount, int ticks) {
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.DIM, at).intensity(amount).ticks(ticks).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHAKE, at).intensity(0.35F).ticks(20).build());
    }

    private static void enter(ServerWorld world, MobEntity villain, Vec3d spot, ServerPlayerEntity player) {
        Stage.place(villain, spot, player);
        villain.setPersistent();
        world.spawnEntity(villain);
        if (villain.canTarget(player)) {
            villain.setTarget(player);
        }
    }

    /** Sends all of them away again, wherever they came from. @return how many there were */
    public static int dismissAll(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        List<MobEntity> villains = new ArrayList<>();
        for (Class<? extends MobEntity> kind : List.of(WreckerEntity.class, SnufferEntity.class, SaltwyrmEntity.class)) {
            villains.addAll(world.getEntitiesByType(TypeFilter.instanceOf(kind), villain -> villain.isAlive() && villain.isInRange(player, DISMISSES_WITHIN)));
        }
        for (MobEntity villain : villains) {
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, villain.getPos().add(0.0, villain.getHeight() * 0.5, 0.0)).colors(0xFFFFFF, 0xC3CFDA).intensity(1.4F).ticks(14).build());
            villain.discard();
        }
        return villains.size();
    }

    @Override
    public String asString() {
        return name;
    }
}
