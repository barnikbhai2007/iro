package com.wizardingcraft.client.hud;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.state.ClientMatchState;
import com.wizardingcraft.client.vfx.engine.Ease;
import com.wizardingcraft.galeball.GaleballMatch;
import com.wizardingcraft.galeball.GateKind;
import com.wizardingcraft.galeball.MatchAnnouncement;
import com.wizardingcraft.galeball.MatchPhase;
import com.wizardingcraft.galeball.Position;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.MatchHudPayload.Side;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.registry.ModItems;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The Galeball scoreboard at the top of the screen, the banners below it, and the count before the kickoff. */
public final class MatchHud {
    private static final Identifier BOARD = WizardingCraft.id("hud/scoreboard");
    private static final Identifier PLATE = WizardingCraft.id("hud/team_plate");
    private static final Identifier BANNER = WizardingCraft.id("hud/announcement");
    private static final Identifier BANNER_TRIM = WizardingCraft.id("hud/announcement_trim");
    private static final Identifier RIBBON = WizardingCraft.id("ribbon");
    private static final Text DOUBLE = Text.translatable("galeball.wizardingcraft.double");
    private static final Text GET_READY = Text.translatable("galeball.wizardingcraft.get_ready");

    private static final int WIDTH = 200;
    private static final int HEIGHT = 28;
    private static final int TOP = 5;
    /** Far enough up to be out of sight. */
    private static final int HIDDEN_TOP = -48;
    private static final int PLATE_WIDTH = 70;
    private static final int PLATE_HEIGHT = 14;
    private static final int PLATE_TOP = 7;
    private static final int HOME_PLATE = 3;
    private static final int AWAY_PLATE = WIDTH - 3 - PLATE_WIDTH;
    private static final int CREST_SIZE = 32;
    private static final int CREST_OUT = 27;

    private static final float SCORE_SIZE = 1.5F;
    private static final int POP_TICKS = 12;
    private static final int LOW_TIME = 10;
    private static final float SLIDES = 0.22F;

    private static final int BANNER_WIDTH = 192;
    private static final int BANNER_HEIGHT = 30;
    /** Room for words between the two folded ends. */
    private static final int BANNER_ROOM = 134;
    private static final int BANNER_MIDDLE = 62;
    private static final int UNROLL_TICKS = 7;

    private static final int WHITE = 0xFFFFFFFF;
    private static final int GOLD = 0xFFFFE27A;
    private static final int EMBER = 0xFFFF7A3A;
    private static final int NEUTRAL = 0x4C63C9;
    private static final int STAR_COLOR = 0xE59A1C;
    private static final int DUSK_COLOR = 0xB8391C;
    private static final int DRAW_COLOR = 0x65729A;

    private static final float ARMS_ASIDE = 92.0F;
    private static final float NAMES_BELOW = 41.0F;
    private static final float ADVICE_BELOW = 21.0F;
    private static final float ADVICE_APART = 19.0F;
    private static final int ADVICE_PICTURE = 20;

    /** What to do about one of the things on the field. */
    private record Advice(ItemConvertible picture, Text words) {
        private static Advice of(ItemConvertible picture, String key) {
            return new Advice(picture, Text.translatable("galeball.wizardingcraft.advice." + key));
        }
    }

    private static final List<Advice> ADVICE = List.of(
            Advice.of(ModItems.CINDER, "throw"), Advice.of(ModItems.STORM_PADDLE, "bat"), Advice.of(ModItems.STRAYSTAR, "catch"));
    private static final List<Advice> KEEPER_ADVICE = List.of(
            Advice.of(ModBlocks.GATES.get(GateKind.LOW), "guard"), Advice.of(ModItems.CINDER, "pass"), Advice.of(ModItems.STORM_PADDLE, "bat"));

    private static final int GAUGE_PIPS = 6;
    private static final float GAUGE_TOP = HEIGHT + 13.0F;

    private static float shown;
    private static float previouslyShown;
    private static final int[] scores = new int[2];
    private static final int[] sinceScore = {POP_TICKS, POP_TICKS};

    private MatchHud() {
    }

