package com.integralab.missions;

import com.integralab.ApiIntegrationSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class MissionConcurrencyIntegrationTest extends ApiIntegrationSupport {
    @Autowired JdbcTemplate jdbc;
    private static final String API_MISSION = "33333333-3333-3333-3333-000000000009";
    private static final String CYCLE_MISSION = "33333333-3333-3333-3333-000000000010";

    @Test void simultaneousRetriesAwardOneRewardAndOneBadge() throws Exception {
        var student = student();
        runTogether(student, List.of(API_MISSION, API_MISSION, API_MISSION, API_MISSION));
        assertEquals(60, getJson("/api/me", student.authorization()).path("totalXp").asInt());
        assertEquals(1, count("xp_events", student.id()));
        assertEquals(1, count("progress", student.id()));
        assertEquals(4, count("attempts", student.id()));
        assertEquals(1, count("user_badges", student.id()));
        assertEquals(4, jdbc.queryForObject("select attempts_count from progress where user_id = ?", Integer.class, student.id()));
    }
    @Test void simultaneousDifferentMissionsPreserveBothRewards() throws Exception {
        var student = student();
        runTogether(student, List.of(API_MISSION, CYCLE_MISSION));
        assertEquals(120, getJson("/api/me", student.authorization()).path("totalXp").asInt());
        assertEquals(2, count("xp_events", student.id()));
        assertEquals(2, count("progress", student.id()));
        assertEquals(1, count("user_badges", student.id()));
    }
    @Test void simultaneousCorrectionsOfAnExistingFailedAttemptAwardOneReward() throws Exception {
        var student = student();
        assertFalse(postJson("/api/missions/" + API_MISSION + "/attempts", student.authorization(), Map.of("answer", "wrong")).path("correct").asBoolean());
        runTogether(student, List.of(API_MISSION, API_MISSION, API_MISSION, API_MISSION));
        assertEquals(60, getJson("/api/me", student.authorization()).path("totalXp").asInt());
        assertEquals(1, count("xp_events", student.id()));
        assertEquals(5, jdbc.queryForObject("select attempts_count from progress where user_id = ?", Integer.class, student.id()));
    }
    private int count(String table, UUID userId) {
        return jdbc.queryForObject("select count(*) from " + table + " where user_id = ?", Integer.class, userId);
    }
    private void runTogether(Student student, List<String> missions) throws Exception {
        var executor = Executors.newFixedThreadPool(missions.size());
        var ready = new CountDownLatch(missions.size());
        var start = new CountDownLatch(1);
        try {
            List<Future<?>> futures = new ArrayList<>();
            for (String mission : missions) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout");
                    var result = postJson("/api/missions/" + mission + "/attempts", student.authorization(),
                            Map.of("answer", mission.equals(API_MISSION) ? "api_service" : "request"));
                    assertTrue(result.path("correct").asBoolean());
                    return null;
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            for (var future : futures) future.get(30, TimeUnit.SECONDS);
        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
        }
    }
}
