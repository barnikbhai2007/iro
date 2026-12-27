package com.wizardingcraft.item;

import com.wizardingcraft.advancement.Deed;
import com.wizardingcraft.data.WizardDataManager;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.spell.RuneCircle;
import com.wizardingcraft.spell.SoundMix;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellVfx;
import com.wizardingcraft.spell.VfxPoint;
import com.wizardingcraft.spell.VfxType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.List;
import java.util.Optional;

/** A page torn from a spell book. Reading it teaches one spell. */
public class LessonPageItem extends Item {
    private static final SoundMix LEARNED = SoundMix.of(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F, 0.9F)
            .and(SoundEvents.BLOCK_ENCHANTMENT_TABLE_USE, 0.8F, 1.3F)
            .and(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 0.8F);
    private static final int REST_TICKS = 20;

    public LessonPageItem(Settings settings) {
        super(settings);
    }

    public static ItemStack teaching(SpellDefinition spell) {
        ItemStack page = new ItemStack(ModItems.LESSON_PAGE);
        page.set(ModComponents.LESSON, spell.id());
        return page;
    }

    public static Optional<SpellDefinition> lessonOf(ItemStack page) {
        Identifier id = page.get(ModComponents.LESSON);
        return id == null ? Optional.empty() : SpellCatalog.find(id);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack page = user.getStackInHand(hand);
        Optional<SpellDefinition> lesson = lessonOf(page);
        if (lesson.isEmpty()) {
            return TypedActionResult.pass(page);
        }
        if (user instanceof ServerPlayerEntity player) {
            // The key is still down, and nobody reads that fast.
            player.getItemCooldownManager().set(this, REST_TICKS);
            SpellDefinition spell = lesson.get();
            if (WizardDataManager.get(player).knows(spell.id())) {
                player.sendMessage(Text.translatable("lesson.wizardingcraft.known", spell.displayName()).formatted(Formatting.GRAY), true);
                return TypedActionResult.fail(page);
            }
            WizardDataManager.update(player, data -> data.withSpellLearned(spell.id()).withSelectedSpell(spell.id()));
            Deed.LEARNED_SPELL.by(player);
            player.incrementStat(Stats.USED.getOrCreateStat(this));
            page.decrementUnlessCreative(1, player);
            celebrate(player, spell);
        }
        return TypedActionResult.success(page, world.isClient);
    }

    private static void celebrate(ServerPlayerEntity player, SpellDefinition spell) {
        player.sendMessage(Text.translatable("lesson.wizardingcraft.learned", spell.displayName()), true);
        LEARNED.playOn(player);
        Vec3d page = player.getEyePos().add(player.getRotationVector().multiply(1.6)).add(0.0, -0.2, 0.0);
        SpellVfx.broadcast(player.getServerWorld(), SpellVfxPayload.builder(VfxType.RUNE_CIRCLE, page)
                .target(player.getEyePos()).colorsOf(spell).circle(RuneCircle.COMPASS).intensity(0.7F).ticks(32).build());
        SpellVfx.broadcast(player.getServerWorld(), SpellVfxPayload.builder(VfxType.HELIX, VfxPoint.on(player, 0.0))
                .colorsOf(spell).intensity(0.8F).ticks(30).build());
    }

    @Override
    public Text getName(ItemStack stack) {
        return lessonOf(stack)
                .<Text>map(spell -> Text.translatable(getTranslationKey() + ".of", Text.translatable(spell.translationKey())))
                .orElseGet(() -> super.getName(stack));
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        lessonOf(stack).ifPresent(spell -> {
            tooltip.add(spell.description().formatted(Formatting.GRAY));
            tooltip.add(spell.costLine().formatted(Formatting.AQUA));
            tooltip.add(spell.cooldownLine().formatted(Formatting.DARK_AQUA));
        });
    }
}
