package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Lets the ring of a goal gate be drawn, which is far bigger than a block model may be. */
public class GateBlockEntity extends BlockEntity {
    public GateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GATE, pos, state);
    }
}
