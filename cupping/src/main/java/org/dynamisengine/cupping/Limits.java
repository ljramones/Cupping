package org.dynamisengine.cupping;

public record Limits(int window, int directoryBytes, int details, int reportBytes) {
    public static final Limits DEFAULT = new Limits(1 << 20, 32 << 20, 2048, 8 << 20);
    static final int KEYS = 65_536, TENSORS = 32_768, ELEMENTS = 1_048_576;
    static final int STRING = 1 << 20, NAME = 1024, REFERENCE = 1 << 20, TEMPLATES = 256;

    public Limits {
        if (window < 1 || window > 1 << 20 || directoryBytes < 24 || directoryBytes > 32 << 20
                || details < 0 || details > 2048 || reportBytes < 1 || reportBytes > 8 << 20) {
            throw new IllegalArgumentException("LIMIT_RANGE");
        }
    }

    String digest() {
        return Wire.sha256(Wire.bytes(java.util.Map.ofEntries(
                java.util.Map.entry("profile", "gguf-local-v1"), java.util.Map.entry("window", window),
                java.util.Map.entry("directory", directoryBytes), java.util.Map.entry("details", details),
                java.util.Map.entry("report", reportBytes), java.util.Map.entry("keys", KEYS),
                java.util.Map.entry("tensors", TENSORS), java.util.Map.entry("elements", ELEMENTS),
                java.util.Map.entry("string", STRING), java.util.Map.entry("name", NAME),
                java.util.Map.entry("reference", REFERENCE), java.util.Map.entry("templates", TEMPLATES))));
    }
}
