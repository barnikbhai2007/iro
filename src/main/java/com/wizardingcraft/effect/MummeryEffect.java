package com.wizardingcraft.effect;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModAttributes;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;

/**
 * Mummer's Draught: somebody else's face, no armour to be seen and no name overhead. The level says whose face.
 * It travels as an attribute, because the game tells every client about those, but not about the effects of others.
 */
public class MummeryEffect extends StatusEffect {
    private static final SoundMix CHANGE = SoundMix.of(SoundEvents.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.9F, 1.2F).and(SoundEvents.ITEM_ARMOR_EQUIP_LEATHER.value(), 0.8F, 0.8F);

    public MummeryEffect() {
        super(StatusEffectCategory.BENEFICIAL, Brew.MUMMERS_DRAUGHT.color());
        addAttributeModifier(ModAttributes.DISGUISE, WizardingCraft.id("effect.mummery"), 1.0, EntityAttributeModifier.Operation.ADD_VALUE);
    }

    /** Whose face somebody wears, counted from 1, or 0 for their own. */
    public static int faceOf(LivingEntity entity) {
        return entity.getAttributes().hasAttribute(ModAttributes.DISGUISE) ? (int) entity.getAttributeValue(ModAttributes.DISGUISE) : 0;
    }

    @Override
    public void onApplied(LivingEntity entity, int amplifier) {
        super.onApplied(entity, amplifier);
        puff(entity);
    }

    @Override
    public boolean canApplyUpdateEffect(int duration, int amplifier) {
        return duration == 1;
    }

    @Override
    public boolean applyUpdateEffect(LivingEntity entity, int amplifier) {
        puff(entity);
        return true;
    }

    /** Smoke hides the moment of the change. */
    private static void puff(LivingEntity entity) {
        if (entity.getWorld() instanceof ServerWorld world) {
            CHANGE.playOn(entity);
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BREW_CLOUD, VfxPoint.on(entity, 0.1))
                    .colors(Brew.MUMMERS_DRAUGHT.color(), Brew.MUMMERS_DRAUGHT.shine()).intensity(1.1F).ticks(24).build());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(entity, 0.1))
                    .colors(Brew.MUMMERS_DRAUGHT.shine(), Brew.MUMMERS_DRAUGHT.color()).intensity(0.8F).ticks(18).build());
        }
    }
}
