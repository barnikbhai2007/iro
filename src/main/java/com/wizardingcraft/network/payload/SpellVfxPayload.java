package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.spell.RuneCircle;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Server to client: draws one spell visual. See {@link VfxType} for what each kind does with these.
 *
 * @param effectId  zero to play once. Any other number names a lasting effect: sending the same
 *                  number again moves and extends it instead of starting a second one
 * @param balance   where the knot sits in a clash, 0 at the origin and 1 at the target
 * @param circle    the drawing used by effects that show a rune circle
 */
public record SpellVfxPayload(
        VfxType type,
        int effectId,
        VfxPoint origin,
        VfxPoint target,
        int primaryColor,
        int secondaryColor,
        float intensity,
        float balance,
        RuneCircle circle,
        int durationTicks) implements CustomPayload {

    public static final int MAX_DURATION_TICKS = 20 * 60;

    public static final Id<SpellVfxPayload> ID = new Id<>(WizardingCraft.id("spell_vfx"));
    public static final PacketCodec<RegistryByteBuf, SpellVfxPayload> CODEC =
            PacketCodec.of(SpellVfxPayload::write, SpellVfxPayload::read);

    public SpellVfxPayload {
        intensity = Math.max(0.0F, intensity);
        balance = MathHelper.clamp(balance, 0.0F, 1.0F);
        durationTicks = MathHelper.clamp(durationTicks, 1, MAX_DURATION_TICKS);
    }

    public static Builder builder(VfxType type, Vec3d origin) {
        return builder(type, VfxPoint.at(origin));
    }

    public static Builder builder(VfxType type, VfxPoint origin) {
        return new Builder(type, origin);
    }

    private void write(RegistryByteBuf buf) {
        VfxType.PACKET_CODEC.encode(buf, type);
        buf.writeVarInt(effectId);
        VfxPoint.PACKET_CODEC.encode(buf, origin);
        VfxPoint.PACKET_CODEC.encode(buf, target);
        buf.writeInt(primaryColor);
        buf.writeInt(secondaryColor);
        buf.writeFloat(intensity);
        buf.writeFloat(balance);
        buf.writeByte(circle.ordinal());
        buf.writeVarInt(durationTicks);
    }

    private static SpellVfxPayload read(RegistryByteBuf buf) {
        return new SpellVfxPayload(
                VfxType.PACKET_CODEC.decode(buf),
                buf.readVarInt(),
                VfxPoint.PACKET_CODEC.decode(buf),
                VfxPoint.PACKET_CODEC.decode(buf),
                buf.readInt(),
                buf.readInt(),
                buf.readFloat(),
                buf.readFloat(),
                RuneCircle.byIndex(buf.readByte()),
                buf.readVarInt());
    }

    @Override
    public Id<SpellVfxPayload> getId() {
        return ID;
    }

    /** Fills in the fields an effect does not care about. */
    public static final class Builder {
        private final VfxType type;
        private final VfxPoint origin;
        private VfxPoint target;
        private int effectId;
        private int primaryColor = 0xFFFFFF;
        private int secondaryColor = 0xFFFFFF;
        private float intensity = 1.0F;
        private float balance = 0.5F;
        private RuneCircle circle = RuneCircle.COMPASS;
        private int durationTicks = 10;

        private Builder(VfxType type, VfxPoint origin) {
            this.type = type;
            this.origin = origin;
            this.target = origin;
        }

        public Builder target(Vec3d target) {
            return target(VfxPoint.at(target));
        }

        public Builder target(VfxPoint target) {
            this.target = target;
            return this;
        }

        public Builder effectId(int effectId) {
            this.effectId = effectId;
            return this;
        }

        public Builder colors(int primary, int secondary) {
            this.primaryColor = primary;
            this.secondaryColor = secondary;
            return this;
        }

        public Builder colorsOf(SpellDefinition spell) {
            return colors(spell.primaryColor(), spell.secondaryColor());
        }

        public Builder intensity(float intensity) {
            this.intensity = intensity;
            return this;
        }

        public Builder balance(float balance) {
            this.balance = balance;
            return this;
        }

        public Builder circle(RuneCircle circle) {
            this.circle = circle;
            return this;
        }

        public Builder ticks(int durationTicks) {
            this.durationTicks = durationTicks;
            return this;
        }

        public SpellVfxPayload build() {
            return new SpellVfxPayload(type, effectId, origin, target, primaryColor, secondaryColor, intensity,
                    balance, circle, durationTicks);
        }
    }
}
