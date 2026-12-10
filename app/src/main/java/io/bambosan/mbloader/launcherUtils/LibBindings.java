package io.bambosan.mbloader.launcherUtils;

import java.io.File;
import java.nio.file.Files;

/** JNI bridge for the user's supplied MBL2 library. */
public final class LibBindings {
    static {
        try { System.loadLibrary("mtbinloader2"); }
        catch (UnsatisfiedLinkError ignored) { }
    }
    private LibBindings() { }
    public static native void addCustomFile(String name, byte[] contents);

    public static void bootstrapPendingFiles() {
        String path = System.getProperty("rdl.pendingDir", "");
        if (path.isEmpty()) return;
        File[] files = new File(path).listFiles();
        if (files == null) return;
        for (File file : files) {
            if (!file.isFile()) continue;
            try { addCustomFile(file.getName(), Files.readAllBytes(file.toPath())); }
            catch (Throwable ignored) { }
        }
    }
}
