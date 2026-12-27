package com.wizardingcraft.post;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.creature.PostPuffinEntity;
import com.wizardingcraft.network.payload.OpenPostPayload;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.travel.Tidewell;
import com.wizardingcraft.travel.TidewellNetwork;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Letters and parcels by puffin: it takes what you hold, flies up out of sight and comes down where it is wanted. */
public final class PuffinPost {
    private static final double REACH = 7.0;
    private static final int SHORTEST_FLIGHT = 30;
    private static final int LONGEST_FLIGHT = 110;
    private static final double BLOCKS_PER_TICK = 12.0;
    /** How long it waits before it looks for its sender again, if they are not in the game. */
    private static final int WAITS = 100;

    /** Where it comes into sight: this far away, and this far up. */
    private static final double COMES_FROM = 9.0;
    private static final double COMES_FROM_ABOVE = 6.0;

    private PuffinPost() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (server.getTickManager().shouldTick()) {
                PostOffice office = PostOffice.get(server);
                office.takeDue(now(server)).forEach(flight -> land(server, office, flight));
            }
        });
    }

    private static long now(MinecraftServer server) {
        return server.getOverworld().getTime();
    }

    /** Shows somebody the list of all places their puffin could fly to. */
    public static void ask(ServerPlayerEntity sender, PostPuffinEntity puffin) {
        SpellVfx.send(sender, new OpenPostPayload(puffin.getId(), addresses(sender)));
    }

    /** Other players by their names, and then the wells that the sender knows, the nearest ones first. */
    public static List<PostAddress> addresses(ServerPlayerEntity sender) {
        List<PostAddress> addresses = new ArrayList<>(sender.server.getPlayerManager().getPlayerList().stream().filter(player -> player != sender)
                .map(PuffinPost::of).sorted(Comparator.comparing(PostAddress::name, String.CASE_INSENSITIVE_ORDER)).toList());
        TidewellNetwork network = TidewellNetwork.get(sender.server);
        WizardDataManager.get(sender).knownTidewells().stream().flatMap(id -> network.find(id).stream())
                .sorted(Comparator.comparingDouble(well -> well.dimension().equals(sender.getWorld().getRegistryKey()) ? well.pool().getSquaredDistance(sender.getPos()) : Double.MAX_VALUE))
                .map(well -> new PostAddress(false, well.id(), well.name())).forEach(addresses::add);
        return addresses;
    }

    public static PostAddress of(ServerPlayerEntity player) {
        return new PostAddress(true, player.getUuid(), player.getGameProfile().getName());
    }

    /** The sender has chosen where to. What they hold in their main hand goes into the satchel. */
    public static void send(ServerPlayerEntity sender, int puffinId, UUID destination) {
        PostAddress to = addresses(sender).stream().filter(address -> address.id().equals(destination)).findFirst().orElse(null);
        if (to == null || !(sender.getWorld().getEntityById(puffinId) instanceof PostPuffinEntity puffin) || !puffin.isAlive()
                || !puffin.isOwner(sender) || puffin.isBusy() || !puffin.isInRange(sender, REACH)) {
            sender.sendMessage(Text.translatable("message.wizardingcraft.post.not_now"), true);
            return;
        }
        ItemStack parcel = sender.getMainHandStack();
        if (parcel.isEmpty()) {
            sender.sendMessage(Text.translatable("message.wizardingcraft.post.nothing"), true);
            return;
        }
        puffin.takeOff(parcel.copy(), of(sender), to);
        parcel.setCount(0);
        sender.sendMessage(Text.translatable("message.wizardingcraft.post.sent", to.displayName()), true);
        sender.getServerWorld().playSound(null, puffin.getX(), puffin.getY(), puffin.getZ(), SoundEvents.ITEM_BUNDLE_INSERT, SoundCategory.NEUTRAL, 1.2F, 1.0F);
    }

    /** Called by a puffin that has climbed out of sight. */
    public static void vanish(PostPuffinEntity puffin, ItemStack parcel, PostAddress sender, PostAddress to) {
        MinecraftServer server = puffin.getServer();
        if (server == null) {
            return;
        }
        NbtCompound saved = new NbtCompound();
        if (puffin.saveSelfNbt(saved)) {
            PostOffice.get(server).add(new PostFlight(saved, parcel, sender, to, now(server) + flightTicks(server, puffin, to)));
            puffin.discard();
        }
    }

    private static int flightTicks(MinecraftServer server, Entity puffin, PostAddress to) {
        Vec3d there = null;
        if (to.person()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(to.id());
            there = player == null || player.getWorld() != puffin.getWorld() ? null : player.getPos();
        } else {
            Tidewell well = TidewellNetwork.get(server).find(to.id()).orElse(null);
            there = well == null || !well.dimension().equals(puffin.getWorld().getRegistryKey()) ? null : well.arrivalPos();
        }
        return there == null ? LONGEST_FLIGHT : MathHelper.clamp((int) (there.distanceTo(puffin.getPos()) / BLOCKS_PER_TICK) + SHORTEST_FLIGHT, SHORTEST_FLIGHT, LONGEST_FLIGHT);
    }

    private static void land(MinecraftServer server, PostOffice office, PostFlight flight) {
        if (flight.to().person()) {
            ServerPlayerEntity player = server.getPlayerManager().getPlayer(flight.to().id());
            if (player != null && player.isAlive()) {
                appear(player.getServerWorld(), player.getPos(), flight);
            } else {
                // Nobody there. A letter goes back to its sender, and the puffin waits for them if need be.
                office.add(flight.isGoingHome() ? flight.delayed(now(server) + WAITS) : flight.turnedBack(now(server) + SHORTEST_FLIGHT));
            }
            return;
        }
        Tidewell well = TidewellNetwork.get(server).find(flight.to().id()).orElse(null);
        ServerWorld world = well == null ? null : server.getWorld(well.dimension());
        if (world == null) {
            office.add(flight.turnedBack(now(server) + SHORTEST_FLIGHT));
        } else if (world.shouldTickEntity(well.arrival())) {
            appear(world, well.arrivalPos(), flight);
        } else {
            // Nobody is near enough to see it, so it is simply there.
            putDown(world, well.arrivalPos(), flight.parcel());
            office.add(new PostFlight(flight.puffin(), ItemStack.EMPTY, flight.sender(), flight.sender(), now(server) + SHORTEST_FLIGHT));
        }
    }

    public static void putDown(ServerWorld world, Vec3d at, ItemStack parcel) {
        if (!parcel.isEmpty()) {
            // Reading the chunk makes sure that there is somewhere to put it.
            world.getChunk(BlockPos.ofFloored(at));
            ItemEntity lying = new ItemEntity(world, at.x, at.y + 0.3, at.z, parcel, 0.0, 0.1, 0.0);
            lying.setNeverDespawn();
            world.spawnEntity(lying);
        }
    }

    private static void appear(ServerWorld world, Vec3d at, PostFlight flight) {
        PostPuffinEntity puffin = restore(world, flight.puffin());
        if (puffin == null) {
            putDown(world, at, flight.parcel());
            return;
        }
        Vec3d from = comesInFrom(world, at, puffin);
        puffin.refreshPositionAndAngles(from.x, from.y, from.z, (float) Math.toDegrees(Math.atan2(from.x - at.x, at.z - from.z)), 0.0F);
        puffin.comeDown(flight.parcel(), flight.sender(), flight.to(), at);
        world.spawnEntity(puffin);
    }

    private static @Nullable PostPuffinEntity restore(ServerWorld world, NbtCompound saved) {
        return EntityType.getEntityFromNbt(saved, world).orElse(null) instanceof PostPuffinEntity puffin ? puffin : ModEntities.POST_PUFFIN.create(world);
    }

    /** Somewhere in the open air, or right above the place if it is a small room. */
    private static Vec3d comesInFrom(ServerWorld world, Vec3d at, PostPuffinEntity puffin) {
        for (int attempt = 0; attempt < 12; attempt++) {
            float around = world.random.nextFloat() * MathHelper.TAU;
            double share = 1.0 - attempt / 14.0;
            Vec3d spot = at.add(COMES_FROM * share * MathHelper.cos(around), 1.0 + COMES_FROM_ABOVE * share, COMES_FROM * share * MathHelper.sin(around));
            // Beyond the edge of what moves at all it would hang in the air.
            if (world.shouldTickEntity(BlockPos.ofFloored(spot)) && world.isSpaceEmpty(puffin, puffin.getDimensions(puffin.getPose()).getBoxAt(spot))) {
                return spot;
            }
        }
        return at.add(0.0, 1.2, 0.0);
    }
}
