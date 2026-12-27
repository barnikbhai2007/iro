package com.wizardingcraft.client.hud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.broom.BroomEntity;
import com.wizardingcraft.client.vfx.effect.SoundingFx;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.client.vfx.engine.FxStage;
import com.wizardingcraft.entity.galeball.StraystarEntity;
import com.wizardingcraft.entity.keeper.KeeperEntity;
import com.wizardingcraft.item.artifact.SoundingsChartItem;
import com.wizardingcraft.registry.ModItems;
import com.wizardingcraft.registry.ModTags;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Soundings Chart: a sheet of parchment with a dial that turns with whoever holds it. Every two seconds a ripple runs over
 * it, and everything alive answers with its name and leaves its tracks. Neither fog nor a borrowed face helps against it.
 */
public final class SoundingsHud {
    private static final Identifier PANEL = WizardingCraft.id("panel");
    private static final Identifier DISC = WizardingCraft.id("chart/disc");
    private static final Identifier RIPPLE = WizardingCraft.id("chart/ripple");
    private static final int DISC_SIZE = 176;
    private static final float DISC_REACH = 79.0F;
    private static final int WIDTH = 158;
    private static final int HEIGHT = 178;
    private static final int LEFT = 6;
    /** In front of the chat, which would cover the lower half of it. */
    private static final float IN_FRONT = 3000.0F;
    private static final float DISC_SCALE = 0.78F;
    private static final int RIPPLE_TICKS = 26;
    private static final int TRACK_EVERY = 6;
    private static final int TRACK_LENGTH = 8;
    private static final int MOST_ECHOES = 40;
    private static final int MOST_NAMES = 12;
    private static final int INK = 0x4A2F16;
    private static final int PALE_INK = 0x8A6A45;
    private static final int GLASS = 0x7FE3D8;

    private static final Map<Integer, Deque<Vec3d>> TRACKS = new HashMap<>();
    private static List<Echo> echoes = List.of();
    private static float shown;
    private static float before;
    private static int heldFor;

    /** Which picture an echo has, the most important first. */
    private enum Kind {
        PLAYER(0xFFFFFF), KEEPER(0xFFE27A), TREASURE(0xFFD24A), HOSTILE(0xFF8A7A), CREATURE(0xBFF5C8);

        private final Identifier icon = WizardingCraft.id("chart/" + name().toLowerCase(Locale.ROOT));
        private final int ink;

        Kind(int ink) {
            this.ink = ink;
        }
    }

    private record Echo(Entity entity, Kind kind, Text name, double distance) {
    }

    private SoundingsHud() {
    }

    private static boolean isHeld(ClientPlayerEntity player) {
        return player.getMainHandStack().isOf(ModItems.SOUNDINGS_CHART) || player.getOffHandStack().isOf(ModItems.SOUNDINGS_CHART);
    }

    public static void tick(MinecraftClient client) {
        ClientPlayerEntity player = client.player;
        ClientWorld world = client.world;
        before = shown;
        boolean held = player != null && world != null && isHeld(player) && !player.isSpectator();
        shown = MathHelper.clamp(shown + (held ? 0.14F : -0.2F), 0.0F, 1.0F);
        if (!held) {
            heldFor = 0;
            if (shown <= 0.0F) {
                TRACKS.clear();
                echoes = List.of();
            }
            return;
        }
        if (heldFor % SoundingsChartItem.EVERY == 0) {
            FxStage.play(new SoundingFx(player.getPos(), GLASS));
            world.playSound(player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.5F, 0.6F, false);
            world.playSound(player.getX(), player.getY(), player.getZ(), SoundEvents.BLOCK_CONDUIT_AMBIENT_SHORT, SoundCategory.PLAYERS, 0.5F, 1.5F, false);
        }
        if (heldFor % TRACK_EVERY == 0) {
            listen(player, world);
        }
        heldFor++;
    }

