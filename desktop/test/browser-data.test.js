import test from "node:test";
import assert from "node:assert/strict";
import {
  DEFAULT_SETTINGS,
  addBookmark,
  clearDownloads,
  clearHistory,
  clearSession,
  getBookmarks,
  getDownloads,
  getHistory,
  getSession,
  getSettings,
  isBookmarked,
  markInterruptedDownloads,
  normalizeDownloadRecord,
  normalizeSession,
  normalizeSettings,
  normalizeStoredUrl,
  recordDownload,
  recordVisit,
  removeBookmark,
  saveSession,
  updateHistoryTitle,
  updateSettings,
  upsertDownload
} from "../src/browser-data.js";

function createStorage(initial = {}) {
  const values = new Map(Object.entries(initial));
  return {
    getItem(key) {
      return values.has(key) ? values.get(key) : null;
    },
    setItem(key, value) {
      values.set(key, String(value));
    },
    removeItem(key) {
      values.delete(key);
    }
  };
}

test("stored URLs accept only HTTP and HTTPS", () => {
  assert.equal(normalizeStoredUrl("https://example.com/path"), "https://example.com/path");
  assert.equal(normalizeStoredUrl("http://localhost:3000"), "http://localhost:3000/");
  assert.equal(normalizeStoredUrl("javascript:alert(1)"), null);
  assert.equal(normalizeStoredUrl("file:///etc/passwd"), null);
  assert.equal(normalizeStoredUrl("not a URL"), null);
});

test("bookmarks are persistent, unique by URL, and removable", () => {
  const storage = createStorage();

  assert.equal(addBookmark("https://example.com", "Example", storage, 100), true);
  assert.equal(addBookmark("https://example.com/", "Updated title", storage, 200), true);
  assert.equal(getBookmarks(storage).length, 1);
  assert.equal(getBookmarks(storage)[0].title, "Updated title");
  assert.equal(getBookmarks(storage)[0].createdAt, 100);
  assert.equal(isBookmarked("https://example.com/", storage), true);
  assert.equal(removeBookmark("https://example.com", storage), true);
  assert.equal(isBookmarked("https://example.com", storage), false);
});

test("bookmark writes reject non-web destinations", () => {
  const storage = createStorage();
  assert.equal(addBookmark("javascript:alert(1)", "Unsafe", storage), false);
  assert.deepEqual(getBookmarks(storage), []);
});

test("history records visits, counts repeat visits, and updates titles", () => {
  const storage = createStorage();

  assert.equal(recordVisit("https://example.com", "Example", storage, 100), true);
  assert.equal(recordVisit("https://example.com/", "Example home", storage, 200), true);
  assert.equal(updateHistoryTitle("https://example.com", "Final title", storage), true);

  const history = getHistory(storage);
  assert.equal(history.length, 1);
  assert.equal(history[0].visits, 2);
  assert.equal(history[0].visitedAt, 200);
  assert.equal(history[0].title, "Final title");
});

test("history stores only safe web URLs and can be cleared", () => {
  const storage = createStorage();

  assert.equal(recordVisit("file:///private.txt", "Private file", storage), false);
  assert.equal(getHistory(storage).length, 0);
  recordVisit("https://example.com", "Example", storage, 100);
  assert.equal(clearHistory(storage), true);
  assert.deepEqual(getHistory(storage), []);
});

test("download activity records completion status and can be cleared", () => {
  const storage = createStorage();

  assert.equal(recordDownload({
    url: "https://example.com/report.pdf",
    path: "/downloads/report.pdf",
    success: true
  }, storage, 500), true);
  assert.equal(recordDownload({
    url: "https://example.com/broken.zip",
    path: "",
    success: false
  }, storage, 600), true);

  const downloads = getDownloads(storage);
  assert.equal(downloads.length, 2);
  assert.equal(downloads[0].success, false);
  assert.equal(downloads[1].path, "/downloads/report.pdf");
  assert.equal(clearDownloads(storage), true);
  assert.deepEqual(getDownloads(storage), []);
});

test("malformed stored collections recover as empty collections", () => {
  const storage = createStorage({
    "rudy.browser.desktop.bookmarks.v1": "{broken",
    "rudy.browser.desktop.history.v1": "null",
    "rudy.browser.desktop.downloads.v1": "42"
  });

  assert.deepEqual(getBookmarks(storage), []);
  assert.deepEqual(getHistory(storage), []);
  assert.deepEqual(getDownloads(storage), []);
});

