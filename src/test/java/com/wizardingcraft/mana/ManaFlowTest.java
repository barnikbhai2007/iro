package com.wizardingcraft.mana;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ManaFlowTest {
    @Test
    void waitsOutTheRestAndThenRises() {
        ManaFlow resting = new ManaFlow(30, 0.6F);
        assertEquals(40.0F, resting.after(0.0F, 40.0F, 100.0F));
        assertEquals(40.0F, resting.after(30.0F, 40.0F, 100.0F));
        assertEquals(52.0F, resting.after(50.0F, 40.0F, 100.0F), 1.0E-4F);
    }

    @Test
    void neverLeavesTheBar() {
        assertEquals(100.0F, new ManaFlow(0, 0.6F).after(1_000.0F, 40.0F, 100.0F));
        assertEquals(0.0F, new ManaFlow(0, -0.4F).after(1_000.0F, 40.0F, 100.0F));
        assertEquals(40.0F, ManaFlow.STILL.after(1_000.0F, 40.0F, 100.0F));
    }
}
