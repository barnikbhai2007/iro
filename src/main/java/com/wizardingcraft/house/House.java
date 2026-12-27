package com.wizardingcraft.house;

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

/** The four Houses of Skerrywick. Each wears a cloth colour, in three tones, and a trim. */
public enum House implements StringIdentifiable {
    KILN("kiln", 0xFA8A1E, 0xA63D06, 0xFFB454, 0x4A4A54),
    BRIAR("briar", 0x66C92F, 0x2B6E14, 0x9BE45C, 0xF4EDD3),
    COMET("comet", 0x9259EE, 0x4A2196, 0xB88DFC, 0xF9C93B),
    TIDE("tide", 0x38A6F5, 0x1152A3, 0x7FCFFF, 0xEAF5FC);

    private static final IntFunction<House> BY_INDEX =
            ValueLists.createIdToValueFunction(House::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO);

    public static final Codec<House> CODEC = StringIdentifiable.createCodec(House::values);
    public static final PacketCodec<ByteBuf, House> PACKET_CODEC =
            PacketCodecs.indexed(BY_INDEX, House::ordinal);

    private final String id;
    private final int baseColor;
    private final int shadowColor;
    private final int lightColor;
    private final int trimColor;

    House(String id, int baseColor, int shadowColor, int lightColor, int trimColor) {
        this.id = id;
        this.baseColor = baseColor;
        this.shadowColor = shadowColor;
        this.lightColor = lightColor;
        this.trimColor = trimColor;
    }

    @Override
    public String asString() {
        return id;
    }

    /** Only the name, such as "Kiln", for where there is little room. */
    public MutableText shortName() {
        return Text.translatable("house.wizardingcraft." + id + ".short");
    }

    /** For example "House Kiln", in a colour that reads on both chat and title backgrounds. */
    public MutableText displayName() {
        return Text.translatable(Util.createTranslationKey("house", WizardingCraft.id(id))).withColor(lightColor);
    }

    public int baseColor() {
        return baseColor;
    }

    public int shadowColor() {
        return shadowColor;
    }

    public int lightColor() {
        return lightColor;
    }

    public int trimColor() {
        return trimColor;
    }
}
