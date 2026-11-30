package io.rudycity.tvbrowser;

/**
 * Picks the tab to activate after one closes. A tab opened from another tab
 * returns there, so closing a fresh tab never jumps to a strip neighbour the
 * user was not looking at. When the opener is already gone the tab that slid
 * into the closed slot takes over, and -1 means no tab is left.
 */
public final class TabClosePolicy {
    private TabClosePolicy() { }

    public static int targetIndex(int closedIndex, int remainingCount, int openerIndex) {
        if (remainingCount <= 0) return -1;
        if (openerIndex >= 0 && openerIndex < remainingCount) return openerIndex;
        return Math.min(Math.max(0, closedIndex), remainingCount - 1);
    }
}
