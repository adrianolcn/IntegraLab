package com.integralab.missions;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.StringNode;
import org.springframework.stereotype.Component;

import java.util.Iterator;
import java.util.Map;

@Component
public class MissionAnswerValidator {

    private final ObjectMapper objectMapper;

    public MissionAnswerValidator(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Checks a request JSON document against a simple JSONPath expression.
     * Supported paths are $, $.field, $.nested.field and array indexes such as $.items[0].id.
     * The stored rule uses the form "$.body.name=Expected value".
     */
    public boolean matchesJsonPath(String submittedRequest, String expectedRule) {
        return matchesJsonPath(submittedRequest, expectedRule, null);
    }

    public boolean matchesJsonPath(String submittedRequest, String expectedRule, String acceptedRules) {
        try {
            JsonNode request = objectMapper.readTree(submittedRequest);
            for (String candidate : candidates(expectedRule, acceptedRules)) {
                Rule rule = parseRule(candidate);
                if (rule == null || !rule.path().startsWith("$")) {
                    continue;
                }
                JsonNode actual = resolvePath(request, rule.path());
                if (actual != null && actual.equals(parseExpectedValue(rule.expectedValue()))) {
                    return true;
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * Checks a case-insensitive header name in the "headers" object of a request JSON document.
     * The stored rule uses the form "Content-Type=application/json".
     */
    public boolean matchesHeader(String submittedRequest, String expectedRule) {
        return matchesHeader(submittedRequest, expectedRule, null);
    }

    public boolean matchesHeader(String submittedRequest, String expectedRule, String acceptedRules) {

        try {
            JsonNode request = objectMapper.readTree(submittedRequest);
            JsonNode headers = request.path("headers");
            if (!headers.isObject()) {
                return false;
            }

            Iterator<Map.Entry<String, JsonNode>> fields = headers.properties().iterator();
            Map<String, String> submittedHeaders = new java.util.TreeMap<>(String.CASE_INSENSITIVE_ORDER);
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                if (field.getValue().isValueNode()) {
                    submittedHeaders.put(field.getKey(), field.getValue().asText().trim());
                }
            }

            for (String candidate : candidates(expectedRule, acceptedRules)) {
                Rule rule = parseRule(candidate);
                if (rule == null || rule.path().isBlank()) {
                    continue;
                }
                String actual = submittedHeaders.get(rule.path());
                if (actual != null && actual.equals(rule.expectedValue().trim())) {
                    return true;
                }
            }
            return false;
        } catch (Exception ignored) {
            return false;
        }
    }

    private Iterable<String> candidates(String expectedRule, String acceptedRules) {
        java.util.List<String> candidates = new java.util.ArrayList<>();
        if (expectedRule != null) {
            candidates.add(expectedRule);
        }
        if (acceptedRules != null && !acceptedRules.isBlank()) {
            for (String acceptedRule : acceptedRules.split("\\|")) {
                if (!acceptedRule.isBlank()) {
                    candidates.add(acceptedRule.trim());
                }
            }
        }
        return candidates;
    }

    private Rule parseRule(String value) {
        if (value == null) {
            return null;
        }
        int separator = value.indexOf('=');
        if (separator <= 0) {
            return null;
        }
        return new Rule(value.substring(0, separator).trim(), value.substring(separator + 1).trim());
    }

    private JsonNode parseExpectedValue(String value) {
        try {
            return objectMapper.readTree(value);
        } catch (Exception ignored) {
            return StringNode.valueOf(value);
        }
    }

    private JsonNode resolvePath(JsonNode root, String path) {
        if (root == null || path == null || !path.startsWith("$")) {
            return null;
        }
        if (path.equals("$")) {
            return root;
        }

        JsonNode current = root;
        int cursor = 1;
        while (cursor < path.length()) {
            char token = path.charAt(cursor);
            if (token == '.') {
                int fieldStart = ++cursor;
                while (cursor < path.length() && path.charAt(cursor) != '.' && path.charAt(cursor) != '[') {
                    cursor++;
                }
                if (fieldStart == cursor) {
                    return null;
                }
                current = current == null ? null : current.get(path.substring(fieldStart, cursor));
            } else if (token == '[') {
                int close = path.indexOf(']', cursor + 1);
                if (close < 0) {
                    return null;
                }
                String indexValue = path.substring(cursor + 1, close);
                if (indexValue.isEmpty() || !indexValue.chars().allMatch(Character::isDigit)) {
                    return null;
                }
                try {
                    current = current == null ? null : current.get(Integer.parseInt(indexValue));
                } catch (NumberFormatException ignored) {
                    return null;
                }
                cursor = close + 1;
            } else {
                return null;
            }

            if (current == null || current.isMissingNode()) {
                return null;
            }
        }
        return current;
    }

    private record Rule(String path, String expectedValue) {}
}
