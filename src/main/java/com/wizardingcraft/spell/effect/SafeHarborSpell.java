package com.wizardingcraft.spell.effect;

import com.wizardingcraft.entity.spell.SafeHarborEntity;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCastContext;
import com.wizardingcraft.spell.SpellCastResult;
import com.wizardingcraft.spell.SpellEffect;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import static com.wizardingcraft.spell.SpellTargeting.findBlock;

/** Safe Harbor: a lamp-house of light that keeps the storm outside. */
public final class SafeHarborSpell implements SpellEffect.Tap {
    private static final double GROUND_SEARCH = 6.0;

    private static final SoundMix RAISE = SoundMix.of(SoundEvents.BLOCK_BEACON_ACTIVATE, 1.4F, 1.2F)
            .and(SoundEvents.BLOCK_BELL_RESONATE, 1.0F, 0.8F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.4F, 0.7F)
            .and(SoundEvents.ENTITY_ILLUSIONER_PREPARE_MIRROR, 0.8F, 0.8F);

    @Override
    public SpellCastResult cast(SpellCastContext cast) {
        // Cast in the air, it still stands on the ground, if there is any not too far down.
        Vec3d feet = cast.caster().getPos();
        HitResult ground = findBlock(cast.caster(), feet.add(0.0, 0.1, 0.0), feet.add(0.0, -GROUND_SEARCH, 0.0), RaycastContext.FluidHandling.ANY);
        SafeHarborEntity.raise(cast, ground.getType() == HitResult.Type.MISS ? feet : ground.getPos());
        RAISE.playOn(cast.caster());
        return SpellCastResult.SUCCESS;
    }
}
