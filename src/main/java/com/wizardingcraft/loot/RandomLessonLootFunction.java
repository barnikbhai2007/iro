package com.wizardingcraft.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModLoot;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.item.ItemStack;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.context.LootContext;
import net.minecraft.loot.function.ConditionalLootFunction;
import net.minecraft.loot.function.LootFunctionType;
import net.minecraft.util.Util;

import java.util.List;

/** Writes a spell on a lesson page: one that nobody starts with, and a forbidden one only where the loot table allows it. */
public class RandomLessonLootFunction extends ConditionalLootFunction {
    public static final MapCodec<RandomLessonLootFunction> CODEC = RecordCodecBuilder.mapCodec(instance -> addConditionsField(instance)
            .and(Codec.BOOL.optionalFieldOf("forbidden", false).forGetter(function -> function.forbidden))
            .apply(instance, RandomLessonLootFunction::new));

    private final boolean forbidden;

    private RandomLessonLootFunction(List<LootCondition> conditions, boolean forbidden) {
        super(conditions);
        this.forbidden = forbidden;
    }

    /** @param forbidden whether forbidden spells may turn up too */
    public static ConditionalLootFunction.Builder<?> builder(boolean forbidden) {
        return builder(conditions -> new RandomLessonLootFunction(conditions, forbidden));
    }

    @Override
    protected ItemStack process(ItemStack page, LootContext context) {
        List<SpellDefinition> lessons = SpellCatalog.all().stream()
                .filter(spell -> !spell.starter() && (forbidden || !spell.forbidden()))
                .toList();
        page.set(ModComponents.LESSON, Util.getRandom(lessons, context.getRandom()).id());
        return page;
    }

    @Override
    public LootFunctionType<RandomLessonLootFunction> getType() {
        return ModLoot.RANDOM_LESSON;
    }
}
