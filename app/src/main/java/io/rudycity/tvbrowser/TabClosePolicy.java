package io.rudycity.tvbrowser;

/**
 * Picks the tab to activate after one closes. The tab that was active before
 * the closed one wins, so closing a fresh tab returns to the page the user came
 * from instead of a strip neighbour. When that tab is already gone, the tab
 * that slid into the closed slot takes over, and -1 means no tab is left.
 */
public final class TabClosePolicy {
    private TabClosePolicy() { }

    public static int targetIndex(int closedIndex, int remainingCount, int previousActiveIndex) {
        if (remainingCount <= 0) return -1;
        if (previousActiveIndex >= 0 && previousActiveIndex < remainingCount) {
            return previousActiveIndex;
        }
        return Math.min(Math.max(0, closedIndex), remainingCount - 1);
    }
}
