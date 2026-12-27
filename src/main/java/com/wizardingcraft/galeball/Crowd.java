package com.wizardingcraft.galeball;

import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.CrowdPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

import java.util.Optional;

/** Everybody in the stands: they murmur, they cheer, they blow the horn and they set off fireworks. */
final class Crowd {
    /** Sounds from the stands reach everybody on the field. */
    private static final float LOUD = 5.5F;
    private static final double HEARD = 160.0;
    /** How long the crowd stays seated after it was last heard of. */
    static final int STAYS = 60;
    private static final int MURMUR_EVERY = 13;
    private static final double TOWER_TOP = 20.0;
    private static final double TOWER_BACK = 9.0;
    private static final double EMBLEM_HEIGHT = 27.0;
    private static final float EMBLEM_SIZE = 10.0F;
    private static final int EMBLEM_RISES = 28;

    private static final SoundEvent[] VOICES = {
        SoundEvents.ENTITY_VILLAGER_CELEBRATE, SoundEvents.ENTITY_VILLAGER_YES, SoundEvents.ENTITY_PILLAGER_CELEBRATE,
        SoundEvents.ENTITY_VINDICATOR_CELEBRATE, SoundEvents.ENTITY_VILLAGER_CELEBRATE
    };
    private static final SoundEvent[] WHISPERS = {
        SoundEvents.ENTITY_VILLAGER_AMBIENT, SoundEvents.ENTITY_VILLAGER_TRADE, SoundEvents.ENTITY_WANDERING_TRADER_AMBIENT,
        SoundEvents.ENTITY_VILLAGER_YES
    };

    private final ServerWorld world;
    private final GaleballField field;
    private final House home;
    private final House away;

    Crowd(ServerWorld world, GaleballField field, House home, House away) {
        this.world = world;
        this.field = field;
        this.home = home;
        this.away = away;
    }

    /** Keeps them in their seats and talking. Called in every tick of a match. */
    void tick(int age) {
        if (age % (STAYS / 3) == 0) {
            tell(Optional.empty(), 0);
        }
        if (age % MURMUR_EVERY == 0) {
            Random random = world.random;
            House house = House.values()[random.nextInt(House.values().length)];
            SoundEvent voice = WHISPERS[random.nextInt(WHISPERS.length)];
            play(voice, somewhereIn(house), 1.6F, 0.75F + random.nextFloat() * 0.6F);
        }
    }

    /** Everybody goes home. */
    void leave() {
        for (ServerPlayerEntity viewer : PlayerLookup.around(world, middle(), HEARD)) {
            SpellVfx.send(viewer, new CrowdPayload(field, home, away, Optional.empty(), 0, true));
        }
    }

    private void tell(Optional<House> cheering, int ticks) {
        for (ServerPlayerEntity viewer : PlayerLookup.around(world, middle(), HEARD)) {
            SpellVfx.send(viewer, new CrowdPayload(field, home, away, cheering, ticks, false));
        }
    }

    /** A House jumps up from its benches. The Houses that do not play cheer with it. */
    void cheer(House house, int ticks) {
        tell(Optional.of(house), ticks);
        Random random = world.random;
        int voices = MathHelper.clamp(ticks / 3, 10, 40);
        for (int i = 0; i < voices; i++) {
            House from = random.nextInt(3) > 0 ? house : bystander(random);
            SoundEvent voice = VOICES[random.nextInt(VOICES.length)];
            float pitch = 0.8F + random.nextFloat() * 0.7F;
            SpellTimers.after(world, 1 + random.nextInt(Math.max(1, ticks * 2 / 3)), () -> play(voice, somewhereIn(from), LOUD * 0.8F, pitch));
        }
        // Clapping hands.
        for (int i = 0; i < ticks; i += 2) {
            SpellTimers.after(world, 1 + i, () -> play(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, somewhereIn(house), LOUD * 0.5F, 1.4F + world.random.nextFloat() * 0.5F));
        }
    }

    private House bystander(Random random) {
        House[] houses = House.values();
        House other = houses[random.nextInt(houses.length)];
        return other == away ? home : other;
    }

