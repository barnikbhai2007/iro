package com.wizardingcraft.client.screen;

import com.wizardingcraft.WizardingCraft;
import com.wizardingcraft.client.state.ClientWizardState;
import com.wizardingcraft.house.House;
import com.wizardingcraft.network.payload.SortingChoicePayload;
import com.wizardingcraft.registry.ModBlocks;
import com.wizardingcraft.sorting.SortingQuiz;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.List;

/** The five questions of the Kindling Lantern, on parchment, with one flame for each answer that has been given. */
public final class KindlingScreen extends Screen {
    private static final Identifier PANEL = WizardingCraft.id("panel");
    private static final Identifier DIVIDER = WizardingCraft.id("divider");
    private static final Identifier FLAME = WizardingCraft.id("kindling/flame");
    private static final Identifier WICK = WizardingCraft.id("kindling/wick");
    private static final int WIDTH = 252;
    private static final int HEIGHT = 212;
    private static final int ANSWER_WIDTH = 212;
    private static final int ANSWER_HEIGHT = 20;
    private static final int ANSWER_GAP = 23;
    private static final int FIRST_ANSWER = 104;
    private static final int INK = 0x4A2F16;
    private static final int PALE_INK = 0x8A6A45;
    private static final float LANTERN = 2.6F;
    /** How long a new question takes to appear. */
    private static final float FADE_TICKS = 6.0F;

    private final List<Integer> answers = new ArrayList<>();
    private int shownFor;

    public KindlingScreen() {
        super(Text.translatable("kindling.wizardingcraft.title"));
    }

    @Override
    protected void init() {
        for (int answer = 0; answer < SortingQuiz.ANSWER_COUNT; answer++) {
            addDrawableChild(new AnswerButton((width - ANSWER_WIDTH) / 2, top() + FIRST_ANSWER + answer * ANSWER_GAP, answer));
        }
    }

    private int top() {
        return (height - HEIGHT) / 2;
    }

    private int question() {
        return Math.min(answers.size(), SortingQuiz.QUESTION_COUNT - 1);
    }

    private void choose(int answer) {
        if (answers.size() >= SortingQuiz.QUESTION_COUNT) {
            return;
        }
        answers.add(answer);
        shownFor = 0;
        float pitch = 0.8F + 0.12F * answers.size();
        play(SoundEvents.ITEM_FLINTANDSTEEL_USE, 0.7F, pitch);
        play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, pitch);
        if (answers.size() == SortingQuiz.QUESTION_COUNT) {
            ClientPlayNetworking.send(new SortingChoicePayload(List.copyOf(answers)));
            close();
        } else {
            clearAndInit();
        }
    }

    private static void play(SoundEvent sound, float volume, float pitch) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(sound, pitch, volume));
    }

    @Override
    public void tick() {
        shownFor++;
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
        int top = top();
        float time = (client != null && client.world != null ? client.world.getTime() % 24_000L : 0L) + tickDelta;

        // The lantern swings a little above the sheet.
        context.getMatrices().push();
        context.getMatrices().translate(middle, top - 6.0F + MathHelper.sin(time * 0.07F) * 1.5F, 0.0F);
        context.getMatrices().scale(LANTERN, LANTERN, 1.0F);
        context.drawItem(new ItemStack(ModBlocks.KINDLING_LANTERN), -8, -8);
        context.getMatrices().pop();

        for (int i = 0; i < SortingQuiz.QUESTION_COUNT; i++) {
            boolean lit = i < answers.size();
            int hop = lit ? Math.round(MathHelper.sin(time * 0.25F + i * 1.3F)) : 0;
            context.drawGuiTexture(lit ? FLAME : WICK, middle - 46 + i * 19, top + 25 + hop, 16, 16);
        }
        context.drawGuiTexture(DIVIDER, middle - 80, top + 46, 161, 7);

        House house = ClientWizardState.house().orElse(null);
        Text caption = house != null && answers.isEmpty()
                ? Text.translatable("kindling.wizardingcraft.has_house", house.shortName())
                : Text.translatable("kindling.wizardingcraft.progress", question() + 1, SortingQuiz.QUESTION_COUNT);
        center(context, caption.asOrderedText(), middle, top + 57, PALE_INK, 1.0F);

        float shown = MathHelper.clamp((shownFor + tickDelta) / FADE_TICKS, 0.06F, 1.0F);
        List<OrderedText> lines = textRenderer.wrapLines(SortingQuiz.questionText(question()), ANSWER_WIDTH);
        int y = top + 84 - lines.size() * 5;
        for (OrderedText line : lines) {
            center(context, line, middle, y, INK, shown);
            y += 11;
        }
    }

    private void center(DrawContext context, OrderedText line, int middle, int y, int rgb, float alpha) {
        context.drawText(textRenderer, line, middle - textRenderer.getWidth(line) / 2, y, Math.round(alpha * 255.0F) << 24 | rgb, false);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    /** One answer on a strip of parchment. */
    private final class AnswerButton extends PressableWidget {
        private static final Identifier IDLE = WizardingCraft.id("button_idle");
        private static final Identifier HOVER = WizardingCraft.id("button_hover");

        private final int answer;

        private AnswerButton(int x, int y, int answer) {
            super(x, y, ANSWER_WIDTH, ANSWER_HEIGHT, SortingQuiz.answerText(question(), answer));
            this.answer = answer;
        }

        @Override
        public void onPress() {
            choose(answer);
        }

        @Override
        protected void renderWidget(DrawContext context, int mouseX, int mouseY, float tickDelta) {
            context.drawGuiTexture(isSelected() ? HOVER : IDLE, getX(), getY(), getWidth(), getHeight());
            context.drawText(textRenderer, getMessage(), getX() + (getWidth() - textRenderer.getWidth(getMessage())) / 2,
                    getY() + (getHeight() - 8) / 2, INK | 0xFF000000, false);
        }

        @Override
        protected void appendClickableNarrations(NarrationMessageBuilder builder) {
            appendDefaultNarrations(builder);
        }
    }
}
