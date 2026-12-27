package com.wizardingcraft.advancement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancement.criterion.AbstractCriterion;
import net.minecraft.predicate.entity.EntityPredicate;
import net.minecraft.predicate.entity.LootContextPredicate;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Optional;

/** Lets advancements ask for a {@link Deed}. */
public final class DeedCriterion extends AbstractCriterion<DeedCriterion.Conditions> {
    @Override
    public Codec<Conditions> getConditionsCodec() {
        return Conditions.CODEC;
    }

    void trigger(ServerPlayerEntity player, Deed done) {
        trigger(player, conditions -> conditions.deed() == done);
    }

    public record Conditions(Optional<LootContextPredicate> player, Deed deed) implements AbstractCriterion.Conditions {
        public static final Codec<Conditions> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.LOOT_CONTEXT_PREDICATE_CODEC.optionalFieldOf("player").forGetter(Conditions::player),
                Deed.CODEC.fieldOf("deed").forGetter(Conditions::deed)
        ).apply(instance, Conditions::new));
    }
}
