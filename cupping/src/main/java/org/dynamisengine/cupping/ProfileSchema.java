package org.dynamisengine.cupping;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.*;
import java.util.regex.Pattern;

/** Evaluates the keywords used by the two pinned, embedded 2020-12 schemas. */
final class ProfileSchema {
    static final JsonNode REPORT = load("report"), REFERENCE = load("reference");
    private static JsonNode load(String name) {
        try (var in = ProfileSchema.class.getResourceAsStream(name + ".schema.json")) {
            if (in == null) throw new IOException("SCHEMA_MISSING");
            return Wire.JSON.readTree(in);
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }

    static JsonNode read(byte[] bytes, JsonNode schema, int maxTokens) throws IOException {
        try (JsonParser parser = Wire.JSON.createParser(bytes)) {
            int tokens = 0;
            while (parser.nextToken() != null) if (++tokens > maxTokens) throw new IOException("TOKEN_LIMIT");
        }
        JsonNode node = Wire.JSON.readTree(bytes);
        if (node == null || !matches(node,schema)) throw new IOException("SCHEMA_INVALID");
        return node;
    }

    private static final Map<String,Pattern> PATTERNS = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean matches(JsonNode value, JsonNode schema) {
        if (schema.has("const") && !schema.get("const").equals(value)) return false;
        if (schema.has("enum")) {
            for (JsonNode candidate : schema.get("enum")) if (candidate.equals(value)) return true;
            return false;
        }
        if (schema.has("anyOf")) {
            for (JsonNode option : schema.get("anyOf")) if (matches(value,option)) return true;
            return false;
        }
        return switch (schema.path("type").asText("")) {
            case "" -> true;
            case "null" -> value.isNull();
            case "string" -> value.isTextual() && (!schema.has("pattern") ||
                    PATTERNS.computeIfAbsent(schema.get("pattern").textValue(),Pattern::compile)
                            .matcher(value.textValue()).matches());
            case "array" -> {
                if (!value.isArray() || value.size() < schema.path("minItems").asInt(0)
                        || value.size() > schema.path("maxItems").asInt(Integer.MAX_VALUE)) yield false;
                boolean ok = true;
                for (var item : value) if (!matches(item,schema.get("items"))) { ok = false; break; }
                yield ok;
            }
            case "object" -> {
                if (!value.isObject()) yield false;
                for (var required : schema.path("required")) if (!value.has(required.textValue())) yield false;
                var fields = value.fields();
                boolean ok = true;
                while (fields.hasNext()) {
                    var field = fields.next();
                    var rule = schema.path("properties").get(field.getKey());
                    if (rule == null || !matches(field.getValue(),rule)) { ok = false; break; }
                }
                yield ok;
            }
            default -> throw new IllegalStateException("UNKNOWN_SCHEMA_KEYWORD");
        };
    }
}
