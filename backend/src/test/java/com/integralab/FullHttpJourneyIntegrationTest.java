package com.integralab;

import com.integralab.tracks.*;
import com.integralab.theory.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class FullHttpJourneyIntegrationTest extends ApiIntegrationSupport {
    @Autowired TrackRepository tracks;
    @Autowired LearningModuleRepository modules;
    @Autowired MissionRepository missions;
    @Autowired MissionOptionRepository options;
    @Autowired TheoryLessonRepository lessons;

    @Test void studentCompletesEveryHttpModuleWithPersistedLessonsQuizzesMissionsAndBadges() throws Exception {
        var student = student();
        var track = tracks.findBySlug("fundamentos-apis-http").orElseThrow();
        var catalog = modules.findByTrackIdOrderByOrderIndexAsc(track.getId());
        assertEquals(7, catalog.size());
        int xp = 0;
        int missionCount = 0;
        int lessonCount = 0;
        int totalMissions = catalog.stream().mapToInt(m -> missions.findByModuleIdOrderByOrderIndexAsc(m.getId()).size()).sum();
        for (var module : catalog) {
            var moduleLessons = lessons.findByModuleIdOrderByOrderIndexAsc(module.getId());
            var moduleMissions = missions.findByModuleIdOrderByOrderIndexAsc(module.getId());
            assertFalse(moduleLessons.isEmpty(), module.getSlug());
            assertFalse(moduleMissions.isEmpty(), module.getSlug());
            assertTrue(moduleLessons.stream().allMatch(l -> moduleMissions.stream().anyMatch(m -> m.getId().equals(l.getRelatedMissionId()))));
            for (var lesson : moduleLessons) {
                String path = "/api/theory-progress/lessons/" + lesson.getId();
                postJson(path + "/opened", student.authorization(), Map.of());
                postJson(path + "/complete", student.authorization(), Map.of());
                for (String language : List.of("pt-BR", "en")) {
                    var response = mvc.perform(get("/api/lessons/" + lesson.getId()).header("Accept-Language", language))
                            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
                    var localized = json.readTree(response);
                    assertFalse(localized.path("content").asText().isBlank());
                    var quiz = json.readTree(localized.path("miniQuiz").asText());
                    assertTrue(quiz.isArray() && !quiz.isEmpty());
                    lesson.setLocale(language);
                    var answerKey = json.readTree(lesson.getMiniQuiz());
                    assertEquals(answerKey.size(), quiz.size());
                    List<Integer> answers = new ArrayList<>();
                    for (int i = 0; i < quiz.size(); i++) {
                        assertFalse(quiz.get(i).path("question").asText().isBlank());
                        assertEquals(Set.of("question", "options"), new HashSet<>(quiz.get(i).propertyNames()));
                        assertTrue(answerKey.get(i).path("correctIndex").asInt() < quiz.get(i).path("options").size());
                        answers.add(answerKey.get(i).path("correctIndex").asInt());
                    }
                    assertTrue(postJson(path + "/quiz", student.authorization(), Map.of("answers", answers)).path("quizPassed").asBoolean());
                }
                assertEquals(200, postJson("/api/sandbox/http/request", null, Map.of("method", "GET", "path", "/products", "headers", Map.of())).path("statusCode").asInt());
                postJson(path + "/sandbox-used", student.authorization(), Map.of());
                var persisted = getJson("/api/theory-progress/me/lessons/" + lesson.getId(), student.authorization());
                assertFalse(persisted.path("completedAt").isNull());
                assertFalse(persisted.path("sandboxUsedAt").isNull());
                lessonCount++;
            }
            if (moduleMissions.size() > 1) {
                var locked = moduleMissions.get(1);
                assertEquals("LOCKED", getJson("/api/missions/" + locked.getId() + "/access", student.authorization()).path("accessStatus").asText());
                mvc.perform(post("/api/missions/" + locked.getId() + "/attempts").header("Authorization", student.authorization())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"invalid\"}"))
                        .andExpect(status().isForbidden());
            }
            for (var mission : moduleMissions) {
                String path = "/api/missions/" + mission.getId();
                assertEquals("AVAILABLE", getJson(path + "/access", student.authorization()).path("accessStatus").asText());
                assertFalse(getJson(path, null).has("expectedAnswer"));
                var scenario = getJson(path + "/scenario", student.authorization());
                assertTrue(scenario.path("nodes").size() > 0);
                assertFalse(scenario.path("nodes").get(0).has("scenario"));
                var wrong = postJson(path + "/attempts", student.authorization(), Map.of("answer", "__invalid__"));
                assertFalse(wrong.path("correct").asBoolean());
                assertEquals(0, wrong.path("xpEarned").asInt());
                String answer = mission.getValidationStrategy() == ValidationStrategy.MULTIPLE_CHOICE_OPTION
                        ? options.findByMissionIdOrderByOrderIndexAsc(mission.getId()).stream().filter(MissionOption::isCorrect).findFirst().orElseThrow().getValue()
                        : mission.getValidationStrategy() == ValidationStrategy.JSON_PATH_EQUALS || mission.getValidationStrategy() == ValidationStrategy.HEADER_EQUALS
                            ? mission.getIdealAnswer() : mission.getExpectedAnswer();
                var result = postJson(path + "/attempts", student.authorization(), Map.of("answer", answer));
                assertTrue(result.path("correct").asBoolean(), mission.getSlug());
                xp += mission.getXpReward();
                assertEquals(xp, result.path("userTotalXp").asInt());
                assertEquals(0, postJson(path + "/attempts", student.authorization(), Map.of("answer", answer)).path("xpEarned").asInt());
                assertEquals("COMPLETED", getJson(path + "/access", student.authorization()).path("accessStatus").asText());
                missionCount++;
                boolean trackBadge = false;
                for (var badge : getJson("/api/badges/me", student.authorization())) {
                    trackBadge |= badge.path("conditionType").asText().equals("TRACK_1_COMPLETED");
                }
                assertEquals(missionCount == totalMissions, trackBadge, mission.getSlug());
            }
        }
        var progress = getJson("/api/progress/me", student.authorization());
        assertEquals(100, progress.path("completionPercentage").asInt());
        assertEquals(missionCount, progress.path("completedMissions").asInt());
        assertEquals(xp, getJson("/api/me", student.authorization()).path("totalXp").asInt());
        assertEquals(lessonCount, getJson("/api/theory-progress/me", student.authorization()).size());
        var badges = new HashSet<String>();
        getJson("/api/badges/me", student.authorization()).forEach(badge -> badges.add(badge.path("conditionType").asText()));
        assertEquals(Set.of("FIRST_MISSION_COMPLETED", "MISSION_400_COMPLETED", "MISSION_401_COMPLETED", "TRACK_1_COMPLETED"), badges);
        assertEquals(0, getJson("/api/theory-progress/me", student().authorization()).size());
    }
}
