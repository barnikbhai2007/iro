package com.wizardingcraft.client.hud;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.input.WandInput;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.jetbrains.annotations.Nullable;

/** The corner of the screen that shows the spell in hand, how far it has recovered, and how much mana is left. */
public final class ActiveSpellHud {
    private static final Identifier FRAME = WizardingCraft.id("hud/mana_frame");
    private static final Identifier FILL = WizardingCraft.id("hud/mana_fill");
    private static final Identifier BADGE = WizardingCraft.id("hud/spell_badge");

    private static final int BAR_WIDTH = 102;
    private static final int BAR_HEIGHT = 11;
    private static final int FILL_WIDTH = 96;
    private static final int FILL_HEIGHT = 5;
    private static final int FILL_INSET = 3;
    private static final int BADGE_SIZE = 32;
    private static final int MARGIN = 6;
    /** Half the hotbar with some air. On a narrow screen everything moves up to clear it. */
    private static final int HOTBAR_REACH = 98;
    private static final int HOTBAR_HEIGHT = 44;

    /** The track for the cooldown ring: a square this far inside the badge, two pixels wide. */
    private static final int RING_INSET = 3;
    private static final int RING_SIDE = BADGE_SIZE - 2 * RING_INSET;
    private static final int RING_WIDTH = 2;
    private static final int RING_LENGTH = 4 * (RING_SIDE - RING_WIDTH);

    private static final int SHADE = 0xA0080C20;
    private static final int PALE = 0xFFE8E2D0;
    private static final int SHORT_OF_MANA = 0xFFFF6B5E;
    private static final int POP_TICKS = 6;

    private static @Nullable SpellDefinition shown;
    private static int ticksShown = POP_TICKS;
    private static boolean wasRecovering;
    private static int ticksReady = POP_TICKS;

    private ActiveSpellHud() {
    }

    public static void tick() {
        SpellDefinition spell = ClientWizardState.selectedSpell();
        boolean recovering = ClientWizardState.cooldownFraction(spell.id(), 0.0F) > 0.0F;
        if (spell != shown) {
            ticksShown = 0;
        } else {
            ticksShown = Math.min(ticksShown + 1, POP_TICKS);
        }
        ticksReady = spell == shown && wasRecovering && !recovering ? 0 : Math.min(ticksReady + 1, POP_TICKS);
        shown = spell;
        wasRecovering = recovering;
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.player.isSpectator() || !ClientWizardState.isSynced()) {
            return;
        }
        ItemStack wand = WandInput.wandOf(client.player);
        if (wand.isEmpty()) {
            return;
        }
        float tickDelta = counter.getTickDelta(false);
        SpellDefinition spell = ClientWizardState.selectedSpell();
        float cost = ClientWizardState.costOf(spell, wand);
        boolean affordable = ClientWizardState.mana() >= cost;

        int right = context.getScaledWindowWidth() - MARGIN;
        boolean narrow = right - BAR_WIDTH < context.getScaledWindowWidth() / 2 + HOTBAR_REACH;
        int bottom = context.getScaledWindowHeight() - MARGIN - (narrow ? HOTBAR_HEIGHT : 0);

