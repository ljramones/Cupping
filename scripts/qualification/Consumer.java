import java.util.Objects;
import org.dynamisengine.cupping.ReportVerifier;

/** Standalone contract test client. Trusted pins arrive independently from the candidate report. */
public class Consumer {
    public static void main(String[] args) throws Exception {
        byte[] bytes = System.in.readNBytes((8 << 20) + 1);
        try {
            var v = ReportVerifier.verify(bytes,Integer.parseInt(args[0]));
            if (!Objects.equals(v.artifactDigest(),args[1]) || !v.build().equals(args[2])
                    || !v.rules().equals(args[3]) || !v.limits().equals(args[4])
                    || !Objects.equals(v.reference(),args[5].equals("-") ? null : args[5]))
                throw new java.io.IOException("PIN_MISMATCH");
            System.out.print(v.exitCode() == 0 ? "EVIDENCE_COMPLETE" : "REVIEW_OR_HOLD");
        } catch (java.io.IOException e) {
            System.exit(1);
        }
    }
}
