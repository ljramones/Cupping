package org.dynamisengine.cupping;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Properties;

final class Rules {
    static final String DIGEST = "e4d956f7d464a903b29ce488f686949b4299e63ad202cac5789a5059bc492607";
    static final String OVERRIDE;
    static final byte[] IMAGE;
    static {
        try (var in = Rules.class.getResourceAsStream("rules.properties")) {
            if (in == null) throw new IOException("MISSING_RULES");
            byte[] bytes = in.readAllBytes();
            if (!Wire.sha256(bytes).equals(DIGEST)) throw new IOException("RULE_PIN");
            var p = new Properties();
            p.load(new java.io.StringReader(new String(bytes, StandardCharsets.UTF_8)));
            OVERRIDE = p.getProperty("template.override");
            IMAGE = HexFormat.of().parseHex(p.getProperty("image.header"));
        } catch (IOException e) { throw new ExceptionInInitializerError(e); }
    }
    static void verify() { /* Class initialization verifies the installed bundle. */ }
}
