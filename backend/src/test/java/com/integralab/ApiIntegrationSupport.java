package com.integralab;

import com.integralab.users.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=integration-test-secret-with-at-least-thirty-two-bytes")
@AutoConfigureMockMvc
public abstract class ApiIntegrationSupport {
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper json;
    @Autowired protected UserRepository users;
    private final List<UUID> createdUsers = new ArrayList<>();
    protected record Student(UUID id, String authorization, String email) {}

    protected Student student() throws Exception {
        String email = UUID.randomUUID() + "@example.test";
        var result = postJson("/api/auth/register", null, Map.of("name", "Integration Student", "email", email, "password", "TestPassword123!"));
        UUID id = UUID.fromString(result.path("user").path("id").asText());
        createdUsers.add(id);
        return new Student(id, "Bearer " + result.path("token").asText(), email);
    }
    protected JsonNode postJson(String path, String auth, Object body) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (auth != null) request.header("Authorization", auth);
        return json.readTree(mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    protected JsonNode getJson(String path, String auth) throws Exception {
        var request = get(path);
        if (auth != null) request.header("Authorization", auth);
        return json.readTree(mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    @AfterEach void removeAccounts() {
        createdUsers.forEach(users::deleteById);
        createdUsers.clear();
    }
}
