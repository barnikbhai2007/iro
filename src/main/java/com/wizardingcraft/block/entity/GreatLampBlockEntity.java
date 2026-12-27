package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Lets the client draw the star, the lenses and the beams of the Great Lamp. */
public class GreatLampBlockEntity extends BlockEntity {
    public GreatLampBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GREAT_LAMP, pos, state);
    }
}
