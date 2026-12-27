package com.wizardingcraft.world.build;

import com.wizardingcraft.house.House;
import com.wizardingcraft.registry.ModBlocks;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LanternBlock;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.LightBlock;
import net.minecraft.block.PillarBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

/** The simple shapes and turned blocks that every building is made of. */
public final class Mason {
    public static final Stone TILES = new Stone(ModBlocks.VERDIGRIS_TILES, ModBlocks.VERDIGRIS_TILE_SLAB, ModBlocks.VERDIGRIS_TILE_STAIRS);
    public static final Stone SLATE = new Stone(ModBlocks.HARBOR_TILES, ModBlocks.HARBOR_TILE_SLAB, ModBlocks.HARBOR_TILE_STAIRS);
    public static final Stone TIMBER = new Stone(ModBlocks.DECK_PLANKS, ModBlocks.DECK_SLAB, ModBlocks.DECK_STAIRS);
    public static final Stone WHITE = new Stone(ModBlocks.LIMEWASH_BRICKS, ModBlocks.LIMEWASH_BRICK_SLAB, ModBlocks.LIMEWASH_BRICK_STAIRS);
    public static final Stone GREY = new Stone(ModBlocks.SALTWORN_BRICKS, ModBlocks.SALTWORN_BRICK_SLAB, ModBlocks.SALTWORN_BRICK_STAIRS);
    public static final Stone BRASS = new Stone(ModBlocks.BRASS_PLATING, null, null);

    /** What a roof is made of. Without slabs and stairs it is rounded to whole blocks. */
    public record Stone(Block full, @Nullable Block slab, @Nullable Block stairs) {
    }

    /** The height of a roof above its foot over every column. Nothing stands where it is 0 or less. */
    @FunctionalInterface
    public interface Surface {
        double at(int x, int z);
    }

    @FunctionalInterface
    public interface Cover {
        Stone of(int x, int z);
    }

    @FunctionalInterface
    public interface Column {
        void draw(int x, int z, double distance);
    }

    private Mason() {
    }

    // Turned and coloured blocks.

    public static BlockState facing(Block block, Direction front) {
        return block.getDefaultState().with(Properties.HORIZONTAL_FACING, front);
    }

    public static BlockState stairs(Block block, Direction climbs, BlockHalf half) {
        return block.getDefaultState().with(StairsBlock.FACING, climbs).with(StairsBlock.HALF, half);
    }

    public static BlockState stairs(Block block, Direction climbs) {
        return stairs(block, climbs, BlockHalf.BOTTOM);
    }

