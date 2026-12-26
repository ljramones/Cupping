package org.dynamisengine.cupping;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.*;
import java.security.MessageDigest;
import java.util.*;

/** Buffered cursor over the bounded directory. All positions are absolute byte offsets. */
final class Directory {
    record Template(String name, long start, byte[] bytes) {}
    record Tensor(int type, long start, long length, long blocks) {}
    record Layout(long headerEnd, long dataStart, int alignment, List<Tensor> tensors,
                  List<Template> templates, String tokenizerDigest, boolean split, boolean unknown) {}
    private record Descriptor(int type, long offset, long length, long blocks) {}
    private static final String TEMPLATE = "tokenizer.chat_template";
    private final Source source;
    private final int budget;
    private final ByteBuffer cache;
    private final MessageDigest tokenizer = Wire.digest();
    private long pos, cacheStart = -1, arrayElements;
    private boolean hasTokenizer;

    Directory(Source source, Limits limits) {
        this.source = source;
        budget = limits.directoryBytes();
        cache = ByteBuffer.allocate(Math.min(65536, limits.window())).order(ByteOrder.LITTLE_ENDIAN);
        cache.limit(0);
    }
    private void bounds(long amount) throws ScanIssue {
        if (amount < 0 || amount > source.size - pos) throw ScanIssue.invalid("TRUNCATED");
        if (amount > budget - pos) throw ScanIssue.gap("DIRECTORY_LIMIT");
    }
    private void refill() throws IOException {
        if (cacheStart >= 0 && pos >= cacheStart && pos < cacheStart + cache.limit()) {
            cache.position((int)(pos - cacheStart));
            return;
        }
        cacheStart = pos;
        cache.clear().limit((int)Math.min(cache.capacity(), Math.min(source.size, budget) - pos));
        source.read(pos, cache);
        cache.flip();
    }
    private long number(int width) throws IOException {
        bounds(width);
        refill();
        if (cache.remaining() >= width) {
            pos += width;
            return switch (width) {
                case 1 -> Byte.toUnsignedLong(cache.get());
                case 2 -> Short.toUnsignedLong(cache.getShort());
                case 4 -> Integer.toUnsignedLong(cache.getInt());
                case 8 -> cache.getLong();
                default -> throw new AssertionError();
            };
        }
        long value = 0;
        for (int i = 0; i < width; i++) value |= number(1) << (8 * i);
        return value;
    }
    private long count() throws IOException {
        long value = number(8);
        if (value < 0) throw ScanIssue.invalid("UNREPRESENTABLE_SIZE");
        return value;
    }
    private byte[] bytes(int n) throws IOException {
        bounds(n);
        byte[] result = new byte[n];
        for (int used = 0; used < n;) {
            refill();
            int chunk = Math.min(cache.remaining(), n - used);
            cache.get(result, used, chunk);
            used += chunk;
            pos += chunk;
        }
        return result;
    }
    private byte[] string(int limit) throws IOException {
        long n = count();
        bounds(n);
        if (n > limit) throw ScanIssue.gap("STRING_LIMIT");
        return bytes((int)n);
    }
    private static String decode(byte[] bytes) throws ScanIssue {
        try { return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString(); }
        catch (CharacterCodingException e) { throw ScanIssue.invalid("INVALID_UTF8"); }
    }
    private void skipValue(int type) throws IOException {
        if (type == 8) {
            decode(string(Limits.STRING));
        } else if (type == 9) {
            int element = (int)number(4);
            if (element == 9) throw ScanIssue.invalid("NESTED_ARRAY");
            long n = count();
            if (n > Limits.ELEMENTS - arrayElements) throw ScanIssue.gap("ARRAY_LIMIT");
            arrayElements += n;
            if (element == 8 || element == 7) {
                for (long i = 0; i < n; i++) skipValue(element);
            } else {
                long length = n * width(element);
                bounds(length);
                pos += length;
            }
        } else if (type == 7) {
            if (number(1) > 1) throw ScanIssue.invalid("BOOLEAN_VALUE");
        } else {
            int n = width(type);
            bounds(n);
            pos += n;
        }
    }
    private static int width(int type) throws ScanIssue {
        return switch (type) {
            case 0, 1 -> 1;
            case 2, 3 -> 2;
            case 4, 5, 6 -> 4;
            case 10, 11, 12 -> 8;
            default -> throw ScanIssue.gap("UNSUPPORTED_METADATA_TYPE");
        };
    }
    private void hashTokenizer(long start, long end) throws IOException {
        pos = start;
        while (pos < end) {
            refill();
            int n = (int)Math.min(end - pos, cache.remaining());
            tokenizer.update(cache.array(), cache.position(), n);
            pos += n;
        }
        hasTokenizer = true;
    }
    Layout parse() throws IOException {
        if (number(4) != 0x46554747L) throw ScanIssue.gap("UNSUPPORTED_FORMAT");
        if (number(4) != 3) throw ScanIssue.gap("UNSUPPORTED_VERSION");
        long tensorCount = count(), keyCount = count();
        if (keyCount > Limits.KEYS || tensorCount > Limits.TENSORS) throw ScanIssue.gap("COUNT_LIMIT");
        Set<String> keys = new HashSet<>(), templateNames = new HashSet<>();
        Set<String> declared = new HashSet<>();
        List<Template> templates = new ArrayList<>();
        int alignment = 32;
        boolean split = false;
        for (int i = 0; i < keyCount; i++) {
            long start = pos;
            String key = decode(string(Limits.NAME));
            if (key.isEmpty() || !keys.add(key)) throw ScanIssue.invalid("DUPLICATE_OR_EMPTY_KEY");
            int type = (int)number(4);
            if (key.equals("general.alignment")) {
                if (type != 4) throw ScanIssue.invalid("ALIGNMENT_TYPE");
                long a = number(4);
                if (a == 0 || a > Integer.MAX_VALUE || (a & (a - 1)) != 0) throw ScanIssue.invalid("ALIGNMENT");
                alignment = (int)a;
            } else if (key.equals(TEMPLATE) || key.startsWith(TEMPLATE + ".")) {
                if (type != 8) throw ScanIssue.invalid("TEMPLATE_TYPE");
                if (templates.size() >= Limits.TEMPLATES) throw ScanIssue.gap("TEMPLATE_LIMIT");
                String name = key.equals(TEMPLATE) ? "default" : key.substring(TEMPLATE.length() + 1);
                if (name.isEmpty() || !templateNames.add(name)) throw ScanIssue.invalid("TEMPLATE_IDENTITY");
                byte[] value = string(Limits.STRING);
                decode(value);
                templates.add(new Template(name, pos - value.length, value));
            } else if (key.equals("tokenizer.chat_templates")) {
                if (type != 9 || number(4) != 8) throw ScanIssue.invalid("TEMPLATE_LIST_TYPE");
                long n = count();
                if (n > Limits.TEMPLATES || n > Limits.ELEMENTS-arrayElements) throw ScanIssue.gap("TEMPLATE_LIMIT");
                arrayElements += n;
                for (int j = 0; j < n; j++) {
                    String name = decode(string(Limits.NAME));
                    if (name.isEmpty() || !declared.add(name)) throw ScanIssue.invalid("TEMPLATE_IDENTITY");
                }
            } else {
                skipValue(type);
                if (key.startsWith("split.")) split = true;
                if (key.startsWith("tokenizer.") && !key.equals("tokenizer.chat_templates")) hashTokenizer(start, pos);
            }
        }
        if (!templateNames.containsAll(declared)) throw ScanIssue.invalid("MISSING_DECLARED_TEMPLATE");
        List<Descriptor> descriptors = new ArrayList<>();
        Set<String> names = new HashSet<>();
        for (int i = 0; i < tensorCount; i++) descriptors.add(descriptor(names, alignment));
        long dataStart = aligned(pos, alignment);
        if (dataStart > source.size) throw ScanIssue.invalid("DATA_START");
        List<Tensor> tensors = new ArrayList<>();
        long lastEnd = dataStart, lastStart = -1;
        boolean unknown = false;
        descriptors.sort(Comparator.comparingLong(Descriptor::offset));
        for (var d : descriptors) {
            long start = Math.addExact(dataStart, d.offset());
            if (start < lastEnd || start == lastStart) throw ScanIssue.invalid("OVERLAP");
            if (start > source.size || d.length() > source.size - start) throw ScanIssue.invalid("TENSOR_BOUNDS");
            unknown |= d.length() < 0;
            lastStart = start;
            lastEnd = start + Math.max(0, d.length());
            tensors.add(new Tensor(d.type(), start, d.length(), d.blocks()));
        }
        return new Layout(pos, dataStart, alignment, tensors, templates,
                hasTokenizer ? Wire.hex(tokenizer.digest()) : null, split, unknown);
    }
    private Descriptor descriptor(Set<String> names, int alignment) throws IOException {
        String name = decode(string(Limits.NAME));
        if (name.isEmpty() || !names.add(name)) throw ScanIssue.invalid("TENSOR_NAME");
        long dims = number(4);
        if (dims == 0 || dims > 4) throw ScanIssue.invalid("DIMENSIONS");
        long first = count(), rows = 1;
        if (first == 0) throw ScanIssue.invalid("DIMENSIONS");
        for (int d = 1; d < dims; d++) {
            long dim = count();
            if (dim == 0) throw ScanIssue.invalid("DIMENSIONS");
            rows = Math.multiplyExact(rows, dim);
        }
        int type = (int)number(4);
        long offset = count();
        if (offset % alignment != 0) throw ScanIssue.invalid("TENSOR_ALIGNMENT");
        int[] geometry = switch (type) {
            case 0 -> new int[]{1, 4};
            case 1 -> new int[]{1, 2};
            case 8 -> new int[]{32, 34};
            case 12 -> new int[]{256, 144};
            case 14 -> new int[]{256, 210};
            default -> null;
        };
        if (geometry == null) return new Descriptor(type, offset, -1, 0);
        if (first % geometry[0] != 0) throw ScanIssue.invalid("PARTIAL_BLOCK");
        long blocks = Math.multiplyExact(first / geometry[0], rows);
        return new Descriptor(type, offset, Math.multiplyExact(blocks, geometry[1]), blocks);
    }
    static long aligned(long value, int alignment) {
        long remainder = value % alignment;
        return remainder == 0 ? value : Math.addExact(value, alignment - remainder);
    }
}
