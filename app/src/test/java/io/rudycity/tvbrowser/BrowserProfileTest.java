package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public final class BrowserProfileTest {
    @Test public void originalUsesExactlyExistingPreferences() {
        assertEquals("tv_browser", BrowserProfile.preferencesName(BrowserProfile.DEFAULT));
        assertTrue(new BrowserProfile("default", "Default", 0).isDefault());
    }
    @Test public void sameDisplayNameNeverSharesStorage() {
        BrowserProfile a = BrowserProfile.create("Work", 0);
        BrowserProfile b = BrowserProfile.create("Work", 0);
        assertNotEquals(a.id, b.id);
        assertNotEquals(BrowserProfile.preferencesName(a.id), BrowserProfile.preferencesName(b.id));
        assertNotEquals(BrowserProfile.rendererName(a.id), BrowserProfile.rendererName(b.id));
    }
    @Test public void renameAndAvatarNeverChangeStorageIdentity() {
        BrowserProfile a = BrowserProfile.create("Work", 0);
        BrowserProfile b = new BrowserProfile(a.id, "Personal", 3);
        assertEquals(BrowserProfile.preferencesName(a.id), BrowserProfile.preferencesName(b.id));
        assertEquals(BrowserProfile.rendererName(a.id), BrowserProfile.rendererName(b.id));
        assertEquals("P", b.initials());
    }
    @Test public void emojiUsesCompleteCodePoint() {
        assertEquals("😀", BrowserProfile.create("😀 Work", 1).initials());
    }
    @Test(expected=IllegalArgumentException.class) public void blankNameRejected() {
        BrowserProfile.create("  ", 0);
    }
    @Test(expected=IllegalArgumentException.class) public void invalidColorRejected() {
        BrowserProfile.create("Work", -1);
    }
    @Test(expected=IllegalArgumentException.class) public void controlNameRejected() {
        BrowserProfile.create("Work\nBrowser", 1);
    }
    @Test(expected=IllegalArgumentException.class) public void oversizedNameRejected() {
        BrowserProfile.create("012345678901234567890123456789012", 1);
    }
    @Test(expected=IllegalArgumentException.class) public void traversalIdRejected() {
        BrowserProfile.preferencesName("../tv_browser");
    }
    @Test(expected=IllegalArgumentException.class) public void originalCannotBecomeNamedRenderer() {
        BrowserProfile.rendererName(BrowserProfile.DEFAULT);
    }
}