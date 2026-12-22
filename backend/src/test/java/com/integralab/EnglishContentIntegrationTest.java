package com.integralab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class EnglishContentIntegrationTest extends ApiIntegrationSupport {
    @Autowired JdbcTemplate jdbc;
    private static final Pattern PORTUGUESE = Pattern.compile(
            "[ãõçâêô]|\\b(não|você|é|do|da|para|com|uma|requisição|servidor|cliente|incorreto|perfeito)\\b",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private JsonNode english(String path, String auth) throws Exception {
        return json.readTree(mvc.perform(get(path).header("Accept-Language", "en").header("Authorization", auth))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8));
    }

    private List<JsonNode> modules(String auth) throws Exception {
        List<JsonNode> modules = new ArrayList<>();
        for (JsonNode track : english("/api/tracks", auth))
            english("/api/tracks/" + track.path("id").asText() + "/modules", auth).forEach(modules::add);
        assertFalse(modules.isEmpty());
        return modules;
    }

    private void assertEnglish(String where, JsonNode node, String... fields) {
        for (String field : fields) {
            String value = node.path(field).asText("");
            assertFalse(PORTUGUESE.matcher(value).find(), where + "." + field + ": " + value);
        }
    }

    @Test void everyMissionIsAvailableInEnglish() throws Exception {
        Student student = student();
        String auth = student.authorization();
        // Finishing everything first makes the missions that depend on a previous one readable.
        jdbc.update("insert into progress(user_id, mission_id, completed) select ?, id, true from missions", student.id());
        List<JsonNode> missions = new ArrayList<>();
        for (JsonNode module : modules(auth))
            english("/api/modules/" + module.path("id").asText() + "/missions", auth).forEach(missions::add);
        assertFalse(missions.isEmpty());
        for (JsonNode mission : missions) {
            String slug = mission.path("slug").asText();
            String base = "/api/missions/" + mission.path("id").asText();
            assertEnglish(slug, mission, "title", "objective");
            for (JsonNode step : english(base + "/guided-steps", auth))
                assertEnglish(slug + " step", step, "title", "content", "example", "commonMistake", "checkpointQuestion");
            JsonNode scenario = english(base + "/scenario", auth);
            assertEnglish(slug + " scenario", scenario, "title", "description", "explanation");
            for (JsonNode node : scenario.path("nodes")) assertEnglish(slug + " node", node, "label", "description");
            for (JsonNode step : scenario.path("steps")) assertEnglish(slug + " flow", step, "logMessage");
            for (JsonNode option : english(base + "/options", auth)) assertEnglish(slug + " option", option, "label");
        }
    }

    @Test void englishLessonsUseEnglishTermsAndRealLineBreaks() throws Exception {
        String auth = student().authorization();
        for (JsonNode module : modules(auth)) {
            assertEnglish("module", module, "title");
            for (JsonNode lesson : english("/api/modules/" + module.path("id").asText() + "/lessons", auth)) {
                String title = lesson.path("title").asText();
                assertFalse(lesson.path("requestExample").asText().contains("\\n"), title);
                assertFalse(lesson.path("responseExample").asText().contains("\\n"), title);
                Set<String> terms = new HashSet<>();
                for (JsonNode item : json.readTree(lesson.path("glossary").asText())) {
                    assertEnglish(title + " glossary", item, "term");
                    assertTrue(terms.add(item.path("term").asText().toLowerCase(Locale.ROOT)), title + " repeats " + item.path("term"));
                }
                var used = Pattern.compile("\\{\\{([^}]+)}}").matcher(lesson.path("content").asText());
                while (used.find()) assertFalse(PORTUGUESE.matcher(used.group(1)).find(), title + ": " + used.group(1));
            }
        }
    }

    @Test void missionFeedbackAndSandboxFollowTheRequestLanguage() throws Exception {
        String auth = student().authorization();
        String id = english("/api/missions/slug/identifique-papel-api", auth).path("id").asText();
        JsonNode result = json.readTree(mvc.perform(post("/api/missions/" + id + "/attempts").header("Accept-Language", "en")
                        .header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content("{\"answer\":\"api_service\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertTrue(result.path("correct").asBoolean());
        assertEnglish("attempt", result, "feedback");
        assertEquals("API service", result.path("idealAnswer").asText());
        String sandbox = mvc.perform(post("/api/sandbox/http/request").header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"method\":\"GET\",\"path\":\"/secure\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(sandbox.contains("Missing Authorization header."), sandbox);
    }
}
