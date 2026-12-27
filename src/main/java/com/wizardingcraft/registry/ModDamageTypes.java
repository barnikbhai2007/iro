package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import org.jetbrains.annotations.Nullable;

/** The ways magic can hurt. What each one does is in {@code data/wizardingcraft/damage_type}. */
public final class ModDamageTypes {
    public static final RegistryKey<DamageType> BOLT = of("bolt");
    public static final RegistryKey<DamageType> FLAME = of("flame");
    public static final RegistryKey<DamageType> BRINE = of("brine");

    private ModDamageTypes() {
    }

    /**
     * @param source   what touched the victim, such as the bolt
     * @param attacker who is to blame, or null
     */
    public static DamageSource source(RegistryKey<DamageType> type, Entity source, @Nullable Entity attacker) {
        return source.getDamageSources().create(type, source, attacker);
    }

    private static RegistryKey<DamageType> of(String name) {
        return RegistryKey.of(RegistryKeys.DAMAGE_TYPE, WizardingCraft.id(name));
    }
}
