package dev.yuusha.rdlauncher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.graphics.Typeface;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class MainActivity extends Activity {
    private static final int PICK_MATERIAL = 4102;
    private static final int PICK_MCPACK = 4103;
    private static final String MC_PACKAGE = "com.mojang.minecraftpe";
    private TextView status;
    private Switch customBuffersSwitch;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        status("Ready. Minecraft Bedrock must already be installed.");
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(22), dp(28), dp(22), dp(24));
        root.setBackgroundColor(0xFF10151D);
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("RenderDragon Launcher");
        title.setTextColor(0xFFF2F5FA);
        title.setTextSize(25);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("Minecraft Bedrock · MBL2 + CustomBuffers");
        subtitle.setTextColor(0xFF9BAABD);
        subtitle.setTextSize(13);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = dp(5); sp.bottomMargin = dp(22);
        root.addView(subtitle, sp);

        customBuffersSwitch = new Switch(this);
        customBuffersSwitch.setText("Enable CustomBuffers (SSR hooks)");
        customBuffersSwitch.setTextColor(0xFFE5EAF2);
        customBuffersSwitch.setChecked(true);
        root.addView(customBuffersSwitch);

        Button shaderButton = button("Import Shader Pack (.mcpack)");
        root.addView(shaderButton, buttonParams());
        shaderButton.setOnClickListener(v -> pickShaderPack());

        Button importButton = button("Import MaterialBin / custom file");
        root.addView(importButton, buttonParams());
        importButton.setOnClickListener(v -> pickMaterial());

        Button launchButton = button("Launch Minecraft");
        root.addView(launchButton, buttonParams());
        launchButton.setOnClickListener(v -> launchGame());

        TextView note = new TextView(this);
        note.setText("Shader .mcpack files are handed to Minecraft's own importer. MaterialBin/custom files are queued for MBL2. Experimental prototype; native hooks are not yet validated.");
        note.setTextColor(0xFF9BAABD);
        note.setTextSize(12);
        LinearLayout.LayoutParams np = new LinearLayout.LayoutParams(-1, -2);
        np.topMargin = dp(18);
        root.addView(note, np);

        status = new TextView(this);
        status.setTextColor(0xFFB9D6FF);
        status.setTextSize(12);
        status.setTextIsSelectable(true);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-1, -2);
        tp.topMargin = dp(22);
        root.addView(status, tp);
        setContentView(scroll);
    }

    private Button button(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        return b;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(12);
        return p;
    }

    private int dp(int v) {
        return (int)(v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void status(String s) {
        if (status != null) status.setText(s);
    }

    private void pickShaderPack() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, PICK_MCPACK);
    }

    private void pickMaterial() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, PICK_MATERIAL);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if ((request != PICK_MATERIAL && request != PICK_MCPACK) || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == PICK_MCPACK) {
            openMcpackInMinecraft(uri);
            return;
        }
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("Cannot open selected file");
            byte[] bytes = readAll(in);
            String rawName = uri.getLastPathSegment() == null ? "custom.material.bin" : uri.getLastPathSegment();
            String name = new File(rawName).getName().replaceAll("[^A-Za-z0-9._-]", "_");
            File out = new File(pendingDir(), System.currentTimeMillis() + "_" + name);
            try (FileOutputStream fos = new FileOutputStream(out)) { fos.write(bytes); }
            status("Queued custom file: " + out.getName() + " (" + bytes.length + " bytes). It will be passed to MBL2 at game startup.");
        } catch (Throwable e) {
            status("Import failed: " + e);
        }
    }

    private void openMcpackInMinecraft(Uri uri) {
        try {
            Intent open = new Intent(Intent.ACTION_VIEW);
            open.setDataAndType(uri, "application/zip");
            open.setPackage(MC_PACKAGE);
            open.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(open);
            status("Sent .mcpack to Minecraft. Wait for the import confirmation, then activate the pack in Settings > Global Resources or the world's Resource Packs.");
        } catch (ActivityNotFoundException e) {
            try {
                Intent share = new Intent(Intent.ACTION_SEND);
                share.setType("application/zip");
                share.putExtra(Intent.EXTRA_STREAM, uri);
                share.setPackage(MC_PACKAGE);
                share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startActivity(share);
                status("Shared .mcpack with Minecraft. Confirm the import in-game.");
            } catch (Throwable second) {
                status("Minecraft did not accept this .mcpack intent. Try opening the .mcpack directly from your file manager. Details: " + second);
            }
        } catch (Throwable e) {
            status("Could not send pack to Minecraft: " + e);
        }
    }

    private byte[] readAll(InputStream in) throws Exception {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) >= 0) out.write(buf, 0, n);
        return out.toByteArray();
    }

    private File pendingDir() throws Exception {
        File dir = new File(getFilesDir(), "pending-custom-files");
        if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("Cannot create custom file folder");
        return dir;
    }

    private void launchGame() {
        try {
            ApplicationInfo mc = getPackageManager().getApplicationInfo(MC_PACKAGE, PackageManager.GET_META_DATA);
            prepareMinecraftClassLoader(mc);
            System.setProperty("rdl.customBuffers", customBuffersSwitch.isChecked() ? "true" : "false");
            System.setProperty("rdl.pendingDir", pendingDir().getAbsolutePath());
            status("Starting Minecraft. Native modules will initialize at the native entry point...");
            Intent game = new Intent(this, MinecraftNativeActivity.class);
            game.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(game);
        } catch (PackageManager.NameNotFoundException e) {
            status("Minecraft Bedrock package not found: " + MC_PACKAGE);
        } catch (Throwable e) {
            status("Launch setup failed: " + e);
        }
    }

    private void prepareMinecraftClassLoader(ApplicationInfo mc) throws Exception {
        Object pathList = getPathList(getClassLoader());
        Method addDexPath = pathList.getClass().getDeclaredMethod("addDexPath", String.class, File.class);
        addDexPath.setAccessible(true);
        File dexDir = new File(getCodeCacheDir(), "mc-dex");
        if (!dexDir.exists() && !dexDir.mkdirs()) throw new IllegalStateException("Cannot create dex cache");
        File[] apks = allApks(mc);
        int apkIndex = 0;
        for (File apk : apks) {
            try (ZipFile zip = new ZipFile(apk)) {
                List<ZipEntry> dex = new ArrayList<>();
                java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    ZipEntry e = entries.nextElement();
                    if (e.getName().matches("classes(\\d*)\\.dex")) dex.add(e);
                }
                dex.sort(Comparator.comparingInt(e -> dexIndex(e.getName())));
                for (ZipEntry e : dex) {
                    File out = new File(dexDir, "apk" + apkIndex + "_" + e.getName());
                    try (InputStream in = zip.getInputStream(e); FileOutputStream fos = new FileOutputStream(out, false)) {
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
                        fos.getFD().sync();
                    }
                    out.setReadable(true, true);
                    out.setWritable(true, true);
                    addDexPath.invoke(pathList, out.getAbsolutePath(), dexDir);
                }
            }
            apkIndex++;
        }
        Method addNativePath = pathList.getClass().getDeclaredMethod("addNativePath", Collection.class);
        addNativePath.setAccessible(true);
        ArrayList<String> nativePaths = new ArrayList<>();
        nativePaths.add(mc.nativeLibraryDir);
        addNativePath.invoke(pathList, nativePaths);
    }

    private File[] allApks(ApplicationInfo mc) {
        ArrayList<File> files = new ArrayList<>();
        if (mc.sourceDir != null) files.add(new File(mc.sourceDir));
        if (mc.splitSourceDirs != null) for (String p : mc.splitSourceDirs) files.add(new File(p));
        return files.toArray(new File[0]);
    }

    private int dexIndex(String name) {
        if ("classes.dex".equals(name)) return 1;
        String n = name.substring(7, name.length() - 4);
        try { return Integer.parseInt(n); }
        catch (Exception e) { return Integer.MAX_VALUE; }
    }

    private Object getPathList(ClassLoader loader) throws Exception {
        Class<?> c = loader.getClass();
        while (c != null && !c.getName().contains("BaseDexClassLoader")) c = c.getSuperclass();
        if (c == null) throw new NoSuchFieldException("BaseDexClassLoader");
        Field f = c.getDeclaredField("pathList");
        f.setAccessible(true);
        return f.get(loader);
    }
}
