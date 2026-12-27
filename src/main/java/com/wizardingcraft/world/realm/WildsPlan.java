package com.wizardingcraft.world.realm;

import com.wizardingcraft.house.House;
import com.wizardingcraft.loot.ModChests;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModEntities;
import com.wizardingcraft.world.SkerryRealm;
import com.wizardingcraft.world.academy.AcademyPlan;
import com.wizardingcraft.world.build.Blueprint;
import com.wizardingcraft.world.build.Mason;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;

import static com.wizardingcraft.world.build.Mason.beam;
import static com.wizardingcraft.world.build.Mason.facing;

/**
 * What lies around the academy: two rope bridges, the edge of the Gnarlwood with the keeper's cottage, a ring of old stones, and
 * trees on the rocks. Drawn in the coordinates of the world.
 */
public final class WildsPlan {
    private static final int TERRACE = SkerryRealm.ACADEMY.getY() + AcademyPlan.FLOOR;
    private static final double SAG = 2.4;
    private static final int FIELD_BRIDGE = SkerryRealm.FIELD.center().getZ();
    private static final int WOODS_BRIDGE = 57;
    private static final int WOODS_EDGE = -89;
    static final BlockPos COTTAGE = new BlockPos(-103, 0, 68);
    static final BlockPos RING = new BlockPos(-152, 0, 50);
    private static final double RING_RADIUS = 9.0;
    /** Counted from the middle of the match field: where the rope bridge ends. */
    public static final BlockPos FIELD_WELL = new BlockPos(-30, 0, 5);
    private static final int GRID = 8;
    private static final Mason.Stone THATCH = new Mason.Stone(Blocks.HAY_BLOCK, null, null);
    private static final Block TRUNK = Blocks.DARK_OAK_WOOD;

    private WildsPlan() {
    }

    static Blueprint draw() {
        Blueprint plan = new Blueprint();
        drawFieldIsland(plan);
        drawWoods(plan);
        drawPath(plan);
        drawRing(plan);
        drawCottage(plan);
        drawWells(plan);
        drawBridge(plan, 33, TERRACE, 80, SkerryTerrain.GROUND + 1, FIELD_BRIDGE);
        drawBridge(plan, -43, TERRACE, WOODS_EDGE, ground(WOODS_EDGE, WOODS_BRIDGE), WOODS_BRIDGE);
        SkerryTerrain.eachStack((x, z, radius) -> {
            for (int i = 0; i < radius / 3.0; i++) {
                pine(plan, x + Mason.speck(x, i, z) / 3 - 3, z + Mason.speck(x, i + 9, z) / 3 - 3, 4 + Mason.speck(x, i, 3) / 4);
            }
        });
        return plan;
    }

    /** In the ring of old stones, beside the fire. */
    public static BlockPos gnarlwoodWell() {
        return new BlockPos(RING.getX() + 2, ground(RING.getX(), RING.getZ()), RING.getZ());
    }

    private static void drawWells(Blueprint plan) {
        for (BlockPos well : new BlockPos[]{gnarlwoodWell(), SkerryRealm.FIELD.center().add(FIELD_WELL)}) {
            plan.set(well.getX(), well.getY(), well.getZ(), ModBlocks.TIDEWELL);
        }
    }

    /** The first layer above the ground. */
    private static int ground(int x, int z) {
        return SkerryTerrain.top(x, z) + 1;
    }

    // Bridges.

