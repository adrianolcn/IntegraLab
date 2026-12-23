package com.integralab;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AnswerDeliveryIntegrationTest extends ApiIntegrationSupport {
    private static final String LESSON = "/api/lessons/44444444-4444-4444-4444-000000000001";
    private static final String MISSION = "/api/missions/33333333-3333-3333-3333-000000000009";

    @Test void quizExplanationsArriveWithTheAnswerCheck() throws Exception {
        var quiz = json.readTree(getJson(LESSON, null).path("miniQuiz").asText());
        assertFalse(quiz.isEmpty());
        for (var question : quiz) {
            assertEquals(Set.of("question", "options"), new HashSet<>(question.propertyNames()));
        }

        var first = postJson(LESSON + "/quiz/0/check", null, Map.of("answer", 0));
        int correct = first.path("correctIndex").asInt();
        assertEquals(correct == 0, first.path("correct").asBoolean());
        assertFalse(first.path("explanation").asText().isBlank());
        assertTrue(postJson(LESSON + "/quiz/0/check", null, Map.of("answer", correct)).path("correct").asBoolean());

        mvc.perform(post(LESSON + "/quiz/0/check").header("Accept-Language", "en")
                .contentType(MediaType.APPLICATION_JSON).content("{\"answer\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.explanation").value(org.hamcrest.Matchers.not(first.path("explanation").asText())));
    }

    @Test void quizCheckRejectsInvalidQuestionsAndOptions() throws Exception {
        for (String body : new String[]{"{}", "{\"answer\":-1}", "{\"answer\":99}"}) {
            mvc.perform(post(LESSON + "/quiz/0/check").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        for (String index : new String[]{"99", "-1"}) {
            mvc.perform(post(LESSON + "/quiz/" + index + "/check").contentType(MediaType.APPLICATION_JSON).content("{\"answer\":0}"))
                    .andExpect(status().isNotFound());
        }
    }

    @Test void missionExplanationsArriveWithTheFeedback() throws Exception {
        String auth = student().authorization();
        var options = getJson(MISSION + "/options", auth);
        assertFalse(options.isEmpty());
        for (var option : options) {
            assertEquals(Set.of("id", "label", "value", "orderIndex"), new HashSet<>(option.propertyNames()));
        }

        var wrong = postJson(MISSION + "/attempts", auth, Map.of("answer", "database"));
        assertFalse(wrong.path("correct").asBoolean());
        assertTrue(wrong.path("feedback").asText().startsWith("O banco guarda os dados"));
        assertTrue(wrong.path("idealAnswer").isNull());

        var right = postJson(MISSION + "/attempts", auth, Map.of("answer", "api_service"));
        assertTrue(right.path("correct").asBoolean());
        assertFalse(right.path("idealAnswer").asText().isBlank());
    }

    @Test void checkpointExplanationsArriveWithTheFeedback() throws Exception {
        String auth = student().authorization();
        var step = getJson(MISSION + "/guided-steps", auth).get(0);
        assertFalse(step.path("checkpointQuestion").asText().isBlank());
        for (String field : new String[]{"checkpointAnswer", "explanation", "explanationEn"}) {
            assertFalse(step.has(field), field);
        }

        String check = MISSION + "/guided-steps/" + step.path("id").asText() + "/check";
        var wrong = postJson(check, auth, Map.of("answer", "banco"));
        assertFalse(wrong.path("correct").asBoolean());
        assertTrue(wrong.path("feedback").asText().contains("A API é a interface de comunicação"));
        assertTrue(wrong.path("idealAnswer").isNull());
        assertTrue(postJson(check, auth, Map.of("answer", "api")).path("correct").asBoolean());
    }
}
