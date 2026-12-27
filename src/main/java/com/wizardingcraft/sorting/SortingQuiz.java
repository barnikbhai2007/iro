package com.wizardingcraft.sorting;

import com.wizardingcraft.order.MagicOrder;
import net.minecraft.text.Text;

import java.util.List;
import java.util.Optional;

import static com.wizardingcraft.order.MagicOrder.BRIAR;
import static com.wizardingcraft.order.MagicOrder.COMET;
import static com.wizardingcraft.order.MagicOrder.KILN;
import static com.wizardingcraft.order.MagicOrder.TIDE;

/**
 * The Kindling Lantern's five questions. Each answer speaks mostly for one Order and a little for
 * another, so mixed answers still lean somewhere. The wording is in the language file.
 */
public final class SortingQuiz {
    public static final int QUESTION_COUNT = 5;
    public static final int ANSWER_COUNT = 4;

    private static final int MAIN_WEIGHT = 3;
    private static final int LEANING_WEIGHT = 1;

    private record Answer(MagicOrder main, MagicOrder leaning) {
    }

    private static final List<List<Answer>> QUESTIONS = List.of(
            List.of(new Answer(KILN, TIDE), new Answer(BRIAR, COMET), new Answer(COMET, KILN), new Answer(TIDE, BRIAR)),
            List.of(new Answer(COMET, BRIAR), new Answer(KILN, COMET), new Answer(TIDE, KILN), new Answer(BRIAR, TIDE)),
            List.of(new Answer(TIDE, COMET), new Answer(COMET, TIDE), new Answer(BRIAR, KILN), new Answer(KILN, BRIAR)),
            List.of(new Answer(BRIAR, COMET), new Answer(TIDE, KILN), new Answer(KILN, TIDE), new Answer(COMET, BRIAR)),
            List.of(new Answer(KILN, COMET), new Answer(COMET, KILN), new Answer(TIDE, BRIAR), new Answer(BRIAR, TIDE)));

    private SortingQuiz() {
    }

    /**
     * Finds the Order that fits a full set of answers, or empty if the answers are not usable. When
     * Orders tie, the one the player chose most recently wins.
     */
    public static Optional<MagicOrder> evaluate(List<Integer> answers) {
        if (answers.size() != QUESTION_COUNT) {
            return Optional.empty();
        }

        int[] scores = new int[MagicOrder.values().length];
        int[] lastChosen = new int[scores.length];
        for (int question = 0; question < QUESTION_COUNT; question++) {
            int choice = answers.get(question);
            if (choice < 0 || choice >= ANSWER_COUNT) {
                return Optional.empty();
            }
            Answer answer = QUESTIONS.get(question).get(choice);
            scores[answer.main().ordinal()] += MAIN_WEIGHT;
            scores[answer.leaning().ordinal()] += LEANING_WEIGHT;
            lastChosen[answer.main().ordinal()] = question + 1;
        }

        MagicOrder best = KILN;
        for (MagicOrder order : MagicOrder.values()) {
            int lead = scores[order.ordinal()] - scores[best.ordinal()];
            if (lead > 0 || lead == 0 && lastChosen[order.ordinal()] > lastChosen[best.ordinal()]) {
                best = order;
            }
        }
        return Optional.of(best);
    }

    public static Text questionText(int question) {
        return Text.translatable("kindling.wizardingcraft.question." + (question + 1));
    }

    public static Text answerText(int question, int answer) {
        return Text.translatable("kindling.wizardingcraft.question." + (question + 1) + ".answer." + (answer + 1));
    }
}
