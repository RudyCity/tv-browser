package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class PdfAvailabilityTest {
    @Test public void homeRejectsEvenStaleWebAddress() {
        assertEquals("Open a webpage first", PdfAvailability.pageReason(true, "https://example.test"));
    }
    @Test public void requiresValidWebAddress() {
        for (String url : new String[] {null, "", "about:blank", "file:///page", "https://user:secret@example.test"})
            assertNotNull(PdfAvailability.pageReason(false, url));
    }
    @Test public void realWebPagesDeferToActualProvider() {
        assertNull(PdfAvailability.pageReason(false, "https://example.test"));
        assertNull(PdfAvailability.pageReason(false, "http://example.test"));
    }
}