    /** Boards on ropes, hanging through a little in the middle. It runs along x. */
    private static void drawBridge(Blueprint plan, int fromX, int fromY, int toX, int toY, int z) {
        int length = Math.abs(toX - fromX);
        int step = Integer.signum(toX - fromX);
        for (int i = 0; i <= length; i++) {
            double share = (double) i / length;
            int halves = (int) Math.round(2.0 * (MathHelper.lerp(share, fromY, toY) - SAG * 4.0 * share * (1.0 - share)));
            boolean whole = halves % 2 == 0;
            int y = Math.floorDiv(halves - 1, 2);
            int x = fromX + step * i;
            for (int j = -1; j <= 1; j++) {
                plan.set(x, y, z + j, whole ? Mason.highSlab(ModBlocks.DECK_SLAB) : ModBlocks.DECK_SLAB.getDefaultState());
            }
            boolean post = i % 8 == 0 || i == length;
            for (int j : new int[]{-2, 2}) {
                plan.set(x, y, z + j, beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X)).set(x, y + 1, z + j, Blocks.DARK_OAK_FENCE);
                if (post) {
                    plan.set(x, y + 1, z + j, Blocks.STRIPPED_SPRUCE_LOG).set(x, y + 2, z + j, ModBlocks.BRASS_LAMP);
                }
            }
        }
    }

    // The island of the field.

    private static void drawFieldIsland(Blueprint plan) {
        BlockPos field = SkerryRealm.FIELD.center();
        int gateway = field.getX() - 36;
        for (int x = 80; x <= gateway; x++) {
            for (int j = -2; j <= 2; j++) {
                plan.set(x, SkerryTerrain.GROUND, FIELD_BRIDGE + j, Math.abs(j) == 2 ? ModBlocks.SALTWORN_BRICKS : ModBlocks.HARBOR_TILES);
                plan.set(x, SkerryTerrain.GROUND + 1, FIELD_BRIDGE + j, Blocks.AIR);
            }
        }
        for (int x : new int[]{82, 90}) {
            Mason.lampPost(plan, x, SkerryTerrain.GROUND + 1, FIELD_BRIDGE - 3);
            Mason.lampPost(plan, x, SkerryTerrain.GROUND + 1, FIELD_BRIDGE + 3);
        }
        for (int side : new int[]{-1, 1}) {
            for (int end : new int[]{-1, 1}) {
                for (int i = 0; i < 4; i++) {
                    int x = field.getX() + side * (38 + 5 * (i % 2) + Mason.speck(i, side, end) / 5);
                    int z = field.getZ() + end * (42 + 6 * (i / 2) + Mason.speck(i, end, side) / 6);
                    Mason.tree(plan, x, ground(x, z), z, 5 + i % 2, 3.2, Blocks.BIRCH_LOG, i == 2 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.BIRCH_LEAVES);
                }
            }
        }
    }

    // The Gnarlwood.

    private static double pathAt(int x) {
        return WOODS_BRIDGE - 4.0 + 4.0 * Math.cos((x - WOODS_EDGE) * 0.085);
    }

    private static void drawPath(Blueprint plan) {
        for (int x = RING.getX() + 9; x <= WOODS_EDGE + 1; x++) {
            double middle = pathAt(x);
            for (int z = (int) middle - 3; z <= middle + 3; z++) {
                if (Math.abs(z - middle) > 1.5 + 0.2 * Mason.speck(x, 1, z) / 8.0) {
                    continue;
                }
                int y = ground(x, z);
                plan.set(x, y - 1, z, Mason.speck(x, 2, z) < 4 ? Blocks.COARSE_DIRT : Mason.speck(x, 2, z) < 6 ? Blocks.MOSSY_COBBLESTONE : Blocks.DIRT_PATH).set(x, y, z, Blocks.AIR);
            }
            // The lamps stop where the keeper no longer likes to go.
            if (Math.floorMod(x, 11) == 0 && x > -132) {
                int z = (int) Math.round(middle) + (Math.floorMod(x, 22) == 0 ? 3 : -3);
                int y = ground(x, z);
                plan.fill(x, y, z, x, y + 1, z, Blocks.DARK_OAK_FENCE).set(x, y + 2, z, ModBlocks.BRASS_LAMP);
            }
        }
        // From the path to the cottage.
        for (int z = (int) pathAt(COTTAGE.getX()); z <= COTTAGE.getZ() - 5; z++) {
            for (int x = COTTAGE.getX() - 1; x <= COTTAGE.getX(); x++) {
                plan.set(x, ground(x, z) - 1, z, Blocks.DIRT_PATH).set(x, ground(x, z), z, Blocks.AIR);
            }
        }
    }

    private static void drawWoods(Blueprint plan) {
        BlockPos middle = SkerryRealm.GNARLWOOD;
        for (int i = -7; i <= 7; i++) {
            for (int k = -8; k <= 8; k++) {
                int x = middle.getX() + i * GRID + Mason.speck(i, 1, k) / 3 - 2;
                int z = middle.getZ() + k * GRID + Mason.speck(i, 2, k) / 3 - 2;
                boolean open = SkerryTerrain.besideWoods(x, z) > -6.0 || Math.abs(z - pathAt(x)) < 4.5 || Math.hypot(x - RING.getX(), z - RING.getZ()) < RING_RADIUS + 6.0
                        || Math.hypot(x - COTTAGE.getX(), z - COTTAGE.getZ()) < 15.0;
                int kind = Mason.speck(i, 3, k);
                if (!open && kind < 13) {
                    boolean dead = kind < 3;
                    int height = dead ? 6 + kind : 7 + kind / 2 + (x < middle.getX() ? 3 : 0);
                    gnarl(plan, x, z, height, dead, kind + i * 3 + k);
                }
            }
        }
    }

    /** A tree that has leaned away from the west wind all its life. */
    private static void gnarl(Blueprint plan, int x, int z, int height, boolean dead, int seed) {
        int foot = ground(x, z);
        for (int i = 0; i < 5; i++) {
            double angle = Math.toRadians(i * 72.0 + seed * 25.0);
            for (int out = 1; out <= 2 + (seed + i & 1); out++) {
                int rootX = x + (int) Math.round(out * Math.cos(angle));
                int rootZ = z + (int) Math.round(out * Math.sin(angle));
                plan.set(rootX, ground(rootX, rootZ), rootZ, TRUNK);
                if (out == 1) {
                    plan.set(rootX, foot + 1, rootZ, TRUNK);
                }
            }
        }
        double atX = x;
        double atZ = z;
        for (int up = -1; up < height; up++) {
            double share = (double) Math.max(0, up) / height;
            atX += 0.08 + 0.62 * share;
            atZ += 0.34 * Math.sin(up * 0.8 + seed);
            int trunkX = (int) Math.round(atX);
            int trunkZ = (int) Math.round(atZ);
            plan.set(trunkX, foot + up, trunkZ, TRUNK);
            if (share < 0.55) {
                plan.set(trunkX + 1, foot + up, trunkZ, TRUNK).set(trunkX, foot + up, trunkZ + 1, TRUNK).set(trunkX + 1, foot + up, trunkZ + 1, TRUNK);
            } else {
                // So that the trunk never hangs in the air at a bend.
                plan.set(trunkX - 1, foot + up, trunkZ, TRUNK);
            }
            if (up > 2 && up % 3 == seed % 3) {
                branch(plan, trunkX, foot + up, trunkZ, seed * 67.0 + up * 137.0, dead);
            }
            if (up == 2 && seed % 4 == 0) {
                plan.set(trunkX + 2, foot + up, trunkZ, Blocks.GLOW_LICHEN.getDefaultState().with(Properties.WEST, true));
            }
        }
        if (!dead) {
            crown(plan, (int) Math.round(atX), foot + height, (int) Math.round(atZ), 3.6 + (seed & 3) * 0.4);
        }
    }

    private static void branch(Blueprint plan, int x, int y, int z, double bearing, boolean dead) {
        double angle = Math.toRadians(bearing);
        // Most of them point away from the wind.
        double alongX = Math.cos(angle) * 0.75 + 0.45;
        double alongZ = Math.sin(angle);
        int length = dead ? 3 : 4;
        for (int out = 1; out <= length; out++) {
            plan.set(x + (int) Math.round(out * alongX), y + out / 2, z + (int) Math.round(out * alongZ), TRUNK);
        }
        if (!dead) {
            crown(plan, x + (int) Math.round(length * alongX), y + length / 2 + 1, z + (int) Math.round(length * alongZ), 2.3);
        }
    }

    /** Flat like a cloud, and longer on the side that the wind blows to. */
    private static void crown(Blueprint plan, int x, int y, int z, double radius) {
        int reach = MathHelper.ceil(radius * 1.5);
        for (int i = -reach; i <= reach; i++) {
            for (int k = -reach; k <= reach; k++) {
                for (int up = -1; up <= 1; up++) {
                    double away = Math.hypot(Math.hypot(i / (i > 0 ? 1.4 : 1.0), k), up * radius * 0.62);
                    if (away < radius - 0.5 || away < radius && Mason.speck(x + i, y + up, z + k) < 8) {
                        BlockState there = plan.at(x + i, y + up, z + k);
                        if (there == null || !there.isOf(TRUNK)) {
                            int speck = Mason.speck(x + i, y, z + k);
                            plan.set(x + i, y + up, z + k, Mason.leaves(speck < 3 ? Blocks.AZALEA_LEAVES : speck < 5 ? Blocks.SPRUCE_LEAVES : Blocks.DARK_OAK_LEAVES));
                        }
                    }
                }
            }
        }
    }

    /** A small tree on bare rock, bent like the others. */
    private static void pine(Blueprint plan, int x, int z, int height) {
        int foot = ground(x, z);
        if (foot < SkerryRealm.SEA + 6) {
            return;
        }
        double atX = x;
        for (int up = 0; up < height; up++) {
            atX += 0.4 * up / height;
            plan.set((int) Math.round(atX), foot + up, z, Blocks.SPRUCE_WOOD);
        }
        crown(plan, (int) Math.round(atX), foot + height, z, 2.2);
    }

    /** Stones that were there before the academy. */
    private static void drawRing(Blueprint plan) {
        int middle = ground(RING.getX(), RING.getZ());
        for (int i = 0; i < 9; i++) {
            double angle = Math.toRadians(i * 40.0 + 20.0);
            int x = RING.getX() + (int) Math.round(RING_RADIUS * Math.cos(angle));
            int z = RING.getZ() + (int) Math.round(RING_RADIUS * Math.sin(angle));
            int foot = ground(x, z);
            int height = 3 + Mason.speck(i, 4, 7) % 4;
            for (int up = -1; up < height; up++) {
                plan.set(x, foot + up, z, up == 2 && i % 3 == 0 ? Blocks.CRYING_OBSIDIAN : Mason.speck(x, up, z) < 6 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLED_DEEPSLATE);
                if (up < height - 1 - i % 2) {
                    plan.set(x + (Math.abs(Math.cos(angle)) < 0.7 ? 1 : 0), foot + up, z + (Math.abs(Math.cos(angle)) < 0.7 ? 0 : 1), Blocks.COBBLED_DEEPSLATE);
                }
            }
        }
        Mason.disc(2.4, (x, z, distance) -> plan.set(RING.getX() + x, middle - 1, RING.getZ() + z, distance < 1.2 ? Blocks.DEEPSLATE_TILES : Blocks.MOSSY_COBBLESTONE)
                .set(RING.getX() + x, middle, RING.getZ() + z, Blocks.AIR));
        plan.set(RING.getX(), middle, RING.getZ(), Blocks.SOUL_CAMPFIRE).chest(RING.getX() - 2, middle, RING.getZ(), Direction.EAST, ModChests.GNARLWOOD);
    }

    // The keeper's cottage.

    private static void drawCottage(Blueprint plan) {
        int x0 = COTTAGE.getX();
        int z0 = COTTAGE.getZ();
        int foot = ground(x0, z0);
        // A level place for house and garden.
        Mason.disc(9.5, (x, z, distance) -> {
            plan.fill(x0 + x, foot, z0 + z, x0 + x, foot + 9, z0 + z, Blocks.AIR);
            plan.set(x0 + x, foot - 1, z0 + z, Blocks.GRASS_BLOCK).footing(x0 + x, foot - 2, z0 + z, Blocks.DIRT.getDefaultState());
        });
        Mason.disc(4.6, (x, z, distance) -> {
            plan.set(x0 + x, foot - 1, z0 + z, distance > 3.6 ? Blocks.COBBLESTONE : Blocks.SPRUCE_PLANKS);
            if (distance > 3.6) {
                for (int up = 0; up < 4; up++) {
                    boolean window = up >= 1 && up <= 2 && (z == 0 || Math.abs(x) > 2 && Math.abs(z) == 1 && x > 0) && Math.abs(x) > 3;
                    plan.set(x0 + x, foot + up, z0 + z, window ? ModBlocks.LEADED_SEAGLASS : up == 0 ? Mason.speck(x, 1, z) < 6 ? Blocks.MOSSY_COBBLESTONE : Blocks.COBBLESTONE
                            : up == 3 ? beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y).getBlock() : ModBlocks.LIMEWASH);
                }
            }
        });
        Mason.roof(plan, x0 - 7, z0 - 7, x0 + 7, z0 + 7, foot + 4, (x, z) -> (6.2 - Math.hypot(x - x0, z - z0)) * 1.15, (x, z) -> THATCH);
        BlockState door = Blocks.SPRUCE_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.SOUTH);
        plan.set(x0, foot, z0 - 4, door).set(x0, foot + 1, z0 - 4, door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        // A hearth, a bed and what a keeper needs.
        plan.fill(x0, foot, z0 + 4, x0, foot + 8, z0 + 4, Blocks.BRICKS).set(x0, foot + 9, z0 + 4, Blocks.CAMPFIRE)
                .set(x0, foot, z0 + 3, facing(Blocks.SMOKER, Direction.NORTH).with(Properties.LIT, true)).set(x0, foot + 1, z0 + 3, Blocks.BRICK_SLAB);
        plan.set(x0 - 1, foot, z0 + 3, Blocks.BRICK_WALL).set(x0 + 1, foot, z0 + 3, Blocks.BRICK_WALL);
        Mason.bed(plan, House.BRIAR, x0 - 3, foot, z0, Direction.SOUTH);
        plan.set(x0 + 3, foot, z0, Blocks.CRAFTING_TABLE).set(x0 + 3, foot, z0 + 1, Blocks.BARREL).set(x0 + 2, foot, z0 - 2, facing(ModBlocks.ARMCHAIRS.get(House.BRIAR), Direction.SOUTH))
                .chest(x0 - 2, foot, z0 - 2, Direction.SOUTH, ModChests.COTTAGE)
                .fill(x0 - 4, foot + 4, z0, x0 + 4, foot + 4, z0, beam(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X)).set(x0, foot + 3, z0, Mason.hangingLamp());
        // The garden.
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 4; k++) {
                int x = x0 + 6 + i - (k > 2 ? 1 : 0);
                int z = z0 - 1 + k;
                plan.set(x, foot - 1, z, Blocks.PODZOL);
                if (Mason.speck(i, 8, k) < 7) {
                    plan.set(x, foot, z, Mason.speck(i, 9, k) < 3 ? Blocks.CARVED_PUMPKIN : Blocks.PUMPKIN);
                }
            }
        }
        plan.fill(x0 - 7, foot, z0 + 1, x0 - 7, foot, z0 + 4, beam(Blocks.SPRUCE_LOG, Direction.Axis.Z)).fill(x0 - 6, foot, z0 + 2, x0 - 6, foot, z0 + 4, beam(Blocks.SPRUCE_LOG, Direction.Axis.Z))
                .fill(x0 - 7, foot + 1, z0 + 2, x0 - 7, foot + 1, z0 + 3, beam(Blocks.SPRUCE_LOG, Direction.Axis.Z));
        plan.fill(x0 + 3, foot, z0 - 6, x0 + 3, foot + 1, z0 - 6, Blocks.DARK_OAK_FENCE).set(x0 + 3, foot + 2, z0 - 6, ModBlocks.BRASS_LAMP);
        plan.resident(x0 - 6, foot, z0 - 4, 200.0F, ModEntities.OLD_FIGUREHEAD)
                .resident(x0 + 6, foot, z0 - 7, 140.0F, ModEntities.GALEHORN).resident(x0 + 8, foot, z0 - 4, 80.0F, ModEntities.GALEHORN);
    }
}
