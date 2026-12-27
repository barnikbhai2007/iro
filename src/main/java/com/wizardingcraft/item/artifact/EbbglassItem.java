package com.wizardingcraft.item.artifact;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.item.artifact.EbbMemory.Moment;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellTimers;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Turn it, and the water runs upward: you are where you were five seconds ago, and as well as you were. */
public class EbbglassItem extends Item {
    public static final int COOLDOWN_TICKS = 600;
    /** So much has to be written down before it is worth turning. */
    private static final int LEAST_TICKS = 20;
    private static final int GOLD = 0xFFCB47;
    private static final int FOAM = 0xBDF3FF;
    private static final float DIAL = 1.5F;
    private static final int DIAL_TICKS = 28;
    private static final int TRAIL_PIECES = 8;
    private static final SoundMix TURN = SoundMix.of(SoundEvents.BLOCK_BEACON_DEACTIVATE, 0.8F, 1.5F).and(SoundEvents.BLOCK_BELL_RESONATE, 0.8F, 1.7F)
            .and(SoundEvents.ENTITY_PLAYER_SPLASH_HIGH_SPEED, 0.4F, 1.6F);
    private static final SoundMix TICK = SoundMix.of(SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 0.9F, 1.6F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6F, 1.5F);

    public EbbglassItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!(user instanceof ServerPlayerEntity player)) {
            return TypedActionResult.success(stack);
        }
        List<Moment> memory = new ArrayList<>(EbbMemory.of(player));
        ServerWorld then = memory.size() < LEAST_TICKS ? null : player.server.getWorld(memory.getFirst().world());
        if (then == null) {
            player.sendMessage(Text.translatable("message.wizardingcraft.ebbglass.empty"), true);
            return TypedActionResult.fail(stack);
        }
        turnBack(player, memory, then);
        player.getItemCooldownManager().set(this, COOLDOWN_TICKS);
        player.incrementStat(Stats.USED.getOrCreateStat(this));
        return TypedActionResult.success(stack);
    }

    private static void turnBack(ServerPlayerEntity player, List<Moment> memory, ServerWorld then) {
        Moment start = memory.getFirst();
        ServerWorld now = player.getServerWorld();
        ring(now, player.getPos());
        if (then == now) {
            trail(now, memory);
        }
        EbbMemory.of(player).clear();
        player.stopRiding();
        player.teleport(then, start.pos().x, start.pos().y, start.pos().z, start.yaw(), start.pitch());
        player.setVelocity(Vec3d.ZERO);
        player.velocityModified = true;
        player.fallDistance = 0.0F;
        player.extinguish();
        player.setHealth(Math.max(1.0F, start.health()));
        player.getHungerManager().setFoodLevel(start.food());
        WizardDataManager.update(player, data -> data.withMana(start.mana()));
        ring(then, start.pos());
        SpellVfx.send(player, SpellVfxPayload.builder(VfxType.FLASH, start.pos()).colors(GOLD, FOAM).intensity(0.55F).ticks(16).build());
        for (int beat = 1; beat <= 5; beat++) {
            SpellTimers.after(then, beat * 4, () -> TICK.playAt(then, start.pos()));
        }
    }

    private static void ring(ServerWorld world, Vec3d pos) {
        TURN.playAt(world, pos);
        Vec3d middle = pos.add(0.0, 1.0, 0.0);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.EBB, middle).colors(GOLD, FOAM).intensity(DIAL).ticks(DIAL_TICKS).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, middle).intensity(0.9F).ticks(DIAL_TICKS).build());
    }

    /** A golden thread along the way that is being taken back. */
    private static void trail(ServerWorld world, List<Moment> memory) {
        for (int piece = 0; piece < TRAIL_PIECES; piece++) {
            Vec3d from = memory.get((memory.size() - 1) * (piece + 1) / TRAIL_PIECES).pos().add(0.0, 1.0, 0.0);
            Vec3d to = memory.get((memory.size() - 1) * piece / TRAIL_PIECES).pos().add(0.0, 1.0, 0.0);
            if (from.squaredDistanceTo(to) > 0.04) {
                SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.ARC, from).target(to).colors(GOLD, FOAM).intensity(0.0F).ticks(18).build());
            }
        }
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable("tooltip.wizardingcraft.ebbglass").formatted(Formatting.GRAY));
        tooltip.add(Text.translatable("tooltip.wizardingcraft.spell.cooldown", COOLDOWN_TICKS / 20).formatted(Formatting.DARK_AQUA));
    }
}
