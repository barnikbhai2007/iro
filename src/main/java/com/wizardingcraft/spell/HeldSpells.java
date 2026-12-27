package com.wizardingcraft.spell;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Keeps held spells going from tick to tick, and ends them when the caster lets go or no longer can. */
public final class HeldSpells {
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final Map<UUID, Hold> HOLDS = new HashMap<>();

    private static final class Hold {
        private final SpellEffect effect;
        private final HeldSpell spell;
        private SpellCastContext cast;
        private int ticks;

        private Hold(SpellEffect effect, HeldSpell spell, SpellCastContext cast) {
            this.effect = effect;
            this.spell = spell;
            this.cast = cast;
        }
    }

    private HeldSpells() {
    }

    public static void registerLifecycle() {
        ServerTickEvents.END_SERVER_TICK.register(HeldSpells::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> HOLDS.clear());
    }

    static void start(SpellEffect effect, HeldSpell spell, SpellCastContext cast) {
        HOLDS.put(cast.caster().getUuid(), new Hold(effect, spell, cast));
    }

    public static boolean isHolding(Entity caster) {
        return HOLDS.containsKey(caster.getUuid());
    }

    /** What somebody is holding at the moment, if it is of the given kind. */
    public static <T extends HeldSpell> @Nullable T find(Entity caster, Class<T> kind) {
        Hold hold = HOLDS.get(caster.getUuid());
        return hold != null && kind.isInstance(hold.spell) ? kind.cast(hold.spell) : null;
    }

    /** Mana drained each tick by whatever this player is holding, or zero. */
    public static float upkeepPerTick(ServerPlayerEntity player) {
        Hold hold = HOLDS.get(player.getUuid());
        return hold == null ? 0.0F : upkeepPerTick(hold.cast);
    }

    private static float upkeepPerTick(SpellCastContext cast) {
        return cast.spell().manaPerSecond() / TICKS_PER_SECOND * cast.focus().manaMultiplier(cast.focusStack());
    }

    static void scroll(ServerPlayerEntity player, int steps) {
        HeldSpell.Scrollable spell = find(player, HeldSpell.Scrollable.class);
        if (spell != null) {
            spell.scroll(steps);
        }
    }

    /**
     * Ends whatever this player is holding.
     *
     * @param aim where they were aiming when they let go, or null if they were interrupted
     */
    static void end(ServerPlayerEntity player, @Nullable Vec3d aim) {
        Hold hold = HOLDS.remove(player.getUuid());
        if (hold == null) {
            return;
        }
        SpellCastContext last = aim == null ? hold.cast : hold.cast.aimedAlong(aim);
        hold.spell.end(last, hold.ticks);
        if (hold.effect instanceof SpellEffect.Channel) {
            SpellCastService.rest(last);
        } else if (hold.effect instanceof SpellEffect.Charge charge && aim != null) {
            SpellCastContext charged = last.chargedFor(Math.min(hold.ticks, last.spell().maxChargeTicks()));
            SpellCastService.settle(charged, charge.release(charged));
        }
    }

    private static void tick(MinecraftServer server) {
        for (Hold hold : List.copyOf(HOLDS.values())) {
            ServerPlayerEntity caster = hold.cast.caster();
            if (!canGoOn(hold)) {
                end(caster, null);
                continue;
            }
            hold.ticks++;
            hold.cast = hold.cast.aimedAlong(caster.getRotationVector());
            if (!hold.spell.tick(hold.cast, hold.ticks)) {
                end(caster, null);
            }
        }
    }

    private static boolean canGoOn(Hold hold) {
        ServerPlayerEntity caster = hold.cast.caster();
        if (caster.isRemoved() || caster.isDisconnected() || SpellCastService.findHindrance(caster) != null) {
            return false;
        }
        return ItemStack.areItemsAndComponentsEqual(SpellCastService.heldFocus(caster), hold.cast.focusStack())
                && SpellCastService.manaOf(caster) >= upkeepPerTick(hold.cast);
    }
}
