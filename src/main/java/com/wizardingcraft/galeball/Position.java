package com.wizardingcraft.galeball;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.Text;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.function.ValueLists;
import net.minecraft.util.math.Vec3d;

/** What somebody does in a team. Whoever comes first takes the first position that is still open. */
public enum Position implements StringIdentifiable {
    /** Hunts the Straystar. */
    STARGAZER("stargazer", 1),
    /** Carries, passes and throws the Cinder. */
    RUNNER("runner", 2),
    /** Hovers in front of the gates. */
    GATEKEEPER("gatekeeper", 1);

    public static final PacketCodec<ByteBuf, Position> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIdToValueFunction(Position::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO), Position::ordinal);

    private final String id;
    private final int perTeam;

    Position(String id, int perTeam) {
        this.id = id;
        this.perTeam = perTeam;
    }

    public int perTeam() {
        return perTeam;
    }

    @Override
    public String asString() {
        return id;
    }

    public Text displayName() {
        return Text.translatable("galeball.wizardingcraft.position." + id);
    }

    /**
     * Where somebody waits for the kickoff.
     *
     * @param number counts those of one team in the same position, from 0
     */
    public Vec3d start(GaleballField field, Team team, int number) {
        int side = number % 2 == 0 ? -1 : 1;
        int row = number / 2;
        return switch (this) {
            case STARGAZER -> field.at(team.end() * 17.0, 13.0, side * row * 6.0);
            case RUNNER -> field.at(team.end() * (10.0 + row * 5.0), 9.0, side * (7.0 + row * 5.0));
            case GATEKEEPER -> field.at(team.end() * (GaleballField.MAST - 4.0), 14.0, side * row * 4.0);
        };
    }
}
