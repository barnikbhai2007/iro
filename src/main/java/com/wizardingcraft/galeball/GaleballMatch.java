package com.wizardingcraft.galeball;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.block.BrazierBlock;
import com.wizardingcraft.broom.BroomCalling;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.entity.galeball.BallEntity;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.galeball.ai.Steering;
import com.wizardingcraft.house.House;
import com.wizardingcraft.house.HousePointsState;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.MatchHudPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** One match of Galeball, from the countdown to the last firework. */
public final class GaleballMatch {
    public static final int COUNTDOWN_TICKS = 100;
    public static final int LAST_LIGHT_TICKS = 600;
    public static final int STAR_POINTS = 50;
    private static final int FINALE_TICKS = 220;
    /** What the winners' House gets. */
    private static final int HOUSE_POINTS = 50;
    private static final int THUNDERHEADS = 2;

    private static final int EARLIEST_STAR = 500;
    private static final int LATEST_STAR = 1100;
    /** After a goal the Cinder comes back this much later, and so it does when it is lost or nobody wants it. */
    private static final int CINDER_RETURNS = 50;
    private static final int LOST_AFTER = 40;
    private static final int LEFT_ALONE = 400;
    private static final double TOSS = 0.86;
    private static final int OUTSIDE_WITH_CINDER = 30;

    private static final double SEES_SCOREBOARD = 100.0;
    private static final int SCOREBOARD_EVERY = 10;
    /** Whoever is this far away for so long does not play any more. */
    private static final double GONE = 130.0;
    private static final int PATIENCE = 200;

    private static final float SNATCHED_WHOLE = 0.6F;
    private static final double TACKLE_REACH = 3.6;
    private static final int TACKLE_REST = 26;

    private static final ChunkTicketType<ChunkPos> TICKET =
            ChunkTicketType.create(WizardingCraft.MOD_ID + ":galeball", Comparator.comparingLong(ChunkPos::toLong));
    private static final int TICKET_RADIUS = 6;

