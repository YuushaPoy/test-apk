package io.bambosan.mbloader.launcherUtils;

/** JNI bridge for an authorized CustomBuffers native module. */
public final class NativeMods {
    static {
        try { System.loadLibrary("mods"); }
        catch (UnsatisfiedLinkError ignored) { }
    }
    private NativeMods() { }
    public static native boolean customBuffers();

    public static boolean installIfEnabled() {
        if (!"true".equals(System.getProperty("rdl.customBuffers", "true"))) return false;
        try { return customBuffers(); }
        catch (UnsatisfiedLinkError ignored) { return false; }
    }
}
