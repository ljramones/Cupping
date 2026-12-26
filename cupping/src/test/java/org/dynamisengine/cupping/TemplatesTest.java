package org.dynamisengine.cupping;

import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class TemplatesTest {
    @TempDir Path temp;
    Path file(String name) throws Exception {
        var p = temp.resolve(name);
        try (var in = getClass().getResourceAsStream("/fixtures/" + name)) { Files.copy(in,p); }
        return p;
    }
    String scan(Path path, Path ref) {
        return new String(new Cupping().scan(new ScanRequest(path,ref)).canonicalJson().orElseThrow(),
                java.nio.charset.StandardCharsets.UTF_8);
    }
    @Test void exactReferencesAndPrivateContents() throws Exception {
        Path artifact = file("mixed.part"), ref = file("reviewed.json");
        String report = scan(artifact,ref);
        assertTrue(report.contains("REFERENCE_MATCH"));
        assertTrue(report.contains("UNREVIEWED_TEMPLATE"));
        assertFalse(report.contains("ordinary chat"));
        assertTrue(scan(artifact,null).contains("NOT_REQUESTED"));
        String old = Files.readString(ref);
        Files.writeString(ref,old.replace("test-v1","test-v2").replaceFirst("[a-f0-9]{64}","0".repeat(64)));
        assertTrue(scan(artifact,ref).contains("TOKENIZER_PREREQUISITE"));
        Files.writeString(ref,old.replace("default","missing"));
        assertTrue(scan(artifact,ref).contains("MISSING_TEMPLATE"));
        Files.writeString(ref,old.replace("schemaVersion","BOGUS"));
        assertTrue(scan(artifact,ref).contains("REFERENCE_INVALID"));
    }
    @Test void duplicateAndAbsentRequestedReferenceFail() throws Exception {
        Path file = file("a5.part"), ref = temp.resolve("ref.json");
        var scanner = new Cupping();
        assertEquals(Outcome.FAILED,scanner.scan(new ScanRequest(file,ref)).outcome());
        Files.writeString(ref,"{\"schemaVersion\":\"1\",\"schemaVersion\":\"1\"}");
        assertEquals(Outcome.FAILED,scanner.scan(new ScanRequest(file,ref)).outcome());
    }
}
