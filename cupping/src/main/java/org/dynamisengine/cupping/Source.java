package org.dynamisengine.cupping;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Objects;
import java.util.function.BooleanSupplier;

final class Source implements AutoCloseable {
    final FileChannel channel;
    final long size;
    private final Path path;
    private final BasicFileAttributes initial;
    private final BooleanSupplier cancelled;

    Source(Path path, BooleanSupplier cancelled) throws IOException {
        this.path = path;
        this.cancelled = cancelled;
        initial = attributes();
        if (!initial.isRegularFile()) throw ScanIssue.failed("REGULAR_FILE_REQUIRED");
        channel = FileChannel.open(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS);
        size = initial.size();
        try { verify(); }
        catch (IOException | RuntimeException ex) { channel.close(); throw ex; }
    }
    private BasicFileAttributes attributes() throws IOException {
        return Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    }
    void checkCancellation() throws ScanIssue {
        if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) throw ScanIssue.failed("CANCELLED");
    }
    void verify() throws IOException {
        checkCancellation();
        var now = attributes();
        if (!now.isRegularFile() || channel.size() != size || now.size() != size
                || !Objects.equals(now.fileKey(), initial.fileKey())
                || !now.lastModifiedTime().equals(initial.lastModifiedTime())) throw ScanIssue.failed("INPUT_CHANGED");
    }
    void read(long pos, ByteBuffer output) throws IOException {
        if (pos < 0 || pos > size - output.remaining()) throw ScanIssue.invalid("TRUNCATED");
        while (output.hasRemaining()) {
            checkCancellation();
            int count = channel.read(output, pos);
            if (count <= 0) throw ScanIssue.failed("SHORT_READ");
            pos += count;
        }
    }
    public void close() throws IOException { channel.close(); }
}
