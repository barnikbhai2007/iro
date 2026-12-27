package com.wizardingcraft.gametest;

import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.clash.SpellClash;
import com.wizardingcraft.spell.clash.SpellClashes;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.Vec3d;

/** Two wizards at either end of the range who shoot at each other in the same moment. */
public final class SpellClashTests implements FabricGameTest {
    private static final Vec3d NEAR = new Vec3d(1.5, 2.0, 1.0);
    private static final Vec3d FAR = new Vec3d(1.5, 2.0, 6.4);
    /** Ticks into the test by which the bolts have met. */
    private static final int LOCKED = 6;
    private static final int OVER = LOCKED + SpellClash.DURATION + 2;
    /** Whoever joins a server cannot be hurt for the first three seconds. */
    private static final int VULNERABLE = 62;

    private record Duel(ServerPlayerEntity near, ServerPlayerEntity far) {
        private void shoot() {
            SpellCastTests.cast(near, SpellCatalog.UNHAND);
            SpellCastTests.cast(far, SpellCatalog.STONESTILL);
        }

        private void finish(TestContext context) {
            SpellRange.finish(context, near, far);
        }
    }

    private static Duel begin(TestContext context, WandKind nearWand, WandKind farWand) {
        Duel duel = meet(context, nearWand, farWand);
        duel.shoot();
        return duel;
    }

    private static Duel meet(TestContext context, WandKind nearWand, WandKind farWand) {
        ServerPlayerEntity near = SpellRange.join(context, nearWand);
        ServerPlayerEntity far = SpellRange.equip(TestPlayers.join(context), farWand);
        stand(context, near, NEAR);
        stand(context, far, FAR);
        near.lookAt(EntityAnchor.EYES, far.getEyePos());
        far.lookAt(EntityAnchor.EYES, near.getEyePos());
        return new Duel(near, far);
    }

    private static void stand(TestContext context, ServerPlayerEntity player, Vec3d where) {
        Vec3d pos = context.getAbsolute(where);
        player.refreshPositionAndAngles(pos.x, pos.y, pos.z, player.getYaw(), player.getPitch());
    }