    public static BlockState highSlab(Block block) {
        return block.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);
    }

    public static BlockState beam(Block log, Direction.Axis axis) {
        return log.getDefaultState().with(PillarBlock.AXIS, axis);
    }

    public static BlockState hangingLamp() {
        return ModBlocks.BRASS_LAMP.getDefaultState().with(LanternBlock.HANGING, true);
    }

    /** Light without a lamp. */
    public static BlockState light(int level) {
        return Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, level);
    }

    /** Leaves that stay without a trunk nearby. */
    public static BlockState leaves(Block leaves) {
        return leaves.getDefaultState().with(LeavesBlock.PERSISTENT, true);
    }

    public static Block paint(House house) {
        return switch (house) {
            case KILN -> Blocks.ORANGE_CONCRETE;
            case BRIAR -> Blocks.LIME_CONCRETE;
            case COMET -> Blocks.PURPLE_CONCRETE;
            case TIDE -> Blocks.LIGHT_BLUE_CONCRETE;
        };
    }

    public static Block cloth(House house) {
        return switch (house) {
            case KILN -> Blocks.ORANGE_WOOL;
            case BRIAR -> Blocks.LIME_WOOL;
            case COMET -> Blocks.PURPLE_WOOL;
            case TIDE -> Blocks.LIGHT_BLUE_WOOL;
        };
    }

    public static Block carpet(House house) {
        return switch (house) {
            case KILN -> Blocks.ORANGE_CARPET;
            case BRIAR -> Blocks.LIME_CARPET;
            case COMET -> Blocks.PURPLE_CARPET;
            case TIDE -> Blocks.LIGHT_BLUE_CARPET;
        };
    }

    public static Block glass(House house) {
        return switch (house) {
            case KILN -> Blocks.ORANGE_STAINED_GLASS;
            case BRIAR -> Blocks.LIME_STAINED_GLASS;
            case COMET -> Blocks.PURPLE_STAINED_GLASS;
            case TIDE -> Blocks.LIGHT_BLUE_STAINED_GLASS;
        };
    }

    // Chance that comes out the same every time.

    /** A number from 0 to 15 for each place. */
    public static int speck(int x, int y, int z) {
        long mix = x * 73428767L ^ y * 912931L ^ z * 42317861L;
        mix = (mix ^ mix >>> 13) * 0x5DEECE66DL;
        return (int) (mix >>> 23) & 15;
    }

    /** Soft hills between -1 and 1. */
    public static double swell(double x, double z, int seed) {
        int x0 = MathHelper.floor(x);
        int z0 = MathHelper.floor(z);
        double u = MathHelper.perlinFade(x - x0);
        double v = MathHelper.perlinFade(z - z0);
        double near = MathHelper.lerp(u, height(x0, z0, seed), height(x0 + 1, z0, seed));
        double far = MathHelper.lerp(u, height(x0, z0 + 1, seed), height(x0 + 1, z0 + 1, seed));
        return MathHelper.lerp(v, near, far);
    }

    private static double height(int x, int z, int seed) {
        return speck(x * 3 + seed, seed * 7, z * 5 - seed) / 7.5 - 1.0;
    }

    /** Salt-worn bricks as the sea has left them. */
    public static Block weathered(int x, int y, int z) {
        return speck(x, y, z) < 4 ? ModBlocks.MOSSY_SALTWORN_BRICKS : ModBlocks.SALTWORN_BRICKS;
    }

    // Shapes.

    /** Every column of a disc around the middle of the plan. */
    public static void disc(double radius, Column column) {
        int reach = MathHelper.ceil(radius);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double distance = Math.hypot(x, z);
                if (distance <= radius) {
                    column.draw(x, z, distance);
                }
            }
        }
    }

    /** Whether a column is at the edge of a disc, so that a closed railing can stand on it. */
    public static boolean isRim(int x, int z, double radius) {
        if (Math.hypot(x, z) > radius) {
            return false;
        }
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (Math.hypot(x + i, z + j) > radius) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The direction of a column seen from the middle in degrees: 0 is the front, 90 the side with rising x. */
    public static double bearing(double x, double z) {
        double degrees = Math.toDegrees(Math.atan2(x, -z));
        return degrees < 0.0 ? degrees + 360.0 : degrees;
    }

    /** How many degrees lie between two directions, at most 180. */
    public static double apart(double one, double other) {
        return Math.abs(MathHelper.wrapDegrees(one - other));
    }

    /** A dome: the height of half a ball that is squeezed to the given height. */
    public static double dome(double distance, double radius, double height) {
        double share = distance / radius;
        return share >= 1.0 ? 0.0 : height * Math.sqrt(1.0 - share * share);
    }

    /** A roof, one block thick, that follows a surface. Slabs and stairs make it smooth. */
    public static void roof(Blueprint plan, int x0, int z0, int x1, int z1, int foot, Surface surface, Cover cover) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                int top = halves(surface, x, z);
                if (top <= 0) {
                    continue;
                }
                int lowest = top;
                Direction down = Direction.NORTH;
                for (Direction side : Direction.Type.HORIZONTAL) {
                    int next = Math.max(0, halves(surface, x + side.getOffsetX(), z + side.getOffsetZ()));
                    if (next < lowest) {
                        lowest = next;
                        down = side;
                    }
                }
                Stone stone = cover.of(x, z);
                int peak = (top - 1) / 2;
                for (int y = Math.min(peak, lowest / 2); y < peak; y++) {
                    plan.set(x, foot + y, z, stone.full());
                }
                boolean steep = top - lowest >= 2;
                BlockState ending = stone.full().getDefaultState();
                if (steep && stone.stairs() != null) {
                    ending = stairs(stone.stairs(), down.getOpposite());
                } else if (!steep && top % 2 == 1 && stone.slab() != null) {
                    ending = stone.slab().getDefaultState();
                    // A slab alone would leave a gap to a lower neighbour.
                    if (peak > 0) {
                        plan.set(x, foot + peak - 1, z, stone.full());
                    }
                }
                plan.set(x, foot + peak, z, ending);
            }
        }
    }

    private static int halves(Surface surface, int x, int z) {
        return (int) Math.round(surface.at(x, z) * 2.0);
    }

    /** A bed, given its foot and the direction in which the pillow lies. */
    public static void bed(Blueprint plan, House house, int x, int y, int z, Direction pillow) {
        Block bed = switch (house) {
            case KILN -> Blocks.ORANGE_BED;
            case BRIAR -> Blocks.LIME_BED;
            case COMET -> Blocks.PURPLE_BED;
            case TIDE -> Blocks.LIGHT_BLUE_BED;
        };
        BlockState foot = facing(bed, pillow);
        plan.set(x, y, z, foot).set(x + pillow.getOffsetX(), y, z + pillow.getOffsetZ(), foot.with(BedBlock.PART, BedPart.HEAD));
    }

    /** A lamp on a stone post. */
    public static void lampPost(Blueprint plan, int x, int y, int z) {
        plan.set(x, y, z, ModBlocks.LIMEWASH_BRICKS).fill(x, y + 1, z, x, y + 2, z, ModBlocks.LIMEWASH_BRICK_WALL).set(x, y + 3, z, ModBlocks.BRASS_LAMP);
    }

    /** A slim round tower with a pointed copper roof. */
    public static void turret(Blueprint plan, int x, int foot, int z, int height, double radius) {
        disc(radius + 0.95, (i, j, distance) -> {
            boolean within = distance <= radius;
            for (int y = 0; y < height; y++) {
                boolean collar = y == height - 1;
                if (within || collar) {
                    plan.set(x + i, foot + y, z + j, collar ? ModBlocks.LIMEWASH_BRICKS : y < 2 ? weathered(i, y, j) : ModBlocks.LIMEWASH);
                }
            }
        });
        // One slit on each side.
        for (Direction side : Direction.Type.HORIZONTAL) {
            int out = (int) radius;
            plan.fill(x + side.getOffsetX() * out, foot + height - 5, z + side.getOffsetZ() * out,
                    x + side.getOffsetX() * out, foot + height - 4, z + side.getOffsetZ() * out, ModBlocks.LEADED_SEAGLASS);
        }
        int reach = MathHelper.ceil(radius) + 2;
        roof(plan, x - reach, z - reach, x + reach, z + reach, foot + height, (i, j) -> {
            double left = radius + 1.5 - Math.hypot(i - x, j - z);
            return left <= 0.0 ? 0.0 : 0.4 + left * 1.8;
        }, (i, j) -> TILES);
        plan.set(x, foot + height + (int) Math.round((radius + 1.5) * 1.8), z, ModBlocks.BRASS_PLATING)
                .set(x, foot + height + (int) Math.round((radius + 1.5) * 1.8) + 1, z, ModBlocks.BRASS_LAMP);
    }

    /** A tree with a round crown. */
    public static void tree(Blueprint plan, int x, int y, int z, int trunk, double crown, Block log, Block leaves) {
        int middle = y + trunk;
        disc(crown, (i, j, distance) -> {
            for (int up = -(int) crown; up <= crown; up++) {
                double away = Math.hypot(distance, up * 1.35);
                if (away < crown - 0.4 || away < crown && speck(x + i, up, z + j) < 9) {
                    plan.set(x + i, middle + up, z + j, leaves(leaves));
                }
            }
        });
        plan.fill(x, y, z, x, middle, z, log);
    }
}
