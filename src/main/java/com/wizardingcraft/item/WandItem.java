package com.wizardingcraft.item;

import com.wizardingcraft.registry.ModComponents;
import com.wizardingcraft.spell.SpellDefinition;
import com.wizardingcraft.spell.SpellFocus;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;

/**
 * A wand. What the use key does with it is decided on the client, in {@code WandInput}, because some
 * spells need to know when the key is let go.
 */
public class WandItem extends Item implements SpellFocus {
    private static final String TOOLTIP = "tooltip.wizardingcraft.wand.";

    private final WandKind kind;

    public WandItem(WandKind kind, Settings settings) {
        super(settings.maxCount(1).rarity(kind.rarity()));
        this.kind = kind;
    }

    public WandKind kind() {
        return kind;
    }

    @Override
    public float manaMultiplier(ItemStack stack) {
        return kind.mana();
    }

    @Override
    public float cooldownMultiplier(ItemStack stack, SpellDefinition spell) {
        return kind.cooldownFor(spell);
    }

    @Override
    public float velocityMultiplier(ItemStack stack) {
        return kind.velocity();
    }

    @Override
    public float powerMultiplier(ItemStack stack, SpellDefinition spell) {
        return kind.powerFor(spell);
    }

    @Override
    public float brilliance(ItemStack stack) {
        return kind.brilliance();
    }

    @Override
    public float clashPushes(ItemStack stack) {
        return kind.clashPushes();
    }

    @Override
    public int extraHoldTicks(ItemStack stack, SpellDefinition spell) {
        return kind.extraHoldTicks(spell);
    }

    /** Like a sword, so that a duel in creative mode does not eat the scenery. */
    @Override
    public boolean canMine(BlockState state, World world, BlockPos pos, PlayerEntity miner) {
        return !miner.isCreative();
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, List<Text> tooltip, TooltipType type) {
        tooltip.add(Text.translatable(TOOLTIP + kind.id() + ".story").formatted(Formatting.GRAY, Formatting.ITALIC));
        tooltip.add(Text.translatable(TOOLTIP + kind.id() + ".gift").formatted(Formatting.GOLD));
        change(tooltip, "mana", kind.mana(), false);
        change(tooltip, "cooldown", kind.cooldown(), false);
        change(tooltip, "velocity", kind.velocity(), true);
        WandBond bond = stack.get(ModComponents.WAND_BOND);
        if (bond != null) {
            tooltip.add(Text.translatable(TOOLTIP + "chose", bond.ownerName()).formatted(Formatting.DARK_AQUA));
        }
    }

    /** For example "+10% bolt speed", green when that is good. Says nothing about a number that does not change. */
    private static void change(List<Text> tooltip, String what, float multiplier, boolean moreIsBetter) {
        int percent = Math.round((multiplier - 1.0F) * 100.0F);
        if (percent != 0) {
            tooltip.add(Text.translatable(TOOLTIP + what, (percent > 0 ? "+" : "") + percent + "%")
                    .formatted(percent > 0 == moreIsBetter ? Formatting.GREEN : Formatting.RED));
        }
    }
}
