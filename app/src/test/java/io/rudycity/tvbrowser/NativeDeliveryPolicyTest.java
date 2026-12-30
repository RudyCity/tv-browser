package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class NativeDeliveryPolicyTest {
    private static final String M = "gecko_feature";
    @Test public void noSimulationAsRealMount() {
        assertFalse(NativeDeliveryPolicy.ready(true, new String[] {"config.x86_64"}, M, true, true));
    }
    @Test public void actualMountAndLibrariesRequired() {
        String[] splits = {M, M + ".config.x86_64"};
        assertTrue(NativeDeliveryPolicy.ready(true, splits, M, true, true));
        assertFalse(NativeDeliveryPolicy.ready(false, splits, M, true, true));
        assertFalse(NativeDeliveryPolicy.ready(true, splits, M, false, true));
        assertFalse(NativeDeliveryPolicy.ready(true, splits, M, true, false));
    }
    @Test public void missingOrWrongModuleRejected() {
        assertFalse(NativeDeliveryPolicy.mounted(null, M));
        assertFalse(NativeDeliveryPolicy.mounted(new String[] {M + ".config.x86_64"}, M));
        assertFalse(NativeDeliveryPolicy.mounted(new String[] {M}, null));
    }
}
