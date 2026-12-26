package org.dynamisengine.cupping;

import java.nio.file.Path;
import java.util.Objects;

/** The caller selects and protects the artifact and optional independent reference. */
public record ScanRequest(Path file, Path reference, Limits limits) {
    public ScanRequest {
        Objects.requireNonNull(file);
        Objects.requireNonNull(limits);
    }
    public ScanRequest(Path file, Path reference) { this(file, reference, Limits.DEFAULT); }
}
