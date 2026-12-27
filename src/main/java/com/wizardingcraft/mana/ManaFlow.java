package com.wizardingcraft.mana;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.MathHelper;

/**
 * Where a player's mana is heading. Knowing this, a client can fill or drain its bar by itself
 * instead of being told every tick.
 *
 * @param delayTicks how long it stays as it is before it starts to move
 * @param perTick    mana gained each tick after that. Negative while a spell is being held
 */
public record ManaFlow(int delayTicks, float perTick) {
    public static final PacketCodec<ByteBuf, ManaFlow> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, ManaFlow::delayTicks,
            PacketCodecs.FLOAT, ManaFlow::perTick,
            ManaFlow::new);

    public static final ManaFlow STILL = new ManaFlow(0, 0.0F);

    /** What is left of {@code mana} after some ticks of this. */
    public float after(float ticks, float mana, float maxMana) {
        return MathHelper.clamp(mana + perTick * Math.max(0.0F, ticks - delayTicks), 0.0F, maxMana);
    }
}
