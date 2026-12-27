package com.wizardingcraft.block;

import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

import java.util.EnumMap;
import java.util.Map;

/** Turns collision shapes, so each only has to be written once. */
public final class Shapes {
    private Shapes() {
    }

    /** The shape of something facing north, for each of the four ways it can face. */
    public static Map<Direction, VoxelShape> turned(VoxelShape north) {
        Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);
        VoxelShape shape = north;
        for (Direction side : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            shapes.put(side, shape);
            shape = quarterTurn(shape);
        }
        return shapes;
    }

    /** Turns a shape clockwise, seen from above. */
    public static VoxelShape quarterTurn(VoxelShape shape) {
        VoxelShape[] turned = {VoxelShapes.empty()};
        shape.forEachBox((x0, y0, z0, x1, y1, z1) -> turned[0] = VoxelShapes.combine(turned[0],
                VoxelShapes.cuboid(1 - z1, y0, x0, 1 - z0, y1, x1), BooleanBiFunction.OR));
        return turned[0].simplify();
    }
}
