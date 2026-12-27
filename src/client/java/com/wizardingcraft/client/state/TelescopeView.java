package com.wizardingcraft.client.state;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.payload.LookThroughPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** What a player sees who has put an eye to a brass telescope. Scrolling pulls the tube in and out. */
public final class TelescopeView {
    private static final Identifier EYEPIECE = WizardingCraft.id("hud/eyepiece");
    private static final int BLACK = 0xFF0B0B0D;
    private static final int HINT = 0xF3E6C8;
    private static final float CLOSEST = 0.035F;
    private static final float WIDEST = 0.4F;
    private static final float STEP = 0.8F;
    private static final double LEAVES_AT = 3.5;
    private static final int HINT_TICKS = 100;

    private static BlockPos telescope;
    private static float wanted = 0.16F;
    private static float zoom = 1.0F;
    private static float lastZoom = 1.0F;
    private static int age;

    private TelescopeView() {
    }

    public static void open(LookThroughPayload payload) {
        MinecraftClient client = MinecraftClient.getInstance();
        telescope = payload.telescope();
        wanted = 0.16F;
        age = 0;
        client.options.setPerspective(Perspective.FIRST_PERSON);
    }

    public static boolean isOpen() {
        return telescope != null;
    }

    public static void tick(MinecraftClient client) {
        lastZoom = zoom;
        ClientPlayerEntity player = client.player;
        if (telescope != null && player != null) {
            age++;
            boolean leaves = player.isSneaking() || player.input.movementForward != 0.0F || player.input.movementSideways != 0.0F
                    || player.hurtTime > 0 || !player.getEyePos().isInRange(Vec3d.ofCenter(telescope), LEAVES_AT)
                    || !client.options.getPerspective().isFirstPerson();
            if (leaves) {
                telescope = null;
                client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_SPYGLASS_STOP_USING, 0.8F, 1.0F));
            }
        }
        zoom = MathHelper.lerp(0.45F, zoom, telescope == null ? 1.0F : wanted);
        if (telescope == null && zoom > 0.99F) {
            zoom = 1.0F;
        }
    }

    /** Scrolling up looks closer. */
    public static boolean scroll(double steps) {
        if (telescope == null || steps == 0.0) {
            return telescope != null;
        }
        float before = wanted;
        wanted = MathHelper.clamp(wanted * (float) Math.pow(STEP, Math.signum(steps)), CLOSEST, WIDEST);
        if (wanted != before) {
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.ITEM_SPYGLASS_USE, 1.6F - wanted * 2.0F, 0.6F));
        }
        return true;
    }

    /** What the field of view is multiplied with. */
    public static float width(float tickDelta) {
        return MathHelper.lerp(tickDelta, lastZoom, zoom);
    }

    /** The mouse turns the view more slowly the closer one looks. */
    public static double steadies() {
        return telescope == null ? 1.0 : Math.max(0.08, zoom);
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        if (telescope == null) {
            return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        int wide = context.getScaledWindowWidth();
        int high = context.getScaledWindowHeight();
        int size = Math.round(high * 1.06F);
        int left = (wide - size) / 2;
        int top = (high - size) / 2;
        context.fill(0, 0, left, high, BLACK);
        context.fill(left + size, 0, wide, high, BLACK);
        context.drawGuiTexture(EYEPIECE, left, top, size, size);
        float shown = MathHelper.clamp((HINT_TICKS - age) / 20.0F, 0.0F, 1.0F);
        if (shown > 0.05F) {
            context.drawCenteredTextWithShadow(client.textRenderer, Text.translatable("telescope.wizardingcraft.hint"), wide / 2, high - 60,
                    Math.round(shown * 255.0F) << 24 | HINT);
        }
    }

    public static void reset() {
        telescope = null;
        zoom = 1.0F;
        lastZoom = 1.0F;
    }
}
