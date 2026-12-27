package com.wizardingcraft.world.market;

import com.wizardingcraft.broom.BroomKind;
import com.wizardingcraft.house.House;
import com.wizardingcraft.item.WandKind;
import com.wizardingcraft.loot.ModChests;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Furnishings;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.CandleBlock;
import net.minecraft.block.LecternBlock;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Direction;

import java.util.function.Supplier;

import static com.wizardingcraft.world.build.Mason.facing;

/** What stands in the shops of the Wickmarket. The door is in the north, the counter in the row {@link ShopPlan#COUNTER}. */
final class Wares {
    private static final int COUNTER = ShopPlan.COUNTER;
    private static final int BEHIND = COUNTER + 2;
    private static final int BACK = ShopPlan.DEPTH - 1;
    private static final float TO_THE_DOOR = 180.0F;

    private Wares() {
    }

    /** Shows something on one of the side walls, looking into the shop. */
    private static void onWall(Blueprint plan, int side, int y, int z, Supplier<ItemStack> ware) {
        plan.resident(side * 4, y + 0.5, z, side > 0 ? 90.0F : 270.0F, Furnishings.shown(ware));
    }

    private static void onWall(Blueprint plan, int side, int y, int z, ItemConvertible ware) {
        onWall(plan, side, y, z, () -> new ItemStack(ware));
    }

    private static void atTheBack(Blueprint plan, int x, int y, Item ware) {
        plan.resident(x, y + 0.5, BACK, TO_THE_DOOR, Furnishings.shown(() -> new ItemStack(ware)));
    }

    /** Boxes up to the ceiling, and a wand in every one of them. */
    static void wands(Blueprint plan) {
        plan.fill(-4, 0, BACK, 3, 2, BACK, Blocks.BOOKSHELF).fill(-4, 0, BEHIND, -4, 1, BEHIND, ModBlocks.STILLROOM_SHELF);
        plan.set(-4, 0, 3, facing(ModBlocks.ARMCHAIRS.get(House.COMET), Direction.EAST)).set(4, 0, 3, facing(ModBlocks.ARMCHAIRS.get(House.COMET), Direction.WEST));
        onWall(plan, -1, 1, 4, ModItems.WANDS.get(WandKind.DRIFTWOOD));
        onWall(plan, -1, 2, 3, ModItems.WANDS.get(WandKind.ASHWOOD));
        onWall(plan, -1, 2, 5, ModItems.WANDWRIGHTS_BOX);
        onWall(plan, 1, 2, 5, ModItems.WANDS.get(WandKind.BLACKTHORN));
        onWall(plan, 1, 2, 2, ModItems.WANDWRIGHTS_BOX);
        plan.set(-4, 1, COUNTER, ModBlocks.BRASS_LAMP).fill(-1, 0, 2, 1, 0, 3, Blocks.PURPLE_CARPET);
        plan.resident(-1, 0, BEHIND, TO_THE_DOOR, ModEntities.MAREN_OAKE);
    }

    static void brooms(Blueprint plan) {
        plan.fill(-4, 0, BACK, 3, 0, BACK, ModBlocks.HARBOR_CRATE).set(-4, 1, BACK, ModBlocks.HARBOR_CRATE).set(3, 1, BACK, ModBlocks.ROPE_COIL);
        atTheBack(plan, -2, 2, ModItems.BROOMS.get(BroomKind.SANDPIPER));
        atTheBack(plan, 0, 2, ModItems.BROOMS.get(BroomKind.STORMPETREL));
        atTheBack(plan, 2, 2, ModItems.BROOMS.get(BroomKind.PEREGRINE));
        onWall(plan, -1, 1, 2, ModItems.CINDER);
        onWall(plan, -1, 1, 4, ModItems.STORM_PADDLE);
        onWall(plan, 1, 2, 5, ModItems.FLYING_GOGGLES);
        onWall(plan, 1, 1, 5, ModItems.JERSEYS.get(House.TIDE));
        plan.set(-4, 0, 1, Blocks.BARREL).set(4, 0, 1, Blocks.BARREL).set(4, 1, 1, ModBlocks.ROPE_COIL).set(-4, 1, COUNTER, ModBlocks.BRASS_LAMP);
        plan.fill(-1, 0, 2, 1, 0, 3, Blocks.LIGHT_BLUE_CARPET);
        plan.resident(-1, 0, BEHIND, TO_THE_DOOR, ModEntities.YSOLDE_GANNET);
    }

