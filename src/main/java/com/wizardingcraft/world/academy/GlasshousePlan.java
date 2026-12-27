package com.wizardingcraft.world.academy;

import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CaveVines;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import static com.wizardingcraft.world.academy.AcademyPlan.FLOOR;
import static com.wizardingcraft.world.build.Mason.facing;

/** The glasshouse behind the lighthouse, where House Briar lives among flowers, with a pond and a tree of its own. */
public final class GlasshousePlan {
    private static final int FRONT = 73;
    private static final int BACK = 100;
    private static final int HALF = 9;
    private static final int EAVES = 6;
    private static final int FRAME = 3;
    private static final double VAULT_HALF = 9.7;
    private static final double VAULT_HEIGHT = 7.0;
    private static final int POND = 82;
    private static final int TREE = 91;
    public static final BlockPos WELL = new BlockPos(-5, FLOOR, POND);

    private GlasshousePlan() {
    }

    static void draw(Blueprint plan) {
        drawGround(plan);
        drawGlass(plan);
        drawVestibule(plan);
        furnish(plan);
        plan.set(WELL.getX(), WELL.getY(), WELL.getZ(), ModBlocks.TIDEWELL);
    }

    private static void drawGround(Blueprint plan) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = FRONT; z <= BACK; z++) {
                double toPond = Math.hypot(x, (z - POND) * 1.1);
                double toTree = Math.hypot(x, z - TREE);
                boolean path = Math.abs(x) <= 1 || toPond < 5.4 || toTree < 4.6 || z > BACK - 6;
                Block ground = path ? ModBlocks.HARBOR_TILES : Mason.speck(x, 3, z) < 9 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                if (toPond < 3.3) {
                    plan.set(x, FLOOR - 2, z, Mason.speck(x, 1, z) < 3 ? Blocks.SEA_LANTERN : Blocks.CLAY).set(x, FLOOR - 1, z, Blocks.WATER);
                    int speck = Mason.speck(x, 5, z);
                    if (speck < 3 && toPond > 1.0) {
                        plan.set(x, FLOOR, z, Blocks.LILY_PAD);
                    }
                    continue;
                }
                plan.set(x, FLOOR - 1, z, toPond < 4.3 ? ModBlocks.LIMEWASH_BRICKS : toTree < 2.3 ? Blocks.ROOTED_DIRT : ground);
                if (!path) {
                    plantBed(plan, x, z);
                }
            }
        }
    }

    private static void plantBed(Blueprint plan, int x, int z) {
        if (Math.abs(x) == HALF || z == BACK) {
            return;
        }
        BlockState plant = switch (Mason.speck(x, 11, z)) {
            case 0, 1 -> Blocks.FLOWERING_AZALEA.getDefaultState();
            case 2 -> Blocks.AZALEA.getDefaultState();
            case 3, 4 -> Blocks.FERN.getDefaultState();
            case 5 -> Blocks.PINK_TULIP.getDefaultState();
            case 6 -> Blocks.ALLIUM.getDefaultState();
            case 7 -> ModBlocks.HEATHER.getDefaultState();
            case 8 -> Blocks.OXEYE_DAISY.getDefaultState();
            case 9 -> Blocks.WHITE_TULIP.getDefaultState();
            default -> Blocks.SHORT_GRASS.getDefaultState();
        };
        plan.set(x, FLOOR, z, plant);
    }

    private static void drawGlass(Blueprint plan) {
        for (int z = FRONT - 1; z <= BACK + 1; z++) {
            boolean end = z < FRONT || z > BACK;
            boolean frame = end || Math.floorMod(z - FRONT, FRAME) == 1;
            for (int side : new int[]{-1, 1}) {
                for (int up = -1; up < EAVES; up++) {
                    Block pane = frame || up == EAVES - 1 ? ModBlocks.VERDIGRIS_TILES : ModBlocks.LEADED_SEAGLASS;
                    plan.set(side * (HALF + 1), FLOOR + up, z, up < 1 ? ModBlocks.LIMEWASH_BRICKS : pane);
                }
            }
            if (end) {
                for (int x = -HALF; x <= HALF; x++) {
                    int height = EAVES + (int) Math.round(Mason.dome(Math.abs(x), VAULT_HALF, VAULT_HEIGHT));
                    for (int up = -1; up < height; up++) {
                        boolean bar = x % FRAME == 0 || up == EAVES - 1;
                        plan.set(x, FLOOR + up, z, up < 1 ? ModBlocks.LIMEWASH_BRICKS : bar ? ModBlocks.VERDIGRIS_TILES : ModBlocks.LEADED_SEAGLASS);
                    }
                }
            }
        }
        for (int x = -HALF - 1; x <= HALF + 1; x++) {
            int top = (int) Math.round(Mason.dome(Math.abs(x), VAULT_HALF + 0.4, VAULT_HEIGHT));
            int outside = (int) Math.round(Mason.dome(Math.abs(x) + 1, VAULT_HALF + 0.4, VAULT_HEIGHT));
            for (int z = FRONT - 1; z <= BACK + 1; z++) {
                boolean frame = z < FRONT || z > BACK || Math.floorMod(z - FRONT, FRAME) == 1;
                for (int up = Math.min(top, outside + 1); up <= top; up++) {
                    plan.set(x, FLOOR + EAVES + up, z, x == 0 ? ModBlocks.BRASS_PLATING : frame ? ModBlocks.VERDIGRIS_TILES : ModBlocks.LEADED_SEAGLASS);
                }
            }
        }
    }

    /** Through the wall of the lighthouse and into the green. */
    private static void drawVestibule(Blueprint plan) {
        for (int z = 71; z <= FRONT - 1; z++) {
            for (int x = -2; x <= 2; x++) {
                boolean wall = Math.abs(x) == 2;
                if (Math.hypot(x, z - AcademyPlan.TOWER) > 14.4 || !wall) {
                    plan.set(x, FLOOR - 1, z, ModBlocks.HARBOR_TILES);
                    for (int up = 0; up < 4; up++) {
                        if (wall || up == 3) {
                            plan.set(x, FLOOR + up, z, up == 3 ? ModBlocks.VERDIGRIS_TILES : ModBlocks.LIMEWASH_BRICKS);
                        } else {
                            plan.erase(x, FLOOR + up, z);
                        }
                    }
                }
            }
        }
    }

    private static void furnish(Blueprint plan) {
        Mason.tree(plan, 0, FLOOR, TREE, 6, 4.3, Blocks.OAK_LOG, Blocks.FLOWERING_AZALEA_LEAVES);
        plan.set(-1, FLOOR + 3, TREE, Blocks.SHROOMLIGHT).set(1, FLOOR + 4, TREE - 1, Blocks.SHROOMLIGHT);
        for (int side : new int[]{-1, 1}) {
            for (int z : new int[]{TREE - 2, TREE + 1}) {
                plan.set(side * 4, FLOOR, z, facing(ModBlocks.ARMCHAIRS.get(House.BRIAR), side > 0 ? Direction.WEST : Direction.EAST));
            }
            for (int z = BACK - 4; z <= BACK; z += 2) {
                Mason.bed(plan, House.BRIAR, side * 7, FLOOR, z, side > 0 ? Direction.EAST : Direction.WEST);
            }
            plan.set(side * 5, FLOOR, BACK, Blocks.BOOKSHELF).set(side * 5, FLOOR + 1, BACK, ModBlocks.BRASS_LAMP);
            plan.set(side * 3, FLOOR + 3, BACK, facing(ModBlocks.BANNERS.get(House.BRIAR), Direction.NORTH));
            plan.set(side * 3, FLOOR + 4, FRONT, facing(ModBlocks.BANNERS.get(House.BRIAR), Direction.SOUTH));
            for (int z = FRONT + 4; z < BACK; z += 6) {
                hang(plan, side * 5, z);
                plan.set(side * 8, FLOOR + 4, z, Mason.light(11));
            }
        }
        plan.set(0, FLOOR + 4, BACK, facing(ModBlocks.SHIELDS.get(House.BRIAR), Direction.NORTH));
        plan.set(0, FLOOR, BACK - 2, ModBlocks.BRASS_BRAZIER);
    }

    /** Glowing berries on vines under the glass. */
    private static void hang(Blueprint plan, int x, int z) {
        int top = FLOOR + EAVES + (int) Math.round(Mason.dome(Math.abs(x) + 1, VAULT_HALF + 0.4, VAULT_HEIGHT));
        int length = 2 + Mason.speck(x, 2, z) % 3;
        for (int i = 0; i <= length; i++) {
            Block vine = i == length ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT;
            plan.set(x, top - i, z, vine.getDefaultState().with(CaveVines.BERRIES, i % 2 == length % 2));
        }
    }
}
