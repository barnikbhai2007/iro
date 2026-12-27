package com.wizardingcraft.entity.creature;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/**
 * One piece of a Saltwyrm that can be hit. It is never drawn, because the head draws all of the body. The head
 * carries it along on the server, and here on the client it goes where the head's trail says, so its place is not sent.
 */
public class SaltwyrmSegmentEntity extends Entity {
    private static final TrackedData<Integer> HEAD = DataTracker.registerData(SaltwyrmSegmentEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> INDEX = DataTracker.registerData(SaltwyrmSegmentEntity.class, TrackedDataHandlerRegistry.INTEGER);
    /** Its hide is thicker than its face. */
    private static final float SHARE_OF_DAMAGE = 0.7F;

    public SaltwyrmSegmentEntity(EntityType<? extends SaltwyrmSegmentEntity> type, World world) {
        super(type, world);
        noClip = true;
    }

    public void belongTo(SaltwyrmEntity head, int index) {
        dataTracker.set(HEAD, head.getId());
        dataTracker.set(INDEX, index);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(HEAD, 0);
        builder.add(INDEX, 0);
    }

    public @Nullable SaltwyrmEntity head() {
        return getWorld().getEntityById(dataTracker.get(HEAD)) instanceof SaltwyrmEntity wyrm ? wyrm : null;
    }

    @Override
    public void tick() {
        SaltwyrmEntity head = head();
        if (head == null || head.isRemoved()) {
            if (!getWorld().isClient) {
                discard();
            }
            return;
        }
        super.tick();
        if (getWorld().isClient) {
            setPosition(head.piece(dataTracker.get(INDEX), 1.0F));
        }
    }

    @Override
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int interpolationSteps) {
        // The head knows better where it is.
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        SaltwyrmEntity head = head();
        return head != null && !isInvulnerableTo(source) && head.damage(source, amount * SHARE_OF_DAMAGE);
    }

    @Override
    public boolean canHit() {
        SaltwyrmEntity head = head();
        return !isRemoved() && head != null && head.isAlive() && !head.isUnderground();
    }

    @Override
    public boolean isPartOf(Entity entity) {
        return this == entity || head() == entity;
    }

    @Override
    public boolean shouldSave() {
        return false;
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        dataTracker.set(INDEX, nbt.getInt("Index"));
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        nbt.putInt("Index", dataTracker.get(INDEX));
    }
}
