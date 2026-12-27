package com.wizardingcraft.gametest;

import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.block.MagicalCauldronBlock.Contents;
import com.wizardingcraft.block.entity.MagicalCauldronBlockEntity;
import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.brewing.BrewPart;
import com.wizardingcraft.effect.CalmEffect;
import com.wizardingcraft.effect.FairwindEffect;
import com.wizardingcraft.effect.MummeryEffect;
import com.wizardingcraft.effect.RestraintEffect;
import com.wizardingcraft.entity.ThrownBrewEntity;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModDamageTypes;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModStatusEffects;
import com.wizardingcraft.spell.SpellCatalog;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** The Magical Cauldron, and what comes out of it. */
public class BrewingTests implements FabricGameTest {
    private static final BlockPos CAULDRON = new BlockPos(4, 2, 4);
    private static final int BOILS_BY = 75;

    private static MagicalCauldronBlockEntity cauldron(TestContext context, BlockPos pos) {
        return (MagicalCauldronBlockEntity) context.getBlockEntity(pos);
    }

    /** A campfire with a cauldron full of water on it. */
    private static void light(TestContext context, BlockPos pos) {
        context.setBlockState(pos.down(), Blocks.CAMPFIRE);
        context.setBlockState(pos, ModBlocks.MAGICAL_CAULDRON);
        context.setBlockState(pos, ModBlocks.MAGICAL_CAULDRON.getDefaultState().with(MagicalCauldronBlock.CONTENTS, Contents.WATER));
    }

    private static ItemEntity drop(TestContext context, BlockPos pos, Item item) {
        ItemEntity dropped = new ItemEntity(context.getWorld(), 0.0, 0.0, 0.0, new ItemStack(item));
        Vec3d above = context.getAbsolute(new Vec3d(pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5));
        dropped.setPosition(above);
        dropped.setVelocity(Vec3d.ZERO);
        context.getWorld().spawnEntity(dropped);
        return dropped;
    }

