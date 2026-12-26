import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import org.dynamisengine.cupping.*;

class Baseline {
    public static void main(String[] args) throws Exception {
        var result = new Cupping().scan(new ScanRequest(Path.of(args[0]),null));
        var json = new String(result.canonicalJson().orElseThrow(),StandardCharsets.UTF_8);
        if (!json.contains("\"sha256\":\"667b0c1932bc6ffc593ed1d03f895bf2dc8dc6df21db3042284a6f4416b06a29\"")
                || !json.contains("\"bytes\":\"4920738944\"") || !json.contains("\"covered\":\"292\""))
            throw new AssertionError("Qualified identity or tensor count differs");
        System.out.println("Verified 4920738944 bytes and 292 tensors. Outcome " + result.outcome());
    }
}
