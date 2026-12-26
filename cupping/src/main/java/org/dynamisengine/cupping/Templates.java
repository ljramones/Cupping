package org.dynamisengine.cupping;

import java.nio.charset.StandardCharsets;
import java.util.*;

final class Templates {
    static void inspect(Directory.Layout layout, Reference reference, Evidence out) {
        var inventory = out.check("template.inventory");
        var staticCheck = out.check("template.static");
        var compare = out.check("template.compare");
        boolean comparable = reference != null && reference.tokenizer().equals(layout.tokenizerDigest());
        if (reference == null) compare.na("NOT_REQUESTED");
        else if (!comparable) compare.note("GAP","TOKENIZER_PREREQUISITE");
        else compare.record("INFO","REFERENCE_CONTEXT",-1,-1,reference.revision(),reference.tokenizer());

        Set<String> found = new HashSet<>();
        for (var t : layout.templates()) {
            String digest = Wire.sha256(t.bytes());
            String name = Reference.TOKEN.matcher(t.name()).matches() ? t.name()
                    : "sha256-" + Wire.sha256(t.name().getBytes(StandardCharsets.UTF_8));
            found.add(t.name());
            inventory.covered++;
            inventory.record("INFO","TEMPLATE",t.start(),t.bytes().length,name,digest);
            staticCheck.covered++;
            staticCheck.started = true;
            String content = new String(t.bytes(),StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
            if (content.contains(Rules.OVERRIDE))
                staticCheck.record("REVIEW","INSTRUCTION_OVERRIDE",t.start(),t.bytes().length,name,null);
            if (comparable) {
                var expected = reference.templates().stream().filter(e -> e.name().equals(t.name())).toList();
                if (expected.isEmpty()) {
                    compare.covered++;
                    compare.record("REVIEW","UNREVIEWED_TEMPLATE",t.start(),t.bytes().length,name,digest);
                }
                for (var entry : expected) {
                    compare.covered++;
                    boolean match = entry.digest().equals(digest);
                    compare.record(match ? "INFO" : "REVIEW",match ? "REFERENCE_MATCH" : "TEMPLATE_CHANGED",
                            t.start(),t.bytes().length,name + "/" + entry.use(),digest);
                }
            }
        }
        if (comparable) {
            for (var e : reference.templates()) if (!found.contains(e.name())) {
                compare.covered++;
                compare.record("REVIEW","MISSING_TEMPLATE",-1,-1,e.name() + "/" + e.use(),e.digest());
            }
        }
        if (layout.templates().isEmpty()) {
            inventory.na("NO_TEMPLATES");
            staticCheck.na("NO_TEMPLATES");
        }
    }
}