test("settings default to the dark theme with Google search", () => {
  const storage = createStorage();
  const settings = getSettings(storage);

  assert.equal(settings.theme, "dark");
  assert.equal(settings.searchEngine, "google");
  assert.equal(settings.defaultZoom, 1);
  assert.equal(settings.startupUrl, "");
  assert.deepEqual(settings.permissions, {});
  assert.equal(DEFAULT_SETTINGS.theme, "dark");
});

test("settings default to English until another language is chosen", () => {
  const storage = createStorage();

  assert.equal(DEFAULT_SETTINGS.language, "en");
  assert.equal(getSettings(storage).language, "en");
  assert.equal(normalizeSettings(null).language, "en");
  assert.equal(normalizeSettings({ theme: "light" }).language, "en");
});

test("ad blocking is on until the user turns it off", () => {
  assert.equal(DEFAULT_SETTINGS.adBlock, true);
  assert.equal(getSettings(createStorage()).adBlock, true);
  assert.equal(normalizeSettings(null).adBlock, true);
  assert.equal(normalizeSettings({ adBlock: false }).adBlock, false);
  assert.equal(normalizeSettings({ adBlock: true }).adBlock, true);
});

test("an invalid stored ad block value falls back to enabled", () => {
  assert.equal(normalizeSettings({ adBlock: "no" }).adBlock, true);
  assert.equal(normalizeSettings({ adBlock: 0 }).adBlock, true);
  assert.equal(normalizeSettings({ adBlock: null }).adBlock, true);
});

test("the ad block choice survives a settings round trip", () => {
  const storage = createStorage();

  updateSettings({ adBlock: false }, storage);
  assert.equal(getSettings(storage).adBlock, false);

  updateSettings({ adBlock: true }, storage);
  assert.equal(getSettings(storage).adBlock, true);
});

test("settings saved before the language existed fall back to English", () => {
  const storage = createStorage({
    "rudy.browser.desktop.settings.v1": JSON.stringify({
      theme: "light",
      searchEngine: "bing",
      startupUrl: "https://example.com/start",
      defaultZoom: 1.25,
      permissions: { "https://example.com": ["camera"] }
    })
  });

  const settings = getSettings(storage);
  assert.equal(settings.language, "en");
  assert.equal(settings.theme, "light");
  assert.equal(settings.searchEngine, "bing");
});

test("the language choice is validated and persisted", () => {
  const storage = createStorage();

  assert.equal(normalizeSettings({ language: "id" }).language, "id");
  assert.equal(normalizeSettings({ language: "ID" }).language, "id");
  assert.equal(normalizeSettings({ language: "  en  " }).language, "en");
  assert.equal(normalizeSettings({ language: "fr" }).language, "en");
  assert.equal(normalizeSettings({ language: 42 }).language, "en");
  assert.equal(normalizeSettings({ language: null }).language, "en");

  assert.equal(updateSettings({ language: "id" }, storage).language, "id");
  assert.equal(getSettings(storage).language, "id");

  assert.equal(updateSettings({ language: "de" }, storage).language, "en");
  assert.equal(getSettings(storage).language, "en");
});

test("settings are validated before they are stored", () => {
  const storage = createStorage();

  const applied = updateSettings({
    theme: "light",
    searchEngine: "duckduckgo",
    startupUrl: "https://example.com/start",
    defaultZoom: 1.25
  }, storage);

  assert.equal(applied.theme, "light");
  assert.equal(applied.searchEngine, "duckduckgo");
  assert.equal(applied.startupUrl, "https://example.com/start");
  assert.equal(applied.defaultZoom, 1.25);
  assert.equal(getSettings(storage).theme, "light");
});

test("settings reject unsupported themes, schemes, and zoom values", () => {
  const settings = normalizeSettings({
    theme: "neon",
    searchEngine: "yandex",
    startupUrl: "file:///etc/passwd",
    defaultZoom: 99,
    permissions: {
      "https://example.com": ["microphone", "not a kind", 42],
      "file:///tmp": ["camera"],
      "javascript:alert(1)": ["camera"]
    }
  });

  assert.equal(settings.theme, "dark");
  assert.equal(settings.searchEngine, "google");
  assert.equal(settings.startupUrl, "");
  assert.equal(settings.defaultZoom, 3);
  assert.deepEqual(settings.permissions, { "https://example.com": ["microphone"] });
});

test("permission origins are reduced to a bare origin", () => {
  const settings = normalizeSettings({
    permissions: { "https://example.com:8443/path?q=1": ["camera"] }
  });

  assert.deepEqual(settings.permissions, { "https://example.com:8443": ["camera"] });
});

