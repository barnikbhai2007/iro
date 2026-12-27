package com.wizardingcraft.block.entity;

import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.block.MagicalCauldronBlock.Contents;
import com.wizardingcraft.block.MagicalCauldronBlock;
import com.wizardingcraft.brewing.Brew;
import com.wizardingcraft.brewing.BrewPart;
import com.wizardingcraft.network.payload.FloatingTextPayload;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModBlockEntities;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.text.Texts;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

/** What is in a magical cauldron, how hot it is, and what colour it has. */
public class MagicalCauldronBlockEntity extends BlockEntity {
    public static final int PORTIONS = 3;
    public static final int STIRS = 3;
    /** How high the liquid stands, in blocks. */
    public static final double SURFACE = 0.72;
    public static final int WATER = 0x3E8FE0;
    private static final int BOILS_AT = 60;
    private static final int SWIRL_TICKS = 34;
    /** One stir has to come to rest a little before the next. */
    private static final int STIR_TICKS = 9;
    private static final float BLEND = 0.08F;
    private static final float WATER_SHARE = 0.6F;
    private static final Box INSIDE = new Box(0.16, 0.25, 0.16, 0.84, 0.95, 0.84);
    private static final String PARTS_KEY = "Parts";
    private static final String BREW_KEY = "Brew";
    private static final String STIRS_KEY = "Stirs";
    private static final String STIRRED_AT_KEY = "StirredAt";
    private static final String PORTIONS_KEY = "Portions";
    private static final String WARMTH_KEY = "Warmth";

    private static final SoundMix BUBBLING = SoundMix.of(SoundEvents.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 0.35F, 0.8F)
            .and(SoundEvents.BLOCK_LAVA_POP, 0.18F, 1.6F);
    private static final SoundMix SWALLOWED = SoundMix.of(SoundEvents.ENTITY_GENERIC_SPLASH, 0.35F, 1.5F).and(SoundEvents.BLOCK_BREWING_STAND_BREW, 0.6F, 1.2F);
    private static final SoundMix REFUSED = SoundMix.of(SoundEvents.ENTITY_GENERIC_SPLASH, 0.4F, 1.1F).and(SoundEvents.BLOCK_FIRE_EXTINGUISH, 0.35F, 1.7F);
    private static final SoundMix STIRRED = SoundMix.of(SoundEvents.BLOCK_BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, 0.6F, 1.3F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.0F);
    private static final SoundMix FINISHED = SoundMix.of(SoundEvents.BLOCK_BREWING_STAND_BREW, 1.0F, 0.8F).and(SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.7F, 1.5F)
            .and(SoundEvents.BLOCK_NOTE_BLOCK_CHIME.value(), 1.0F, 1.2F).and(SoundEvents.ENTITY_PLAYER_LEVELUP, 0.35F, 1.4F);

    private final Map<BrewPart, ItemStack> parts = new EnumMap<>(BrewPart.class);
    private @Nullable Brew brew;
    private int stirs;
    private int portions;
    private int warmth;
    private long stirredAt = -SWIRL_TICKS;
    /** The colour that is seen, which follows the true one. Only clients know. */
    private int shownColor = -1;
    private int shownBefore = -1;

