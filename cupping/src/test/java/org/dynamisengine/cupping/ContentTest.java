package org.dynamisengine.cupping;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.*;
import java.nio.file.*;
import java.util.Arrays;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ContentTest {
    @TempDir Path temp;
    byte[] data() throws Exception {
        try (var in = getClass().getResourceAsStream("/fixtures/a5.part")) { return in.readAllBytes(); }
    }
    JsonNode report(byte[] bytes, int window) throws Exception {
        Path file = temp.resolve("input.part");
        Files.write(file,bytes);
        var limits = new Limits(window,32 << 20,2048,8 << 20);
        var result = new Cupping().scan(new ScanRequest(file,null,limits));
        return Wire.JSON.readTree(result.canonicalJson().orElseThrow());
    }
    @Test void controlsAcrossWindows() throws Exception {
        byte[] bytes = data();
        assertEquals(0,report(bytes,17).at("/summary/exitCode").intValue());
        for (int window : new int[]{1,7,19,128,1<<20}) {
            byte[] sample = bytes.clone();
            System.arraycopy(Rules.IMAGE,0,sample,1031,16);
            assertEquals(0,report(sample,window).at("/summary/exitCode").intValue());
            sample[1050] = 1;
            sample[1054] = 1;
            sample[1025] = 0x7c;
            sample[1393] = 0x7c;
            var results = report(sample,window);
            assertEquals("3",results.at("/summary/findingCount").asText());
            var findings = results.at("/checks/6/findings");
            assertEquals("1024",findings.get(0).path("start").asText());
            assertEquals("1031",findings.get(1).path("start").asText());
            assertEquals("1392",findings.get(2).path("start").asText());
            assertEquals("354",results.at("/checks/6/covered").asText());
        }
    }
    @Test void paddingAndTrailerDiffer() throws Exception {
        byte[] file = Arrays.copyOf(data(),1410);
        file[1168] = 1;
        var json = report(file,13);
        assertEquals("2",json.at("/summary/findingCount").asText());
        assertTrue(json.toString().contains("NONZERO_PADDING"));
        assertTrue(json.toString().contains("TRAILING_BYTES"));
    }
    @Test void unsupportedAndShardNeverClear() throws Exception {
        byte[] artifact = data();
        var bytes = ByteBuffer.wrap(artifact).order(ByteOrder.LITTLE_ENDIAN);
        bytes.putInt(1012,7654);
        var unknown = report(artifact,1024);
        assertEquals(3,unknown.at("/summary/exitCode").asInt());
        assertTrue(unknown.toString().contains("UNKNOWN_TENSOR_EXTENT"));
        artifact = data();
        byte[] from = "test.padding".getBytes(), to = "split.marker".getBytes();
        int pos = java.util.Collections.indexOfSubList(asList(artifact),asList(from));
        System.arraycopy(to,0,artifact,pos,to.length);
        assertTrue(report(artifact,32).toString().contains("SPLIT_MODEL"));
    }
    private static java.util.List<Byte> asList(byte[] bytes) {
        var result = new java.util.ArrayList<Byte>();
        for (byte b : bytes) result.add(b);
        return result;
    }
}