    private static void use(TestContext context, ServerPlayerEntity player, BlockPos pos, ItemStack stack) {
        player.setStackInHand(Hand.MAIN_HAND, stack);
        BlockPos at = context.getAbsolutePos(pos);
        player.interactionManager.interactBlock(player, context.getWorld(), stack, Hand.MAIN_HAND, new BlockHitResult(at.toCenterPos(), Direction.UP, at, false));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 300)
    public void everyBrewComesOutOfTheCauldron(TestContext context) {
        ServerPlayerEntity cook = TestPlayers.join(context);
        Brew[] brews = Brew.values();
        for (Brew brew : brews) {
            BlockPos pos = new BlockPos(1 + brew.ordinal(), 2, 5);
            light(context, pos);
            context.runAtTick(BOILS_BY, () -> {
                context.assertTrue(cauldron(context, pos).isBoiling(), "the water for " + brew.asString() + " should boil by now");
                for (BrewPart part : brew.parts()) {
                    drop(context, pos, part.items().getFirst());
                }
            });
            for (int stir = 0; stir < MagicalCauldronBlockEntity.STIRS; stir++) {
                context.runAtTick(BOILS_BY + 20 + stir * 12L, () -> use(context, cook, pos, new ItemStack(ModItems.WANDS.get(WandKind.DRIFTWOOD))));
            }
            context.runAtTick(BOILS_BY + 60, () -> {
                context.assertEquals(cauldron(context, pos).brew().orElse(null), brew, "brew in the cauldron");
                cook.getInventory().clear();
                for (int portion = 0; portion < MagicalCauldronBlockEntity.PORTIONS; portion++) {
                    use(context, cook, pos, new ItemStack(Items.GLASS_BOTTLE));
                }
                cook.setStackInHand(Hand.MAIN_HAND, cook.getMainHandStack());
                context.assertEquals(cook.getInventory().count(brew.bottle()) > 0, true, "bottles of " + brew.asString());
                context.assertEquals(context.getBlockState(pos).get(MagicalCauldronBlock.CONTENTS), Contents.NOTHING, "contents after the last bottle");
            });
        }
        context.runAtTick(BOILS_BY + 61, () -> SpellRange.finish(context, cook));
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void whatDoesNotBelongIsTossedBack(TestContext context) {
        light(context, CAULDRON);
        context.runAtTick(BOILS_BY, () -> drop(context, CAULDRON, Items.HONEY_BOTTLE));
        context.runAtTick(BOILS_BY + 15, () -> {
            context.assertEquals(cauldron(context, CAULDRON).ingredients().size(), 1, "ingredients after the honey");
            ItemEntity dirt = drop(context, CAULDRON, Items.DIRT);
            // Kelp is a good ingredient, but there is no brew with kelp and honey in it.
            ItemEntity kelp = drop(context, CAULDRON, Items.KELP);
            context.runAtTick(BOILS_BY + 40, () -> {
                context.assertEquals(cauldron(context, CAULDRON).ingredients().size(), 1, "ingredients after dirt and kelp");
                context.assertTrue(dirt.isAlive() && kelp.isAlive(), "what was tossed back should still be there");
                context.complete();
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void waterStaysColdWithoutAFire(TestContext context) {
        light(context, CAULDRON);
        context.setBlockState(CAULDRON.down(), Blocks.STONE);
        context.runAtTick(BOILS_BY, () -> {
            context.assertTrue(!cauldron(context, CAULDRON).isBoiling(), "there is no fire under it");
            ItemEntity honey = drop(context, CAULDRON, Items.HONEY_BOTTLE);
            context.runAtTick(BOILS_BY + 15, () -> {
                context.assertTrue(honey.isAlive(), "cold water should not take ingredients");
                context.complete();
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void breakwaterFillsTheCauldron(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        BlockPos pos = new BlockPos(1, 2, 4);
        context.setBlockState(pos, ModBlocks.MAGICAL_CAULDRON);
        SpellRange.castAt(context, player, SpellCatalog.BREAKWATER, new Vec3d(1.5, 2.8, 4.5));
        context.addInstantFinalTask(() -> {
            BlockState state = context.getBlockState(pos);
            context.assertTrue(state.isOf(ModBlocks.MAGICAL_CAULDRON) && state.get(MagicalCauldronBlock.CONTENTS) == Contents.WATER, "the jet should fill the cauldron");
            TestPlayers.leave(player);
        });
    }

    private static void drink(ServerPlayerEntity player, Brew brew) {
        ItemStack bottle = new ItemStack(brew.bottle());
        player.setStackInHand(Hand.MAIN_HAND, bottle);
        player.setStackInHand(Hand.MAIN_HAND, bottle.finishUsing(player.getWorld(), player));
    }

    private static void assertEffect(TestContext context, LivingEntity entity, StatusEffectInstance expected) {
        StatusEffectInstance found = entity.getStatusEffect(expected.getEffectType());
        String name = expected.getEffectType().getIdAsString();
        context.assertTrue(found != null, name + " is missing");
        context.assertEquals(found.getAmplifier(), expected.getAmplifier(), "strength of " + name);
        context.assertEquals(found.getDuration(), expected.getDuration(), "duration of " + name);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void whatOneDrinksWorksAtOnce(TestContext context) {
        ServerPlayerEntity player = TestPlayers.join(context);
        player.setHealth(5.0F);
        drink(player, Brew.KELPMEND_TONIC);
        context.assertEquals(player.getHealth(), 13.0F, "health after the tonic");
        context.assertEquals(player.getStatusEffect(StatusEffects.ABSORPTION).getAmplifier(), 1, "golden hearts");
        context.assertTrue(player.getMainHandStack().isOf(Items.GLASS_BOTTLE), "the bottle should be left over");

        drink(player, Brew.FAIRWIND_CORDIAL);
        assertEffect(context, player, new StatusEffectInstance(StatusEffects.LUCK, 3_600, 4));
        assertEffect(context, player, new StatusEffectInstance(StatusEffects.SPEED, 3_600, 1));
        assertEffect(context, player, new StatusEffectInstance(ModStatusEffects.FAIRWIND, 3_600, 0));

        context.assertEquals(MummeryEffect.faceOf(player), 0, "face before");
        drink(player, Brew.MUMMERS_DRAUGHT);
        int face = MummeryEffect.faceOf(player);
        context.assertTrue(face >= 1 && face <= Brew.FACES, "face after the draught: " + face);
        context.assertEquals(player.getStatusEffect(ModStatusEffects.MUMMERY).getDuration(), 3_600, "how long the face lasts");
        player.removeStatusEffect(ModStatusEffects.MUMMERY);
        context.assertEquals(MummeryEffect.faceOf(player), 0, "face afterwards");
        SpellRange.finish(context, player);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void fairwindMakesSpellsHitHarderAndArrowsMiss(TestContext context) {
        ServerPlayerEntity lucky = TestPlayers.join(context);
        MobEntity plain = SpellRange.standHusk(context);
        lucky.addStatusEffect(new StatusEffectInstance(ModStatusEffects.FAIRWIND, 3_600));
        DamageSource spell = ModDamageTypes.source(ModDamageTypes.BOLT, lucky, lucky);
        context.assertEquals(FairwindEffect.strengthen(spell, 10.0F), 10.0F * FairwindEffect.CRITICAL, "a spell's damage");
        context.assertEquals(FairwindEffect.strengthen(context.getWorld().getDamageSources().playerAttack(lucky), 10.0F), 10.0F, "a fist's damage");

        // New players cannot be hurt for three seconds.
        context.runAtTick(65, () -> {
            int slipped = 0;
            for (int shot = 0; shot < 300; shot++) {
                ArrowEntity arrow = new ArrowEntity(context.getWorld(), plain, new ItemStack(Items.ARROW), null);
                lucky.setHealth(20.0F);
                lucky.timeUntilRegen = 0;
                if (!lucky.damage(context.getWorld().getDamageSources().arrow(arrow, plain), 1.0F)) {
                    slipped++;
                }
            }
            context.assertTrue(slipped > 65 && slipped < 145, slipped + " of 300 arrows missed, which should be about 105");
            SpellRange.finish(context, lucky);
        });
    }

    private static void shatter(TestContext context, LivingEntity thrower, Brew brew, Vec3d above) {
        ThrownBrewEntity bottle = new ThrownBrewEntity(context.getWorld(), thrower);
        bottle.setItem(new ItemStack(brew.bottle()));
        bottle.setPosition(context.getAbsolute(above));
        bottle.setVelocity(0.0, -0.4, 0.0);
        context.getWorld().spawnEntity(bottle);
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void calmwaterMakesMonstersForget(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, SpellRange.TARGET);
        husk.setTarget(player);
        shatter(context, player, Brew.CALMWATER_PHILTRE, new Vec3d(1.5, 4.0, 4.5));
        context.runAtTick(30, () -> {
            context.assertTrue(CalmEffect.soothes(husk), "the husk should be calm");
            context.assertTrue(husk.getTarget() == null, "the husk should have forgotten the player");
            context.assertTrue(!husk.canTarget(player), "the husk should not find anybody to fight");
            context.assertTrue(husk.getStatusEffect(ModStatusEffects.CALM).getDuration() > 350, "it should last 20 seconds");
            context.assertTrue(!player.hasStatusEffect(ModStatusEffects.CALM), "players keep their own mind");
            SpellRange.finish(context, player);
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void lullwaterSendsToSleep(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        MobEntity husk = context.spawnMob(EntityType.HUSK, SpellRange.TARGET);
        husk.setTarget(player);
        shatter(context, player, Brew.LULLWATER, new Vec3d(1.5, 4.0, 4.5));
        context.runAtTick(30, () -> {
            context.assertTrue(RestraintEffect.holds(husk), "the husk should sleep");
            Vec3d bed = husk.getPos();
            context.runAtTick(80, () -> {
                context.assertTrue(husk.getPos().distanceTo(bed) < 0.05, "sleepers do not walk");
                SpellRange.finish(context, player);
            });
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void thrownBottlesBreakWhereTheyLand(TestContext context) {
        ServerPlayerEntity player = SpellRange.join(context, WandKind.DRIFTWOOD);
        player.setPitch(20.0F);
        ItemStack bottles = new ItemStack(Brew.LULLWATER.bottle(), 2);
        player.setStackInHand(Hand.MAIN_HAND, bottles);
        player.interactionManager.interactItem(player, context.getWorld(), bottles, Hand.MAIN_HAND);
        context.assertEquals(player.getMainHandStack().getCount(), 1, "bottles left in hand");
        List<ThrownBrewEntity> flying = context.getWorld().getEntitiesByClass(ThrownBrewEntity.class, player.getBoundingBox().expand(6.0), Entity::isAlive);
        context.assertEquals(flying.size(), 1, "bottles in the air");
        context.runAtTick(60, () -> {
            context.assertTrue(flying.getFirst().isRemoved(), "the bottle should have burst");
            SpellRange.finish(context, player);
        });
    }
}
