package com.wizardingcraft.block.entity;

import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.math.BlockPos;

/** Remembers which lamp stood here while it burned. */
public class DousedLightBlockEntity extends BlockEntity {
    private static final String LAMP_KEY = "Lamp";

    private BlockState lamp = Blocks.TORCH.getDefaultState();

    public DousedLightBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DOUSED_LIGHT, pos, state);
    }

    public BlockState lamp() {
        return lamp;
    }

    public void remember(BlockState burning) {
        lamp = burning;
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        nbt.put(LAMP_KEY, NbtHelper.fromBlockState(lamp));
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        BlockState read = NbtHelper.toBlockState(registries.getWrapperOrThrow(RegistryKeys.BLOCK), nbt.getCompound(LAMP_KEY));
        lamp = read.isAir() ? Blocks.TORCH.getDefaultState() : read;
    }

    @Override
    public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
