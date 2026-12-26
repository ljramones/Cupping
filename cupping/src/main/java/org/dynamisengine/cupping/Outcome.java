package org.dynamisengine.cupping;

/** Precedence for a single scan. Evidence retains simultaneous findings and gaps. */
public enum Outcome {
    CLEAR(0), FAILED(1), FLAGGED(2), INCOMPLETE(3);

    private final int exitCode;

    Outcome(int exitCode) {
        this.exitCode = exitCode;
    }

    public int exitCode() {
        return exitCode;
    }

    public static Outcome of(boolean failed, boolean findings, boolean gaps, boolean fullIdentity) {
        if (failed) return FAILED;
        if (findings) return FLAGGED;
        if (gaps || !fullIdentity) return INCOMPLETE;
        return CLEAR;
    }
}