    public static void tick() {
        previouslyShown = shown;
        shown += ((ClientMatchState.isActive() ? 1.0F : 0.0F) - shown) * SLIDES;
        if (ClientMatchState.phase() == MatchPhase.COUNTDOWN && ClientMatchState.place().isPresent()) {
            // The game has just told them how to get off the broom, right where the advice is.
            MinecraftClient.getInstance().inGameHud.setOverlayMessage(Text.empty(), false);
        }
        watchScore(0, ClientMatchState.home().score());
        watchScore(1, ClientMatchState.away().score());
        if (ClientMatchState.isOnBeat()) {
            float closeness = ClientMatchState.straystarProximity();
            MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(),
                    1.2F + 0.7F * closeness, 0.1F + 0.2F * closeness));
        }
    }

    private static void watchScore(int side, int score) {
        sinceScore[side] = score > scores[side] ? 0 : Math.min(POP_TICKS, sinceScore[side] + 1);
        scores[side] = score;
    }

    public static void reset() {
        shown = 0.0F;
        previouslyShown = 0.0F;
        scores[0] = 0;
        scores[1] = 0;
        sinceScore[0] = POP_TICKS;
        sinceScore[1] = POP_TICKS;
    }

    public static void render(DrawContext context, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        float tickDelta = counter.getTickDelta(false);
        float slid = MathHelper.lerp(tickDelta, previouslyShown, shown);
        if (client.options.hudHidden || slid < 0.01F) {
            return;
        }
        float middle = context.getScaledWindowWidth() / 2.0F;
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(middle - WIDTH / 2.0F, MathHelper.lerp(slid, HIDDEN_TOP, TOP), 0.0F);
        drawBoard(context, client.textRenderer, tickDelta);
        matrices.pop();
        if (ClientMatchState.phase() == MatchPhase.COUNTDOWN) {
            drawCountdown(context, client.textRenderer, tickDelta);
        } else {
            ClientMatchState.banner().ifPresent(banner -> drawBanner(context, client.textRenderer, banner, tickDelta));
        }
    }

    // The board.

    private static void drawBoard(DrawContext context, TextRenderer text, float tickDelta) {
        tint(context, ClientMatchState.home().house().baseColor(), 1.0F);
        context.drawGuiTexture(PLATE, HOME_PLATE, PLATE_TOP, PLATE_WIDTH, PLATE_HEIGHT);
        tint(context, ClientMatchState.away().house().baseColor(), 1.0F);
        context.drawGuiTexture(PLATE, AWAY_PLATE, PLATE_TOP, PLATE_WIDTH, PLATE_HEIGHT);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        context.drawGuiTexture(BOARD, 0, 0, WIDTH, HEIGHT);
        drawTeam(context, text, ClientMatchState.home(), 0, tickDelta);
        drawTeam(context, text, ClientMatchState.away(), 1, tickDelta);
        drawClock(context, text, tickDelta);

        if (ClientMatchState.phase() == MatchPhase.LAST_LIGHT) {
            float beat = 0.5F + 0.5F * MathHelper.sin(ClientMatchState.sinceSecond(tickDelta) * MathHelper.TAU / 20.0F);
            drawPlate(context, text, DOUBLE, WIDTH / 2.0F, HEIGHT + 10.0F, 1.4F + 0.12F * beat, 0xFF000000 | Ease.mix(GOLD, EMBER, beat));
        } else if (ClientMatchState.straystarProximity() > 0.0F) {
            drawGauge(context, ClientMatchState.straystarProximity(), ClientMatchState.straystarPulse());
        }
    }

    private static void drawTeam(DrawContext context, TextRenderer text, Side side, int index, float tickDelta) {
        boolean home = index == 0;
        House house = side.house();
        float since = sinceScore[index] >= POP_TICKS ? POP_TICKS : sinceScore[index] + tickDelta;
        float pop = 1.0F - Ease.out(since / POP_TICKS);

        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(home ? -CREST_OUT + CREST_SIZE / 2.0F : WIDTH + CREST_OUT - CREST_SIZE / 2.0F, HEIGHT / 2.0F, 10.0F);
        matrices.scale(1.0F + 0.35F * pop, 1.0F + 0.35F * pop, 1.0F);
        context.drawGuiTexture(crest(house), -CREST_SIZE / 2, -CREST_SIZE / 2, CREST_SIZE, CREST_SIZE);
        matrices.pop();

        Text name = house.shortName();
        int nameLeft = home ? HOME_PLATE + 7 : AWAY_PLATE + PLATE_WIDTH - 7 - text.getWidth(name);
        context.drawTextWithShadow(text, name, nameLeft, PLATE_TOP + 3, WHITE);
        if (side.isYours()) {
            // A thin gold line under one's own team.
            context.fill(nameLeft, PLATE_TOP + 12, nameLeft + text.getWidth(name) - 1, PLATE_TOP + 13, GOLD);
        }

        String score = Integer.toString(side.score());
        float size = SCORE_SIZE * (1.0F + 0.8F * pop);
        float half = text.getWidth(score) * SCORE_SIZE / 2.0F;
        matrices.push();
        matrices.translate(home ? HOME_PLATE + PLATE_WIDTH - 3 - half : AWAY_PLATE + 4 + half, PLATE_TOP + PLATE_HEIGHT / 2.0F, 20.0F);
        matrices.scale(size, size, 1.0F);
        context.drawTextWithShadow(text, score, -text.getWidth(score) / 2, -4, 0xFF000000 | Ease.mix(WHITE, GOLD, pop * 2.0F));
        matrices.pop();
    }

    private static void drawClock(DrawContext context, TextRenderer text, float tickDelta) {
        MatchPhase phase = ClientMatchState.phase();
        int seconds = phase == MatchPhase.FINISHED ? 0 : ClientMatchState.secondsRemaining();
        String clock = "%d:%02d".formatted(seconds / 60, seconds % 60);
        boolean isUrgent = phase == MatchPhase.LAST_LIGHT || phase == MatchPhase.PLAYING && seconds <= LOW_TIME;
        float jump = isUrgent && seconds <= LOW_TIME ? 1.0F - Ease.out(ClientMatchState.sinceSecond(tickDelta) / 8.0F) : 0.0F;
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(WIDTH / 2.0F, HEIGHT / 2.0F, 20.0F);
        float size = SCORE_SIZE * (1.0F + 0.25F * jump);
        matrices.scale(size, size, 1.0F);
        context.drawTextWithShadow(text, clock, -text.getWidth(clock) / 2, -4, isUrgent ? 0xFF000000 | Ease.mix(EMBER, GOLD, jump) : WHITE);
        matrices.pop();
    }

    /** How close the Straystar is: lamps that go on from the outside in, towards a star that beats. */
    private static void drawGauge(DrawContext context, float closeness, float pulse) {
        float middle = WIDTH / 2.0F;
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(middle, GAUGE_TOP, 0.0F);
        context.drawGuiTexture(RIBBON, -62, -8, 124, 16);
        int lit = MathHelper.ceil(closeness * GAUGE_PIPS);
        for (int pip = 0; pip < GAUGE_PIPS; pip++) {
            int from = 56 - pip * 7;
            boolean isLit = pip < lit;
            int color = isLit ? 0xFF000000 | Ease.mix(STAR_COLOR, GOLD, (float) pip / (GAUGE_PIPS - 1)) : 0xFF2C3563;
            int height = isLit && pip == lit - 1 ? 4 : 3;
            context.fill(from - 4, -height, from, height, color);
            context.fill(-from, -height, -from + 4, height, color);
        }
        float size = 1.0F + 0.45F * pulse;
        matrices.translate(0.0F, 0.0F, 30.0F);
        matrices.scale(size, size, 1.0F);
        context.drawItem(new ItemStack(ModItems.STRAYSTAR), -8, -8);
        matrices.pop();
    }

    // Banners.

    private static void drawBanner(DrawContext context, TextRenderer text, MatchAnnouncement banner, float tickDelta) {
        float age = ClientMatchState.bannerAge(tickDelta);
        float left = ClientMatchState.bannerEnds() - age;
        float open = Math.min(Ease.outBack(age / UNROLL_TICKS), Ease.clamp(left / UNROLL_TICKS));
        if (open <= 0.0F) {
            return;
        }
        boolean isVerdict = ClientMatchState.isVerdict(banner);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        float middle = context.getScaledWindowWidth() / 2.0F;
        if (isVerdict) {
            // The last word is a big one, below the arms of the winners.
            float size = 1.5F;
            matrices.translate(middle, Math.max(BANNER_MIDDLE + 60.0F, context.getScaledWindowHeight() * 0.42F), 0.0F);
            banner.house().ifPresent(house -> drawArms(context, house, 0.0F, -52.0F, 2.0F * Ease.outBack((age - 3.0F) / 9.0F) * Ease.clamp(left / UNROLL_TICKS)));
            matrices.scale(size, size, 1.0F);
        } else {
            matrices.translate(middle, BANNER_MIDDLE + (ClientMatchState.phase() == MatchPhase.LAST_LIGHT || ClientMatchState.straystarProximity() > 0.0F ? 12.0F : 0.0F), 0.0F);
        }

        matrices.push();
        matrices.scale(open, 1.0F, 1.0F);
        tint(context, colorOf(banner), 1.0F);
        context.drawGuiTexture(BANNER, -BANNER_WIDTH / 2, -BANNER_HEIGHT / 2, BANNER_WIDTH, BANNER_HEIGHT);
        context.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        context.drawGuiTexture(BANNER_TRIM, -BANNER_WIDTH / 2, -BANNER_HEIGHT / 2, BANNER_WIDTH, BANNER_HEIGHT);
        matrices.pop();

        float words = Math.min(Ease.outBack((age - 3.0F) / 7.0F), Ease.clamp((left - 2.0F) / 5.0F));
        if (words > 0.0F) {
            Text title = titleOf(banner);
            int width = text.getWidth(title);
            float size = Math.min(1.6F, (float) BANNER_ROOM / width) * words;
            matrices.push();
            // The cloth lies four pixels above the tails.
            matrices.translate(0.0F, -4.0F, 10.0F);
            matrices.scale(size, size, 1.0F);
            context.drawTextWithShadow(text, title, -width / 2, -4, WHITE);
            matrices.pop();
            lineBelow(banner).ifPresent(line -> drawPlate(context, text, line, 0.0F, BANNER_HEIGHT / 2.0F + 5.0F, words, GOLD));
        }
        matrices.pop();
    }

    private static int colorOf(MatchAnnouncement banner) {
        return banner.house().map(House::baseColor).orElse(switch (banner.kind()) {
            case STRAYSTAR_SIGHTED, STRAYSTAR_CAUGHT -> STAR_COLOR;
            case LAST_LIGHT -> DUSK_COLOR;
            case DRAW -> DRAW_COLOR;
            case KICKOFF, GOAL, OWN_GOAL, VICTORY -> NEUTRAL;
        });
    }

    private static Text titleOf(MatchAnnouncement banner) {
        String key = "galeball.wizardingcraft.banner." + banner.kind().name().toLowerCase(Locale.ROOT);
        return banner.house().map(house -> Text.translatable(key, house.shortName())).orElseGet(() -> Text.translatable(key));
    }

    private static Optional<Text> lineBelow(MatchAnnouncement banner) {
        return switch (banner.kind()) {
            case GOAL, STRAYSTAR_CAUGHT -> Optional.of(banner.by().isBlank() ? Text.translatable("galeball.wizardingcraft.banner.points", banner.points())
                    : Text.translatable("galeball.wizardingcraft.banner.points_by", banner.points(), banner.by()));
            case OWN_GOAL -> Optional.of(Text.translatable("galeball.wizardingcraft.banner.own_goal_by", banner.points(), banner.by()));
            case STRAYSTAR_SIGHTED -> Optional.of(Text.translatable("galeball.wizardingcraft.banner.catch"));
            case LAST_LIGHT -> Optional.of(Text.translatable("galeball.wizardingcraft.banner.double"));
            case VICTORY -> Optional.of(Text.translatable("galeball.wizardingcraft.banner.house_points", banner.points()));
            case KICKOFF, DRAW -> Optional.empty();
        };
    }

    // Before the kickoff.

    private static void drawCountdown(DrawContext context, TextRenderer text, float tickDelta) {
        float since = ClientMatchState.sinceSecond(tickDelta);
        int seconds = ClientMatchState.secondsRemaining();
        float age = GaleballMatch.COUNTDOWN_TICKS - seconds * 20.0F + since;
        float middle = context.getScaledWindowWidth() / 2.0F;
        float height = Math.max(HEIGHT + TOP + 44.0F, context.getScaledWindowHeight() * 0.36F);
        MatrixStack matrices = context.getMatrices();

        float arrived = Ease.outBack(age / 14.0F);
        for (int index = 0; index < 2; index++) {
            House house = (index == 0 ? ClientMatchState.home() : ClientMatchState.away()).house();
            float side = index == 0 ? -1.0F : 1.0F;
            float x = middle + side * MathHelper.lerp(arrived, middle + 60.0F, ARMS_ASIDE);
            drawArms(context, house, x, height, 2.0F);
            Text name = house.shortName();
            matrices.push();
            matrices.translate(x, height + NAMES_BELOW, 10.0F);
            matrices.scale(1.5F, 1.5F, 1.0F);
            context.drawTextWithShadow(text, name, -text.getWidth(name) / 2, -4, 0xFF000000 | house.lightColor());
            matrices.pop();
        }
        if (seconds > 0) {
            float strike = 1.0F - Ease.out(since / 9.0F);
            String number = Integer.toString(seconds);
            matrices.push();
            matrices.translate(middle, height, 20.0F);
            float size = 5.0F * (1.0F + 0.7F * strike);
            matrices.scale(size, size, 1.0F);
            context.drawTextWithShadow(text, number, -text.getWidth(number) / 2, -4, 0xFF000000 | Ease.mix(GOLD, WHITE, strike * 1.4F));
            matrices.pop();
        }
        Optional<Position> place = ClientMatchState.place();
        drawPlate(context, text, place.<Text>map(position -> Text.translatable("galeball.wizardingcraft.you_are", position.displayName())).orElse(GET_READY),
                middle, height + NAMES_BELOW, 1.0F, GOLD);
        place.ifPresent(position -> drawAdvice(context, text, position, middle, height + NAMES_BELOW + ADVICE_BELOW, age));
    }

    /** One line for each of the balls, with its picture in front: what to do about it. */
    private static void drawAdvice(DrawContext context, TextRenderer text, Position position, float middle, float top, float age) {
        List<Advice> lines = position == Position.GATEKEEPER ? KEEPER_ADVICE : ADVICE;
        int width = lines.stream().mapToInt(line -> text.getWidth(line.words())).max().orElse(0) + ADVICE_PICTURE + 12;
        MatrixStack matrices = context.getMatrices();
        for (int i = 0; i < lines.size(); i++) {
            float open = Ease.outBack((age - 12.0F - 5.0F * i) / 7.0F);
            if (open <= 0.0F) {
                continue;
            }
            matrices.push();
            matrices.translate(middle, top + i * ADVICE_APART, 10.0F);
            matrices.scale(open, open, 1.0F);
            context.drawGuiTexture(RIBBON, -width / 2, -9, width, 18);
            context.drawTextWithShadow(text, lines.get(i).words(), -width / 2 + ADVICE_PICTURE + 6, -4, WHITE);
            context.drawItem(new ItemStack(lines.get(i).picture()), -width / 2 + 4, -8);
            matrices.pop();
        }
    }

    private static void drawArms(DrawContext context, House house, float x, float y, float size) {
        if (size <= 0.0F) {
            return;
        }
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x, y, 5.0F);
        matrices.scale(size, size, 1.0F);
        context.drawGuiTexture(crest(house), -CREST_SIZE / 2, -CREST_SIZE / 2, CREST_SIZE, CREST_SIZE);
        matrices.pop();
    }

    // Shared pieces.

    private static Identifier crest(House house) {
        return WizardingCraft.id("crest/" + house.asString());
    }

    /** Words on a dark plate with a gold frame, around a spot. */
    static void drawPlate(DrawContext context, TextRenderer text, Text words, float x, float y, float size, int color) {
        int width = text.getWidth(words);
        MatrixStack matrices = context.getMatrices();
        matrices.push();
        matrices.translate(x, y, 15.0F);
        matrices.scale(size, size, 1.0F);
        context.drawGuiTexture(RIBBON, -width / 2 - 7, -8, width + 14, 16);
        context.drawTextWithShadow(text, words, -width / 2, -4, color);
        matrices.pop();
    }

    static void tint(DrawContext context, int rgb, float alpha) {
        context.setShaderColor((rgb >> 16 & 0xFF) / 255.0F, (rgb >> 8 & 0xFF) / 255.0F, (rgb & 0xFF) / 255.0F, alpha);
    }
}
