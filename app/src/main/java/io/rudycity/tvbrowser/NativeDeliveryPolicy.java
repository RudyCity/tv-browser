package io.rudycity.tvbrowser;

/** Android must really mount the signed native feature, not merely emulate it. */
final class NativeDeliveryPolicy {
    private NativeDeliveryPolicy() {}

    static boolean mounted(String[] splits, String module) {
        if (splits == null || module == null) return false;
        for (String split : splits) if (module.equals(split)) return true;
        return false;
    }

    static boolean ready(boolean installed, String[] splits, String module,
                         boolean mozglue, boolean xul) {
        return installed && mounted(splits, module) && mozglue && xul;
    }
}
