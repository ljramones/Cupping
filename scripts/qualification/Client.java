import java.nio.file.Path;
import org.dynamisengine.cupping.*;

public class Client {
    public static void main(String[] args) throws Exception {
        Path ref = args.length == 2 ? Path.of(args[1]) : null;
        var result = new Cupping().scan(new ScanRequest(Path.of(args[0]),ref));
        byte[] report = result.canonicalJson().orElseThrow();
        int exit = result.outcome().exitCode();
        ReportVerifier.verify(report,exit);
        System.out.write(report);
        System.exit(exit);
    }
}
