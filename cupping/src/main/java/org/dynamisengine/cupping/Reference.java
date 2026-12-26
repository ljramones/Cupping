package org.dynamisengine.cupping;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.*;
import java.util.function.BooleanSupplier;
import java.util.regex.Pattern;

record Reference(String digest, String revision, String tokenizer, String artifact, List<Entry> templates) {
    record Entry(String name, String use, String digest) {}
    static final Pattern TOKEN = Pattern.compile("[A-Za-z0-9_.-]{1,128}");
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");

    static Reference read(Path path, BooleanSupplier cancelled) throws IOException {
        try (var source = new Source(path,cancelled)) {
            if (source.size > Limits.REFERENCE) throw ScanIssue.failed("REFERENCE_LIMIT");
            byte[] raw = new byte[(int)source.size];
            source.read(0,ByteBuffer.wrap(raw));
            source.verify();
            JsonNode root = ProfileSchema.read(raw,ProfileSchema.REFERENCE,4096);
            fields(root, Set.of("schemaVersion","revision","tokenizerSha256","artifactSha256","templates"));
            if (!"1".equals(value(root,"schemaVersion",TOKEN))) throw ScanIssue.failed("REFERENCE_VERSION");
            String revision = value(root,"revision",TOKEN), tokenizer = value(root,"tokenizerSha256",HASH);
            String artifact = root.has("artifactSha256") ? value(root,"artifactSha256",HASH) : null;
            JsonNode entries = root.path("templates");
            if (!entries.isArray() || entries.size() > Limits.TEMPLATES) throw ScanIssue.failed("REFERENCE_ENTRIES");
            var list = new ArrayList<Entry>();
            var pairs = new HashSet<List<String>>();
            for (JsonNode e : entries) {
                fields(e,Set.of("name","use","sha256"));
                var entry = new Entry(value(e,"name",TOKEN),value(e,"use",TOKEN),value(e,"sha256",HASH));
                if (!pairs.add(List.of(entry.name,entry.use))) throw ScanIssue.failed("DUPLICATE_REFERENCE");
                list.add(entry);
            }
            return new Reference(Wire.sha256(raw),revision,tokenizer,artifact,List.copyOf(list));
        } catch (ScanIssue issue) {
            throw issue;
        } catch (IOException ex) {
            throw ScanIssue.failed("REFERENCE_INVALID");
        }
    }
    private static void fields(JsonNode object, Set<String> allowed) throws ScanIssue {
        if (object == null || !object.isObject()) throw ScanIssue.failed("REFERENCE_OBJECT");
        var names = object.fieldNames();
        while (names.hasNext()) if (!allowed.contains(names.next())) throw ScanIssue.failed("REFERENCE_FIELD");
    }
    private static String value(JsonNode node, String key, Pattern pattern) throws ScanIssue {
        String value = node.path(key).textValue();
        if (value == null || !pattern.matcher(value).matches()) throw ScanIssue.failed("REFERENCE_VALUE");
        return value;
    }
}
