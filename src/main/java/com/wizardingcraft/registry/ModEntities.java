package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.entity.OldFigureheadEntity;
import com.wizardingcraft.entity.SeatEntity;
import com.wizardingcraft.entity.ThrownBrewEntity;
import com.wizardingcraft.entity.galeball.CinderEntity;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.entity.galeball.ThunderheadEntity;
import com.wizardingcraft.entity.keeper.KeeperEntity;
import com.wizardingcraft.entity.keeper.KeeperRole;
import com.wizardingcraft.entity.spell.LanternWhaleEntity;
import com.wizardingcraft.entity.spell.SafeHarborEntity;
import com.wizardingcraft.entity.spell.SpellBoltEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** Every kind of entity in the mod. */
public final class ModEntities {
    public static final EntityType<SeatEntity> SEAT = register("seat", EntityType.Builder.create(SeatEntity::new, SpawnGroup.MISC)
            .dimensions(0.1F, 0.1F).passengerAttachments(0.0F).maxTrackingRange(10).disableSaving().disableSummon().makeFireImmune());
    /** Sent once and then left alone: it flies in a straight line, which every client can work out. */
    public static final EntityType<SpellBoltEntity> SPELL_BOLT = register("spell_bolt",
            EntityType.Builder.<SpellBoltEntity>create(SpellBoltEntity::new, SpawnGroup.MISC)
                    .dimensions(0.25F, 0.25F).maxTrackingRange(8).trackingTickInterval(40).disableSaving().disableSummon().makeFireImmune());
    public static final EntityType<SafeHarborEntity> SAFE_HARBOR = register("safe_harbor",
            EntityType.Builder.<SafeHarborEntity>create(SafeHarborEntity::new, SpawnGroup.MISC)
                    .dimensions(0.5F, 0.5F).maxTrackingRange(8).trackingTickInterval(40).disableSaving().disableSummon().makeFireImmune());
    /** Told once where it goes, and then it swims there by itself on every client. */
    public static final EntityType<LanternWhaleEntity> LANTERN_WHALE = register("lantern_whale",
            EntityType.Builder.<LanternWhaleEntity>create(LanternWhaleEntity::new, SpawnGroup.MISC)
                    .dimensions(1.0F, 1.0F).maxTrackingRange(8).trackingTickInterval(100).disableSaving().disableSummon().makeFireImmune());
    public static final EntityType<OldFigureheadEntity> OLD_FIGUREHEAD = register("old_figurehead",
            EntityType.Builder.<OldFigureheadEntity>create(OldFigureheadEntity::new, SpawnGroup.MISC)
                    .dimensions(0.75F, 2.1F).eyeHeight(1.75F).maxTrackingRange(10));
    /** Flown by its rider's client, which must not be told how fast the server thinks it is. */
    public static final EntityType<BroomEntity> BROOM = register("broom",
            EntityType.Builder.<BroomEntity>create(BroomEntity::new, SpawnGroup.MISC)
                    .dimensions(BroomEntity.WIDTH, BroomEntity.HEIGHT).maxTrackingRange(12).trackingTickInterval(1).alwaysUpdateVelocity(false));
    /** The balls are reported in every tick, because players aim at them. */
    public static final EntityType<CinderEntity> CINDER = register("cinder", EntityType.Builder.<CinderEntity>create(CinderEntity::new, SpawnGroup.MISC)
            .dimensions(CinderEntity.SIZE, CinderEntity.SIZE).maxTrackingRange(12).trackingTickInterval(1).makeFireImmune());
    public static final EntityType<ThunderheadEntity> THUNDERHEAD = register("thunderhead",
            EntityType.Builder.<ThunderheadEntity>create(ThunderheadEntity::new, SpawnGroup.MISC)
                    .dimensions(ThunderheadEntity.SIZE, ThunderheadEntity.SIZE).maxTrackingRange(12).trackingTickInterval(1).makeFireImmune());
    public static final EntityType<StraystarEntity> STRAYSTAR = register("straystar",
            EntityType.Builder.<StraystarEntity>create(StraystarEntity::new, SpawnGroup.MISC)
                    .dimensions(StraystarEntity.SIZE, StraystarEntity.SIZE).maxTrackingRange(12).trackingTickInterval(1).makeFireImmune());
    /** A computer player in a match. */
    public static final EntityType<FlyerEntity> FLYER = register("flyer", EntityType.Builder.<FlyerEntity>create(FlyerEntity::new, SpawnGroup.MISC)
            .dimensions(0.6F, 1.8F).eyeHeight(1.62F).vehicleAttachment(PlayerEntity.VEHICLE_ATTACHMENT_POS)
            .maxTrackingRange(12).disableSaving().disableSummon());

    public static final EntityType<ThrownBrewEntity> THROWN_BREW = register("thrown_brew",
            EntityType.Builder.<ThrownBrewEntity>create(ThrownBrewEntity::new, SpawnGroup.MISC).dimensions(0.25F, 0.25F).maxTrackingRange(4).trackingTickInterval(10));

    // The keepers of Skerrywick.
    public static final EntityType<KeeperEntity> MAREN_OAKE = keeper("maren_oake", KeeperRole.WANDWRIGHT);
    public static final EntityType<KeeperEntity> YSOLDE_GANNET = keeper("ysolde_gannet", KeeperRole.BROOMWRIGHT);
    public static final EntityType<KeeperEntity> TOBIAH_FENN = keeper("tobiah_fenn", KeeperRole.BREWER);

    private ModEntities() {
    }

    /** Loads this class, so everything above exists before the registries are frozen. */
    public static void register() {
        FabricDefaultAttributeRegistry.register(OLD_FIGUREHEAD, OldFigureheadEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(FLYER, FlyerEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(MAREN_OAKE, KeeperEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(YSOLDE_GANNET, KeeperEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(TOBIAH_FENN, KeeperEntity.createAttributes());
        WizardingCraft.LOGGER.debug("Registered {} and all other entities", EntityType.getId(SEAT));
    }

    private static EntityType<KeeperEntity> keeper(String name, KeeperRole role) {
        return register(name, EntityType.Builder.<KeeperEntity>create((type, world) -> new KeeperEntity(type, world, role), SpawnGroup.MISC)
                .dimensions(0.6F, 1.95F).eyeHeight(1.65F).maxTrackingRange(10));
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        return Registry.register(Registries.ENTITY_TYPE, WizardingCraft.id(name), builder.build());
    }
}
