package com.wizardingcraft.spell;

import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;

/** What a bolt does when it lands. */
public interface BoltImpact {
    /** It met a creature or an object. */
    void strike(SpellBoltEntity bolt, Entity target);

    /** It met a wall. */
    default void splash(SpellBoltEntity bolt, BlockHitResult hit) {
        burst(bolt, hit.getPos().add(Vec3d.of(hit.getSide().getVector()).multiply(0.15)), 0.55F);
    }

    /** A star of light in the bolt's colours. */
    static void burst(SpellBoltEntity bolt, Vec3d at, float size) {
        SpellVfx.broadcast((ServerWorld) bolt.getWorld(), SpellVfxPayload.builder(VfxType.BURST, at)
                .colorsOf(bolt.spell()).intensity(size * bolt.brilliance()).ticks(14).build());
    }
}
