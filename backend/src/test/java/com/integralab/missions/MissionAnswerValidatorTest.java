package com.integralab.missions;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MissionAnswerValidatorTest {

    private final MissionAnswerValidator validator = new MissionAnswerValidator(new ObjectMapper());

    @Test
    void matchesNestedJsonPathAndArrayIndex() {
        String answer = """
                {"method":"POST","body":{"items":[{"name":"IntegraLab"}]}}
                """;

        assertTrue(validator.matchesJsonPath(answer, "$.body.items[0].name=IntegraLab"));
        assertFalse(validator.matchesJsonPath(answer, "$.body.items[1].name=IntegraLab"));
        assertTrue(validator.matchesJsonPath(answer, "$.body.name=Produto Demo", "$.body.items[0].name=IntegraLab|$.body.name=Demo Product"));
    }

    @Test
    void rejectsMalformedJsonAndUnsupportedPathSyntax() {
        assertFalse(validator.matchesJsonPath("{invalid", "$.body.name=Product"));
        assertFalse(validator.matchesJsonPath("{}", "$.body[*].name=Product"));
        assertFalse(validator.matchesJsonPath("{}", "$.body.name"));
    }

    @Test
    void matchesHeaderNamesWithoutCaseSensitivity() {
        String answer = """
                {"headers":{"content-type":" application/json "}}
                """;

        assertTrue(validator.matchesHeader(answer, "Content-Type=application/json"));
        assertFalse(validator.matchesHeader(answer, "Accept=application/json"));
        assertFalse(validator.matchesHeader(answer, "Content-Type=text/plain"));
    }

    @Test
    void rejectsMalformedHeaderAnswers() {
        assertFalse(validator.matchesHeader("{invalid", "Content-Type=application/json"));
        assertFalse(validator.matchesHeader("{\"headers\":[]}", "Content-Type=application/json"));
        assertFalse(validator.matchesHeader("{\"headers\":{}}", "=application/json"));
    }
}
