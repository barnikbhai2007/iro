package com.wizardingcraft.block;

import net.minecraft.util.StringIdentifiable;

/** Which piece of a long table or bench a block is, seen with the row running from left to right. */
public enum RunPart implements StringIdentifiable {
    SINGLE("single"), LEFT("left"), MIDDLE("middle"), RIGHT("right");

    private final String id;

    RunPart(String id) {
        this.id = id;
    }

    static RunPart between(boolean joinedLeft, boolean joinedRight) {
        if (joinedLeft) {
            return joinedRight ? MIDDLE : RIGHT;
        }
        return joinedRight ? LEFT : SINGLE;
    }

    @Override
    public String asString() {
        return id;
    }
}
