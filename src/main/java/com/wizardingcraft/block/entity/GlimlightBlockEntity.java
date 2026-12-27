package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Marks where a floating orb is drawn. */
public class GlimlightBlockEntity extends BlockEntity {
    public GlimlightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLIMLIGHT, pos, state);
    }
}
