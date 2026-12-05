package com.integralab;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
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

	@Autowired
	private JdbcTemplate jdbcTemplate;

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

	@Test
	void introductoryModulesHaveLinkedBilingualPracticeMissions() {
		Integer coveredModules = jdbcTemplate.queryForObject("""
				SELECT COUNT(DISTINCT m.module_id)
				FROM missions m
				JOIN learning_modules lm ON lm.id = m.module_id
				WHERE lm.slug IN ('o-que-e-uma-api', 'request-e-response')
				""", Integer.class);
		org.junit.jupiter.api.Assertions.assertEquals(2, coveredModules);

		Integer linkedLessons = jdbcTemplate.queryForObject("""
				SELECT COUNT(*)
				FROM theory_lessons tl
				JOIN missions m ON m.id = tl.related_mission_id
				WHERE m.slug IN ('identifique-papel-api', 'reconheca-inicio-ciclo-http')
				""", Integer.class);
		org.junit.jupiter.api.Assertions.assertEquals(2, linkedLessons);

		Integer translatedOptions = jdbcTemplate.queryForObject("""
				SELECT COUNT(*) FROM mission_options
				WHERE mission_id IN (
					SELECT id FROM missions
					WHERE slug IN ('identifique-papel-api', 'reconheca-inicio-ciclo-http')
				)
				AND label_en IS NOT NULL
				""", Integer.class);
		org.junit.jupiter.api.Assertions.assertEquals(8, translatedOptions);
	}

}
