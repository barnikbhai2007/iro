package com.wizardingcraft.registry;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.entity.OldFigureheadEntity;
import com.wizardingcraft.entity.SeatEntity;
import com.wizardingcraft.entity.ThrownBrewEntity;
import com.wizardingcraft.entity.creature.GalehornEntity;
import com.wizardingcraft.entity.creature.NetSnareEntity;
import com.wizardingcraft.entity.creature.NetcasterEntity;
import com.wizardingcraft.entity.creature.PostPuffinEntity;
import com.wizardingcraft.entity.creature.SaltwyrmEntity;
import com.wizardingcraft.entity.creature.SaltwyrmSegmentEntity;
import com.wizardingcraft.entity.creature.SnufferEntity;
import com.wizardingcraft.entity.creature.WreckerEntity;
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
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldAccess;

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

    // Creatures of the Skerry.
    public static final EntityType<SnufferEntity> SNUFFER = register("snuffer", EntityType.Builder.<SnufferEntity>create(SnufferEntity::new, SpawnGroup.MONSTER)
            .dimensions(1.0F, 2.4F).eyeHeight(1.7F).maxTrackingRange(8).makeFireImmune());
    public static final EntityType<WreckerEntity> WRECKER = register("wrecker", EntityType.Builder.<WreckerEntity>create(WreckerEntity::new, SpawnGroup.MONSTER)
            .dimensions(0.7F, 2.2F).eyeHeight(1.75F).maxTrackingRange(10));
    public static final EntityType<PostPuffinEntity> POST_PUFFIN = register("post_puffin", EntityType.Builder.<PostPuffinEntity>create(PostPuffinEntity::new, SpawnGroup.CREATURE)
            .dimensions(0.55F, 0.85F).eyeHeight(0.7F).maxTrackingRange(8));
    public static final EntityType<GalehornEntity> GALEHORN = register("galehorn", EntityType.Builder.<GalehornEntity>create(GalehornEntity::new, SpawnGroup.CREATURE)
            .dimensions(1.3F, 1.8F).eyeHeight(2.1F).passengerAttachments(1.95F).maxTrackingRange(10));
    public static final EntityType<NetcasterEntity> NETCASTER = register("netcaster", EntityType.Builder.<NetcasterEntity>create(NetcasterEntity::new, SpawnGroup.MONSTER)
            .dimensions(1.7F, 1.15F).eyeHeight(0.8F).maxTrackingRange(8));
    public static final EntityType<NetSnareEntity> NET_SNARE = register("net_snare", EntityType.Builder.<NetSnareEntity>create(NetSnareEntity::new, SpawnGroup.MISC)
            .dimensions(0.5F, 0.5F).maxTrackingRange(6).trackingTickInterval(10));
    public static final EntityType<SaltwyrmEntity> SALTWYRM = register("saltwyrm", EntityType.Builder.<SaltwyrmEntity>create(SaltwyrmEntity::new, SpawnGroup.MONSTER)
            .dimensions(1.5F, 1.4F).eyeHeight(1.0F).maxTrackingRange(12).trackingTickInterval(1).makeFireImmune());
    /** Both sides work out where it is from the head, so nothing is sent after the first time. */
    public static final EntityType<SaltwyrmSegmentEntity> SALTWYRM_SEGMENT = register("saltwyrm_segment",
            EntityType.Builder.<SaltwyrmSegmentEntity>create(SaltwyrmSegmentEntity::new, SpawnGroup.MISC)
                    .dimensions(1.15F, 1.15F).maxTrackingRange(12).trackingTickInterval(Integer.MAX_VALUE).disableSaving().disableSummon().makeFireImmune());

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
        FabricDefaultAttributeRegistry.register(SNUFFER, SnufferEntity.createSnufferAttributes());
        FabricDefaultAttributeRegistry.register(WRECKER, WreckerEntity.createWreckerAttributes());
        FabricDefaultAttributeRegistry.register(POST_PUFFIN, PostPuffinEntity.createPuffinAttributes());
        FabricDefaultAttributeRegistry.register(GALEHORN, GalehornEntity.createGalehornAttributes());
        FabricDefaultAttributeRegistry.register(NETCASTER, NetcasterEntity.createNetcasterAttributes());
        FabricDefaultAttributeRegistry.register(SALTWYRM, SaltwyrmEntity.createSaltwyrmAttributes());
        FabricDefaultAttributeRegistry.register(MAREN_OAKE, KeeperEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(YSOLDE_GANNET, KeeperEntity.createAttributes());
        FabricDefaultAttributeRegistry.register(TOBIAH_FENN, KeeperEntity.createAttributes());
        SpawnRestriction.register(SNUFFER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        SpawnRestriction.register(NETCASTER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        SpawnRestriction.register(WRECKER, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, HostileEntity::canSpawnInDark);
        SpawnRestriction.register(GALEHORN, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canStandOnTurf);
        SpawnRestriction.register(POST_PUFFIN, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ModEntities::canStandOnTurf);
        WizardingCraft.LOGGER.debug("Registered {} and all other entities", EntityType.getId(SEAT));
    }

    /** Grass, sand and bare rock are all the same to creatures of the shore, as long as they can see the sky. */
    private static boolean canStandOnTurf(EntityType<? extends MobEntity> type, WorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        BlockState ground = world.getBlockState(pos.down());
        return world.getBaseLightLevel(pos, 0) > 8 && (ground.isIn(BlockTags.DIRT) || ground.isIn(BlockTags.SAND) || ground.isIn(BlockTags.BASE_STONE_OVERWORLD));
    }

    private static EntityType<KeeperEntity> keeper(String name, KeeperRole role) {
        return register(name, EntityType.Builder.<KeeperEntity>create((type, world) -> new KeeperEntity(type, world, role), SpawnGroup.MISC)
                .dimensions(0.6F, 1.95F).eyeHeight(1.65F).maxTrackingRange(10));
    }

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        return Registry.register(Registries.ENTITY_TYPE, WizardingCraft.id(name), builder.build());
    }
}
