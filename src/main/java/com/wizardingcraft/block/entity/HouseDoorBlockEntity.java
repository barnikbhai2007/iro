package com.wizardingcraft.block.entity;

import com.wizardingcraft.block.HouseDoorBlock;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.registry.ModBlockEntities;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/** Looks out for members of its House, and moves the wings of the door on the client. */
public class HouseDoorBlockEntity extends BlockEntity {
    private static final double GREETS_WITHIN = 4.2;
    private static final int LOOKS_EVERY = 4;
    private static final float SWINGS_IN = 14.0F;

    private int unlocked;
    private float swing = -1.0F;
    private float lastSwing;

    public HouseDoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOUSE_DOOR, pos, state);
    }

    /** Keeps the door open for everybody for a while. */
    public void unlock(int ticks) {
        unlocked = Math.max(unlocked, ticks);
    }

    /** How far the door is open, from 0 to 1. */
    public float swing(float tickDelta) {
        return MathHelper.lerp(tickDelta, lastSwing, Math.max(0.0F, swing));
    }

    public void tick(World world, BlockPos pos, BlockState state) {
        boolean open = state.get(HouseDoorBlock.OPEN);
        if (!(world instanceof ServerWorld server)) {
            float target = open ? 1.0F : 0.0F;
            // A door that has just come into view does not move first.
            lastSwing = swing < 0.0F ? target : swing;
            swing = swing < 0.0F ? target : MathHelper.stepTowards(swing, target, 1.0F / SWINGS_IN);
            return;
        }
        unlocked = Math.max(0, unlocked - 1);
        if ((server.getTime() + pos.asLong()) % LOOKS_EVERY == 0 && state.getBlock() instanceof HouseDoorBlock door) {
            boolean wanted = unlocked > 0 || isMemberNear(server, Vec3d.ofCenter(pos), door);
            if (wanted != open) {
                door.swing(server, pos, state, wanted);
            }
        }
    }

    private static boolean isMemberNear(ServerWorld world, Vec3d middle, HouseDoorBlock door) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (!player.isSpectator() && player.squaredDistanceTo(middle) < GREETS_WITHIN * GREETS_WITHIN
                    && WizardDataManager.get(player).house().filter(house -> house == door.house()).isPresent()) {
                return true;
            }
        }
        return false;
    }
}