    /** The stadium horn, blown on both long sides at once. */
    void horn(float pitch) {
        SoundEvent low = SoundEvents.GOAT_HORN_SOUNDS.get(0).value();
        SoundEvent high = SoundEvents.GOAT_HORN_SOUNDS.get(5).value();
        for (int side : new int[]{-1, 1}) {
            Vec3d gateway = field.at(0.0, 8.0, side * (GaleballField.HALF_WIDTH + 4.0));
            play(low, gateway, LOUD, pitch * 0.8F);
            play(high, gateway, LOUD * 0.6F, pitch);
        }
    }

    /** Sets off rockets from the top of a House's stand, one after another. */
    void fireworks(House house, int rockets, int apart) {
        for (int i = 0; i < rockets; i++) {
            SpellTimers.after(world, 1 + i * apart, () -> launch(house));
        }
    }

    private void launch(House house) {
        Random random = world.random;
        Vec3d from = field.inStand(house, (random.nextDouble() - 0.5) * 9.0, TOWER_TOP, TOWER_BACK);
        Vec3d inwards = field.inStand(house, 0.0, TOWER_TOP, -12.0).subtract(field.inStand(house, 0.0, TOWER_TOP, TOWER_BACK)).normalize();
        Vec3d to = from.add(inwards.multiply(2.0 + random.nextDouble() * 9.0))
                .add((random.nextDouble() - 0.5) * 9.0, 11.0 + random.nextDouble() * 9.0, (random.nextDouble() - 0.5) * 9.0);
        int rise = 18 + random.nextInt(6);
        int second = random.nextBoolean() || !shines(house.trimColor()) ? house.lightColor() : house.trimColor();
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FIREWORK, from).target(to).colors(house.baseColor(), second)
                .intensity(5.0F + random.nextFloat() * 3.5F).ticks(rise).build());
        play(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, from, LOUD * 0.7F, 0.85F + random.nextFloat() * 0.3F);
        SpellTimers.after(world, rise, () -> {
            play(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, to, LOUD, 0.75F + random.nextFloat() * 0.3F);
            play(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), to, LOUD * 0.35F, 1.5F);
        });
        SpellTimers.after(world, rise + 9, () -> play(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, to, LOUD * 0.8F, 0.9F + random.nextFloat() * 0.3F));
    }

    /** Whether sparks of a colour can be seen at all. */
    private static boolean shines(int rgb) {
        return (rgb >> 16 & 0xFF) + (rgb >> 8 & 0xFF) + (rgb & 0xFF) > 380;
    }

    /** One big rocket from the middle of the field that draws the animal of a House into the sky. */
    void emblem(House house) {
        Vec3d from = field.at(0.0, 1.0, 0.0);
        Vec3d to = field.at(0.0, EMBLEM_HEIGHT, 0.0);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.EMBLEM, from).target(to).colors(house.baseColor(), house.lightColor())
                .intensity(EMBLEM_SIZE).ticks(EMBLEM_RISES).build());
        play(SoundEvents.ENTITY_FIREWORK_ROCKET_LAUNCH, from, LOUD, 0.6F);
        SpellTimers.after(world, EMBLEM_RISES, () -> {
            play(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, to, LOUD * 1.2F, 0.6F);
            play(SoundEvents.ENTITY_GENERIC_EXPLODE.value(), to, LOUD * 0.5F, 1.1F);
            play(SoundEvents.BLOCK_BEACON_ACTIVATE, to, LOUD, 1.4F);
        });
        SpellTimers.after(world, EMBLEM_RISES + 14, () -> play(SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE_FAR, to, LOUD, 0.8F));
    }

    private Vec3d somewhereIn(House house) {
        Random random = world.random;
        int row = random.nextInt(GaleballField.BENCH_ROWS);
        return field.inStand(house, (random.nextDouble() - 0.5) * 2.0 * GaleballField.BENCH_TO,
                GaleballField.FIRST_BENCH_HEIGHT + row, GaleballField.FIRST_BENCH_BACK + row * 2.0);
    }

    private Vec3d middle() {
        return Vec3d.ofBottomCenter(field.center());
    }

    void play(SoundEvent sound, Vec3d at, float volume, float pitch) {
        world.playSound(null, at.x, at.y, at.z, sound, SoundCategory.PLAYERS, volume, pitch);
    }
}
