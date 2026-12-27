package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/** The ways magic can hurt. What each one does is in {@code data/wizardingcraft/damage_type}. */
public final class ModDamageTypes {
    public static final RegistryKey<DamageType> BOLT = of("bolt");
    public static final RegistryKey<DamageType> FLAME = of("flame");
    public static final RegistryKey<DamageType> BRINE = of("brine");
    public static final RegistryKey<DamageType> BLAST = of("blast");
    public static final RegistryKey<DamageType> BLEED = of("bleed");
    public static final RegistryKey<DamageType> ECLIPSE = of("eclipse");
    public static final RegistryKey<DamageType> THUNDERCLAP = of("thunderclap");
    /** The cold around a Snuffer. */
    public static final RegistryKey<DamageType> CHILL = of("chill");
    /** Teeth of a Saltwyrm. */
    public static final RegistryKey<DamageType> FANG = of("fang");

    private static final Set<RegistryKey<DamageType>> SPELLS = Set.of(BOLT, FLAME, BRINE, BLAST, BLEED, ECLIPSE);

    private ModDamageTypes() {
    }

    /**
     * @param source   what touched the victim, such as the bolt
     * @param attacker who is to blame, or null
     */
    public static DamageSource source(RegistryKey<DamageType> type, Entity source, @Nullable Entity attacker) {
        return source.getDamageSources().create(type, source, attacker);
    }

    public static boolean isSpell(DamageSource source) {
        return source.getTypeRegistryEntry().getKey().filter(SPELLS::contains).isPresent();
    }

    /** Harm that comes from the victim's own condition, with nobody to blame. */
    public static DamageSource of(Entity victim, RegistryKey<DamageType> type) {
        return victim.getDamageSources().create(type);
    }

    private static RegistryKey<DamageType> of(String name) {
        return RegistryKey.of(RegistryKeys.DAMAGE_TYPE, WizardingCraft.id(name));
    }
}
