package com.wizardingcraft.order;

import com.mojang.serialization.Codec;
import com.wizardingcraft.WizardingCraft;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.Util;
import net.minecraft.util.function.ValueLists;

import java.util.function.IntFunction;

/** The four Orders of Skerrywick, with the colour ramp each one uses everywhere. */
public enum MagicOrder implements StringIdentifiable {
    KILN("kiln", 0xC4552D, 0x6E2A1A, 0xE08A4F, 0xFFD3A1),
    BRIAR("briar", 0x5E7A2F, 0x2F4019, 0xB65C9E, 0xF0C2E4),
    COMET("comet", 0x5A3E9B, 0x2C1D55, 0xD8CFAE, 0xFFF9E0),
    TIDE("tide", 0x148A8A, 0x0A4549, 0xCFE9E4, 0xF4FFFC);

    private static final IntFunction<MagicOrder> BY_INDEX =
            ValueLists.createIdToValueFunction(MagicOrder::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO);

    public static final Codec<MagicOrder> CODEC = StringIdentifiable.createCodec(MagicOrder::values);
    public static final PacketCodec<ByteBuf, MagicOrder> PACKET_CODEC =
            PacketCodecs.indexed(BY_INDEX, MagicOrder::ordinal);

    private final String id;
    private final int baseColor;
    private final int shadowColor;
    private final int metalColor;
    private final int highlightColor;

    MagicOrder(String id, int baseColor, int shadowColor, int metalColor, int highlightColor) {
        this.id = id;
        this.baseColor = baseColor;
        this.shadowColor = shadowColor;
        this.metalColor = metalColor;
        this.highlightColor = highlightColor;
    }

    @Override
    public String asString() {
        return id;
    }

    /** For example "Order of the Kiln", in a colour that reads on both chat and title backgrounds. */
    public MutableText displayName() {
        return Text.translatable(Util.createTranslationKey("order", WizardingCraft.id(id))).withColor(metalColor);
    }

    public int baseColor() {
        return baseColor;
    }

    public int shadowColor() {
        return shadowColor;
    }

    public int metalColor() {
        return metalColor;
    }

    public int highlightColor() {
        return highlightColor;
    }
}
