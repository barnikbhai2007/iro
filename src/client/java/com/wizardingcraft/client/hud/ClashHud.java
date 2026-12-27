package com.wizardingcraft.client.hud;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.network.payload.SpellVfxPayload;
import com.wizardingcraft.spell.clash.SpellClash;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

/** The bar that shows who is winning while two spells are locked together. The player's own side is always on the left. */
public final class ClashHud {
    private static final Identifier FRAME = WizardingCraft.id("hud/clash_frame");
    private static final Identifier KNOT = WizardingCraft.id("hud/clash_knot");
    private static final Identifier RIBBON = WizardingCraft.id("ribbon");
    private static final Identifier MOUSE_UP = WizardingCraft.id("hud/mouse_up");
    private static final Identifier MOUSE_DOWN = WizardingCraft.id("hud/mouse_down");
    private static final Text PUSH = Text.translatable("clash.wizardingcraft.push");

    private static final int FRAME_WIDTH = 184;
    private static final int FRAME_HEIGHT = 17;
    private static final int INSET = 4;
    private static final int BAR_WIDTH = FRAME_WIDTH - 2 * INSET;
    private static final int BAR_HEIGHT = FRAME_HEIGHT - 2 * INSET;
    private static final int KNOT_SIZE = 19;
    private static final int MOUSE_WIDTH = 11;
    private static final int MOUSE_HEIGHT = 15;
    /** Above the hotbar, the hearts and the line where the game puts its messages. */
    private static final int ABOVE_BOTTOM = 92;

    private static final int POP_TICKS = 5;
    private static final int CLOSE_TICKS = 4;
    private static final float CATCH_UP = 0.35F;
    /** Bright stripes run along the bar towards the middle, this many pixels apart. */
    private static final int STRIPE_GAP = 14;
    private static final int STRIPE_WIDTH = 4;
    private static final int GOLD = 0xFFE27A;
    private static final int PLATE_MARGIN = 7;

    private static int age;
    private static int ticksLeft;
    private static int closing = CLOSE_TICKS;
    private static float share;
    private static float previousShare;
    private static float wantedShare;
    private static int ownColor;
    private static int otherColor;

    private ClashHud() {
    }

    /** Looks at every clash that goes on anywhere near, and picks out the one this player is part of. */
    public static void accept(SpellVfxPayload clash) {
        PlayerEntity player = MinecraftClient.getInstance().player;
        if (player == null) {
            return;
        }
        boolean isFirst = clash.origin().entityId() == player.getId();
        if (!isFirst && clash.target().entityId() != player.getId()) {
            return;
        }
        wantedShare = isFirst ? clash.balance() : 1.0F - clash.balance();
        ownColor = isFirst ? clash.primaryColor() : clash.secondaryColor();
        otherColor = isFirst ? clash.secondaryColor() : clash.primaryColor();
        if (ticksLeft <= 0) {
            age = 0;
            share = wantedShare;
            previousShare = wantedShare;
        }
        ticksLeft = clash.durationTicks();
        closing = 0;
    }

    public static void tick() {
        if (ticksLeft > 0) {
            ticksLeft--;
            age++;
        } else if (closing < CLOSE_TICKS) {
            closing++;
        }
        previousShare = share;
        share += (wantedShare - share) * CATCH_UP;
    }

    public static void reset() {
        ticksLeft = 0;
        closing = CLOSE_TICKS;
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (closing >= CLOSE_TICKS || client.options.hudHidden) {
            return;
        }
        float tickDelta = counter.getTickDelta(false);
        float time = age + tickDelta;
        float size = ticksLeft > 0 ? Ease.outBack(time / POP_TICKS) : 1.0F - Ease.clamp((closing + tickDelta) / CLOSE_TICKS);
        if (size <= 0.0F) {
            return;
        }
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(context.getScaledWindowWidth() / 2.0F, context.getScaledWindowHeight() - ABOVE_BOTTOM, 0.0F);
        matrices.scale(size, size, 1.0F);
        drawBar(context, time, MathHelper.lerp(tickDelta, previousShare, share));
        drawCall(context, client, time);
        matrices.pop();
    }

