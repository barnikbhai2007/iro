package com.wizardingcraft.brewing;

import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModStatusEffects;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.text.Text;
import net.minecraft.util.StringIdentifiable;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The five brews of the stillroom: what goes in, what it looks like, and what it does. */
public enum Brew implements StringIdentifiable {
    KELPMEND_TONIC("kelpmend_tonic", 0x35C447, 0xC6FF8A, false, BrewPart.MUSHROOM, BrewPart.HONEY, BrewPart.MELON) {
        @Override
        public List<StatusEffectInstance> effects(LivingEntity drinker) {
            return List.of(new StatusEffectInstance(StatusEffects.INSTANT_HEALTH, 1, 1), new StatusEffectInstance(StatusEffects.ABSORPTION, 2 * MINUTE, 1));
        }
    },
    FAIRWIND_CORDIAL("fairwind_cordial", 0xFFC62E, 0xFFF3B0, false, BrewPart.GOLD, BrewPart.GLOWSTONE, BrewPart.BLAZE, BrewPart.RABBIT_FOOT) {
        @Override
        public List<StatusEffectInstance> effects(LivingEntity drinker) {
            return List.of(new StatusEffectInstance(ModStatusEffects.FAIRWIND, 3 * MINUTE), new StatusEffectInstance(StatusEffects.LUCK, 3 * MINUTE, 4),
                    new StatusEffectInstance(StatusEffects.SPEED, 3 * MINUTE, 1));
        }
    },
    MUMMERS_DRAUGHT("mummers_draught", 0x9A45E8, 0xE8CBFF, false, BrewPart.SPIDER_EYE, BrewPart.KELP, BrewPart.SUGAR) {
        @Override
        public List<StatusEffectInstance> effects(LivingEntity drinker) {
            // Nobody knows whose face it will be.
            return List.of(new StatusEffectInstance(ModStatusEffects.MUMMERY, 3 * MINUTE, drinker.getRandom().nextInt(FACES)));
        }
    },
    CALMWATER_PHILTRE("calmwater_philtre", 0xF2589C, 0xFFCDE2, true, BrewPart.PETALS, BrewPart.SUGAR, BrewPart.TEAR) {
        @Override
        public List<StatusEffectInstance> effects(LivingEntity drinker) {
            return List.of(new StatusEffectInstance(ModStatusEffects.CALM, 400));
        }
    },
    LULLWATER("lullwater", 0x4668E0, 0xC2D0FF, true, BrewPart.POPPY, BrewPart.FERMENTED_EYE, BrewPart.MEMBRANE) {
        @Override
        public List<StatusEffectInstance> effects(LivingEntity drinker) {
            return List.of(new StatusEffectInstance(ModStatusEffects.SLUMBER, 200));
        }
    };

    /** How many strangers Mummer's Draught can turn somebody into. */
    public static final int FACES = 6;
    private static final int MINUTE = 1_200;

    private final String name;
    private final int color;
    private final int shine;
    private final boolean thrown;
    private final Set<BrewPart> parts;

    Brew(String name, int color, int shine, boolean thrown, BrewPart... parts) {
        this.name = name;
        this.color = color;
        this.shine = shine;
        this.thrown = thrown;
        this.parts = EnumSet.copyOf(List.of(parts));
    }

    public static Optional<Brew> byName(String name) {
        return Arrays.stream(values()).filter(brew -> brew.name.equals(name)).findFirst();
    }

    /** What these make, if nothing is missing. */
    public static Optional<Brew> madeOf(Collection<BrewPart> parts) {
        for (Brew brew : values()) {
            if (brew.parts.size() == parts.size() && brew.parts.containsAll(parts)) {
                return Optional.of(brew);
            }
        }
        return Optional.empty();
    }

    /** Whether these could still become something. */
    public static boolean canComeOf(Collection<BrewPart> parts) {
        for (Brew brew : values()) {
            if (brew.parts.containsAll(parts)) {
                return true;
            }
        }
        return false;
    }

    public abstract List<StatusEffectInstance> effects(LivingEntity drinker);

    public Set<BrewPart> parts() {
        return parts;
    }

    public int color() {
        return color;
    }

    /** A paler tone for sparkles and steam. */
    public int shine() {
        return shine;
    }

    /** Whether its bottle is made for throwing. */
    public boolean isThrown() {
        return thrown;
    }

    public Item bottle() {
        return ModItems.BREWS.get(this);
    }

    public Text displayName() {
        return bottle().getName();
    }

    @Override
    public String asString() {
        return name;
    }
}
