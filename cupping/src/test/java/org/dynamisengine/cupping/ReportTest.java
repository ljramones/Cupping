package org.dynamisengine.cupping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ReportTest {
    @TempDir Path temp;
    Path fixture(String name) throws Exception {
        Path path = temp.resolve(name);
        try (var in = getClass().getResourceAsStream("/fixtures/"+name)) { Files.copy(in,path); }
        return path;
    }

    @Test void architectureMixedOutcomes() throws Exception {
        Path mixed = fixture("mixed.part"), reviewed = fixture("reviewed.json");
        Path complete = fixture("named.part");
        ObjectNode ref = (ObjectNode)Wire.JSON.readTree(Files.readAllBytes(reviewed));
        Path both = temp.resolve("both.json");
        ref.withArray("templates").addObject().put("name","tool_use").put("use","tools")
                .put("sha256",Wire.sha256("ordinary tools".getBytes(StandardCharsets.UTF_8)));
        Files.write(both,Wire.JSON.writeValueAsBytes(ref));
        check(mixed,reviewed,2);
        check(mixed,both,3);
        check(complete,reviewed,2);
        check(complete,both,0);
    }
    private byte[] check(Path path, Path ref, int expected) throws Exception {
        var result = new Cupping().scan(new ScanRequest(path,ref));
        byte[] bytes = result.canonicalJson().orElseThrow();
        assertEquals(expected,result.outcome().exitCode());
        assertEquals(expected,ReportVerifier.verify(bytes,expected).exitCode());
        return bytes;
    }
    @Test void rejectsExtraOutputWrongProcessStatusAndContradictions() throws Exception {
        byte[] valid = check(fixture("a5.part"),null,0);
        assertThrows(java.io.IOException.class,() -> ReportVerifier.verify(valid,2));
        assertThrows(java.io.IOException.class,() -> ReportVerifier.verify(Arrays.copyOf(valid,valid.length+1),0));
        String text = new String(valid,StandardCharsets.UTF_8);
        byte[] wrong = text.replace("\"covered\":\"354\"","\"covered\":\"355\"").getBytes(StandardCharsets.UTF_8);
        assertFalse(Arrays.equals(valid,wrong));
        assertThrows(java.io.IOException.class,() -> ReportVerifier.verify(wrong,0));
    }
    @Test void delayedFailurePreservesObservationsAndFindings() throws Exception {
        Path mixed = fixture("mixed.part"), ref = fixture("reviewed.json");
        var count = new java.util.concurrent.atomic.AtomicInteger();
        var result = new Cupping().scan(new ScanRequest(mixed,ref),() -> count.incrementAndGet() >= 9);
        assertEquals(1,result.outcome().exitCode());
        var bytes = result.canonicalJson().orElseThrow();
        ReportVerifier.verify(bytes,1);
        assertTrue(new String(bytes,StandardCharsets.UTF_8).contains("UNREVIEWED_TEMPLATE"));
    }
    @Test void resourceLimitsHaveExplicitOutcomes() throws Exception {
        Path input = fixture("a5.part");
        var result = new Cupping().scan(new ScanRequest(input,null,new Limits(128,32<<20,0,8<<20)));
        assertEquals(3,result.outcome().exitCode());
        assertTrue(new String(result.canonicalJson().orElseThrow(),StandardCharsets.UTF_8).contains("DETAIL_LIMIT"));
        var capped = new Cupping().scan(new ScanRequest(input,null,new Limits(128,32<<20,12,1)));
        assertEquals(1,capped.outcome().exitCode());
        assertTrue(capped.canonicalJson().isEmpty());
    }
    @Test void canonicalUnicodeAndControlVector() {
        Map<String,Object> values = Map.of("z","\u000f\n", "€","𝄞", "a",1);
        assertEquals("{\"a\":1,\"z\":\"\\u000f\\n\",\"€\":\"𝄞\"}",
                new String(Wire.bytes(values),StandardCharsets.UTF_8));
    }
}
