package io.rudycity.tvbrowser;

import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.lang.reflect.Field;
import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

@RunWith(AndroidJUnit4.class)
public final class ModernPreviewCompatibilitySmokeTest {
    @Test public void previewTargetsAndroid15() {
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            app.onActivity(activity -> assertEquals(35, activity.getApplicationInfo().targetSdkVersion));
        }
    }

    @Test public void android15RootProtectsCutoutBarsAndIme() {
        assumeTrue(Build.VERSION.SDK_INT >= 35);
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            app.onActivity(activity -> {
                try {
                    Field field = MainActivity.class.getDeclaredField("root");
                    field.setAccessible(true);
                    View root = (View) field.get(activity);
                    int bars = WindowInsets.Type.systemBars();
                    int cutout = WindowInsets.Type.displayCutout();
                    int ime = WindowInsets.Type.ime();
                    WindowInsets synthetic = new WindowInsets.Builder()
                            .setInsets(bars, Insets.of(8, 24, 10, 48))
                            .setInsets(cutout, Insets.of(28, 40, 14, 0))
                            .setInsets(ime, Insets.of(0, 0, 0, 300))
                            .setVisible(bars | cutout | ime, true)
                            .build();
                    root.dispatchApplyWindowInsets(synthetic);
                    assertEquals(28, root.getPaddingLeft());
                    assertEquals(40, root.getPaddingTop());
                    assertEquals(14, root.getPaddingRight());
                    assertEquals(300, root.getPaddingBottom());
                    root.requestApplyInsets();
                } catch (ReflectiveOperationException error) {
                    throw new AssertionError(error);
                }
            });
        }
    }
}
