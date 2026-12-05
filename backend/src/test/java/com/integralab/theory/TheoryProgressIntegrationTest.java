package com.integralab.theory;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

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
                        .contentType(MediaType.APPLICATION_JSON).content("{\"score\":3,\"total\":3}"))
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
                .andExpect(jsonPath("$.quizScore").value(3))
                .andExpect(jsonPath("$.sandboxUsedAt").value(firstSandboxUsedAt));

        mockMvc.perform(get("/api/theory-progress/me").header("Authorization", authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(get("/api/theory-progress/me").header("Authorization", "Bearer " + registerStudent()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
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
