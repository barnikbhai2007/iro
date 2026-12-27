package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Marks where the moonlight over a lit well is drawn. */
public class TidewellBlockEntity extends BlockEntity {
    public TidewellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TIDEWELL, pos, state);
    }
}