        drawBar(context, right - BAR_WIDTH, bottom - BAR_HEIGHT, cost, tickDelta);
        int badgeTop = bottom - BAR_HEIGHT - BADGE_SIZE - 2;
        drawBadge(context, spell, right - BADGE_SIZE, badgeTop, affordable, tickDelta);
        drawName(context, client.textRenderer, spell, right - BADGE_SIZE - 5, badgeTop + 6, affordable);
    }

    private static void drawBar(DrawContext context, int x, int y, float cost, float tickDelta) {
        context.drawGuiTexture(FRAME, x, y, BAR_WIDTH, BAR_HEIGHT);
        float maxMana = Math.max(1.0F, ClientWizardState.maxMana());
        int filled = MathHelper.ceil(FILL_WIDTH * Ease.clamp(ClientWizardState.shownMana(tickDelta) / maxMana));
        int left = x + FILL_INSET;
        int top = y + FILL_INSET;
        if (filled > 0) {
            context.drawGuiTexture(FILL, FILL_WIDTH, FILL_HEIGHT, 0, 0, left, top, filled, FILL_HEIGHT);
            // Its end shines, more so when it is full.
            context.fill(left + filled - 1, top, left + filled, top + FILL_HEIGHT, 0xB0FFFFFF);
            glow(context, left, top, filled);
        }
        int mark = MathHelper.ceil(FILL_WIDTH * cost / maxMana);
        if (cost > 0.0F && mark < FILL_WIDTH) {
            context.fill(left + mark, top, left + mark + 1, top + FILL_HEIGHT, 0x90FFFFFF);
        }
    }

    /** A faint halo above and below the full part of the bar. */
    private static void glow(DrawContext context, int left, int top, int filled) {
        int strength = 34 + MathHelper.floor(14.0F * MathHelper.sin((float) (System.currentTimeMillis() % 3_142L) / 500.0F));
        int near = strength << 24 | 0x45B4FF;
        context.fillGradient(left, top - FILL_INSET - 4, left + filled, top - FILL_INSET, 0x0045B4FF, near);
        context.fillGradient(left, top + FILL_HEIGHT + FILL_INSET, left + filled, top + FILL_HEIGHT + FILL_INSET + 4, near, 0x0045B4FF);
    }

    private static void drawBadge(DrawContext context, SpellDefinition spell, int x, int y, boolean affordable, float tickDelta) {
        float sinceChange = Ease.clamp((ticksShown + tickDelta) / POP_TICKS);
        float pop = 1.0F + 0.22F * (1.0F - Ease.out(sinceChange));
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x + BADGE_SIZE / 2.0F, y + BADGE_SIZE / 2.0F, 0.0F);
        matrices.scale(pop, pop, 1.0F);
        matrices.translate(-BADGE_SIZE / 2.0F, -BADGE_SIZE / 2.0F, 0.0F);

        context.drawGuiTexture(BADGE, 0, 0, BADGE_SIZE, BADGE_SIZE);
        float left = ClientWizardState.cooldownFraction(spell.id(), tickDelta);
        int inset = (BADGE_SIZE - SpellIcons.SIZE) / 2;
        SpellIcons.draw(context, spell, inset, inset);
        if (left > 0.0F) {
            SpellIcons.shade(context, inset, inset, left, SHADE);
        } else if (!affordable) {
            context.fill(inset, inset, inset + SpellIcons.SIZE, inset + SpellIcons.SIZE, SHADE);
        }
        drawRing(context, 1.0F - left, 0xFF000000 | (affordable ? spell.primaryColor() : Ease.mix(spell.primaryColor(), 0x303848, 0.65F)));

        float shine = 1.0F - Ease.clamp((ticksReady + tickDelta) / POP_TICKS);
        if (shine > 0.0F) {
            context.fill(RING_INSET, RING_INSET, BADGE_SIZE - RING_INSET, BADGE_SIZE - RING_INSET, MathHelper.floor(shine * 150.0F) << 24 | 0xFFFFFF);
        }
        matrices.pop();
    }

    /** Fills the track clockwise from the middle of its top edge. */
    private static void drawRing(DrawContext context, float share, int argb) {
        int length = Math.round(RING_LENGTH * Ease.clamp(share));
        int side = RING_SIDE - RING_WIDTH;
        int near = RING_INSET;
        int far = RING_INSET + side;
        int half = side / 2 + RING_WIDTH / 2;

        int part = Math.min(length, side - half);
        context.fill(near + half, near, near + half + part, near + RING_WIDTH, argb);
        length -= part;
        part = Math.min(length, side);
        context.fill(far, near, far + RING_WIDTH, near + part, argb);
        length -= part;
        part = Math.min(length, side);
        context.fill(far + RING_WIDTH - part, far, far + RING_WIDTH, far + RING_WIDTH, argb);
        length -= part;
        part = Math.min(length, side);
        context.fill(near, far + RING_WIDTH - part, near + RING_WIDTH, far + RING_WIDTH, argb);
        length -= part;
        context.fill(near, near, near + Math.min(length, half), near + RING_WIDTH, argb);
    }

    private static void drawName(DrawContext context, TextRenderer text, SpellDefinition spell, int right, int y, boolean affordable) {
        Text name = Text.translatable(spell.translationKey());
        context.drawTextWithShadow(text, name, right - text.getWidth(name), y, 0xFF000000 | Ease.mix(spell.primaryColor(), 0xFFFFFF, 0.25F));
        String cost = spell.shortCost();
        int left = right - text.getWidth(cost);
        context.drawTextWithShadow(text, cost, left, y + 12, affordable ? PALE : SHORT_OF_MANA);
        SpellIcons.drawSign(context, SpellIcons.MANA, left - SpellIcons.SIGN_SIZE - 3, y + 11);
    }

    public static void reset() {
        shown = null;
        ticksShown = POP_TICKS;
        ticksReady = POP_TICKS;
        wasRecovering = false;
    }
}