    private static void listen(ClientPlayerEntity player, ClientWorld world) {
        List<Echo> heard = new ArrayList<>();
        for (Entity entity : world.getEntities()) {
            Kind kind = entity == player ? null : kindOf(entity);
            double distance = entity.getPos().subtract(player.getPos()).horizontalLength();
            if (kind != null && distance <= SoundingsChartItem.REACH && Math.abs(entity.getY() - player.getY()) <= SoundingsChartItem.REACH) {
                heard.add(new Echo(entity, kind, entity.getDisplayName(), distance));
            }
        }
        heard.sort(Comparator.<Echo, Kind>comparing(Echo::kind).thenComparingDouble(Echo::distance));
        echoes = List.copyOf(heard.subList(0, Math.min(heard.size(), MOST_ECHOES)));
        TRACKS.keySet().removeIf(id -> echoes.stream().noneMatch(echo -> echo.entity.getId() == id));
        for (Echo echo : echoes) {
            Deque<Vec3d> track = TRACKS.computeIfAbsent(echo.entity.getId(), id -> new ArrayDeque<>());
            if (track.isEmpty() || track.getLast().squaredDistanceTo(echo.entity.getPos()) > 0.8) {
                track.addLast(echo.entity.getPos());
            }
            if (track.size() > TRACK_LENGTH) {
                track.removeFirst();
            }
        }
    }

    private static Kind kindOf(Entity entity) {
        if (entity instanceof PlayerEntity player) {
            return player.isSpectator() ? null : Kind.PLAYER;
        }
        if (entity instanceof KeeperEntity) {
            return Kind.KEEPER;
        }
        if (entity instanceof StraystarEntity || entity instanceof BroomEntity broom && !broom.hasPassengers()) {
            return Kind.TREASURE;
        }
        if (!(entity instanceof LivingEntity living) || entity instanceof ArmorStandEntity || !living.isAlive()) {
            return null;
        }
        return entity instanceof Monster ? Kind.HOSTILE : Kind.CREATURE;
    }

    public static void reset() {
        TRACKS.clear();
        echoes = List.of();
        shown = 0.0F;
        before = 0.0F;
        heldFor = 0;
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        float tickDelta = counter.getTickDelta(false);
        float slide = Ease.out(MathHelper.lerp(tickDelta, before, shown));
        if (player == null || slide <= 0.0F || client.options.hudHidden) {
            return;
        }
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(LEFT - (1.0F - slide) * (WIDTH + LEFT + 4), (context.getScaledWindowHeight() - HEIGHT) / 2.0F - 8.0F, IN_FRONT);
        context.drawGuiTexture(PANEL, 0, 0, WIDTH, HEIGHT);
        TextRenderer text = client.textRenderer;
        Text title = Text.translatable("item.wizardingcraft.soundings_chart");
        context.drawText(text, title, (WIDTH - text.getWidth(title)) / 2, 12, INK, false);
        small(context, text, Text.translatable("chart.wizardingcraft.echoes", echoes.size()), WIDTH / 2.0F, HEIGHT - 15.0F, PALE_INK, false);

        matrices.translate(WIDTH / 2.0F, HEIGHT / 2.0F + 3.0F, 0.0F);
        matrices.scale(DISC_SCALE, DISC_SCALE, 1.0F);
        drawDial(context, player, tickDelta);
        drawEchoes(context, text, player, tickDelta);
        icon(context, WizardingCraft.id("chart/you"), 0.0F, 0.0F, 1.0F, 1.0F);
        matrices.pop();
    }

