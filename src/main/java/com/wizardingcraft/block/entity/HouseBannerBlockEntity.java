package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Lets a banner be drawn with waving cloth. */
public class HouseBannerBlockEntity extends BlockEntity {
    public HouseBannerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOUSE_BANNER, pos, state);
    }
}