    /** One dummy for each House. */
    static void robes(Blueprint plan) {
        int number = 0;
        for (House house : House.values()) {
            int side = number % 2 == 0 ? -1 : 1;
            int z = number < 2 ? 1 : 3;
            plan.set(side * 3, -1, z, Mason.paint(house)).resident(side * 3, 0, z, side < 0 ? 270.0F : 90.0F, Furnishings.dressed(house));
            plan.fill(-4 + 2 * number, 0, BACK, -4 + 2 * number, 2, BACK, Mason.cloth(house));
            number++;
        }
        plan.set(-3, 0, BACK, Blocks.LOOM).set(-1, 0, BACK, Blocks.LOOM).set(-4, 1, COUNTER, ModBlocks.BRASS_LAMP).set(0, 1, COUNTER, Blocks.WHITE_CARPET)
                .set(1, 1, COUNTER, Blocks.LIGHT_BLUE_CARPET);
        onWall(plan, 1, 2, 5, ModItems.ROBES.get(House.BRIAR).get(ArmorItem.Type.HELMET));
        onWall(plan, -1, 2, 5, ModItems.FLYING_BOOTS);
    }

    static void tea(Blueprint plan) {
        for (int side : new int[]{-1, 1}) {
            plan.fill(side * 3, 0, 1, side * 3, 0, 3, ModBlocks.HALL_TABLE).fill(side * 4, 0, 1, side * 4, 0, 3, ModBlocks.HALL_BENCH)
                    .set(side * 3, 1, 1, ModBlocks.PLACE_SETTING).set(side * 3, 1, 3, ModBlocks.FEAST_PLATTER);
        }
        plan.set(-4, 0, BACK, Blocks.SMOKER).set(-3, 0, BACK, ModBlocks.STILLROOM_SHELF).set(-2, 0, BACK, ModBlocks.STILLROOM_SHELF).set(-1, 0, BACK, Blocks.WATER_CAULDRON.getDefaultState()
                .with(LeveledCauldronBlock.LEVEL, 3)).set(0, 0, BACK, Blocks.BARREL).set(-3, 1, COUNTER, Blocks.CAKE).set(-1, 1, COUNTER, ModBlocks.FEAST_PLATTER)
                .set(1, 1, COUNTER, ModBlocks.BRASS_LAMP);
        atTheBack(plan, -3, 2, Items.HONEY_BOTTLE);
        atTheBack(plan, -1, 2, Items.COOKIE);
        atTheBack(plan, 1, 2, Items.PUMPKIN_PIE);
    }

    static void books(Blueprint plan) {
        plan.fill(-4, 0, BACK, 3, 3, BACK, Blocks.BOOKSHELF).fill(-4, 0, 1, -4, 2, 3, Blocks.BOOKSHELF).fill(4, 0, 1, 4, 2, 3, Blocks.BOOKSHELF)
                .chest(-3, 0, BEHIND, Direction.NORTH, ModChests.BOOKSHOP);
        plan.set(-1, 1, COUNTER, Blocks.LECTERN.getDefaultState().with(LecternBlock.FACING, Direction.NORTH)).set(-4, 1, COUNTER, ModBlocks.BRASS_LAMP)
                .set(1, 0, 3, facing(ModBlocks.ARMCHAIRS.get(House.TIDE), Direction.NORTH));
        onWall(plan, 1, 2, 5, ModItems.LESSON_PAGE);
        onWall(plan, -1, 2, 5, Items.WRITABLE_BOOK);
    }

