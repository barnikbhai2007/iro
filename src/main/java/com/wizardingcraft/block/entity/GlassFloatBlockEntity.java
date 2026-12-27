package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import it.unimi.dsi.fastutil.HashCommon;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** Lets a glass float be drawn on its own. Its drift follows from where it is, so nothing has to be saved. */
public class GlassFloatBlockEntity extends BlockEntity {
    private final float phase;

    public GlassFloatBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLASS_FLOAT, pos, state);
        this.phase = (HashCommon.mix(pos.asLong()) & 0xFFFF) / 65536.0F * MathHelper.TAU;
    }

    /** Where this float is in its drift, in radians. Keeps neighbours from moving as one. */
    public float phase() {
        return phase;
    }
}
