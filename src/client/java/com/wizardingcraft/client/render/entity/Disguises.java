package com.wizardingcraft.client.render.entity;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.effect.MummeryEffect;
import com.wizardingcraft.item.artifact.FogweaveMantleItem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;

import java.util.stream.IntStream;

/** What others see of somebody who drank Mummer's Draught or wears a Fogweave Mantle. */
public final class Disguises {
    private static final SkinTextures[] FACES = IntStream.range(0, Brew.FACES).mapToObj(Disguises::skin).toArray(SkinTextures[]::new);

    private Disguises() {
    }

    private static SkinTextures skin(int face) {
        return new SkinTextures(WizardingCraft.id("textures/entity/mummer/" + face + ".png"), null, null, null, SkinTextures.Model.WIDE, true);
    }

    /** The skin somebody is seen with. */
    public static SkinTextures of(AbstractClientPlayerEntity player, SkinTextures own) {
        int face = MummeryEffect.faceOf(player);
        return face > 0 ? FACES[(face - 1) % FACES.length] : own;
    }

    public static boolean isDisguised(LivingEntity entity) {
        return MummeryEffect.faceOf(entity) > 0;
    }

    /** Whether nothing at all is seen of this entity, not even a shadow. Whoever wears the mantle still sees a hint of themselves. */
    public static boolean isGone(Entity entity) {
        return entity instanceof LivingEntity wearer && FogweaveMantleItem.hides(wearer) && !isOwn(entity);
    }

    private static boolean isOwn(Entity entity) {
        return entity == MinecraftClient.getInstance().getCameraEntity();
    }

    /** Whether somebody sees through their own mantle. */
    public static boolean isFaint(LivingEntity entity) {
        return isOwn(entity) && FogweaveMantleItem.hides(entity);
    }

    /** Armour and cloaks would give a mummer away, but what they hold is seen. The mantle hides all of it. */
    public static boolean shows(FeatureRenderer<?, ?> feature, LivingEntity wearer) {
        return !FogweaveMantleItem.hides(wearer) && (!isDisguised(wearer) || feature instanceof HeldItemFeatureRenderer<?, ?>);
    }
}
