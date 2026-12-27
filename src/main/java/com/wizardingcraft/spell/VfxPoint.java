package com.wizardingcraft.spell;

import com.wizardingcraft.network.WizardPacketCodecs;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;
import net.minecraft.util.math.Vec3d;

/**
 * Where an effect starts or ends. It can be pinned to an entity, and then the client moves it along
 * with what that player sees, frame by frame, instead of waiting for the server.
 *
 * @param pos      the spot itself, used while nothing is pinned or the client cannot see the entity
 * @param entityId the entity it is pinned to, or 0
 * @param height   blocks above that entity's feet. Wands ignore it
 */
public record VfxPoint(Vec3d pos, Pin pin, int entityId, float height) {
    public static final PacketCodec<PacketByteBuf, VfxPoint> PACKET_CODEC = PacketCodec.tuple(
            WizardPacketCodecs.VEC3D, VfxPoint::pos,
            Pin.PACKET_CODEC, VfxPoint::pin,
            PacketCodecs.VAR_INT, VfxPoint::entityId,
            PacketCodecs.FLOAT, VfxPoint::height,
            VfxPoint::new);

    /** How far ahead of the eyes a wand tip is when nobody is there to look. */
    private static final double WAND_REACH = 0.9;

    public static VfxPoint at(Vec3d pos) {
        return new VfxPoint(pos, Pin.NONE, 0, 0.0F);
    }

    public static VfxPoint on(Entity entity, double height) {
        return new VfxPoint(entity.getPos().add(0.0, height, 0.0), Pin.BODY, entity.getId(), (float) height);
    }

    /** The tip of the wand in this caster's hand. */
    public static VfxPoint wandOf(LivingEntity caster) {
        Vec3d tip = caster instanceof SpellDuelist duelist ? duelist.spellSource(1.0F)
                : caster.getEyePos().add(caster.getRotationVector().multiply(WAND_REACH));
        return new VfxPoint(tip, Pin.WAND, caster.getId(), 0.0F);
    }

    public enum Pin {
        NONE, BODY, WAND;

        static final PacketCodec<ByteBuf, Pin> PACKET_CODEC = PacketCodecs.indexed(
                ValueLists.createIdToValueFunction(Pin::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO), Pin::ordinal);
    }
}
