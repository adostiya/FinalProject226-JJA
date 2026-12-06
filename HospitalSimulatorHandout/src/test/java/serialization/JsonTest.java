package serialization;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class JsonTest {
    @Test
    void quotesJsonStringsAndNullConsistently() {
        assertEquals("\"quote: \\\" slash: \\\\ line:\\n tab:\\t\"", Json.quote("quote: \" slash: \\ line:\n tab:\t"));
        assertEquals("\"\\ud800x\\udc00\"", Json.quote("\ud800x\udc00"));
        assertEquals("null", Json.quote(null));
    }
}
