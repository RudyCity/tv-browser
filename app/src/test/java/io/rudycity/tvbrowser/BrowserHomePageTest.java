package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public final class BrowserHomePageTest {
    @Test public void tvStartPagePreservesEveryRealDestinationAndFocus() {
        String html = BrowserHomePage.render(true, false, "Start browsing", "Choose a website",
                "Quick access", "D-pad navigation");
        for (String url : new String[]{"https://www.google.com/", "https://www.youtube.com/",
                "https://www.wikipedia.org/", "https://www.bing.com/"}) {
            assertTrue(html.contains("href='" + url + "'"));
        }
        assertTrue(html.contains("class='tv'"));
        assertTrue(html.contains("a:focus"));
        assertTrue(html.contains("outline:3px"));
        assertFalse(html.contains("<script"));
    }

    @Test public void translatedStartPageEscapesLabelsAndUsesCorrectLanguage() {
        String html = BrowserHomePage.render(false, true, "Mulai < &", "Pilih situs",
                "Akses 'cepat'", "Menu");
        assertTrue(html.contains("lang='id'"));
        assertTrue(html.contains("class='touch'"));
        assertTrue(html.contains("Mulai &lt; &amp;"));
        assertTrue(html.contains("Akses &#39;cepat&#39;"));
    }
}
