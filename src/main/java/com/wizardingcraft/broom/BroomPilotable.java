package com.wizardingcraft.broom;

import net.minecraft.server.network.ServerPlayerEntity;

/** A vehicle steered by {@link BroomInput}. */
public interface BroomPilotable {
    /** Takes the pilot's input for the next tick. Ignored unless {@code pilot} is at the controls. */
    void acceptPilotInput(ServerPlayerEntity pilot, BroomInput input);
}
