package com.wizardingcraft.client.hud;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.input.SpellWheel;
import com.wizardingcraft.client.input.WandInput;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.spell.SpellCatalog;
import com.wizardingcraft.spell.SpellDefinition;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.List;

/** Draws the spell wheel: ten spells round a compass, and what the one in question costs in the middle. */
public final class SpellWheelHud {
    private static final Identifier DISC = WizardingCraft.id("wheel/disc");
    private static final Identifier NEEDLE = WizardingCraft.id("wheel/needle");
    private static final Identifier SLOT_IDLE = WizardingCraft.id("wheel/slot_idle");
    private static final Identifier SLOT_HOVER = WizardingCraft.id("wheel/slot_hover");
    private static final Identifier SLOT_CHOSEN = WizardingCraft.id("wheel/slot_chosen");
    private static final Identifier SLOT_LOCKED = WizardingCraft.id("wheel/slot_locked");
    private static final Identifier RIBBON = WizardingCraft.id("ribbon");

    private static final int DISC_SIZE = 192;
    private static final int SLOT_SIZE = 26;
    private static final double SLOT_RADIUS = 70.0;
    private static final double NEEDLE_RADIUS = 47.0;
    /** Room the whole thing needs, with the page's name above and two lines of text below. */
    private static final int HEIGHT = 244;
    private static final int TEXT_WIDTH = 250;
    private static final int LINE_HEIGHT = 10;
    /** In front of the hotbar and everything else that is always on the screen. */
    private static final float DEPTH = 600.0F;

    private static final int GOLD = 0xFFD98A;
    private static final int PALE = 0xE8E2D0;
    private static final int LOCKED = 0x9A93A8;
    private static final int SHORT_OF_MANA = 0xFF6B5E;
    private static final int READY = 0x8CF0B0;
    private static final int SHADE = 0xB0080C20;

    private SpellWheelHud() {
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        float tickDelta = counter.getTickDelta(false);
        float unfolded = Ease.clamp(SpellWheel.unfolded(tickDelta));
        if (unfolded <= 0.0F || client.player == null) {
            return;
        }
        float fit = Math.min(1.0F, (float) context.getScaledWindowHeight() / HEIGHT);
        float scale = fit * (0.8F + 0.2F * Ease.outBack(unfolded));
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(context.getScaledWindowWidth() / 2.0F, context.getScaledWindowHeight() / 2.0F - 4.0F * fit, DEPTH);
        int halfWidth = context.getScaledWindowWidth() / 2 + 1;
        context.fill(-halfWidth, -context.getScaledWindowHeight(), halfWidth, context.getScaledWindowHeight(),
                MathHelper.floor(unfolded * 110.0F) << 24 | 0x060A18);
        matrices.scale(scale, scale, 1.0F);
        context.setShaderColor(1.0F, 1.0F, 1.0F, unfolded);
        context.drawGuiTexture(DISC, -DISC_SIZE / 2, -DISC_SIZE / 2, DISC_SIZE, DISC_SIZE);
        drawSlots(context, client, tickDelta);
        drawNeedle(context);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        // Text that is almost invisible is drawn solid by the game, so it waits until there is something to see.
        if (unfolded > 0.3F) {
            int alpha = MathHelper.floor(unfolded * 255.0F) << 24;
            drawPageName(context, client.textRenderer, alpha);
            SpellDefinition hovered = SpellWheel.hovered();
            SpellDefinition spell = hovered == null ? ClientWizardState.selectedSpell() : hovered;
            drawHub(context, client, spell, tickDelta, alpha);
            // While nothing is pointed at, there is room to say what else the wheel can do.
            drawNote(context, client.textRenderer, hovered == null ? Text.translatable("wheel.wizardingcraft.hint") : spell.description(), alpha);
        }
        matrices.pop();
    }

