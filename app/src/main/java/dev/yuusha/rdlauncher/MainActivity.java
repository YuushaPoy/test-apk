package dev.yuusha.rdlauncher;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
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
        customBuffersSwitch.setText("Enable CustomBuffers (experimental)");
        customBuffersSwitch.setTextColor(0xFFE5EAF2);
        customBuffersSwitch.setChecked(true);
        root.addView(customBuffersSwitch);

        Button shaderButton = button("Import Shader Pack (.mcpack)");
        root.addView(shaderButton, buttonParams());
        shaderButton.setOnClickListener(v -> pickFile(PICK_MCPACK));

        Button importButton = button("Import MaterialBin / custom file");
        root.addView(importButton, buttonParams());
        importButton.setOnClickListener(v -> pickFile(PICK_MATERIAL));

        Button launchButton = button("Launch Minecraft");
        root.addView(launchButton, buttonParams());
        launchButton.setOnClickListener(v -> launchGame());

        TextView note = new TextView(this);
        note.setText("Minecraft is opened through its own installed app. MBL2/CustomBuffers native injection is not active in this prototype yet. Shader packs are sent directly to Minecraft using an ACTION_VIEW file intent.");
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

    private void pickFile(int request) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        startActivityForResult(i, request);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if ((request != PICK_MATERIAL && request != PICK_MCPACK) || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == PICK_MCPACK) {
            openMcpack(uri);
            return;
        }
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IllegalStateException("Cannot open selected file");
            byte[] bytes = readAll(in);
            String name = queryDisplayName(uri);
            File out = new File(pendingDir(), System.currentTimeMillis() + "_" + safeName(name));
            try (FileOutputStream fos = new FileOutputStream(out)) { fos.write(bytes); }
            status("Queued custom file: " + out.getName() + " (" + bytes.length + " bytes). Note: native MBL2 integration is not active in this prototype yet.");
        } catch (Throwable e) {
            status("Import failed: " + e);
        }
    }

    private void openMcpack(Uri uri) {
        // Android's document picker may report .mcpack as application/zip.
        // Minecraft's import activity has varied MIME matching across releases,
        // so try common VIEW MIME types while explicitly targeting Minecraft.
        String[] mimeTypes = new String[] {
            "application/octet-stream",
            "application/zip",
            "*/*"
        };
        ActivityNotFoundException lastMissing = null;
        for (String mime : mimeTypes) {
            try {
                Intent view = new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(uri, mime);
                view.setPackage(MC_PACKAGE);
                view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                view.setClipData(android.content.ClipData.newRawUri("Minecraft shader pack", uri));
                if (getPackageManager().queryIntentActivities(view, PackageManager.MATCH_DEFAULT_ONLY).isEmpty()) {
                    continue;
                }
                startActivity(view);
                status("Opened the selected .mcpack with Minecraft (" + mime + "). Wait for the game's import notification.");
                return;
            } catch (ActivityNotFoundException e) {
                lastMissing = e;
            } catch (Throwable e) {
                status("Could not open .mcpack with Minecraft: " + e);
                return;
            }
        }
        status("Minecraft has no matching import activity for this .mcpack on this installation. No unrelated app chooser was opened. Try updating/reinstalling Minecraft or open the pack from a file manager that lists Minecraft.");
    }
    private String queryDisplayName(Uri uri) {
        android.database.Cursor c = null;
        try {
            c = getContentResolver().query(uri, new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null && c.moveToFirst()) return c.getString(0);
        } catch (Throwable ignored) { }
        finally { if (c != null) c.close(); }
        return "custom.material.bin";
    }

    private String safeName(String value) {
        return new File(value == null ? "custom.material.bin" : value).getName().replaceAll("[^A-Za-z0-9._-]", "_");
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
            Intent launch = getPackageManager().getLaunchIntentForPackage(MC_PACKAGE);
            if (launch == null) {
                status("Minecraft Bedrock launch activity was not found. Check that Minecraft is installed and enabled.");
                return;
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            status("Opening the installed Minecraft app. Its own Activity controls landscape orientation.");
            startActivity(launch);
        } catch (Throwable e) {
            status("Could not launch Minecraft: " + e);
        }
    }
}
