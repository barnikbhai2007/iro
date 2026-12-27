package com.wizardingcraft.client.hud;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.input.BallReach;
import com.wizardingcraft.client.render.ScreenSpace;
import com.wizardingcraft.client.state.BallWatch;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.entity.galeball.FlyerEntity;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.galeball.Carrying;
import com.wizardingcraft.galeball.CinderFlight;
import com.wizardingcraft.registry.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

/** What a player needs to know about the balls: where they are, what is in reach, and how hard a throw will be. */
public final class BallHud {
    private static final Identifier POINTER = WizardingCraft.id("hud/pointer");
    private static final Text CATCH = Text.translatable("galeball.wizardingcraft.banner.catch");

    private static final int POINTER_SIZE = 9;
    private static final int SIDE_MARGIN = 26;
    /** Clear of the scoreboard and of the hotbar. */
    private static final int TOP_MARGIN = 62;
    private static final int BOTTOM_MARGIN = 58;
    /** Closer than this nobody needs to be told where the Cinder is. */
    private static final double IN_PLAIN_SIGHT = 9.0;

    private static final int POWER_WIDTH = 54;
    private static final int POWER_HEIGHT = 5;
    private static final int POWER_BELOW = 14;

    private static final int EMBER = 0xFF8A2E;
    private static final int GOLD = 0xFFD84A;

    private BallHud() {
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || player.isSpectator()) {
            return;
        }
        float tickDelta = counter.getTickDelta(false);
        float time = player.age + tickDelta;
        if (player.isUsingItem() && Carrying.isCinder(player.getActiveItem())) {
            drawPower(context, player.getItemUseTime() + tickDelta);
        }
        if (ClientMatchState.isActive() && !Carrying.has(player)) {
            BallWatch.placeOfCinder(tickDelta).ifPresent(place -> point(context, place, ModItems.CINDER, colorOfCarrier(), time, true));
        }
        if (ClientMatchState.straystarProximity() > 0.0F) {
            BallWatch.star().ifPresent(star -> point(context, BallWatch.middleOf(star, tickDelta), ModItems.STRAYSTAR, GOLD, time, false));
        }
        BallReach.target(player).filter(StraystarEntity.class::isInstance).ifPresent(star -> MatchHud.drawPlate(context, client.textRenderer, CATCH,
                context.getScaledWindowWidth() / 2.0F, context.getScaledWindowHeight() / 2.0F + 30.0F, 1.0F + 0.06F * MathHelper.sin(time * 1.2F),
                0xFF000000 | Ease.mix(0xFFFFFF, GOLD, 0.5F + 0.5F * MathHelper.sin(time * 1.2F))));
    }

    private static int colorOfCarrier() {
        return BallWatch.carrier().filter(FlyerEntity.class::isInstance).map(body -> ((FlyerEntity) body).house().lightColor()).orElse(EMBER);
    }

    // Where they are.

    /** A small arrow over something that is on the screen, or a bigger one with its picture at the edge if it is not. */
    private static void point(DrawContext context, Vec3d place, Item picture, int color, float time, boolean alsoAbove) {
        ScreenSpace.Spot spot = ScreenSpace.find(place);
        float middleX = context.getScaledWindowWidth() / 2.0F;
        float middleY = context.getScaledWindowHeight() / 2.0F;
        double distance = place.distanceTo(ScreenSpace.eye());
        if (spot.isVisible(0.04)) {
            if (alsoAbove && distance > IN_PLAIN_SIGHT) {
                float above = (float) (10.0 + 26.0 / Math.max(1.0, distance * 0.12)) + 1.5F * MathHelper.sin(time * 0.3F);
                drawPointer(context, (float) (middleX + spot.x() * middleX), (float) (middleY - spot.y() * middleY) - above, MathHelper.PI, 1.0F, color);
            }
            return;
        }
        double wayX = spot.x() * middleX;
        double wayY = -spot.y() * middleY;
        double length = Math.max(1.0E-4, Math.hypot(wayX, wayY));
        wayX /= length;
        wayY /= length;
        double roomY = wayY < 0.0 ? middleY - TOP_MARGIN : middleY - BOTTOM_MARGIN;
        double reach = Math.min((middleX - SIDE_MARGIN) / Math.max(1.0E-4, Math.abs(wayX)), roomY / Math.max(1.0E-4, Math.abs(wayY)));
        float x = (float) (middleX + wayX * reach);
        float y = (float) (middleY + wayY * reach);
        float push = 2.0F * MathHelper.sin(time * 0.4F);
        drawPointer(context, x + (float) wayX * (13.0F + push), y + (float) wayY * (13.0F + push), (float) Math.atan2(wayX, -wayY), 1.5F, color);
        context.drawItem(new ItemStack(picture), Math.round(x) - 8, Math.round(y) - 8);
    }

    private static void drawPointer(DrawContext context, float x, float y, float turn, float size, int color) {
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x, y, 0.0F);
        matrices.multiply(RotationAxis.POSITIVE_Z.rotation(turn));
        matrices.scale(size, size, 1.0F);
        matrices.translate(-POINTER_SIZE / 2.0F, -POINTER_SIZE / 2.0F, 0.0F);
        MatchHud.tint(context, color, 1.0F);
        context.drawGuiTexture(POINTER, 0, 0, POINTER_SIZE, POINTER_SIZE);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        matrices.pop();
    }

    // How hard the throw will be.

    private static void drawPower(DrawContext context, float ticks) {
        float power = CinderFlight.powerAfter(ticks);
        int left = (context.getScaledWindowWidth() - POWER_WIDTH) / 2;
        int top = context.getScaledWindowHeight() / 2 + POWER_BELOW;
        boolean isFull = ticks >= CinderFlight.FULL_CHARGE_TICKS;
        boolean blinks = isFull && MathHelper.floor(ticks / 3.0F) % 2 == 0;
        context.fill(left - 2, top - 1, left + POWER_WIDTH + 2, top + POWER_HEIGHT + 1, blinks ? 0xFFFFE27A : 0xE0100C1C);
        context.fill(left - 1, top - 2, left + POWER_WIDTH + 1, top + POWER_HEIGHT + 2, blinks ? 0xFFFFE27A : 0xE0100C1C);
        context.fill(left, top, left + POWER_WIDTH, top + POWER_HEIGHT, 0xFF2B2440);
        int filled = Math.round(POWER_WIDTH * power);
        for (int x = 0; x < filled; x++) {
            float share = (float) x / POWER_WIDTH;
            int color = share < 0.5F ? Ease.mix(0xFFE27A, 0xFF9A2E, share * 2.0F) : Ease.mix(0xFF9A2E, 0xE8330A, share * 2.0F - 1.0F);
            context.fill(left + x, top, left + x + 1, top + 1, 0xFF000000 | Ease.mix(color, 0xFFFFFF, 0.45F));
            context.fill(left + x, top + 1, left + x + 1, top + POWER_HEIGHT, 0xFF000000 | color);
        }
        for (int mark = 1; mark < 4; mark++) {
            int x = left + POWER_WIDTH * mark / 4;
            context.fill(x, top + POWER_HEIGHT - 2, x + 1, top + POWER_HEIGHT, 0x90000000);
        }
    }
}
