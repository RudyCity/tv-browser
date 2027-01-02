package io.rudycity.tvbrowser;

import static org.junit.Assert.*;
import org.junit.Test;

public class McpConfigPolicyTest {
    @Test public void blankTokenNormalizesToEmptyForEphemeralMode() {
        assertEquals("", McpConfigPolicy.normalizeToken(null));
        assertEquals("", McpConfigPolicy.normalizeToken(""));
        assertEquals("", McpConfigPolicy.normalizeToken("   \t  "));
        assertTrue(McpConfigPolicy.isValidToken(""));
    }

    @Test public void validTokenAcceptsPrintableAsciiWithinBounds() {
        String valid = "rudy_mcp_secret_0123456789abcdef_XYZ";
        assertEquals(valid, McpConfigPolicy.normalizeToken("  " + valid + "  "));
        assertTrue(McpConfigPolicy.isValidToken(valid));
        String min = McpConfigPolicy.generateHexToken();
        assertEquals(64, min.length());
        assertEquals(min, McpConfigPolicy.normalizeToken(min));
        assertNotEquals(min, McpConfigPolicy.generateHexToken());
    }

    @Test public void rejectsShortLongWhitespaceAndNonAsciiTokens() {
        assertNull(McpConfigPolicy.normalizeToken("too-short-secret"));
        assertNull(McpConfigPolicy.normalizeToken("has space inside 0123456789abcdef0123456789"));
        assertNull(McpConfigPolicy.normalizeToken("non-ascii-\u00e9-0123456789abcdef0123456789"));
        assertNull(McpConfigPolicy.normalizeToken("ctrl-\n-0123456789abcdef0123456789abcdef"));
        StringBuilder tooLong = new StringBuilder();
        for (int i = 0; i < McpConfigPolicy.MAX_TOKEN_LENGTH + 1; i++) tooLong.append('a');
        assertNull(McpConfigPolicy.normalizeToken(tooLong.toString()));
        assertFalse(McpConfigPolicy.isValidToken("short"));
    }

    @Test public void tokenSummaryDistinguishesModes() {
        assertTrue(McpConfigPolicy.tokenSummary(true).toLowerCase().contains("encrypted"));
        assertTrue(McpConfigPolicy.tokenSummary(false).toLowerCase().contains("ephemeral"));
    }
}
