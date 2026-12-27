package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.item.WandBond;
import com.wizardingcraft.light.CaughtLight;
import net.minecraft.component.ComponentType;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Uuids;
import net.minecraft.util.dynamic.Codecs;

import java.util.UUID;
import java.util.function.UnaryOperator;

/** What the mod's items remember about themselves. */
public final class ModComponents {
    /** The spell a lesson page teaches. */
    public static final ComponentType<Identifier> LESSON = register("lesson",
            type -> type.codec(Identifier.CODEC).packetCodec(Identifier.PACKET_CODEC));
    /** The player a wand chose. */
    public static final ComponentType<WandBond> WAND_BOND = register("wand_bond",
            type -> type.codec(WandBond.CODEC).packetCodec(WandBond.PACKET_CODEC));
    /** Which broom this is, so that it still answers its rider after it has been in a bag. */
    public static final ComponentType<UUID> BROOM_ID = register("broom_id",
            type -> type.codec(Uuids.INT_STREAM_CODEC).packetCodec(Uuids.PACKET_CODEC));
    /** The number of the match that a ball or a loaned paddle belongs to. It is gone once that is over. */
    public static final ComponentType<Integer> MATCH = register("match",
            type -> type.codec(Codecs.POSITIVE_INT).packetCodec(PacketCodecs.VAR_INT));
    /** What a Glimjar holds. An empty one does not have this. */
    public static final ComponentType<CaughtLight> CAUGHT_LIGHT = register("caught_light",
            type -> type.codec(CaughtLight.CODEC).packetCodec(CaughtLight.PACKET_CODEC));

    private ModComponents() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        WizardingCraft.LOGGER.debug("Registered {} and all other item components", Registries.DATA_COMPONENT_TYPE.getId(LESSON));
    }

    private static <T> ComponentType<T> register(String name, UnaryOperator<ComponentType.Builder<T>> settings) {
        return Registry.register(Registries.DATA_COMPONENT_TYPE, WizardingCraft.id(name), settings.apply(ComponentType.builder()).build());
    }
}
