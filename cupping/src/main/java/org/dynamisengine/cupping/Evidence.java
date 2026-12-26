package org.dynamisengine.cupping;

import java.util.*;

final class Evidence {
    record Detail(String kind, String reason, long start, long length, String subject, String digest) {
        Map<String,Object> json() {
            var out = new TreeMap<String,Object>();
            out.put("kind", kind);
            out.put("reason", reason);
            if (start >= 0) out.put("start", Long.toString(start));
            if (length >= 0) out.put("length", Long.toString(length));
            if (subject != null) out.put("subject", subject);
            if (digest != null) out.put("sha256", digest);
            return out;
        }
    }
    private static final Comparator<Detail> ORDER = Comparator
            .comparingLong((Detail d) -> d.start < 0 ? Long.MAX_VALUE : d.start)
            .thenComparingLong(d -> d.length < 0 ? Long.MAX_VALUE : d.length)
            .thenComparing(Detail::reason)
            .thenComparing(Detail::digest, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(d -> new String(Wire.bytes(d.json()), java.nio.charset.StandardCharsets.UTF_8));

    final class Check {
        final String id, unit;
        long covered, findings, omitted;
        String truncation = "DETAIL_LIMIT";
        boolean started, incomplete, error, na;
        final List<Detail> details = new ArrayList<>();
        Check(String id, String unit) { this.id = id; this.unit = unit; }

        void record(String kind, String reason, long start, long length, String subject, String digest) {
            started = true;
            if (kind.equals("GAP") || kind.equals("ERROR")) incomplete = true;
            if (kind.equals("ERROR")) error = true;
            if (Set.of("INVALID","REVIEW","DETECTED").contains(kind)) findings++;
            if (remaining > 0) {
                remaining--;
                details.add(new Detail(kind, reason, start, length, subject, digest));
            } else {
                omitted++;
                incomplete = true;
            }
        }
        void note(String kind, String reason) { record(kind, reason, -1, -1, null, null); }
        void na(String reason) { na = true; note("INFO", reason); }
        boolean gap() { return !started || incomplete; }

        Map<String,Object> json() {
            String state = error ? "ERROR" : gap() ? "INCOMPLETE" : na ? "NOT_APPLICABLE" : "COMPLETE";
            var positive = new ArrayList<Map<String,Object>>();
            var gaps = new ArrayList<Map<String,Object>>();
            var info = new ArrayList<Map<String,Object>>();
            var retained = new ArrayList<>(details);
            if (!started || omitted > 0)
                retained.add(new Detail("GAP",started ? truncation : "PREREQUISITE",-1,-1,null,null));
            for (Detail d : retained.stream().sorted(ORDER).toList()) {
                switch (d.kind) {
                    case "GAP", "ERROR" -> gaps.add(d.json());
                    case "INFO" -> info.add(d.json());
                    default -> positive.add(d.json());
                }
            }
            return Map.of("id",id, "revision","1", "unit",unit, "state",state,
                    "covered", Long.toString(covered), "findingCount", Long.toString(findings),
                    "omitted", Long.toString(omitted), "findings",positive, "gaps",gaps, "observations",info);
        }
    }

    final Limits limits;
    final SortedMap<String,Check> checks = new TreeMap<>();
    int remaining;
    long size;
    String hash, reference, format = "unknown", failure;
    Evidence(Limits limits) {
        this.limits = limits;
        remaining = limits.details();
        for (var e : Map.of("identity","bytes", "layout","tensors", "region","bytes", "weight","bytes",
                "template.inventory","templates", "template.static","templates", "template.compare","entries").entrySet())
            checks.put(e.getKey(), new Check(e.getKey(), e.getValue()));
    }
    Check check(String id) { return checks.get(id); }
    ScanResult finish() {
        while (true) {
            ScanResult result = encode();
            if (result.hasReport()) return result;
            // Keep findings ahead of routine observations when fitting a smaller report.
            var candidates = checks.values().stream().flatMap(c -> c.details.stream()
                    .map(d -> Map.entry(c,d))).sorted(Comparator.comparingInt(e ->
                    e.getValue().kind.equals("INFO") ? 0 : e.getValue().kind.equals("GAP") ? 1 : 2)).toList();
            if (candidates.isEmpty()) return result;
            for (int i = 0; i < (candidates.size()+1)/2; i++) {
                var entry = candidates.get(i);
                var check = entry.getKey();
                check.details.remove(entry.getValue());
                check.truncation = "REPORT_LIMIT";
                check.omitted++;
                check.incomplete = true;
            }
        }
    }
    private ScanResult encode() {
        long findings = checks.values().stream().mapToLong(c -> c.findings).sum();
        boolean gaps = hash == null || checks.values().stream().anyMatch(Check::gap);
        Outcome outcome = Outcome.of(failure != null, findings > 0, gaps, hash != null);
        var root = new TreeMap<String,Object>();
        root.put("schemaVersion","1"); root.put("scanner","cupping"); root.put("build",Build.ID);
        root.put("profile","gguf-local-v1"); root.put("rulesSha256",Rules.DIGEST);
        root.put("limitsSha256", limits.digest()); root.put("referenceSha256", reference);
        var artifact = new TreeMap<String,Object>();
        artifact.put("sha256",hash); artifact.put("bytes",Long.toString(size));
        artifact.put("format",format); artifact.put("identity", hash == null ? "INCOMPLETE" : "COMPLETE");
        root.put("artifact",artifact);
        root.put("checks",checks.values().stream().map(Check::json).toList());
        String reason = failure == null ? outcome.name() : failure;
        root.put("summary",Map.of("run",failure == null ? "FINISHED" : "FAILED",
                "coverage",gaps ? "INCOMPLETE" : "COMPLETE", "findingCount",Long.toString(findings),
                "exitCode",outcome.exitCode(), "reason",reason));
        byte[] bytes = Wire.bytes(root);
        if (bytes.length > limits.reportBytes()) return new ScanResult(Outcome.FAILED,null,"REPORT_LIMIT");
        return new ScanResult(outcome,bytes,reason);
    }
}