    private static void drawSlots(DrawContext context, MinecraftClient client, float tickDelta) {
        List<SpellDefinition> spells = SpellCatalog.onPage(SpellWheel.page());
        SpellDefinition selected = ClientWizardState.selectedSpell();
        int hoveredSlot = SpellWheel.hoveredSlot();
        for (int slot = 0; slot < spells.size(); slot++) {
            SpellDefinition spell = spells.get(slot);
            double angle = Math.PI * 2.0 * slot / SpellWheel.SLOTS;
            int x = (int) Math.round(Math.sin(angle) * SLOT_RADIUS);
            int y = (int) Math.round(-Math.cos(angle) * SLOT_RADIUS);
            boolean known = ClientWizardState.knows(spell.id());
            Identifier frame = slot == hoveredSlot ? SLOT_HOVER : !known ? SLOT_LOCKED : spell == selected ? SLOT_CHOSEN : SLOT_IDLE;
            context.drawGuiTexture(frame, x - SLOT_SIZE / 2, y - SLOT_SIZE / 2, SLOT_SIZE, SLOT_SIZE);
            int left = x - SpellIcons.SIZE / 2;
            int top = y - SpellIcons.SIZE / 2;
            SpellIcons.draw(context, spell, left, top);
            if (known) {
                SpellIcons.shade(context, left, top, ClientWizardState.cooldownFraction(spell.id(), tickDelta), SHADE);
            } else {
                context.fill(left, top, left + SpellIcons.SIZE, top + SpellIcons.SIZE, SHADE);
                SpellIcons.drawSign(context, SpellIcons.LOCK, x - SpellIcons.SIGN_SIZE / 2, y - SpellIcons.SIGN_SIZE / 2);
            }
            if (ClientWizardState.isFavorite(spell)) {
                SpellIcons.drawSign(context, SpellIcons.FAVORITE, x + 6, y - 14);
            }
            if (spell.forbidden()) {
                SpellIcons.drawSign(context, SpellIcons.FORBIDDEN, x + 6, y + 6);
            }
        }
    }

    private static void drawNeedle(DrawContext context) {
        if (!SpellWheel.isPointing()) {
            return;
        }
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation((float) SpellWheel.pointerAngle()));
        context.drawGuiTexture(NEEDLE, -6, (int) -NEEDLE_RADIUS - 3, 12, 6);
        matrices.pop();
    }

    private static void drawPageName(DrawContext context, TextRenderer text, int alpha) {
        Text name = SpellWheel.page().displayName();
        int width = text.getWidth(name) + 24;
        int top = -DISC_SIZE / 2 - 19;
        context.drawGuiTexture(RIBBON, -width / 2, top, width, 16);
        context.drawText(text, name, -text.getWidth(name) / 2, top + 4, alpha | GOLD, false);
    }

    private static void drawHub(DrawContext context, MinecraftClient client, SpellDefinition spell, float tickDelta, int alpha) {
        TextRenderer text = client.textRenderer;
        boolean known = ClientWizardState.knows(spell.id());
        center(context, text, Text.translatable(spell.translationKey()), -21, alpha | (known ? spell.primaryColor() : LOCKED));
        if (!known) {
            center(context, text, Text.translatable("wheel.wizardingcraft.locked"), -6, alpha | LOCKED);
        }
        boolean affordable = client.player != null
                && ClientWizardState.mana() >= ClientWizardState.costOf(spell, WandInput.wandOf(client.player));
        signed(context, text, SpellIcons.MANA, spell.shortCost(), 6, alpha | (affordable ? PALE : SHORT_OF_MANA));
        float left = ClientWizardState.cooldownFraction(spell.id(), tickDelta);
        signed(context, text, SpellIcons.COOLDOWN, spell.shortCooldown(left), 18, alpha | (left > 0.0F || !known ? PALE : READY));
    }

    private static void drawNote(DrawContext context, TextRenderer text, Text note, int alpha) {
        List<OrderedText> lines = text.wrapLines(note, TEXT_WIDTH);
        int width = lines.stream().mapToInt(text::getWidth).max().orElse(0) + 14;
        int y = DISC_SIZE / 2 + 5;
        context.drawGuiTexture(RIBBON, -width / 2, y - 4, width, lines.size() * LINE_HEIGHT + 6);
        for (OrderedText line : lines) {
            context.drawTextWithShadow(text, line, -text.getWidth(line) / 2, y, alpha | PALE);
            y += LINE_HEIGHT;
        }
    }

    private static void center(DrawContext context, TextRenderer text, Text line, int y, int argb) {
        context.drawTextWithShadow(text, line, -text.getWidth(line) / 2, y, argb);
    }

    /** A small sign with a number next to it, both in the middle. */
    private static void signed(DrawContext context, TextRenderer text, Identifier sign, String number, int y, int argb) {
        int width = SpellIcons.SIGN_SIZE + 3 + text.getWidth(number);
        SpellIcons.drawSign(context, sign, -width / 2, y);
        context.drawTextWithShadow(text, number, -width / 2 + SpellIcons.SIGN_SIZE + 3, y + 1, argb);
    }
}
