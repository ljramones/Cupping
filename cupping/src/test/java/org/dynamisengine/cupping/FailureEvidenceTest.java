package org.dynamisengine.cupping;

import java.io.IOException;
import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class FailureEvidenceTest {
    @TempDir Path temp;
    Path fixture() throws IOException {
        Path p = temp.resolve("input.part");
        try (var in = getClass().getResourceAsStream("/fixtures/a5.part")) { Files.copy(in,p); }
        return p;
    }
    @Test void mutationInvalidatesFullIdentityAndClosesChannel() throws Exception {
        Path path = fixture();
        AtomicInteger calls = new AtomicInteger();
        var r = new Cupping().scan(new ScanRequest(path,null),() -> {
            if (calls.incrementAndGet() == 3) {
                try { Files.write(path,new byte[]{0},StandardOpenOption.APPEND); }
                catch (IOException e) { throw new java.io.UncheckedIOException(e); }
            }
            return false;
        });
        assertEquals(Outcome.FAILED,r.outcome());
        var json = Wire.JSON.readTree(r.canonicalJson().orElseThrow());
        assertTrue(json.at("/artifact/sha256").isNull());
        assertEquals("INPUT_CHANGED",json.at("/summary/reason").asText());
        Files.delete(path);
    }
    @Test void reportBudgetKeepsFindingOrExplicitCount() throws Exception {
        var p = fixture();
        var bytes = Files.readAllBytes(p);
        bytes[1025] = 0x7c;
        Files.write(p,bytes);
        var large = new Cupping().scan(new ScanRequest(p,null)).canonicalJson().orElseThrow();
        var limited = new Limits(1<<20,32<<20,2048,large.length-10);
        var r = new Cupping().scan(new ScanRequest(p,null,limited));
        assertEquals(Outcome.FLAGGED,r.outcome());
        var report = r.canonicalJson().orElseThrow();
        ReportVerifier.verify(report,2);
        assertTrue(report.length <= limited.reportBytes());
        assertTrue(new String(report,StandardCharsets.UTF_8).contains("REPORT_LIMIT"));
    }
    @Test void templateWhitespaceChangesIdentity() throws Exception {
        Path p = fixture(), ref = temp.resolve("r.json");
        try (var in = getClass().getResourceAsStream("/fixtures/reviewed.json")) { Files.copy(in,ref); }
        byte[] bytes = Files.readAllBytes(p);
        int i = new String(bytes,StandardCharsets.ISO_8859_1).indexOf("ordinary chat");
        bytes[i+8] = '\t';
        Files.write(p,bytes);
        var r = new Cupping().scan(new ScanRequest(p,ref));
        assertEquals(Outcome.FLAGGED,r.outcome());
        assertTrue(new String(r.canonicalJson().orElseThrow(),StandardCharsets.UTF_8).contains("TEMPLATE_CHANGED"));
    }
    @Test void invalidCountsAndTypesHaveExplicitReasons() throws Exception {
        var p = fixture();
        byte[] before = Files.readAllBytes(p);
        for (int at : new int[]{24, 8, 1016}) {
            byte[] data = before.clone();
            ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putLong(at,Long.MAX_VALUE);
            Files.write(p,data);
            var r = new Cupping().scan(new ScanRequest(p,null));
            assertNotEquals(Outcome.CLEAR,r.outcome());
            ReportVerifier.verify(r.canonicalJson().orElseThrow(),r.outcome().exitCode());
        }
    }
}
