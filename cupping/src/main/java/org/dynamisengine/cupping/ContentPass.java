package org.dynamisengine.cupping;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.security.MessageDigest;
import java.util.Arrays;

/** A single ordered pass hashes every byte and runs checks only on validated spans. */
final class ContentPass {
    private static final int IMAGE_BYTES = 24;
    private final Source source;
    private final Evidence out;
    private final MessageDigest digest = Wire.digest();
    private final byte[] buffer;
    private final int window;
    private long cursor;

    ContentPass(Source source, Evidence out) {
        this.source = source;
        this.out = out;
        window = out.limits.window();
        buffer = new byte[window + IMAGE_BYTES];
    }

    String run(Directory.Layout layout) throws IOException {
        var region = out.check("region");
        var weight = out.check("weight");
        if (layout == null || layout.unknown()) {
            if (layout != null) {
                region.note("GAP","UNKNOWN_TENSOR_EXTENT");
                weight.note("GAP","UNKNOWN_TENSOR_EXTENT");
            }
            span(source.size,null,"",null);
        } else {
            span(layout.headerEnd(),null,"",null);
            span(layout.dataStart(),region,"PADDING",null);
            for (var t : layout.tensors()) {
                long aligned = Directory.aligned(cursor,layout.alignment());
                span(Math.min(t.start(),aligned),region,"PADDING",null);
                span(t.start(),region,"UNEXPECTED_GAP",null);
                if (t.type() == 8) {
                    weight.record("GAP","UNSUPPORTED_TENSOR_TYPE",t.start(),t.length(),"Q8_0",null);
                    span(t.start() + t.length(),null,"",null);
                } else {
                    span(t.start() + t.length(),weight,"TENSOR",t);
                    weight.record("INFO","TENSOR_CHECKED",t.start(),t.length(),
                            typeName(t.type()) + "/" + t.blocks(),null);
                }
            }
            span(Math.min(source.size,Directory.aligned(cursor,layout.alignment())),region,"PADDING",null);
            span(source.size,region,"TRAILING_BYTES",null);
            if (!region.started) region.na("NO_REGION");
            if (!weight.started) weight.na("NO_TENSORS");
        }
        source.verify();
        return Wire.hex(digest.digest());
    }

    private static String typeName(int type) {
        return switch (type) {
            case 0 -> "F32";
            case 1 -> "F16";
            case 12 -> "Q4_K";
            case 14 -> "Q6_K";
            default -> throw new IllegalArgumentException("TENSOR_TYPE");
        };
    }

    private void span(long end, Evidence.Check check, String scope, Directory.Tensor tensor) throws IOException {
        if (cursor == end) return;
        long start = cursor;
        int carry = 0;
        boolean padding = scope.equals("PADDING");
        long firstNonzero = -1;
        if (check != null) {
            check.started = true;
            if (!padding && tensor == null)
                check.record("REVIEW",scope,start,end-start,null,null);
        }
        while (cursor < end) {
            int n = (int)Math.min(window,end-cursor);
            source.read(cursor,ByteBuffer.wrap(buffer,carry,n));
            digest.update(buffer,carry,n);
            if (check != null) {
                findImages(check, cursor-carry, carry+n);
                if (padding && firstNonzero < 0) {
                    for (int i = carry; i < carry+n; i++) if (buffer[i] != 0) {
                        firstNonzero = cursor+i-carry;
                        break;
                    }
                }
                if (tensor != null && tensor.type() == 12) {
                    scales(check,start,144,0,cursor-carry,carry,n);
                    scales(check,start,144,2,cursor-carry,carry,n);
                } else if (tensor != null && tensor.type() == 14) {
                    scales(check,start,210,208,cursor-carry,carry,n);
                }
                check.covered += n;
                int keep = Math.min(IMAGE_BYTES-1,carry+n);
                System.arraycopy(buffer,carry+n-keep,buffer,0,keep);
                carry = keep;
            }
            cursor += n;
        }
        if (firstNonzero >= 0) check.record("REVIEW","NONZERO_PADDING",firstNonzero,1,null,null);
        if (padding && check != null) check.record("INFO","PADDING_CHECKED",start,end-start,null,null);
    }

    private void findImages(Evidence.Check check, long origin, int n) {
        for (int i = 0; i <= n-IMAGE_BYTES; i++) {
            if (buffer[i] != Rules.IMAGE[0] || !Arrays.equals(buffer,i,i+16,Rules.IMAGE,0,16)) continue;
            // A PNG header plus the IHDR length, type and two positive 31-bit dimensions.
            if (positiveDimension(i+16) && positiveDimension(i+20))
                check.record("REVIEW","PNG_HEADER",origin+i,IMAGE_BYTES,null,null);
        }
    }
    private boolean positiveDimension(int at) {
        return buffer[at] >= 0 && (buffer[at] | buffer[at+1] | buffer[at+2] | buffer[at+3]) != 0;
    }

    private void scales(Evidence.Check check, long start, int block, int offset,
                        long origin, int carry, int n) {
        // Charge each little-endian half exactly once, when its high byte first arrives.
        long relative = origin + carry - start;
        long nextHigh = relative + Math.floorMod(offset + 1 - relative,block);
        for (long i = nextHigh - (origin-start); i < carry+n; i += block) {
            int high = (int)i;
            if ((buffer[high] & 0x7c) == 0x7c)
                check.record("REVIEW","NONFINITE_BLOCK_SCALE",origin+i-1,2,null,null);
        }
    }
}
