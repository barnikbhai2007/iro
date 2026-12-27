package com.wizardingcraft.spell;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class SpellCastServiceTest {
    private static final Vec3d LOOK = new Vec3d(0.0, 0.0, 1.0);

    @Test
    void trustsAnAimCloseToTheLookDirection() {
        Vec3d aim = SpellCastService.resolveAim(LOOK, new Vec3d(0.3, 0.0, 3.0));
        assertEquals(1.0, aim.length(), 1.0E-9);
        assertEquals(0.1, aim.x / aim.z, 1.0E-9);
    }

    @Test
    void ignoresAnAimTheClientCouldNotHave() {
        assertSame(LOOK, SpellCastService.resolveAim(LOOK, new Vec3d(0.0, 0.0, -1.0)));
        assertSame(LOOK, SpellCastService.resolveAim(LOOK, Vec3d.ZERO));
        assertSame(LOOK, SpellCastService.resolveAim(LOOK, new Vec3d(Double.NaN, 0.0, 1.0)));
        assertSame(LOOK, SpellCastService.resolveAim(LOOK, new Vec3d(0.0, 0.0, Double.POSITIVE_INFINITY)));
    }

    @Test
    void cooldownsCountDownAndSurviveAWorldRollback() {
        SpellCooldown cooldown = new SpellCooldown(100L, 40);
        assertEquals(40, cooldown.remaining(100L));
        assertEquals(1, cooldown.remaining(139L));
        assertEquals(0, cooldown.remaining(140L));
        assertEquals(0, cooldown.remaining(5_000_000_000L));
        assertEquals(0, cooldown.remaining(20L));
    }
}
