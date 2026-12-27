package com.wizardingcraft.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleType;

/**
 * A speck of light that glows in the dark, unlike vanilla dust. Every spell is drawn with these.
 *
 * @param color     colour when it appears
 * @param fadeColor colour it has turned by the time it is gone
 * @param size      1 is about a fifth of a block across
 * @param opacity   0 to 1. Large faint motes over small solid ones give a soft halo
 * @param lifetime  ticks
 */
public record SpellMoteEffect(int color, int fadeColor, float size, float opacity, int lifetime) implements ParticleEffect {
    public static final MapCodec<SpellMoteEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.INT.fieldOf("color").forGetter(SpellMoteEffect::color),
            Codec.INT.fieldOf("fade_color").forGetter(SpellMoteEffect::fadeColor),
            Codec.FLOAT.fieldOf("size").forGetter(SpellMoteEffect::size),
            Codec.FLOAT.fieldOf("opacity").forGetter(SpellMoteEffect::opacity),
            Codec.INT.fieldOf("lifetime").forGetter(SpellMoteEffect::lifetime)
    ).apply(instance, SpellMoteEffect::new));
    public static final PacketCodec<RegistryByteBuf, SpellMoteEffect> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.INTEGER, SpellMoteEffect::color,
            PacketCodecs.INTEGER, SpellMoteEffect::fadeColor,
            PacketCodecs.FLOAT, SpellMoteEffect::size,
            PacketCodecs.FLOAT, SpellMoteEffect::opacity,
            PacketCodecs.VAR_INT, SpellMoteEffect::lifetime,
            SpellMoteEffect::new);

    @Override
    public ParticleType<SpellMoteEffect> getType() {
        return WizardParticles.SPELL_MOTE;
    }
}
