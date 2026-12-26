package org.dynamisengine.cupping;

import java.io.IOException;

final class ScanIssue extends IOException {
    enum Kind { INVALID, GAP, FAILED }
    final Kind kind;
    ScanIssue(Kind kind, String code) { super(code); this.kind = kind; }
    static ScanIssue invalid(String code) { return new ScanIssue(Kind.INVALID, code); }
    static ScanIssue gap(String code) { return new ScanIssue(Kind.GAP, code); }
    static ScanIssue failed(String code) { return new ScanIssue(Kind.FAILED, code); }
}