    private static boolean isResting(ServerPlayerEntity player, SpellDefinition spell) {
        return SpellCastTests.isResting(player, spell);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void twoBoltsLockIntoAClash(TestContext context) {
        Duel duel = begin(context, WandKind.ASHWOOD, WandKind.ASHWOOD);
        context.runAtTick(LOCKED, () -> {
            context.assertTrue(SpellClashes.isClashing(duel.near) && SpellClashes.isClashing(duel.far), "the two should be in a clash");
            context.assertEquals(boltsOf(context, duel), 0L, "bolts still in the air");
            context.assertTrue(duel.near.getHealth() == duel.near.getMaxHealth() && duel.far.getHealth() == duel.far.getMaxHealth(), "nobody is hurt yet");
            float mana = WizardDataManager.get(duel.near).mana();
            SpellCastTests.cast(duel.near, SpellCatalog.HEARTHROAR);
            context.assertTrue(!isResting(duel.near, SpellCatalog.HEARTHROAR), "a click in a clash should push instead of casting");
            context.assertEquals(WizardDataManager.get(duel.near).mana(), mana, "mana after a push");
        });
        context.runAtTick(LOCKED + SpellClash.DURATION / 2, () ->
                context.assertTrue(SpellClashes.isClashing(duel.near), "it should last for two and a half seconds"));
        context.runAtTick(OVER, () -> {
            context.assertTrue(!SpellClashes.isClashing(duel.near) && !SpellClashes.isClashing(duel.far), "it should be over");
            duel.finish(context);
        });
    }

    private static long boltsOf(TestContext context, Duel duel) {
        return context.getWorld().getEntitiesByClass(SpellBoltEntity.class, duel.near.getBoundingBox().expand(12.0),
                bolt -> bolt.getOwner() == duel.near || bolt.getOwner() == duel.far).size();
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void whoeverClicksFasterWins(TestContext context) {
        Duel duel = meet(context, WandKind.ASHWOOD, WandKind.ASHWOOD);
        context.runAtTick(VULNERABLE, duel::shoot);
        for (int tick = LOCKED + 2; tick < LOCKED + 40; tick += 4) {
            context.runAtTick(VULNERABLE + tick, () -> SpellClashes.push(duel.near));
        }
        for (int tick = LOCKED + 3; tick < LOCKED + 40; tick += 12) {
            context.runAtTick(VULNERABLE + tick, () -> SpellClashes.push(duel.far));
        }
        context.runAtTick(VULNERABLE + OVER, () -> {
            context.assertTrue(duel.far.getVelocity().z > 0.5, "the loser should fly backwards, not at " + duel.far.getVelocity());
            context.assertTrue(duel.near.getVelocity().z < 0.1 && duel.near.getVelocity().z > -0.1, "the winner should stay where they are");
            context.assertTrue(duel.far.getMainHandStack().isEmpty(), "the winning Unhand should have reached the loser");
            context.assertTrue(!duel.near.getMainHandStack().isEmpty(), "the winner should have kept their wand");
            duel.finish(context);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void theLodestarPushesByItself(TestContext context) {
        Duel duel = begin(context, WandKind.ASHWOOD, WandKind.LODESTAR);
        context.runAtTick(OVER, () -> {
            context.assertTrue(duel.near.getVelocity().z < -0.5, "the other one should have been thrown back, not at " + duel.near.getVelocity());
            duel.finish(context);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void aClashNobodyWinsBreaksOverBoth(TestContext context) {
        Duel duel = begin(context, WandKind.ASHWOOD, WandKind.ASHWOOD);
        context.runAtTick(OVER, () -> {
            context.assertTrue(duel.near.getVelocity().z < -0.3 && duel.far.getVelocity().z > 0.3, "both should be thrown back");
            context.assertTrue(!duel.near.getMainHandStack().isEmpty(), "neither spell should have got through");
            duel.finish(context);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void whoeverPutsTheirWandAwayLoses(TestContext context) {
        Duel duel = begin(context, WandKind.ASHWOOD, WandKind.ASHWOOD);
        double speed = duel.near.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED);
        context.runAtTick(LOCKED + 8, () -> {
            context.assertTrue(duel.near.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED) < speed * 0.5, "a duelist should hardly be able to walk");
            duel.far.getInventory().selectedSlot = 5;
        });
        context.runAtTick(LOCKED + 10, () -> {
            context.assertTrue(!SpellClashes.isClashing(duel.near), "it should be over at once");
            context.assertTrue(duel.far.getVelocity().z > 0.5, "whoever gave up should be thrown back");
            context.assertEquals(duel.near.getAttributeValue(EntityAttributes.GENERIC_MOVEMENT_SPEED), speed, "walking speed afterwards");
            duel.finish(context);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 140)
    public void clicksRightAfterAClashDoNotCast(TestContext context) {
        Duel duel = begin(context, WandKind.ASHWOOD, WandKind.ASHWOOD);
        context.runAtTick(LOCKED + 8, () -> duel.far.getInventory().selectedSlot = 5);
        context.runAtTick(LOCKED + 12, () -> {
            SpellCastTests.cast(duel.near, SpellCatalog.HEARTHROAR);
            context.assertTrue(!isResting(duel.near, SpellCatalog.HEARTHROAR), "the last clicks should be swallowed");
        });
        context.runAtTick(LOCKED + 30, () -> {
            SpellCastTests.cast(duel.near, SpellCatalog.HEARTHROAR);
            context.assertTrue(isResting(duel.near, SpellCatalog.HEARTHROAR), "a moment later they should cast again");
            duel.finish(context);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void theFallenNeverWin(TestContext context) {
        Duel duel = begin(context, WandKind.ASHWOOD, WandKind.ASHWOOD);
        context.runAtTick(LOCKED + 4, () -> {
            DamageSource end = context.getWorld().getDamageSources().genericKill();
            duel.far.damage(end, 1_000.0F);
        });
        context.runAtTick(LOCKED + 7, () -> {
            context.assertTrue(!SpellClashes.isClashing(duel.near), "a clash needs two");
            context.assertEquals(duel.near.getHealth(), duel.near.getMaxHealth(), "the survivor's health");
            duel.finish(context);
        });
    }
}