    public MagicalCauldronBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MAGICAL_CAULDRON, pos, state);
    }

    public static void tickServer(World world, BlockPos pos, BlockState state, MagicalCauldronBlockEntity cauldron) {
        Contents contents = state.get(MagicalCauldronBlock.CONTENTS);
        boolean boiled = cauldron.isBoiling();
        boolean heated = contents != Contents.NOTHING && MagicalCauldronBlock.isHot(world.getBlockState(pos.down()));
        cauldron.warmth = MathHelper.clamp(cauldron.warmth + (heated ? 1 : -2), 0, BOILS_AT);
        if (boiled != cauldron.isBoiling()) {
            cauldron.changed();
        }
        if (cauldron.isBoiling() && world instanceof ServerWorld server) {
            if ((world.getTime() + pos.asLong()) % 30 == 0) {
                BUBBLING.playAt(server, cauldron.surface());
            }
            if (contents == Contents.WATER) {
                cauldron.swallow(server);
            }
        }
    }

    public static void tickClient(World world, BlockPos pos, BlockState state, MagicalCauldronBlockEntity cauldron) {
        int wanted = cauldron.color();
        cauldron.shownBefore = cauldron.shownColor < 0 ? wanted : cauldron.shownColor;
        cauldron.shownColor = cauldron.shownColor < 0 ? wanted : blend(BLEND, cauldron.shownColor, wanted);
    }

    /** Takes in what has fallen into the water, one of each kind. */
    private void swallow(ServerWorld world) {
        for (ItemEntity item : world.getEntitiesByClass(ItemEntity.class, INSIDE.offset(pos), found -> found.isAlive() && found.age > 3)) {
            ServerPlayerEntity cook = item.getOwner() instanceof ServerPlayerEntity player ? player : null;
            boolean taken = take(world, item.getStack(), cook);
            if (item.getStack().isEmpty()) {
                item.discard();
            } else {
                Random random = world.random;
                item.setVelocity((random.nextDouble() - 0.5) * 0.24, taken ? 0.34 : 0.4, (random.nextDouble() - 0.5) * 0.24);
                item.setPickupDelay(12);
                item.velocityModified = true;
            }
        }
    }

    /** Somebody puts something in with their own hands. */
    public void offer(ServerPlayerEntity cook, ItemStack stack) {
        if (!isBoiling()) {
            cook.sendMessage(describe(), true);
            return;
        }
        take(cook.getServerWorld(), stack, cook);
    }

    private boolean take(ServerWorld world, ItemStack stack, @Nullable ServerPlayerEntity cook) {
        Optional<BrewPart> part = BrewPart.of(stack);
        if (part.isEmpty() || !fits(part.get())) {
            REFUSED.playAt(world, surface());
            SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.FIZZLE, surface().add(0.0, 0.2, 0.0)).colors(0xD8E4EE, color()).ticks(12).build());
            tell(cook, Text.translatable("message.wizardingcraft.cauldron.refused"));
            return false;
        }
        ItemStack rest = stack.getRecipeRemainder();
        parts.put(part.get(), cook != null && cook.isInCreativeMode() ? stack.copyWithCount(1) : stack.split(1));
        if (!rest.isEmpty()) {
            Block.dropStack(world, pos.up(), rest);
        }
        stirs = 0;
        SWALLOWED.playAt(world, surface(), 0.9F + 0.12F * parts.size());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, surface()).colors(part.get().color(), 0xFFFFFF).intensity(0.45F).ticks(10).build());
        tell(cook, describe());
        changed();
        return true;
    }

    private boolean fits(BrewPart part) {
        if (parts.containsKey(part)) {
            return false;
        }
        Map<BrewPart, ItemStack> together = new EnumMap<>(parts);
        together.put(part, ItemStack.EMPTY);
        return Brew.canComeOf(together.keySet());
    }

    private static void tell(@Nullable PlayerEntity cook, Text words) {
        if (cook != null) {
            cook.sendMessage(words, true);
        }
    }

    public void stir(ServerPlayerEntity stirrer) {
        ServerWorld world = stirrer.getServerWorld();
        if (brew != null || !isBoiling() || parts.isEmpty()) {
            tell(stirrer, describe());
            return;
        }
        if (world.getTime() - stirredAt < STIR_TICKS) {
            return;
        }
        stirredAt = world.getTime();
        Optional<Brew> made = Brew.madeOf(parts.keySet());
        STIRRED.playAt(world, surface(), 0.8F + 0.2F * stirs);
        if (made.isEmpty()) {
            tell(stirrer, describe());
        } else if (++stirs >= STIRS) {
            finish(world, made.get());
            Deed.BREWED.by(stirrer);
        }
        changed();
    }

    private void finish(ServerWorld world, Brew made) {
        brew = made;
        portions = PORTIONS;
        parts.clear();
        stirs = 0;
        world.setBlockState(pos, getCachedState().with(MagicalCauldronBlock.CONTENTS, Contents.BREW));
        Vec3d surface = surface();
        FINISHED.playAt(world, surface);
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.HELIX, surface).colors(made.shine(), made.color()).intensity(0.7F).ticks(30).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.BURST, surface.add(0.0, 0.5, 0.0)).colors(made.shine(), made.color()).intensity(1.3F).ticks(18).build());
        SpellVfx.broadcast(world, SpellVfxPayload.builder(VfxType.LIGHT, surface.add(0.0, 0.6, 0.0)).intensity(1.0F).ticks(30).build());
        SpellVfx.broadcast(world, new FloatingTextPayload(surface.add(0.0, 1.0, 0.0), made.displayName(), Text.translatable("message.wizardingcraft.cauldron.bottle"),
                made.shine(), 0.9F, 60));
    }

    /** One portion of what is in it. The last one leaves it empty. */
    public ItemStack fillBottle() {
        if (brew == null || world == null) {
            return ItemStack.EMPTY;
        }
        ItemStack bottle = new ItemStack(brew.bottle());
        SoundMix.of(SoundEvents.ITEM_BOTTLE_FILL, 1.0F, 1.0F).and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.6F, 1.4F).playAt(world, surface());
        if (--portions <= 0) {
            brew = null;
            world.setBlockState(pos, getCachedState().with(MagicalCauldronBlock.CONTENTS, Contents.NOTHING));
        }
        changed();
        return bottle;
    }

    /** What to do next, for whoever asks. */
    public Text describe() {
        Contents contents = getCachedState().get(MagicalCauldronBlock.CONTENTS);
        if (contents == Contents.NOTHING) {
            return Text.translatable("message.wizardingcraft.cauldron.empty");
        }
        if (brew != null) {
            return Text.translatable("message.wizardingcraft.cauldron.done", brew.displayName(), portions);
        }
        if (!isBoiling()) {
            boolean heated = world != null && MagicalCauldronBlock.isHot(world.getBlockState(pos.down()));
            return Text.translatable(heated ? "message.wizardingcraft.cauldron.warming" : "message.wizardingcraft.cauldron.cold");
        }
        if (parts.isEmpty()) {
            return Text.translatable("message.wizardingcraft.cauldron.bare");
        }
        Text inside = Texts.join(parts.values(), ItemStack::getName);
        return Text.translatable(Brew.madeOf(parts.keySet()).isPresent() ? "message.wizardingcraft.cauldron.stir" : "message.wizardingcraft.cauldron.more", inside);
    }

    /** The middle of the liquid. */
    public Vec3d surface() {
        return Vec3d.ofBottomCenter(pos).add(0.0, SURFACE, 0.0);
    }

    public boolean isBoiling() {
        return warmth >= BOILS_AT;
    }

    public boolean isPlainWater() {
        return brew == null && parts.isEmpty();
    }

    public Optional<Brew> brew() {
        return Optional.ofNullable(brew);
    }

    public DefaultedList<ItemStack> ingredients() {
        return DefaultedList.copyOf(ItemStack.EMPTY, parts.values().toArray(ItemStack[]::new));
    }

    private int color() {
        if (brew != null) {
            return brew.color();
        }
        if (parts.isEmpty()) {
            return WATER;
        }
        int mixed = -1;
        int count = 0;
        for (BrewPart part : parts.keySet()) {
            mixed = mixed < 0 ? part.color() : blend(1.0F / (count + 1), mixed, part.color());
            count++;
        }
        Optional<Brew> made = Brew.madeOf(parts.keySet());
        return made.isPresent() ? blend(0.45F + 0.55F * stirs / STIRS, mixed, made.get().color()) : blend(WATER_SHARE / (count + 1), mixed, WATER);
    }

    private static int blend(float share, int from, int to) {
        int mixed = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int start = from >> shift & 0xFF;
            int step = (to >> shift & 0xFF) - start;
            // Always at least one, or the last bit of the way is never gone.
            int part = Math.round(step * share);
            mixed |= start + (part == 0 ? Integer.signum(step) : part) << shift;
        }
        return mixed;
    }

    /** The colour on the screen. */
    public int shownColor(float tickDelta) {
        return shownColor < 0 ? color() : blend(tickDelta, shownBefore, shownColor);
    }

    /** How fast the liquid still turns after a stir, from 1 down to 0. */
    public float swirl(float tickDelta) {
        return world == null ? 0.0F : 1.0F - MathHelper.clamp((world.getTime() - stirredAt + tickDelta) / SWIRL_TICKS, 0.0F, 1.0F);
    }

    private void changed() {
        markDirty();
        if (world != null) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        NbtList stacks = new NbtList();
        parts.values().forEach(stack -> stacks.add(stack.encode(registries)));
        nbt.put(PARTS_KEY, stacks);
        if (brew != null) {
            nbt.putString(BREW_KEY, brew.asString());
        }
        nbt.putInt(STIRS_KEY, stirs);
        nbt.putInt(PORTIONS_KEY, portions);
        nbt.putInt(WARMTH_KEY, warmth);
        nbt.putLong(STIRRED_AT_KEY, stirredAt);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        parts.clear();
        for (NbtElement entry : nbt.getList(PARTS_KEY, NbtElement.COMPOUND_TYPE)) {
            ItemStack.fromNbt(registries, entry).ifPresent(stack -> BrewPart.of(stack).ifPresent(part -> parts.put(part, stack)));
        }
        brew = Brew.byName(nbt.getString(BREW_KEY)).orElse(null);
        stirs = nbt.getInt(STIRS_KEY);
        portions = nbt.getInt(PORTIONS_KEY);
        warmth = nbt.getInt(WARMTH_KEY);
        stirredAt = nbt.getLong(STIRRED_AT_KEY);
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
