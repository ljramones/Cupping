package org.dynamisengine.cupping;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.*;

/** Validates a bounded canonical worker response before a caller applies policy. */
public final class ReportVerifier {
    public record Verified(String artifactDigest, String build, String rules, String limits,
                           String reference, String profile, int exitCode, String reportDigest) {}
    private static final List<String> IDS = List.of("identity","layout","region","template.compare",
            "template.inventory","template.static","weight");
    private static final List<String> UNITS = List.of("bytes","tensors","bytes","entries","templates","templates","bytes");

    public static Verified verify(byte[] bytes, int processExit) throws IOException {
        if (bytes.length == 0 || bytes.length > Limits.DEFAULT.reportBytes()) throw new IOException("REPORT_SIZE");
        JsonNode root = ProfileSchema.read(bytes,ProfileSchema.REPORT,100_000);
        require(Arrays.equals(bytes,Wire.bytes(Wire.JSON.convertValue(root,Object.class))));
        var artifact = root.get("artifact");
        long length = number(artifact,"bytes");
        boolean full = !artifact.path("sha256").isNull();
        require(full == artifact.path("identity").asText().equals("COMPLETE"));
        long findings = 0;
        boolean gap = !full, error = false;
        for (int i = 0; i < IDS.size(); i++) {
            var c = root.get("checks").get(i);
            require(IDS.get(i).equals(c.path("id").asText()) && UNITS.get(i).equals(c.path("unit").asText()));
            long covered = number(c,"covered"), omitted = number(c,"omitted"), count = number(c,"findingCount");
            require(count >= c.get("findings").size() && count-c.get("findings").size() <= omitted);
            require(count <= Long.MAX_VALUE-findings);
            findings += count;
            boolean incomplete = !c.get("gaps").isEmpty();
            String state = c.get("state").asText();
            require(incomplete == (state.equals("INCOMPLETE") || state.equals("ERROR")));
            require(omitted == 0 || incomplete);
            if (state.equals("NOT_APPLICABLE")) {
                require(covered == 0 && count == 0 && c.get("observations").size() == 1);
                String reason = c.at("/observations/0/reason").asText();
                require(switch (IDS.get(i)) {
                    case "region" -> reason.equals("NO_REGION");
                    case "weight" -> reason.equals("NO_TENSORS") && number(root.get("checks").get(1),"covered") == 0;
                    case "template.compare" -> reason.equals("NOT_REQUESTED") && root.get("referenceSha256").isNull();
                    case "template.inventory", "template.static" -> reason.equals("NO_TEMPLATES");
                    default -> false;
                });
            }
            error |= state.equals("ERROR");
            gap |= incomplete;
            for (String section : List.of("findings","gaps","observations")) {
                for (var detail : c.get(section)) {
                    String kind = detail.get("kind").asText();
                    require(switch (section) {
                        case "findings" -> Set.of("REVIEW","INVALID","DETECTED").contains(kind);
                        case "gaps" -> kind.equals("GAP") || kind.equals("ERROR");
                        default -> kind.equals("INFO");
                    });
                    if (detail.has("start")) {
                        long start = number(detail,"start");
                        require(start <= length && number(detail,"length") <= length-start);
                    } else require(!detail.has("length"));
                }
            }
            if (i == 0 && full) require(covered == length);
            if (i == 0 && state.equals("COMPLETE")) require(full);
            if (i == 3 && state.equals("COMPLETE")) require(!root.get("referenceSha256").isNull());
            if (i == 4 && state.equals("COMPLETE")) require(covered == c.get("observations").size());
            if (c.get("unit").asText().equals("bytes")) require(covered <= length);
            if (i == 6 && state.equals("COMPLETE")) {
                long sum = 0, end = 0;
                for (var d : c.get("observations")) {
                    require(d.path("reason").asText().equals("TENSOR_CHECKED"));
                    long start = number(d,"start"), size = number(d,"length");
                    require(start >= end && size <= length-sum);
                    end = start+size;
                    sum += size;
                }
                require(sum == covered && c.get("observations").size() == number(root.get("checks").get(1),"covered"));
            }
        }
        var summary = root.get("summary");
        boolean failed = summary.get("run").asText().equals("FAILED");
        require(error == failed && number(summary,"findingCount") == findings);
        require(summary.get("coverage").asText().equals(gap ? "INCOMPLETE" : "COMPLETE"));
        int exit = Outcome.of(failed,findings > 0,gap,full).exitCode();
        require(exit == summary.get("exitCode").intValue() && exit == processExit);
        if (exit == 0) {
            require(artifact.get("format").asText().equals("GGUFv3-LE"));
            require(number(root.get("checks").get(4),"covered") == number(root.get("checks").get(5),"covered"));
        }
        return new Verified(artifact.get("sha256").textValue(),root.get("build").textValue(),
                root.get("rulesSha256").textValue(),root.get("limitsSha256").textValue(),
                root.get("referenceSha256").textValue(),root.get("profile").textValue(),exit,Wire.sha256(bytes));
    }

    private static long number(JsonNode object, String key) throws IOException {
        try { return Long.parseLong(object.path(key).asText()); }
        catch (NumberFormatException e) { throw new IOException("REPORT_NUMBER"); }
    }
    private static void require(boolean value) throws IOException {
        if (!value) throw new IOException("INCONSISTENT_REPORT");
    }
}
