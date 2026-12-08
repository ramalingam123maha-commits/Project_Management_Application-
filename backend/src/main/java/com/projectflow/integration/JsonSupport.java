package com.projectflow.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.Optional;

final class JsonSupport {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonSupport() {
    }

    static Optional<JsonNode> read(byte[] body) {
        try {
            JsonNode node = MAPPER.readTree(body);
            return node == null || !node.isObject() ? Optional.empty() : Optional.of(node);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    static String text(JsonNode node, String... path) {
        JsonNode cur = node;
        for (String p : path) {
            cur = cur == null ? null : cur.get(p);
        }
        return cur == null || cur.isNull() ? "" : cur.asText("");
    }

    static String clip(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
