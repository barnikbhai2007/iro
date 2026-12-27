package com.wizardingcraft.sorting;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wizardingcraft.order.MagicOrder;
import net.minecraft.text.TranslatableTextContent;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortingQuizTest {
    @Test
    void everyOrderIsReachedByAnsweringForIt() {
        assertEquals(Optional.of(MagicOrder.KILN), SortingQuiz.evaluate(List.of(0, 1, 3, 2, 0)));
        assertEquals(Optional.of(MagicOrder.BRIAR), SortingQuiz.evaluate(List.of(1, 3, 2, 0, 3)));
        assertEquals(Optional.of(MagicOrder.COMET), SortingQuiz.evaluate(List.of(2, 0, 1, 3, 1)));
        assertEquals(Optional.of(MagicOrder.TIDE), SortingQuiz.evaluate(List.of(3, 2, 0, 1, 2)));
    }

    /** Someone answering at random should have a fair chance at each Order. */
    @Test
    void allAnswerSetsSpreadEvenly() {
        Map<MagicOrder, Integer> tally = new EnumMap<>(MagicOrder.class);
        int total = (int) Math.pow(SortingQuiz.ANSWER_COUNT, SortingQuiz.QUESTION_COUNT);
        for (int code = 0; code < total; code++) {
            Integer[] answers = new Integer[SortingQuiz.QUESTION_COUNT];
            int rest = code;
            for (int question = 0; question < answers.length; question++) {
                answers[question] = rest % SortingQuiz.ANSWER_COUNT;
                rest /= SortingQuiz.ANSWER_COUNT;
            }
            tally.merge(SortingQuiz.evaluate(List.of(answers)).orElseThrow(), 1, Integer::sum);
        }
        for (MagicOrder order : MagicOrder.values()) {
            double share = (double) tally.getOrDefault(order, 0) / total;
            assertEquals(0.25, share, 0.03, order + " is chosen " + Math.round(share * 100) + "% of the time");
        }
    }

    @Test
    void rejectsAnswersNoScreenCouldSend() {
        assertEquals(Optional.empty(), SortingQuiz.evaluate(List.of()));
        assertEquals(Optional.empty(), SortingQuiz.evaluate(List.of(0, 0, 0, 0)));
        assertEquals(Optional.empty(), SortingQuiz.evaluate(List.of(0, 0, 0, 0, 0, 0)));
        assertEquals(Optional.empty(), SortingQuiz.evaluate(List.of(0, 0, 0, 0, 4)));
        assertEquals(Optional.empty(), SortingQuiz.evaluate(List.of(0, 0, -1, 0, 0)));
    }

    @Test
    void everyQuestionAndAnswerHasWording() throws IOException {
        JsonObject language;
        try (InputStream file = getClass().getResourceAsStream("/assets/wizardingcraft/lang/en_us.json")) {
            language = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (int question = 0; question < SortingQuiz.QUESTION_COUNT; question++) {
            assertTrue(language.has(key(SortingQuiz.questionText(question))));
            for (int answer = 0; answer < SortingQuiz.ANSWER_COUNT; answer++) {
                assertTrue(language.has(key(SortingQuiz.answerText(question, answer))));
            }
        }
    }

    private static String key(net.minecraft.text.Text text) {
        return ((TranslatableTextContent) text.getContent()).getKey();
    }
}
