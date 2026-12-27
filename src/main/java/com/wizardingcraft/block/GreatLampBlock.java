package com.wizardingcraft.block;

import com.wizardingcraft.block.entity.GreatLampBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** The lamp of the lighthouse: a fallen star behind turning lenses. At night its two beams sweep over the sea. */
public class GreatLampBlock extends PropBlock implements BlockEntityProvider {
    public GreatLampBlock(Settings settings) {
        super(Block.createCuboidShape(1, 0, 1, 15, 16, 15), settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new GreatLampBlockEntity(pos, state);
    }
}
