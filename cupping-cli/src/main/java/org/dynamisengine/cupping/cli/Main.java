package org.dynamisengine.cupping.cli;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.dynamisengine.cupping.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class Main {
    public static void main(String[] args) { System.exit(run(args,System.out,System.err)); }

    public static int run(String[] args, PrintStream stdout, PrintStream stderr) {
        try {
            if (Arrays.equals(args,new String[]{"version"})) {
                stdout.println("Cupping 0.1.0-SNAPSHOT  schema 1  profile gguf-local-v1");
                stdout.println("build " + Cupping.buildId() + "\nrules 1 " + Cupping.rulesDigest());
                return stdout.checkError() ? 1 : 0;
            }
            if (args.length < 2 || !args[0].equals("scan")) return usage(stderr);
            Path file = local(args[1]), ref = null;
            boolean json = false;
            for (int i = 2; i < args.length; i++) {
                if (args[i].equals("--reference") && ref == null && i+1 < args.length) ref = local(args[++i]);
                else if (args[i].equals("--json") && !json) json = true;
                else return usage(stderr);
            }
            ScanResult result = new Cupping().scan(new ScanRequest(file,ref));
            byte[] bytes = result.canonicalJson().orElse(null);
            if (bytes != null && json) stdout.write(bytes);
            else if (bytes != null) summarize(bytes,stdout);
            if (result.outcome() == Outcome.FAILED) stderr.println(result.diagnostic());
            return stdout.checkError() ? 1 : result.outcome().exitCode();
        } catch (IOException | IllegalArgumentException | SecurityException e) {
            stderr.println("Unable to process local scan arguments or output.");
            return 1;
        }
    }

    private static Path local(String arg) {
        if (arg.isEmpty() || arg.startsWith("-") || arg.contains("://")) throw new IllegalArgumentException();
        return Path.of(arg);
    }

    private static int usage(PrintStream stderr) {
        stderr.println("Usage: cupping version | cupping scan FILE [--reference FILE] [--json]");
        return 1;
    }

    private static void summarize(byte[] bytes, PrintStream stdout) throws IOException {
        var json = new ObjectMapper().readTree(bytes);
        stdout.println(json.path("profile").asText() + "  SHA-256 " + json.at("/artifact/sha256").asText("incomplete"));
        stdout.println("Findings " + json.at("/summary/findingCount").asText() +
                "  Coverage " + json.at("/summary/coverage").asText());
        for (var check : json.get("checks")) {
            stdout.println(check.get("id").asText() + "  " + check.get("state").asText()
                    + "  " + check.get("covered").asText() + " " + check.get("unit").asText());
            for (String field : List.of("findings","gaps")) {
                for (var d : check.get(field)) stdout.println("  " + d.path("reason").asText()
                        + (d.has("start") ? " at byte " + d.path("start").asText() : ""));
            }
        }
        stdout.println(switch (json.at("/summary/exitCode").asInt()) {
            case 0 -> "Compare this identity and profile with the required admission policy.";
            case 2 -> "Review the reported findings and any uncovered checks.";
            case 3 -> "Resolve required coverage gaps before relying on the report.";
            default -> "Check the failure diagnostic and scan a stable local input.";
        });
    }
}