test("session restore keeps only web URLs and never private tabs", () => {
  const storage = createStorage();

  assert.equal(saveSession([
    { url: "https://example.com/one", title: "One", zoom: 1.25, private: false },
    { url: "https://example.com/two", private: true },
    { url: "javascript:alert(1)" }
  ], 1, storage), true);

  const session = getSession(storage);
  assert.deepEqual(session.tabs, [{ url: "https://example.com/one", title: "One", zoom: 1.25 }]);
  assert.equal(session.activeIndex, 0);
});

test("session restore keeps zoom inside the supported range", () => {
  const storage = createStorage();

  saveSession([
    { url: "https://example.com/one", zoom: 99 },
    { url: "https://example.com/two", zoom: "not a number" }
  ], 0, storage);

  const session = getSession(storage);
  assert.equal(session.tabs[0].zoom, 3);
  assert.equal(session.tabs[1].zoom, 1);
});

test("session normalization clamps the active index", () => {
  assert.deepEqual(normalizeSession({ tabs: [], activeIndex: 5 }), { tabs: [], activeIndex: 0 });
  assert.deepEqual(
    normalizeSession({ tabs: [{ url: "https://a.example" }, { url: "https://b.example", title: "B" }], activeIndex: 9 }),
    {
      tabs: [
        { url: "https://a.example/", title: "", zoom: 1 },
        { url: "https://b.example/", title: "B", zoom: 1 }
      ],
      activeIndex: 1
    }
  );
});

test("clearing the session leaves nothing to restore", () => {
  const storage = createStorage();

  saveSession([{ url: "https://example.com" }], 0, storage);
  assert.equal(clearSession(storage), true);
  assert.deepEqual(getSession(storage), { tabs: [], activeIndex: 0 });
});

test("legacy download records derive their status from success", () => {
  const storage = createStorage({
    "rudy.browser.desktop.downloads.v1": JSON.stringify([
      { url: "https://example.com/ok.pdf", path: "/d/ok.pdf", success: true, completedAt: 200 },
      { url: "https://example.com/bad.zip", path: "", success: false, completedAt: 100 }
    ])
  });

  const downloads = getDownloads(storage);
  assert.equal(downloads.length, 2);
  assert.equal(downloads[0].status, "completed");
  assert.equal(downloads[1].status, "failed");
  assert.equal(downloads[0].received, 0);
  assert.equal(downloads[0].total, null);
  assert.equal(downloads[0].updatedAt, 200);
});

test("a progress record replaces the same download id", () => {
  const storage = createStorage();

  assert.equal(upsertDownload({
    id: 7,
    url: "https://example.com/big.iso",
    path: "/d/big.iso",
    received: 10,
    total: 100,
    status: "running"
  }, storage, 1000), true);

  assert.equal(upsertDownload({
    id: 7,
    url: "https://example.com/big.iso",
    path: "/d/big.iso",
    received: 60,
    total: 100,
    status: "paused"
  }, storage, 2000), true);

  const downloads = getDownloads(storage);
  assert.equal(downloads.length, 1);
  assert.equal(downloads[0].status, "paused");
  assert.equal(downloads[0].received, 60);
  assert.equal(downloads[0].updatedAt, 2000);
});

test("download records reject non-web URLs", () => {
  const storage = createStorage();

  assert.equal(upsertDownload({ url: "file:///etc/passwd", status: "completed" }, storage), false);
  assert.deepEqual(getDownloads(storage), []);
});

test("unfinished downloads become interrupted on the next start", () => {
  const storage = createStorage();

  upsertDownload({ id: 1, url: "https://example.com/a.iso", status: "running" }, storage, 100);
  upsertDownload({ id: 2, url: "https://example.com/b.iso", status: "paused" }, storage, 200);
  upsertDownload({ id: 3, url: "https://example.com/c.iso", status: "completed" }, storage, 300);

  assert.equal(markInterruptedDownloads(storage, 400), 2);

  const downloads = getDownloads(storage);
  const byId = new Map(downloads.map(entry => [String(entry.id), entry]));
  assert.equal(byId.get("1").status, "interrupted");
  assert.equal(byId.get("2").status, "interrupted");
  assert.equal(byId.get("3").status, "completed");
  assert.equal(byId.get("1").success, false);
  assert.equal(markInterruptedDownloads(storage, 500), 0);
});

test("download normalization ignores malformed entries", () => {
  assert.equal(normalizeDownloadRecord(null), null);
  assert.equal(normalizeDownloadRecord("nope"), null);
  assert.equal(normalizeDownloadRecord({ url: "javascript:alert(1)" }), null);
  assert.equal(normalizeDownloadRecord([]), null);
});
