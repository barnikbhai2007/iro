package com.wizardingcraft.client.screen;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.network.payload.OpenTravelChartPayload;
import com.wizardingcraft.network.payload.OpenTravelChartPayload.Stop;
import com.wizardingcraft.network.payload.TidewellTravelPayload;
import com.wizardingcraft.registry.ModItems;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

import java.util.Comparator;
import java.util.List;

/** The parchment that floats up out of a lit tidewell, with all the wells one can go to. */
public final class TravelChartScreen extends Screen {
    private static final Identifier PANEL = WizardingCraft.id("panel");
    private static final Identifier DIVIDER = WizardingCraft.id("divider");
    private static final int WIDTH = 312;
    private static final int HEIGHT = 214;
    private static final int STOP_WIDTH = 132;
    private static final int STOP_HEIGHT = 24;
    private static final int GAP = 4;
    private static final int ROWS = 5;
    private static final int PER_PAGE = ROWS * 2;
    private static final int FIRST_ROW = 50;
    private static final int INK = 0x4A2F16;
    private static final int PALE_INK = 0x8A6A45;
    private static final int MOON_INK = 0x2F5FB0;
    private static final String[] WINDS = {"s", "sw", "w", "nw", "n", "ne", "e", "se"};

    private final OpenTravelChartPayload chart;
    private int page;

    public TravelChartScreen(OpenTravelChartPayload chart) {
        super(Text.translatable("travel.wizardingcraft.title"));
        this.chart = chart;
    }

    private int pages() {
        return Math.max(1, MathHelper.ceilDiv(chart.stops().size(), PER_PAGE));
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        List<Stop> stops = nearestFirst();
        int left = width / 2 - STOP_WIDTH - GAP / 2;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < stops.size(); i++) {
            Stop stop = stops.get(page * PER_PAGE + i);
            StopButton button = new StopButton(left + i / ROWS * (STOP_WIDTH + GAP), top() + FIRST_ROW + i % ROWS * (STOP_HEIGHT + GAP), stop);
            button.active = !stop.id().equals(chart.here());
            addDrawableChild(button);
        }
        if (pages() > 1) {
            addDrawableChild(new PageButton(width / 2 - 60, -1));
            addDrawableChild(new PageButton(width / 2 + 40, 1));
        }
    }

    /** Those in this world by their distance, then all others. */
    private List<Stop> nearestFirst() {
        if (client == null || client.player == null) {
            return chart.stops();
        }
        BlockPos here = client.player.getBlockPos();
        return chart.stops().stream().sorted(Comparator.comparingDouble(stop -> isInThisWorld(stop) ? stop.pool().getSquaredDistance(here) : Double.MAX_VALUE)).toList();
    }

    private boolean isInThisWorld(Stop stop) {
        return client != null && client.world != null && client.world.getRegistryKey().getValue().equals(stop.world());
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        if (client != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
        }
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float tickDelta) {
        super.renderBackground(context, mouseX, mouseY, tickDelta);
        context.drawGuiTexture(PANEL, (width - WIDTH) / 2, top(), WIDTH, HEIGHT);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float tickDelta) {
        super.render(context, mouseX, mouseY, tickDelta);
        int middle = width / 2;
        int titleWidth = textRenderer.getWidth(title);
        context.drawText(textRenderer, title, middle - titleWidth / 2, top() + 17, INK, false);
        for (int side : new int[]{-1, 1}) {
            context.drawItem(new ItemStack(ModItems.MOONSALT), middle + side * (titleWidth / 2 + 14) - 8, top() + 12);
        }
        context.drawGuiTexture(DIVIDER, middle - 80, top() + 34, 161, 7);
        if (chart.stops().size() < 2) {
            Text alone = Text.translatable("travel.wizardingcraft.alone");
            context.drawText(textRenderer, alone, middle - textRenderer.getWidth(alone) / 2, top() + 100, PALE_INK, false);
        }
        if (pages() > 1) {
            Text number = Text.literal(page + 1 + " / " + pages());
            context.drawText(textRenderer, number, middle - textRenderer.getWidth(number) / 2, top() + HEIGHT - 26, PALE_INK, false);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** Where a well lies, seen from here. */
    private Text whereabouts(Stop stop) {
        if (stop.id().equals(chart.here())) {
            return Text.translatable("travel.wizardingcraft.here");
        }
        if (client == null || client.player == null || !isInThisWorld(stop)) {
            return Text.translatableWithFallback("dimension." + stop.world().toTranslationKey(), stop.world().getPath().replace('_', ' '));
        }
        double x = stop.pool().getX() + 0.5 - client.player.getX();
        double z = stop.pool().getZ() + 0.5 - client.player.getZ();
        int wind = Math.floorMod(Math.round((float) Math.toDegrees(Math.atan2(-x, z)) / 45.0F), WINDS.length);
        return Text.translatable("travel.wizardingcraft.away", Math.round((float) Math.hypot(x, z)), Text.translatable("travel.wizardingcraft.wind." + WINDS[wind]));
    }

    /** A strip of parchment with the name of a well. */
    private final class StopButton extends PressableWidget {
        private static final Identifier IDLE = WizardingCraft.id("button_idle");
        private static final Identifier HOVER = WizardingCraft.id("button_hover");
        private static final Identifier OFF = WizardingCraft.id("button_off");

        private final Stop stop;
        private final Text whereabouts;

        private StopButton(int x, int y, Stop stop) {
            super(x, y, STOP_WIDTH, STOP_HEIGHT, stop.displayName());
            this.stop = stop;
            this.whereabouts = whereabouts(stop);
        }

        @Override
        public void onPress() {
            play(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.0F, 1.3F);
            ClientPlayNetworking.send(new TidewellTravelPayload(stop.id()));
            close();
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float tickDelta) {
            context.drawGuiTexture(!active ? OFF : isSelected() ? HOVER : IDLE, getX(), getY(), getWidth(), getHeight());
            context.drawText(textRenderer, getMessage(), getX() + 8, getY() + 4, INK, false);
            context.getMatrices().push();
            context.getMatrices().translate(getX() + 8.0F, getY() + 14.5F, 0.0F);
            context.getMatrices().scale(0.7F, 0.7F, 1.0F);
            context.drawText(textRenderer, whereabouts, 0, 0, isSelected() ? MOON_INK : PALE_INK, false);
            context.getMatrices().pop();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    /** Turns the page, when somebody has found more wells than fit on one. */
    private final class PageButton extends PressableWidget {
        private final int step;

        private PageButton(int x, int step) {
            super(x, top() + HEIGHT - 31, 20, 18, Text.literal(step < 0 ? "<" : ">"));
            this.step = step;
        }

        @Override
        public void onPress() {
            page = Math.floorMod(page + step, pages());
            play(SoundEvents.ITEM_BOOK_PAGE_TURN, 1.0F, 1.1F);
            clearAndInit();
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float tickDelta) {
            context.drawGuiTexture(isSelected() ? StopButton.HOVER : StopButton.IDLE, getX(), getY(), getWidth(), getHeight());
            context.drawText(textRenderer, getMessage(), getX() + 8, getY() + 5, INK, false);
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
