package org.dynamisengine.cupping;

import java.io.IOException;
import java.util.function.BooleanSupplier;

/** Stateless offline scanner. All mutable state belongs to one scan call. */
public final class Cupping {
    public static String buildId() { return Build.ID; }
    public static String rulesDigest() { Rules.verify(); return Rules.DIGEST; }
    public ScanResult scan(ScanRequest request) { return scan(request, () -> false); }

    public ScanResult scan(ScanRequest request, BooleanSupplier cancelled) {
        Rules.verify();
        Evidence out = new Evidence(request.limits());
        String active = "identity";
        try (Source source = new Source(request.file(), cancelled)) {
            out.size = source.size;
            active = "template.compare";
            Reference reference = request.reference() == null ? null : Reference.read(request.reference(),cancelled);
            if (reference != null) out.reference = reference.digest();
            active = "layout";
            Directory.Layout layout = null;
            var directoryCheck = out.check(active);
            try {
                layout = new Directory(source, request.limits()).parse();
                out.format = "GGUFv3-LE";
                directoryCheck.started = true;
                directoryCheck.covered = layout.tensors().size();
                if (layout.split()) directoryCheck.note("GAP","SPLIT_MODEL");
                if (layout.unknown()) directoryCheck.note("GAP","UNKNOWN_TENSOR_EXTENT");
            } catch (ArithmeticException e) {
                directoryCheck.note("INVALID","SIZE_OVERFLOW");
            } catch (ScanIssue e) {
                if (e.kind == ScanIssue.Kind.FAILED) throw e;
                directoryCheck.note(e.kind.name(), e.getMessage());
            }
            if (layout != null) Templates.inspect(layout,reference,out);
            active = "identity";
            var identity = out.check(active);
            out.hash = new ContentPass(source,out).run(layout);
            identity.started = true;
            identity.covered = source.size;
            if (reference != null && reference.artifact() != null && !out.hash.equals(reference.artifact()))
                identity.note("REVIEW","ARTIFACT_DIGEST_CHANGED");
        } catch (IOException | SecurityException e) {
            out.hash = null;
            out.failure = e instanceof ScanIssue issue ? issue.getMessage() : "IO_FAILURE";
            out.check(active).note("ERROR",out.failure);
            if (active.equals("identity")) {
                out.check("region").note("GAP","STREAM_INTERRUPTED");
                out.check("weight").note("GAP","STREAM_INTERRUPTED");
            }
        }
        return out.finish();
    }
}
