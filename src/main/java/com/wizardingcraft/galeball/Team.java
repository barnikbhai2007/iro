package com.wizardingcraft.galeball;

import com.wizardingcraft.house.House;

/** One side of a match. It guards the gates at one end of the field and throws at the ones at the other. */
public final class Team {
    private final House house;
    private final int end;
    private int score;

    /** @param end the mast it guards: -1 or 1 */
    Team(House house, int end) {
        this.house = house;
        this.end = end;
    }

    public House house() {
        return house;
    }

    public int end() {
        return end;
    }

    /** The way it plays along the field: 1 or -1. */
    public int forwards() {
        return -end;
    }

    public int score() {
        return score;
    }

    void add(int points) {
        score += points;
    }
}
