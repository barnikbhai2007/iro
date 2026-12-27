package com.wizardingcraft.network.payload;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.sorting.SortingQuiz;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

import java.util.List;

/** Client to server: the answer picked for each Kindling Lantern question, counted from zero. */
public record SortingChoicePayload(List<Integer> answers) implements CustomPayload {
    public static final Id<SortingChoicePayload> ID = new Id<>(WizardingCraft.id("sorting_choice"));
    public static final PacketCodec<RegistryByteBuf, SortingChoicePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT.collect(PacketCodecs.toList(SortingQuiz.QUESTION_COUNT)), SortingChoicePayload::answers,
            SortingChoicePayload::new);

    public SortingChoicePayload {
        answers = List.copyOf(answers);
    }

    @Override
    public Id<SortingChoicePayload> getId() {
        return ID;
    }
}