    private static final SoundMix DRUM = SoundMix.of(SoundEvents.BLOCK_NOTE_BLOCK_BASEDRUM.value(), 5.0F, 0.6F)
            .and(SoundEvents.ENTITY_IRON_GOLEM_DAMAGE, 2.5F, 0.6F);
    private static final SoundMix TOSSED = SoundMix.of(SoundEvents.ENTITY_BLAZE_SHOOT, 2.0F, 0.8F)
            .and(SoundEvents.BLOCK_BELL_USE, 3.0F, 1.4F);
    private static final SoundMix SCORED = SoundMix.of(SoundEvents.ENTITY_PLAYER_LEVELUP, 2.5F, 0.9F)
            .and(SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 2.5F, 1.1F)
            .and(SoundEvents.BLOCK_BELL_USE, 3.0F, 1.1F);
    private static final SoundMix SIGHTED = SoundMix.of(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 6.0F, 1.6F)
            .and(SoundEvents.BLOCK_BEACON_ACTIVATE, 3.0F, 1.9F);
    private static final SoundMix DUSK = SoundMix.of(SoundEvents.BLOCK_BEACON_DEACTIVATE, 6.0F, 0.6F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 6.0F, 0.5F)
            .and(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 5.0F, 0.7F);
    private static final SoundMix SNATCH = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 1.4F)
            .and(SoundEvents.ENTITY_ITEM_PICKUP, 0.8F, 0.6F);
    private static final SoundMix BUMP = SoundMix.of(SoundEvents.ENTITY_PLAYER_ATTACK_KNOCKBACK, 0.9F, 1.0F)
            .and(SoundEvents.BLOCK_BAMBOO_WOOD_HIT, 0.8F, 0.8F);

    /**
     * What somebody is in this match.
     *
     * @param number counts those of one team in the same position, from 0
     */
    public record Member(Team team, Position position, int number) {
    }

    private final int id;
    private final ServerWorld world;
    private final GaleballField field;
    private final Team home;
    private final Team away;
    private final Crowd crowd;
    private final Random random;

    private final Map<UUID, Member> members = new LinkedHashMap<>();
    private final Map<UUID, Integer> missing = new HashMap<>();
    private final Map<UUID, Integer> resting = new HashMap<>();
    /** Everybody who is on the field right now. */
    private List<LivingEntity> present = List.of();

    private MatchPhase phase = MatchPhase.IDLE;
    private int ticksLeft;
    private int age;
    private boolean over;
    private boolean dark;

    private @Nullable CinderEntity cinder;
    private @Nullable LivingEntity carrier;
    private @Nullable Vec3d carriedFrom;
    private int cinderIn;
    private int cinderLost;
    private int cinderIdle;
    private int carriedOutside;
    private @Nullable StraystarEntity star;
    private boolean starIsGone;
    private int starIn;

    GaleballMatch(int id, ServerWorld world, GaleballField field, House home, House away) {
        this.id = id;
        this.world = world;
        this.field = field;
        this.home = new Team(home, -1);
        this.away = new Team(away, 1);
        this.crowd = new Crowd(world, field, home, away);
        this.random = world.random;
        world.getChunkManager().addTicket(TICKET, new ChunkPos(field.center()), TICKET_RADIUS, new ChunkPos(field.center()));
    }

    // Who plays.

    /** Gives somebody the first position that is still open in a team. Whoever comes too late becomes one more Runner. */
    void join(LivingEntity body, Team team) {
        Position position = Position.RUNNER;
        for (Position open : Position.values()) {
            if (count(team, open) < open.perTeam()) {
                position = open;
                break;
            }
        }
        enlist(body, team, position);
    }

    private void enlist(LivingEntity body, Team team, Position position) {
        members.put(body.getUuid(), new Member(team, position, count(team, position)));
    }

    private int count(Team team, Position position) {
        return (int) members.values().stream().filter(member -> member.team() == team && member.position() == position).count();
    }

    int sizeOf(Team team) {
        return (int) members.values().stream().filter(member -> member.team() == team).count();
    }

    /** Fills the teams up with computer players, takes everybody to their places and starts to count down. */
    void begin() {
        for (ServerPlayerEntity player : List.copyOf(world.getPlayers(this::has))) {
            Member member = members.get(player.getUuid());
            bringToStart(player, member);
            player.sendMessage(Text.translatable("message.wizardingcraft.galeball.you_are", member.position().displayName(),
                    member.team().house().displayName()).formatted(Formatting.GOLD), false);
            player.sendMessage(Text.translatable("message.wizardingcraft.galeball.how." + member.position().asString()).formatted(Formatting.GRAY), false);
        }
        List<Integer> faces = new ArrayList<>();
        for (int face = 0; face < FlyerEntity.FACES; face++) {
            faces.add(face);
        }
        for (Team team : List.of(home, away)) {
            Collections.shuffle(faces, new java.util.Random(random.nextLong()));
            int next = 0;
            for (Position position : Position.values()) {
                while (count(team, position) < position.perTeam()) {
                    hire(team, position, faces.get(next++ % faces.size()));
                }
            }
        }
        for (int i = 0; i < THUNDERHEADS; i++) {
            ThunderheadEntity storm = new ThunderheadEntity(ModEntities.THUNDERHEAD, world);
            storm.setMatch(id);
            storm.setPosition(field.at(0.0, 16.0, i == 0 ? -12.0 : 12.0));
            storm.rest(COUNTDOWN_TICKS + 60);
            world.spawnEntity(storm);
        }
        starIn = MathHelper.nextBetween(random, EARLIEST_STAR, LATEST_STAR);
        enter(MatchPhase.COUNTDOWN, COUNTDOWN_TICKS);
        tellScore(Optional.empty());
    }

    private void bringToStart(ServerPlayerEntity player, Member member) {
        Vec3d spot = startOf(member);
        float yaw = yawOf(member.team());
        BroomEntity broom = player.getVehicle() instanceof BroomEntity ridden ? ridden : BroomCalling.find(player);
        if (broom == null) {
            broom = lendBroom(spot, yaw, BroomKind.STORMPETREL);
        }
        player.teleport(world, spot.x, spot.y, spot.z, yaw, 0.0F);
        broom.refreshPositionAndAngles(spot.x, spot.y, spot.z, yaw, 0.0F);
        broom.setVelocity(Vec3d.ZERO);
        broom.carry(player);
        broom.hold(true);
        if (!player.getInventory().contains(stack -> stack.isOf(ModItems.STORM_PADDLE))) {
            ItemStack paddle = new ItemStack(ModItems.STORM_PADDLE);
            paddle.set(ModComponents.MATCH, id);
            player.getInventory().insertStack(paddle);
        }
    }

    private void hire(Team team, Position position, int face) {
        FlyerEntity flyer = new FlyerEntity(ModEntities.FLYER, world);
        enlist(flyer, team, position);
        Member member = members.get(flyer.getUuid());
        flyer.sign(id, team.house(), position, face);
        Vec3d spot = startOf(member);
        flyer.refreshPositionAndAngles(spot.x, spot.y, spot.z, yawOf(team), 0.0F);
        world.spawnEntity(flyer);
        mount(flyer);
        if (flyer.getVehicle() instanceof BroomEntity broom) {
            broom.hold(true);
        }
    }

    /** Puts a computer player on a broom, wherever they are. */
    public void mount(FlyerEntity flyer) {
        BroomKind kind = flyer.position() == Position.GATEKEEPER ? BroomKind.SANDPIPER : BroomKind.STORMPETREL;
        flyer.startRiding(lendBroom(flyer.getPos(), flyer.getYaw(), kind), true);
    }

    private BroomEntity lendBroom(Vec3d spot, float yaw, BroomKind kind) {
        BroomEntity broom = new BroomEntity(ModEntities.BROOM, world);
        broom.setKind(kind);
        broom.lend();
        broom.refreshPositionAndAngles(spot.x, spot.y, spot.z, yaw, 0.0F);
        world.spawnEntity(broom);
        return broom;
    }

    private Vec3d startOf(Member member) {
        return member.position().start(field, member.team(), member.number());
    }

    private float yawOf(Team team) {
        return Steering.yawOf(field.way(team.forwards(), 0.0, 0.0));
    }

    public int id() {
        return id;
    }

    public ServerWorld world() {
        return world;
    }

    public GaleballField field() {
        return field;
    }

    public Team home() {
        return home;
    }

    public Team away() {
        return away;
    }

    public MatchPhase phase() {
        return phase;
    }

    public int ticksLeft() {
        return ticksLeft;
    }

    public boolean isOver() {
        return over;
    }

    /** Whether the balls are in play. */
    public boolean isLive() {
        return phase == MatchPhase.PLAYING || phase == MatchPhase.LAST_LIGHT;
    }

    public boolean has(Entity somebody) {
        return members.containsKey(somebody.getUuid());
    }

    public Optional<Member> member(Entity somebody) {
        return Optional.ofNullable(members.get(somebody.getUuid()));
    }

    public boolean areMates(Entity one, Entity other) {
        Member first = members.get(one.getUuid());
        Member second = members.get(other.getUuid());
        return first != null && second != null && first.team() == second.team();
    }

    /** Everybody on the field from the same team, or from the other one. Never the one who asks. */
    public List<LivingEntity> others(LivingEntity asks, boolean mates) {
        return present.stream().filter(body -> body != asks && areMates(asks, body) == mates).toList();
    }

    /** The Cinder while it flies free. */
    public Optional<CinderEntity> cinder() {
        return Optional.ofNullable(cinder).filter(ball -> !ball.isRemoved());
    }

    /** Whoever has the Cinder. */
    public Optional<LivingEntity> carrier() {
        return Optional.ofNullable(carrier);
    }

    public Optional<StraystarEntity> star() {
        return Optional.ofNullable(star).filter(ball -> !ball.isRemoved());
    }

    // How it goes.

    private void enter(MatchPhase next, int ticks) {
        phase = next;
        ticksLeft = ticks;
    }

    void tick() {
        if (over) {
            return;
        }
        age++;
        gather();
        if (members.keySet().stream().noneMatch(who -> world.getServer().getPlayerManager().getPlayer(who) != null)) {
            close();
            return;
        }
        crowd.tick(age);
        ticksLeft--;
        switch (phase) {
            case COUNTDOWN -> countDown();
            case PLAYING, LAST_LIGHT -> play();
            case FINISHED -> celebrate();
            case IDLE -> close();
        }
        if (!over && age % SCOREBOARD_EVERY == 0) {
            tellScore(Optional.empty());
        }
    }

    /** Looks who is there. Whoever stays away for too long is not part of it any more. */
    private void gather() {
        List<LivingEntity> bodies = new ArrayList<>();
        members.keySet().removeIf(who -> {
            boolean near = world.getEntity(who) instanceof LivingEntity body && body.isAlive() && !body.isSpectator()
                    && field.center().isWithinDistance(body.getPos(), GONE);
            if (near) {
                missing.remove(who);
                bodies.add((LivingEntity) world.getEntity(who));
                return false;
            }
            return missing.merge(who, 1, Integer::sum) > PATIENCE;
        });
        present = bodies;
    }

    private void countDown() {
        for (LivingEntity body : present) {
            Vec3d spot = startOf(members.get(body.getUuid()));
            if (body.getVehicle() instanceof BroomEntity broom) {
                broom.hold(true);
                if (age % 8 == 0 && broom.getPos().squaredDistanceTo(spot) > 2.0) {
                    broom.place(spot, broom.getYaw());
                }
            }
        }
        if (ticksLeft % 20 == 0 && ticksLeft > 0) {
            DRUM.playAt(world, field.at(0.0, 6.0, 0.0), 1.0F + 0.12F * (COUNTDOWN_TICKS - ticksLeft) / 20.0F);
        }
        if (ticksLeft <= 0) {
            kickOff();
        }
    }

    private void kickOff() {
        enter(MatchPhase.PLAYING, WizardingCraft.config().galeballMatchDurationSeconds() * 20);
        for (LivingEntity body : present) {
            if (body.getVehicle() instanceof BroomEntity broom) {
                broom.hold(false);
            }
        }
        toss();
        crowd.horn(1.0F);
        crowd.cheer(home.house(), 40);
        tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.KICKOFF, Optional.empty(), 0)));
    }

    private void play() {
        followCinder();
        followStar();
        if (ticksLeft > 0) {
            return;
        }
        if (phase == MatchPhase.PLAYING) {
            beginLastLight();
        } else {
            finish();
        }
    }

    // The Cinder.

    /** Throws the Cinder up into the air from the star in the middle of the field. */
    private void toss() {
        ItemStack stack = new ItemStack(ModItems.CINDER);
        stack.set(ModComponents.MATCH, id);
        Vec3d from = field.at(0.0, 1.0, 0.0);
        cinder = CinderEntity.release(world, from, new Vec3d(random.nextTriangular(0.0, 0.04), TOSS, random.nextTriangular(0.0, 0.04)), stack, null);
        cinder.keepAway(16);
        cinderIn = 0;
        cinderLost = 0;
        cinderIdle = 0;
        TOSSED.playAt(world, from);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.SHOCKWAVE, from).colors(0xFF9A3D, 0xFFE27A).intensity(7.0F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, from).colors(0xFF9A3D, 0xFFF3C9).intensity(1.6F).ticks(12).build());
    }

    private void followCinder() {
        if (cinderIn > 0) {
            carrier = null;
            if (--cinderIn == 0) {
                toss();
            }
            return;
        }
        LivingEntity before = carrier;
        carrier = present.stream().filter(this::hasOurCinder).findFirst().orElse(null);
        if (carrier != null) {
            cinderLost = 0;
            cinderIdle = 0;
            followCarrier(carrier, before);
        } else if (cinder().isEmpty() && ++cinderLost > LOST_AFTER) {
            toss();
        }
    }

    private boolean hasOurCinder(LivingEntity body) {
        ItemStack stack = Carrying.cinderOf(body);
        return !stack.isEmpty() && stack.getOrDefault(ModComponents.MATCH, 0) == id;
    }

    /** Whoever flies through a gate with the Cinder in their arms scores as well. */
    private void followCarrier(LivingEntity body, @Nullable LivingEntity before) {
        Vec3d here = body.getBoundingBox().getCenter();
        Vec3d from = body == before ? carriedFrom : null;
        carriedFrom = here;
        for (Gate gate : field.gates()) {
            if (from != null && gate.crossedBy(from, here)) {
                Carrying.takeFrom(body);
                carrier = null;
                score(gate, body.getUuid());
                return;
            }
        }
        carriedOutside = field.contains(here) ? 0 : carriedOutside + 1;
        if (carriedOutside > OUTSIDE_WITH_CINDER) {
            carriedOutside = 0;
            Vec3d back = field.at(0.0, 14.0, 0.0).subtract(here).normalize().multiply(1.1).add(0.0, 0.3, 0.0);
            Carrying.release(body, here.add(back.multiply(2.0)), back);
        }
    }

    /** The Cinder went on by one step. */
    public void cinderFlew(CinderEntity ball, Vec3d from) {
        boolean isSpare = carrier != null && !carrier.isRemoved() && hasOurCinder(carrier) || cinder().filter(other -> other != ball).isPresent();
        if (!isLive() || cinderIn > 0 || isSpare) {
            ball.discard();
            return;
        }
        cinder = ball;
        cinderLost = 0;
        for (Gate gate : field.gates()) {
            if (gate.crossedBy(from, ball.middle())) {
                ball.discard();
                score(gate, ball.thrower());
                return;
            }
        }
        ball.setVelocity(field.keepInside(ball.middle(), ball.getVelocity()));
        if (++cinderIdle > LEFT_ALONE) {
            ball.discard();
            toss();
        }
    }

    public boolean mayTake(LivingEntity taker, CinderEntity ball) {
        return isLive() && ball.match() == id && has(taker);
    }

    /**
     * Somebody grabs at the Cinder in a rival's arms.
     *
     * @param chance how likely they are to get at it, from 0 to 1
     * @return whether the carrier lost it
     */
    public boolean tackle(LivingEntity grabber, LivingEntity victim, float chance) {
        if (!isLive() || victim != carrier || !has(grabber) || areMates(grabber, victim) || Carrying.has(grabber)
                || resting.getOrDefault(grabber.getUuid(), 0) > age
                || grabber.getBoundingBox().getCenter().distanceTo(victim.getBoundingBox().getCenter()) > TACKLE_REACH) {
            return false;
        }
        resting.put(grabber.getUuid(), age + TACKLE_REST);
        Vec3d push = victim.getPos().subtract(grabber.getPos()).normalize();
        if (random.nextFloat() >= chance) {
            BUMP.playOn(victim);
            return false;
        }
        resting.put(victim.getUuid(), age + TACKLE_REST);
        if (random.nextFloat() < SNATCHED_WHOLE) {
            Carrying.give(grabber, Carrying.takeFrom(victim));
            carrier = grabber;
            carriedFrom = null;
        } else {
            Carrying.knockLoose(victim, push);
            carrier = null;
        }
        if (victim.getVehicle() instanceof BroomEntity broom) {
            broom.knock(push.multiply(0.18));
        }
        SNATCH.playOn(grabber);
        return true;
    }

    private void score(Gate gate, @Nullable UUID scorer) {
        Team team = gate.end() == home.end() ? away : home;
        int points = gate.kind().points() * (phase == MatchPhase.LAST_LIGHT ? 2 : 1);
        team.add(points);
        cinder = null;
        cinderIn = CINDER_RETURNS;
        House house = team.house();
        Vec3d at = gate.middle();
        SCORED.playAt(world, at);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.RIPPLE, at).target(at.add(gate.outwards()))
                .colors(house.baseColor(), house.lightColor()).intensity((float) gate.kind().radius()).ticks(30).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, at).intensity(1.0F).ticks(24).build());
        SpellVfx.broadcast(world, new FloatingTextPayload(at.add(0.0, gate.kind().radius() + 1.6, 0.0), Text.literal("+" + points), Text.empty(),
                house.lightColor(), 3.2F, 50));
        crowd.horn(1.1F);
        crowd.cheer(house, 70);
        crowd.fireworks(house, 3 + gate.kind().ordinal() * 2, 7);
        tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.GOAL, Optional.of(house), points)));
        if (scorer != null && world.getEntity(scorer) instanceof LivingEntity body) {
            Text name = body.getDisplayName();
            boolean own = member(body).filter(member -> member.team() != team).isPresent();
            tellPlayers(Text.translatable("message.wizardingcraft.galeball." + (own ? "own_goal" : "goal"), name, house.displayName(), points));
        }
    }

    // The Straystar.

    private void followStar() {
        if (starIsGone || phase != MatchPhase.PLAYING || star != null || --starIn > 0) {
            return;
        }
        star = new StraystarEntity(ModEntities.STRAYSTAR, world);
        star.setMatch(id);
        double side = random.nextBoolean() ? 1.0 : -1.0;
        star.setPosition(field.at((random.nextDouble() - 0.5) * 40.0, 24.0, side * 14.0));
        star.setVelocity(field.way(random.nextDouble() - 0.5, -0.4, -side));
        world.spawnEntity(star);
        SIGHTED.playAt(world, star.middle());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, star.middle()).colors(0xFFD24A, 0xFFF7D6).intensity(2.2F).ticks(16).build());
        tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.STRAYSTAR_SIGHTED, Optional.empty(), 0)));
    }

    /**
     * Somebody has the Straystar in their hand.
     *
     * @return whether they may keep it
     */
    public boolean starCaught(LivingEntity seeker) {
        Member member = members.get(seeker.getUuid());
        if (phase != MatchPhase.PLAYING || member == null) {
            return false;
        }
        Team team = member.team();
        team.add(STAR_POINTS);
        starIsGone = true;
        star = null;
        SpellVfx.broadcast(world, new FloatingTextPayload(seeker.getPos().add(0.0, 3.4, 0.0), Text.literal("+" + STAR_POINTS), Text.empty(), 0xFFE27A, 3.6F, 60));
        crowd.cheer(team.house(), 90);
        crowd.fireworks(team.house(), 8, 6);
        tellPlayers(Text.translatable("message.wizardingcraft.galeball.star", seeker.getDisplayName(), team.house().displayName(), STAR_POINTS));
        tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.STRAYSTAR_CAUGHT, Optional.of(team.house()), STAR_POINTS)));
        beginLastLight();
        return true;
    }

    // The end.

    /** The fires go out one after another, and from now on everything counts double. */
    private void beginLastLight() {
        enter(MatchPhase.LAST_LIGHT, LAST_LIGHT_TICKS);
        starIsGone = true;
        star().ifPresent(Entity::discard);
        star = null;
        DUSK.playAt(world, field.at(0.0, 10.0, 0.0));
        crowd.horn(0.7F);
        dim(true);
        tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.LAST_LIGHT, Optional.empty(), 0)));
    }

    /** Puts the lights around the field out, or lights them again, in a wave that starts in the middle. */
    private void dim(boolean dims) {
        dark = dims;
        for (BlockPos drawn : GaleballField.drawnLights()) {
            BlockPos place = field.place(drawn);
            SpellTimers.after(world, waveTo(drawn), () -> switchLight(place, dims));
        }
        for (BlockPos drawn : GaleballField.drawnBeacons()) {
            BlockPos place = field.place(drawn);
            SpellTimers.after(world, waveTo(drawn), () -> switchBeacon(place, dims));
        }
    }

    private static int waveTo(BlockPos drawn) {
        return 1 + (int) (Math.hypot(drawn.getX(), drawn.getZ()) * 0.7);
    }

    /** Only where the light was, or where it should be. Somebody may have built something there since. */
    private void switchLight(BlockPos place, boolean out) {
        BlockState state = world.getBlockState(place);
        if (out ? state.isOf(Blocks.LIGHT) : state.isAir()) {
            world.setBlockState(place, out ? Blocks.AIR.getDefaultState() : Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 15), Block.NOTIFY_LISTENERS);
        }
    }

    private void switchBeacon(BlockPos place, boolean out) {
        BlockState state = world.getBlockState(place);
        if (state.getBlock() instanceof BrazierBlock) {
            BrazierBlock.setLit(world, place, state, !out);
        }
    }

    private void finish() {
        enter(MatchPhase.FINISHED, FINALE_TICKS);
        clearBalls();
        crowd.horn(0.85F);
        SpellTimers.after(world, 26, () -> crowd.horn(1.05F));
        Optional<Team> winner = winner();
        if (winner.isPresent()) {
            House house = winner.get().house();
            HousePointsState.add(world.getServer(), house, HOUSE_POINTS);
            crowd.cheer(house, 160);
            crowd.fireworks(house, 26, 7);
            SpellTimers.after(world, 24, () -> crowd.emblem(house));
            tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.VICTORY, Optional.of(house), HOUSE_POINTS)));
            tellPlayers(Text.translatable("message.wizardingcraft.galeball.victory", house.displayName(), home.score(), away.score(), HOUSE_POINTS));
        } else {
            crowd.cheer(home.house(), 80);
            crowd.fireworks(home.house(), 8, 14);
            crowd.fireworks(away.house(), 8, 14);
            tellScore(Optional.of(new MatchAnnouncement(MatchAnnouncement.Kind.DRAW, Optional.empty(), 0)));
            tellPlayers(Text.translatable("message.wizardingcraft.galeball.draw", home.score(), away.score()));
        }
    }

    /** The team that is ahead, if there is one. */
    public Optional<Team> winner() {
        if (home.score() == away.score()) {
            return Optional.empty();
        }
        return Optional.of(home.score() > away.score() ? home : away);
    }

    private void celebrate() {
        if (ticksLeft == FINALE_TICKS - 60) {
            winner().ifPresent(team -> crowd.cheer(team.house(), 100));
        }
        if (ticksLeft <= 0) {
            close();
        }
    }

    private void clearBalls() {
        for (EntityType<? extends BallEntity> kind : List.of(ModEntities.CINDER, ModEntities.THUNDERHEAD, ModEntities.STRAYSTAR)) {
            for (BallEntity ball : world.getEntitiesByType(kind, ball -> ball.match() == id)) {
                SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, ball.middle()).colors(0xFFE27A, 0xFFFFFF).intensity(0.8F).ticks(10).build());
                ball.discard();
            }
        }
        present.stream().filter(this::hasOurCinder).forEach(Carrying::takeFrom);
        cinder = null;
        carrier = null;
        star = null;
    }

    /** Clears everything away, at once. */
    public void close() {
        if (over) {
            return;
        }
        over = true;
        clearBalls();
        for (UUID who : members.keySet()) {
            Entity body = world.getEntity(who);
            if (body instanceof FlyerEntity flyer) {
                flyer.leave();
            } else if (body != null && body.getVehicle() instanceof BroomEntity broom) {
                broom.hold(false);
            }
        }
        if (dark) {
            dark = false;
            GaleballField.drawnLights().forEach(drawn -> switchLight(field.place(drawn), false));
            GaleballField.drawnBeacons().forEach(drawn -> switchBeacon(field.place(drawn), false));
        }
        phase = MatchPhase.IDLE;
        ticksLeft = 0;
        tellScore(Optional.empty());
        crowd.leave();
        world.getChunkManager().removeTicket(TICKET, new ChunkPos(field.center()), TICKET_RADIUS, new ChunkPos(field.center()));
    }

    // What everybody hears about it.

    private void tellPlayers(Text news) {
        for (ServerPlayerEntity viewer : PlayerLookup.around(world, Vec3d.ofCenter(field.center()), SEES_SCOREBOARD)) {
            viewer.sendMessage(news, false);
        }
    }

    private void tellScore(Optional<MatchAnnouncement> news) {
        for (ServerPlayerEntity viewer : PlayerLookup.around(world, Vec3d.ofCenter(field.center()), SEES_SCOREBOARD)) {
            SpellVfx.send(viewer, new MatchHudPayload(phase, sideFor(viewer, home), sideFor(viewer, away), ticksLeft, closenessOfStar(viewer), news));
        }
    }

    private MatchHudPayload.Side sideFor(ServerPlayerEntity viewer, Team team) {
        return new MatchHudPayload.Side(team.house(), team.score(), member(viewer).filter(member -> member.team() == team).isPresent());
    }

    private float closenessOfStar(ServerPlayerEntity viewer) {
        return star().map(ball -> (float) (1.0 - ball.middle().distanceTo(viewer.getEyePos()) / StraystarEntity.HEARING)).orElse(0.0F);
    }

    /** Everybody on the field who plays in a certain position. */
    public List<LivingEntity> all(Team team, Position position) {
        return present.stream().filter(body -> member(body).filter(member -> member.team() == team && member.position() == position).isPresent()).toList();
    }
}