    private static void drawDial(DrawContext context, ClientPlayerEntity player, float tickDelta) {
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        // The red mark on its rim always shows north.
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180.0F - player.getYaw(tickDelta)));
        context.drawGuiTexture(DISC, -DISC_SIZE / 2, -DISC_SIZE / 2, DISC_SIZE, DISC_SIZE);
        matrices.pop();
        float share = phase(tickDelta) / RIPPLE_TICKS;
        if (share < 1.0F) {
            int size = Math.max(4, Math.round(DISC_REACH * share) * 2);
            RenderSystem.enableBlend();
            MatchHud.tint(context, GLASS, 0.9F * (1.0F - share * share));
            context.drawGuiTexture(RIPPLE, -size / 2, -size / 2, size, size);
            context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
        }
    }

    /** Ticks since the last ripple. */
    private static float phase(float tickDelta) {
        return Math.max(0, heldFor - 1) % SoundingsChartItem.EVERY + tickDelta;
    }

    private static void drawEchoes(DrawContext context, TextRenderer text, ClientPlayerEntity player, float tickDelta) {
        Vec3d middle = player.getLerpedPos(tickDelta);
        double yaw = Math.toRadians(player.getYaw(tickDelta));
        RenderSystem.enableBlend();
        for (int i = echoes.size() - 1; i >= 0; i--) {
            Echo echo = echoes.get(i);
            Vec3d at = onChart(echo.entity.getLerpedPos(tickDelta).subtract(middle), yaw);
            double out = Math.hypot(at.x, at.y);
            if (out > DISC_REACH - 3.0F || echo.entity.isRemoved()) {
                continue;
            }
            // It flares up as the ripple touches it and grows fainter until the next one.
            float since = phase(tickDelta) - (float) out / DISC_REACH * RIPPLE_TICKS;
            float quiet = MathHelper.clamp((since < 0.0F ? since + SoundingsChartItem.EVERY : since) / SoundingsChartItem.EVERY, 0.0F, 1.0F);
            float strength = 1.0F - 0.5F * quiet;
            drawTrack(context, echo, middle, yaw, strength);
            icon(context, echo.kind.icon, (float) at.x, (float) at.y, 1.0F + 0.5F * Math.max(0.0F, 1.0F - quiet * 7.0F), strength);
            if (i < MOST_NAMES) {
                small(context, text, echo.name, (float) at.x, (float) at.y + 5.0F, Math.round(255 * strength) << 24 | echo.kind.ink, true);
            }
        }
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableBlend();
    }

    /** Small prints, first left and then right, that fade with age. */
    private static void drawTrack(DrawContext context, Echo echo, Vec3d middle, double yaw, float strength) {
        Deque<Vec3d> track = TRACKS.get(echo.entity.getId());
        if (track == null) {
            return;
        }
        int step = 0;
        Vec3d last = null;
        for (Vec3d place : track) {
            Vec3d at = onChart(place.subtract(middle), yaw);
            if (last != null && Math.hypot(at.x, at.y) < DISC_REACH - 2.0F) {
                Vec3d way = at.subtract(last).normalize();
                double side = step % 2 == 0 ? 1.4 : -1.4;
                int x = (int) Math.round(at.x - way.y * side);
                int y = (int) Math.round(at.y + way.x * side);
                int alpha = Math.round(200.0F * strength * (step + 1) / track.size());
                context.fill(x - 1, y - 1, x + 1, y + 1, alpha << 24 | echo.kind.ink);
            }
            last = at;
            step++;
        }
    }

    /** From blocks beside the holder to pixels beside the middle, with the holder looking up the sheet. */
    private static Vec3d onChart(Vec3d away, double yaw) {
        double ahead = -away.x * Math.sin(yaw) + away.z * Math.cos(yaw);
        double right = -away.x * Math.cos(yaw) - away.z * Math.sin(yaw);
        // What is near gets more room than what is far.
        double distance = Math.max(0.5, Math.hypot(ahead, right));
        return new Vec3d(right, -ahead, 0.0).multiply(DISC_REACH / Math.sqrt(distance * SoundingsChartItem.REACH));
    }

    private static void icon(DrawContext context, Identifier picture, float x, float y, float size, float alpha) {
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x, y, 0.0F);
        matrices.scale(size, size, 1.0F);
        context.setShaderColor(1.0F, 1.0F, 1.0F, alpha);
        context.drawGuiTexture(picture, -5, -5, 11, 11);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        matrices.pop();
    }

    private static void small(DrawContext context, TextRenderer text, Text words, float x, float y, int color, boolean shadow) {
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x, y, 0.0F);
        matrices.scale(0.65F, 0.65F, 1.0F);
        context.drawText(text, words, -text.getWidth(words) / 2, 0, color, shadow);
        matrices.pop();
    }
}
