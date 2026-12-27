package com.wizardingcraft.client.screen;

import com.wizardingcraft.WizardingCraft;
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
import net.minecraft.util.math.MathHelper;

import java.util.List;

/**
 * A sheet of parchment with strips to choose from, on as many pages as it takes.
 *
 * @param <T> what can be chosen
 */
abstract class ParchmentListScreen<T> extends Screen {
    private static final Identifier PANEL = WizardingCraft.id("panel");
    private static final Identifier DIVIDER = WizardingCraft.id("divider");
    private static final Identifier IDLE = WizardingCraft.id("button_idle");
    private static final Identifier HOVER = WizardingCraft.id("button_hover");
    private static final Identifier OFF = WizardingCraft.id("button_off");
    private static final int WIDTH = 312;
    private static final int HEIGHT = 214;
    private static final int STRIP_WIDTH = 132;
    private static final int STRIP_HEIGHT = 24;
    private static final int GAP = 4;
    private static final int ROWS = 5;
    private static final int PER_PAGE = ROWS * 2;
    private static final int FIRST_ROW = 50;
    protected static final int INK = 0x4A2F16;
    protected static final int PALE_INK = 0x8A6A45;
    private static final int MOON_INK = 0x2F5FB0;

    private int page;

    ParchmentListScreen(Text title) {
        super(title);
    }

    /** Everything there is, in the order in which it is to be read. */
    protected abstract List<T> entries();

    protected abstract Text label(T entry);

    /** The small print below a label. */
    protected abstract Text note(T entry);

    protected abstract boolean canChoose(T entry);

    protected abstract void choose(T entry);

    /** Shown on both sides of the title. */
    protected abstract ItemStack ornament();

    /** Shown in the middle if there is nothing to choose from. */
    protected abstract Text emptyText();

    protected boolean isEmpty() {
        return entries().isEmpty();
    }

    private int pages() {
        return Math.max(1, MathHelper.ceilDiv(entries().size(), PER_PAGE));
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    @Override
    protected void init() {
        List<T> entries = entries();
        page = Math.min(page, pages() - 1);
        int left = width / 2 - STRIP_WIDTH - GAP / 2;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < entries.size(); i++) {
            T entry = entries.get(page * PER_PAGE + i);
            Strip strip = new Strip(left + i / ROWS * (STRIP_WIDTH + GAP), top() + FIRST_ROW + i % ROWS * (STRIP_HEIGHT + GAP), entry);
            strip.active = canChoose(entry);
            addDrawableChild(strip);
        }
        if (pages() > 1) {
            addDrawableChild(new PageButton(width / 2 - 60, -1));
            addDrawableChild(new PageButton(width / 2 + 40, 1));
        }
    }

    protected void play(SoundEvent sound, float volume, float pitch) {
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
            context.drawItem(ornament(), middle + side * (titleWidth / 2 + 14) - 8, top() + 12);
        }
        context.drawGuiTexture(DIVIDER, middle - 80, top() + 34, 161, 7);
        if (isEmpty()) {
            Text nothing = emptyText();
            context.drawText(textRenderer, nothing, middle - textRenderer.getWidth(nothing) / 2, top() + 100, PALE_INK, false);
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

    /** One thing to choose. */
    private final class Strip extends PressableWidget {
        private final T entry;
        private final Text note;

        private Strip(int x, int y, T entry) {
            super(x, y, STRIP_WIDTH, STRIP_HEIGHT, label(entry));
            this.entry = entry;
            this.note = note(entry);
        }

        @Override
        public void onPress() {
            choose(entry);
            close();
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float tickDelta) {
            context.drawGuiTexture(!active ? OFF : isSelected() ? HOVER : IDLE, getX(), getY(), getWidth(), getHeight());
            context.drawText(textRenderer, getMessage(), getX() + 8, getY() + 4, INK, false);
            context.getMatrices().push();
            context.getMatrices().translate(getX() + 8.0F, getY() + 14.5F, 0.0F);
            context.getMatrices().scale(0.7F, 0.7F, 1.0F);
            context.drawText(textRenderer, note, 0, 0, isSelected() ? MOON_INK : PALE_INK, false);
            context.getMatrices().pop();
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }

    /** Turns the page, when there is more than fits on one. */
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
            context.drawGuiTexture(isSelected() ? HOVER : IDLE, getX(), getY(), getWidth(), getHeight());
            context.drawText(textRenderer, getMessage(), getX() + 8, getY() + 5, INK, false);
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
