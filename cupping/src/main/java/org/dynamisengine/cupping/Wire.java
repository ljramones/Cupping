package org.dynamisengine.cupping;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.core.json.JsonWriteFeature;
import com.fasterxml.jackson.databind.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.HexFormat;

/** Canonical JSON on the report's restricted domain of strings, small integers and null. */
final class Wire {
    static final ObjectMapper JSON = new ObjectMapper(JsonFactory.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .disable(JsonWriteFeature.WRITE_HEX_UPPER_CASE)
            .streamReadConstraints(StreamReadConstraints.builder().maxNestingDepth(24)
                    .maxStringLength(Limits.REFERENCE).maxNumberLength(24).build()).build())
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS);

    static MessageDigest digest() {
        try { return MessageDigest.getInstance("SHA-256"); }
        catch (NoSuchAlgorithmException ex) { throw new AssertionError(ex); }
    }
    static String hex(byte[] bytes) { return HexFormat.of().formatHex(bytes); }
    static String sha256(byte[] bytes) { return hex(digest().digest(bytes)); }
    static byte[] bytes(Object value) {
        try { return JSON.writeValueAsString(value).getBytes(StandardCharsets.UTF_8); }
        catch (java.io.IOException ex) { throw new IllegalStateException("ENCODING", ex); }
    }
}
