package io.rudycity.tvbrowser;

import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import static org.junit.Assert.*;

public final class TabRestorePolicyTest {
    private static TabRestorePolicy.Tab tab(boolean home, String url, boolean selected) {
        return new TabRestorePolicy.Tab(false, home, url, selected);
    }

    @Test public void homeRestoresAsHome() {
        TabRestorePolicy.Snapshot result = TabRestorePolicy.snapshot(Arrays.asList(
                tab(true, "https://example.org/previous", true)));
        assertEquals(Collections.singletonList(""), result.urls());
        assertEquals("", result.urlAtSelection());
    }

    @Test public void latestRequestedAddressIsSaved() {
        TabRestorePolicy.Snapshot result = TabRestorePolicy.snapshot(Arrays.asList(
                tab(false, "https://example.org/first", false),
                tab(false, "https://example.org/pending", true)));
        assertEquals(Arrays.asList("https://example.org/first", "https://example.org/pending"),
                result.urls());
        assertEquals(1, result.selected());
        assertEquals("https://example.org/pending", result.urlAtSelection());
    }

    @Test public void selectionTracksRestorableTabs() {
        TabRestorePolicy.Snapshot result = TabRestorePolicy.snapshot(Arrays.asList(
                tab(false, "https://example.org/first", false),
                new TabRestorePolicy.Tab(true, true, null, false),
                tab(false, "https://example.org/last", true)));
        assertEquals(2, result.urls().size());
        assertEquals(1, result.selected());
    }

    @Test public void selectedExcludedTabReturnsToFirstRestorableTab() {
        TabRestorePolicy.Snapshot result = TabRestorePolicy.snapshot(Arrays.asList(
                tab(false, "https://example.org/first", false),
                new TabRestorePolicy.Tab(true, true, null, true)));
        assertEquals(0, result.selected());
        assertEquals("https://example.org/first", result.urlAtSelection());
    }

    @Test public void emptyAndMissingAddressesAreSafe() {
        TabRestorePolicy.Snapshot empty = TabRestorePolicy.snapshot(Collections.emptyList());
        assertTrue(empty.urls().isEmpty());
        assertEquals("", empty.urlAtSelection());
        assertEquals(Arrays.asList("", ""), TabRestorePolicy.snapshot(Arrays.asList(
                tab(false, null, false), tab(false, "", true))).urls());
    }

    @Test public void selectionClampsToSuccessfullyRestoredTabs() {
        assertEquals(-1, TabRestorePolicy.selectedIndex(3, 0));
        assertEquals(0, TabRestorePolicy.selectedIndex(-7, 3));
        assertEquals(2, TabRestorePolicy.selectedIndex(99, 3));
        assertEquals(1, TabRestorePolicy.selectedIndex(1, 3));
    }
}
