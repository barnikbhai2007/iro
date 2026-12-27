package com.wizardingcraft.spell;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** What a bolt does when it lands, and how it gets there. */
public interface BoltImpact {
    /** It met a creature or an object. */
    void strike(SpellBoltEntity bolt, Entity target);

    /** It met a wall. */
    default void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        burst(bolt, beside(hit, 0.15), 0.55F);
    }

    default BoltFlight flight() {
        return BoltFlight.STRAIGHT;
    }

    /** A bolt that also does something to what it flies past. */
    interface Trailing extends BoltImpact {
        /** It went from one point to another in this tick and met nothing. */
        void pass(SpellBoltEntity bolt, Vec3d from, Vec3d to);
    }

    /** A star of light in the bolt's colours. */
    static void burst(SpellBoltEntity bolt, Vec3d at, float size) {
        SpellVfx.broadcast((ServerWorld) bolt.getWorld(), SpellVfxPayload.builder(VfxType.BURST, at)
                .colorsOf(bolt.spell()).intensity(size * bolt.brilliance()).ticks(14).build());
    }

    /** A point just off the wall that was hit. */
    static Vec3d beside(BlockHitResult hit, double distance) {
        return hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(distance));
    }
}
