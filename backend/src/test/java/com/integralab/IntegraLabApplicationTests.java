package com.integralab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "jwt.secret=integration-test-secret-with-at-least-thirty-two-bytes")
@AutoConfigureMockMvc
class IntegraLabApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void contextLoads() {
	}

	@Test
	void sandboxAcceptsAnonymousSimulationRequests() throws Exception {
		mockMvc.perform(post("/api/sandbox/http/request")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"method":"GET","path":"/products","headers":{},"body":null}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200))
				.andExpect(jsonPath("$.matchedRule").value("GET_PRODUCTS"));
	}

	@Test
	void publicMissionDoesNotExposeExpectedAnswersOrFeedback() throws Exception {
		mockMvc.perform(get("/api/missions/slug/primeira-requisicao-get"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.validationStrategy").value("MULTIPLE_CHOICE_OPTION"))
				.andExpect(jsonPath("$.expectedAnswer").doesNotExist())
				.andExpect(jsonPath("$.acceptedAnswers").doesNotExist())
				.andExpect(jsonPath("$.idealAnswer").doesNotExist())
				.andExpect(jsonPath("$.successFeedback").doesNotExist())
				.andExpect(jsonPath("$.errorFeedback").doesNotExist());
	}

	@Test
	void structuredValidatorMissionsAreSeededWithoutLeakingTheirRules() throws Exception {
		mockMvc.perform(get("/api/missions/slug/validar-json-path-requisicao"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.validationStrategy").value("JSON_PATH_EQUALS"))
				.andExpect(jsonPath("$.expectedAnswer").doesNotExist())
				.andExpect(jsonPath("$.idealAnswer").doesNotExist());
	}

}