    /** The middle of the bar is where the matrices are. */
    private static void drawBar(DrawContext context, float time, float shownShare) {
        int left = -BAR_WIDTH / 2;
        int top = -BAR_HEIGHT / 2;
        context.drawGuiTexture(FRAME, left - INSET, top - INSET, FRAME_WIDTH, FRAME_HEIGHT);
        int knot = MathHelper.clamp(Math.round(BAR_WIDTH * shownShare), 0, BAR_WIDTH);
        drawSide(context, left, top, 0, knot, ownColor, time);
        drawSide(context, left, top, knot, BAR_WIDTH, otherColor, -time);

        // What is left of the time closes in from both ends.
        int half = Math.round((BAR_WIDTH / 2.0F - 2.0F) * (1.0F - Ease.clamp(time / SpellClash.DURATION)));
        context.fill(-half - 1, top + BAR_HEIGHT + INSET + 2, half + 1, top + BAR_HEIGHT + INSET + 5, 0xB0100C1C);
        context.fill(-half, top + BAR_HEIGHT + INSET + 3, half, top + BAR_HEIGHT + INSET + 4, 0xFF000000 | GOLD);

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(left + knot, top + BAR_HEIGHT / 2.0F, 10.0F);
        float pulse = 1.12F + 0.14F * MathHelper.sin(time * 1.1F);
        matrices.scale(pulse, pulse, 1.0F);
        matrices.translate(-KNOT_SIZE / 2.0F, -KNOT_SIZE / 2.0F, 0.0F);
        context.drawGuiTexture(KNOT, 0, 0, KNOT_SIZE, KNOT_SIZE);
        matrices.pop();
    }

    /** @param flow ticks. The stripes run to the right with it, or to the left if it is negative */
    private static void drawSide(DrawContext context, int left, int top, int from, int to, int color, float flow) {
        if (to <= from) {
            return;
        }
        int bright = 0xFF000000 | Ease.mix(color, 0xFFFFFF, 0.3F);
        context.fill(left + from, top, left + to, top + BAR_HEIGHT, 0xFF000000 | color);
        context.fill(left + from, top, left + to, top + 2, bright);
        context.fill(left + from, top + BAR_HEIGHT - 2, left + to, top + BAR_HEIGHT, 0xFF000000 | Ease.mix(color, 0x000000, 0.28F));
        int offset = Math.floorMod(Math.round(flow * 2.4F), STRIPE_GAP);
        for (int stripe = offset - STRIPE_GAP; stripe < BAR_WIDTH; stripe += STRIPE_GAP) {
            int start = Math.max(from, stripe);
            int end = Math.min(to, stripe + STRIPE_WIDTH);
            if (start < end) {
                context.fill(left + start, top + 2, left + end, top + BAR_HEIGHT - 2, 0x60FFFFFF);
            }
        }
    }

    /** What to do, and with which key. */
    private static void drawCall(DrawContext context, MinecraftClient client, float time) {
        KeyBinding key = client.options.useKey;
        int width = client.textRenderer.getWidth(PUSH);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(0.0F, -BAR_HEIGHT / 2.0F - INSET - 15.0F, 0.0F);
        float pulse = 1.25F + 0.1F * MathHelper.sin(time * 0.9F);
        matrices.scale(pulse, pulse, 1.0F);
        context.drawGuiTexture(RIBBON, -width / 2 - PLATE_MARGIN, -8, width + 2 * PLATE_MARGIN, 16);
        context.drawTextWithShadow(client.textRenderer, PUSH, -width / 2, -4, 0xFF000000 | Ease.mix(0xFFFFFF, GOLD, 0.5F + 0.5F * MathHelper.sin(time * 0.9F)));
        matrices.pop();

        boolean isDown = age % 4 < 2;
        int reach = Math.round((width / 2.0F + PLATE_MARGIN) * 1.35F) + 3;
        int top = -BAR_HEIGHT / 2 - INSET - 23;
        if (key.matchesMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT)) {
            context.drawGuiTexture(isDown ? MOUSE_DOWN : MOUSE_UP, -reach - MOUSE_WIDTH, top, MOUSE_WIDTH, MOUSE_HEIGHT);
            context.drawGuiTexture(isDown ? MOUSE_UP : MOUSE_DOWN, reach, top, MOUSE_WIDTH, MOUSE_HEIGHT);
        } else {
            Text name = key.getBoundKeyLocalizedText();
            int nameWidth = client.textRenderer.getWidth(name);
            int press = isDown ? 1 : 0;
            context.fill(reach, top + 1 + press, reach + nameWidth + 6, top + 14, 0xFFE8E2D0);
            context.fill(reach, top + 13, reach + nameWidth + 6, top + 15, 0xFF8C8470);
            context.drawText(client.textRenderer, name, reach + 3, top + 4 + press, 0xFF2A2433, false);
        }
    }
}
