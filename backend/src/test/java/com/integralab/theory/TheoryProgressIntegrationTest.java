package com.integralab.theory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import com.integralab.users.UserRepository;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=integration-test-secret-with-at-least-thirty-two-bytes")
@AutoConfigureMockMvc
@Transactional
class TheoryProgressIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TheoryLessonRepository lessonRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void concurrentFirstWritesPreserveAllProgressWithoutDuplicateRows() throws Exception {
        String authorization = "Bearer " + registerStudent();
        String me = mockMvc.perform(get("/api/me").header("Authorization", authorization))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        UUID userId = UUID.fromString(objectMapper.readTree(me).get("id").asText());
        String lessonId = lessonRepository.findAll().get(0).getId().toString();
        String path = "/api/theory-progress/lessons/" + lessonId;
        var executor = Executors.newFixedThreadPool(4);
        var ready = new CountDownLatch(4);
        var start = new CountDownLatch(1);
        try {
            List<Future<?>> requests = new ArrayList<>();
            for (String action : List.of("opened", "complete", "quiz", "sandbox-used")) {
                requests.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("Start timed out");
                    mockMvc.perform(post(path + "/" + action).header("Authorization", authorization)
                                    .contentType(MediaType.APPLICATION_JSON).content(quizAnswers(lessonId)))
                            .andExpect(status().isOk());
                    return null;
                }));
            }
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            for (Future<?> request : requests) request.get(30, TimeUnit.SECONDS);

            mockMvc.perform(get("/api/theory-progress/me").header("Authorization", authorization))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].openedAt").isNotEmpty())
                    .andExpect(jsonPath("$[0].completedAt").isNotEmpty())
                    .andExpect(jsonPath("$[0].quizPassed").value(true))
                    .andExpect(jsonPath("$[0].sandboxUsedAt").isNotEmpty());
        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(5, TimeUnit.SECONDS);
            userRepository.deleteById(userId);
        }
    }

    @Test
    void registeredStudentCanPersistAllTheoryProgressWithEmailBasedToken() throws Exception {
        String token = registerStudent();
        String lessonId = lessonRepository.findAll().get(0).getId().toString();
        String authorization = "Bearer " + token;
        String lessonPath = "/api/theory-progress/lessons/" + lessonId;

        mockMvc.perform(get("/api/theory-progress/me").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(post(lessonPath + "/opened").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openedAt").isNotEmpty());

        mockMvc.perform(post(lessonPath + "/complete").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completedAt").isNotEmpty());

        mockMvc.perform(post(lessonPath + "/quiz").header("Authorization", authorization)
                        .contentType(MediaType.APPLICATION_JSON).content(quizAnswers(lessonId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quizPassed").value(true));

        String firstSandboxResult = mockMvc.perform(post(lessonPath + "/sandbox-used")
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sandboxUsedAt").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String firstSandboxUsedAt = objectMapper.readTree(firstSandboxResult).get("sandboxUsedAt").asText();

        mockMvc.perform(post(lessonPath + "/sandbox-used").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sandboxUsedAt").value(firstSandboxUsedAt));

        mockMvc.perform(get("/api/theory-progress/me/lessons/" + lessonId)
                        .header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lessonId").value(lessonId))
                .andExpect(jsonPath("$.completedAt").isNotEmpty())
                .andExpect(jsonPath("$.quizScore").value(objectMapper.readTree(quizAnswers(lessonId)).get("answers").size()))
                .andExpect(jsonPath("$.sandboxUsedAt").value(firstSandboxUsedAt));

        mockMvc.perform(get("/api/theory-progress/me").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/theory-progress/me").header("Authorization", "Bearer " + registerStudent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void invalidQuizPayloadsReturnBadRequestWithoutPersistingProgress() throws Exception {
        String authorization = "Bearer " + registerStudent();
        String lessonId = lessonRepository.findAll().get(0).getId().toString();
        for (String payload : List.of("{}", "{\"score\":999,\"total\":1}", "{\"answers\":[]}",
                "{\"answers\":[null]}", "{\"answers\":[-1]}", "{\"answers\":[999]}", "{")) {
            mockMvc.perform(post("/api/theory-progress/lessons/" + lessonId + "/quiz")
                            .header("Authorization", authorization).contentType(MediaType.APPLICATION_JSON).content(payload))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").isNotEmpty());
        }
        mockMvc.perform(get("/api/theory-progress/me").header("Authorization", authorization))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    private String quizAnswers(String lessonId) {
        var quiz = objectMapper.readTree(lessonRepository.findById(UUID.fromString(lessonId)).orElseThrow().getMiniQuiz());
        List<Integer> answers = new ArrayList<>();
        quiz.forEach(q -> answers.add(q.get("correctIndex").asInt()));
        return objectMapper.writeValueAsString(java.util.Map.of("answers", answers));
    }

    private String registerStudent() throws Exception {
        String response = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Progress test","email":"%s@example.test","password":"TestPassword123!"}
                                """.formatted(UUID.randomUUID())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("token").asText();
    }
}
