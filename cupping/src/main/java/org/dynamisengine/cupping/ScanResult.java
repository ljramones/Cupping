package org.dynamisengine.cupping;

import java.util.Optional;

public final class ScanResult {
    private final Outcome outcome;
    private final byte[] report;
    private final String diagnostic;

    ScanResult(Outcome outcome, byte[] report, String diagnostic) {
        this.outcome = outcome;
        this.report = report;
        this.diagnostic = diagnostic;
    }
    public Outcome outcome() { return outcome; }
    public String diagnostic() { return diagnostic; }
    boolean hasReport() { return report != null; }
    public Optional<byte[]> canonicalJson() {
        return report == null ? Optional.empty() : Optional.of(report.clone());
    }
}
