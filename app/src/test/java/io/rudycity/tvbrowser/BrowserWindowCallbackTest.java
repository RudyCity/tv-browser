package io.rudycity.tvbrowser;

import android.view.Window;

import org.junit.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

public final class BrowserWindowCallbackTest {
    private static final class RecordingCallback {
        final List<Method> calls = new ArrayList<>();
        Object[] arguments;
        boolean result = true;
        final Window.Callback callback = (Window.Callback) Proxy.newProxyInstance(
                Window.Callback.class.getClassLoader(), new Class<?>[] { Window.Callback.class },
                (proxy, method, args) -> {
                    calls.add(method);
                    arguments = args;
                    return method.getReturnType() == boolean.class ? result : null;
                });
    }

    @Test public void handledKeyNeverReachesOriginal() {
        RecordingCallback original = new RecordingCallback();
        AtomicInteger calls = new AtomicInteger();
        BrowserWindowCallback wrapper = new BrowserWindowCallback(original.callback, event -> {
            calls.incrementAndGet();
            return true;
        });
        assertTrue(wrapper.dispatchKeyEvent(null));
        assertEquals(1, calls.get());
        assertTrue(original.calls.isEmpty());
    }

    @Test public void unhandledKeyUsesOriginalExactlyOnceAndReturnsItsResult() {
        for (boolean result : new boolean[] { true, false }) {
            RecordingCallback original = new RecordingCallback();
            original.result = result;
            AtomicInteger calls = new AtomicInteger();
            BrowserWindowCallback wrapper = new BrowserWindowCallback(original.callback, event -> {
                calls.incrementAndGet();
                return false;
            });
            assertEquals(result, wrapper.dispatchKeyEvent(null));
            assertEquals(1, calls.get());
            assertEquals(1, original.calls.size());
            assertEquals("dispatchKeyEvent", original.calls.get(0).getName());
            assertArrayEquals(new Object[] { null }, original.arguments);
        }
    }

    @Test public void allOtherPlatformCallbacksForwardWithoutKeyInterception() throws Exception {
        RecordingCallback original = new RecordingCallback();
        BrowserWindowCallback wrapper = new BrowserWindowCallback(original.callback, event -> {
            fail("Non-key callback reached browser key handler");
            return false;
        });
        int tested = 0;
        for (Method method : Window.Callback.class.getMethods()) {
            if (method.getName().equals("dispatchKeyEvent")) continue;
            Class<?>[] types = method.getParameterTypes();
            Object[] args = new Object[types.length];
            for (int i = 0; i < types.length; i++) {
                if (types[i] == int.class) args[i] = 29 + i;
                else if (types[i] == boolean.class) args[i] = Boolean.TRUE;
                else if (types[i] == List.class) args[i] = new ArrayList<>();
            }
            original.calls.clear();
            original.arguments = null;
            Object result = method.invoke(wrapper, args);
            assertEquals(method.getName(), 1, original.calls.size());
            assertEquals(method, original.calls.get(0));
            assertArrayEquals(args, original.arguments == null ? new Object[0] : original.arguments);
            assertEquals(method.getReturnType() == boolean.class ? Boolean.TRUE : null, result);
            tested++;
        }
        assertEquals(24, tested);
    }
}
