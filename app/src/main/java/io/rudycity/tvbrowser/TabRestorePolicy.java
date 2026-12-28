package io.rudycity.tvbrowser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class TabRestorePolicy {
    private TabRestorePolicy() {}

    static final class Tab {
        final boolean privateMode;
        final boolean home;
        final String url;
        final boolean selected;

        Tab(boolean privateMode, boolean home, String url, boolean selected) {
            this.privateMode = privateMode;
            this.home = home;
            this.url = url;
            this.selected = selected;
        }
    }

    static final class Snapshot {
        private final List<String> urls;
        private final int selected;

        Snapshot(List<String> urls, int selected) {
            this.urls = Collections.unmodifiableList(new ArrayList<>(urls));
            this.selected = selected;
        }

        List<String> urls() { return urls; }
        int selected() { return selected; }
        String urlAtSelection() { return urls.isEmpty() ? "" : urls.get(selected); }
    }

    static Snapshot snapshot(List<Tab> tabs) {
        List<String> urls = new ArrayList<>();
        int selected = 0;
        for (Tab tab : tabs) {
            if (tab.privateMode) continue;
            if (tab.selected) selected = urls.size();
            // The controller records navigation intent; the renderer may still report the previous page.
            urls.add(!tab.home && UrlTools.isWebUrl(tab.url) ? tab.url : "");
        }
        return new Snapshot(urls, selected);
    }

    static int selectedIndex(int requested, int restoredCount) {
        return restoredCount <= 0 ? -1 : Math.min(Math.max(0, requested), restoredCount - 1);
    }
}
