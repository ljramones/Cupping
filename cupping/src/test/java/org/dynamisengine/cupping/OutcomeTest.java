package org.dynamisengine.cupping;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.assertEquals;

class OutcomeTest {
    @ParameterizedTest
    @CsvSource({
        "false,false,false,true,0", "false,false,true,true,3",
        "false,true,false,true,2",  "false,true,true,true,2",
        "true,false,false,true,1",  "true,false,true,true,1",
        "true,true,false,true,1",   "true,true,true,true,1",
        "false,false,false,false,3"
    })
    void exitPrecedence(boolean failed, boolean findings, boolean gaps, boolean fullIdentity, int exit) {
        assertEquals(exit, Outcome.of(failed, findings, gaps, fullIdentity).exitCode());
    }
}