    static void sweets(Blueprint plan) {
        Block[] jars = {Blocks.PINK_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS, Blocks.LIME_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.ORANGE_STAINED_GLASS};
        for (int x = -4; x <= 3; x++) {
            plan.set(x, 0, BACK, ModBlocks.HARBOR_CRATE).set(x, 1, BACK, jars[Math.floorMod(x, jars.length)]).set(x, 2, BACK, jars[Math.floorMod(x + 2, jars.length)]);
        }
        for (int x = -3; x <= 1; x += 2) {
            plan.set(x, 1, COUNTER, x == -1 ? Blocks.CAKE.getDefaultState() : Blocks.PINK_CANDLE.getDefaultState().with(CandleBlock.CANDLES, 3).with(CandleBlock.LIT, true));
        }
        plan.fill(-4, 0, 2, -4, 0, 3, Blocks.HONEYCOMB_BLOCK).fill(4, 0, 2, 4, 0, 3, Blocks.MELON);
        onWall(plan, -1, 2, 2, Items.COOKIE);
        onWall(plan, -1, 2, 4, Items.GLOW_BERRIES);
        onWall(plan, 1, 2, 2, Items.SWEET_BERRIES);
        onWall(plan, 1, 2, 5, Items.HONEYCOMB);
    }

    /** Parcels for everybody on the Skerry, waiting for a puffin. */
    static void post(Blueprint plan) {
        for (int x = -4; x <= 3; x++) {
            for (int y = 0; y < 2 + Mason.speck(x, 5, 1) % 2; y++) {
                plan.set(x, y, BACK, Mason.speck(x, y, 3) < 6 ? Blocks.BARREL : ModBlocks.HARBOR_CRATE);
            }
        }
        plan.set(-4, 0, 1, ModBlocks.HARBOR_CRATE).set(-4, 1, 1, ModBlocks.HARBOR_CRATE).set(-4, 0, 2, Blocks.BARREL).set(4, 0, 1, Blocks.HAY_BLOCK).set(4, 0, 2, Blocks.HAY_BLOCK)
                .set(4, 1, 1, Blocks.HAY_BLOCK).set(-4, 1, COUNTER, ModBlocks.BRASS_LAMP).set(0, 3, BEHIND, ModBlocks.SHIP_BELL);
        onWall(plan, 1, 2, 5, Items.FEATHER);
        onWall(plan, -1, 2, 4, Items.PAPER);
        onWall(plan, 1, 2, 3, ModItems.FERRY_TOKEN);
        // The postmen. Whoever brings them fish can take them along.
        plan.resident(-4, 2, 1, 270.0F, ModEntities.POST_PUFFIN).resident(4, 2, 1, 90.0F, ModEntities.POST_PUFFIN).resident(1, 1, COUNTER, TO_THE_DOOR, ModEntities.POST_PUFFIN);
    }

    static void herbs(Blueprint plan) {
        plan.fill(-4, 0, BACK, 3, 0, BACK, ModBlocks.STILLROOM_SHELF).fill(-4, 0, 1, -4, 0, 3, facing(ModBlocks.STILLROOM_SHELF, Direction.EAST))
                .set(4, 0, 1, Blocks.COMPOSTER).set(4, 0, 2, Blocks.MOSS_BLOCK).set(4, 1, 2, ModBlocks.HEATHER);
        for (int x : new int[]{-3, 2}) {
            plan.set(x, 3, 2, ModBlocks.HERB_RACK).set(x, 3, BEHIND, ModBlocks.HERB_RACK);
        }
        plan.set(-3, 1, COUNTER, Blocks.BREWING_STAND).set(-1, 1, COUNTER, Blocks.POTTED_WARPED_FUNGUS).set(1, 1, COUNTER, ModBlocks.BRASS_LAMP);
        atTheBack(plan, -2, 2, Items.GLASS_BOTTLE);
        atTheBack(plan, 0, 2, Items.NETHER_WART);
        atTheBack(plan, 2, 2, Items.PHANTOM_MEMBRANE);
    }
}
