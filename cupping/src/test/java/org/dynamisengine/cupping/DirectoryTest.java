package org.dynamisengine.cupping;

import java.nio.*;
import java.nio.file.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DirectoryTest {
    @TempDir Path temp;
    Path fixture() throws Exception {
        Path file = temp.resolve("upload-42.part");
        try (var in = getClass().getResourceAsStream("/fixtures/a5.part")) { Files.copy(in,file); }
        return file;
    }
    @Test void workedExampleAndDigest() throws Exception {
        Path file = fixture();
        byte[] before = Files.readAllBytes(file);
        try (var source = new Source(file, () -> false)) {
            for (int window : new int[]{1, 17, 65536}) {
                var layout = new Directory(source,new Limits(window,32<<20,100,8<<20)).parse();
                assertEquals(1024,layout.dataStart());
                assertEquals(new Directory.Tensor(12,1024,144,1),layout.tensors().get(0));
                assertEquals(new Directory.Tensor(14,1184,210,1),layout.tensors().get(1));
                assertEquals(1408,source.size);
            }
        }
        var result = new Cupping().scan(new ScanRequest(file,null));
        var json = Wire.JSON.readTree(result.canonicalJson().orElseThrow());
        assertEquals(Wire.sha256(before),json.at("/artifact/sha256").textValue());
        assertArrayEquals(before, Files.readAllBytes(file));
    }
    @Test void cancellationAndSymlinkFailClosed() throws Exception {
        Path file = fixture();
        var scanner = new Cupping();
        assertEquals(Outcome.FAILED, scanner.scan(new ScanRequest(file,null), () -> true).outcome());
        Path link = Files.createSymbolicLink(temp.resolve("link"),file);
        assertEquals(Outcome.FAILED,scanner.scan(new ScanRequest(link,null)).outcome());
        Files.delete(file);
    }
    @Test void invalidRangeAndLimitsHaveDifferentOutcomes() throws Exception {
        Path file = fixture();
        byte[] data = Files.readAllBytes(file);
        var limited = new Limits(64,64,100,8<<20);
        assertEquals(Outcome.INCOMPLETE,new Cupping().scan(new ScanRequest(file,null,limited)).outcome());
        ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).putLong(1016,0);
        Files.write(file,data);
        assertEquals(Outcome.FLAGGED,new Cupping().scan(new ScanRequest(file,null)).outcome());
    }
}
