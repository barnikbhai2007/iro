package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Lets the client draw the water in a Tide-Column. The lowest piece does it for the whole column. */
public class TideColumnBlockEntity extends BlockEntity {
    public TideColumnBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TIDE_COLUMN, pos, state);
    }
}
