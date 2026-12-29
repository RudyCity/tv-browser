package io.rudycity.tvbrowser;

/** Main-thread ownership of a renderer custom view; callbacks may reenter on exit. */
final class FullscreenSession<T> {
    static final class Entry<T> {
        final T view;
        private Runnable close;
        Entry(T view, Runnable close) { this.view = view; this.close = close; }
        void finish() {
            Runnable action = close;
            close = null;
            if (action != null) action.run();
        }
    }

    private Entry<T> current;

    boolean begin(T view, Runnable close) {
        if (current != null) {
            if (close != null) close.run();
            return false;
        }
        current = new Entry<>(view, close);
        return true;
    }

    boolean active() { return current != null; }

    Entry<T> take() {
        Entry<T> old = current;
        current = null;
        return old;
    }
}
