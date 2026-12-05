package com.jerrontech.rootcheck;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES20;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.StatFs;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.Locale;

public class MainActivity extends Activity {
    static final int BG = 0xFF0A0F0C, CARD = 0xFF131C16, ACC = 0xFF3DDC84, TXT = 0xFFEAF2EC,
            SUB = 0xFF8A9A90, WARN = 0xFFFFB84D, LINE = 0xFF1E2A22;

    FrameLayout frame;
    ScrollView homeSv, tutSv;
    LinearLayout home, checksBox, deviceBox;
    TextView statusBig, statusSub, checkBtn, tutBtn, gpuVal;
    GradientDrawable statusBg;
    Handler ui = new Handler(Looper.getMainLooper());
    boolean tutOpen = false, busy = false;
    String deviceReport = "", checkReport = "";
    ObjectAnimator pulse;

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + .5f); }

    GradientDrawable box(int fill, int r, int stroke, int sw) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(r));
        if (sw > 0) g.setStroke(dp(sw), stroke);
        return g;
    }

    TextView tv(String s, int sp, int c, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(c);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    TextView button(String s, boolean filled) {
        TextView t = tv(s, 15, filled ? BG : ACC, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(16), dp(15), dp(16), dp(15));
        t.setBackground(filled ? box(ACC, 16, 0, 0) : box(0, 16, ACC, 2));
        t.setClickable(true);
        t.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN)
                v.animate().scaleX(.96f).scaleY(.96f).setDuration(90).start();
            else if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL)
                v.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            return false;
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        t.setLayoutParams(lp);
        return t;
    }

    LinearLayout card() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackground(box(CARD, 20, 0, 0));
        l.setPadding(dp(18), dp(8), dp(18), dp(8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(8);
        l.setLayoutParams(lp);
        return l;
    }

    TextView section(String s) {
        TextView t = tv(s.toUpperCase(), 12, ACC, true);
        t.setLetterSpacing(.12f);
        t.setPadding(dp(4), dp(24), 0, 0);
        return t;
    }

    TextView addRow(LinearLayout b, String k, String v, int vc) {
        if (b.getChildCount() > 0) {
            View d = new View(this);
            d.setBackgroundColor(LINE);
            b.addView(d, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, dp(13), 0, dp(13));
        TextView a = tv(k, 14, SUB, false);
        TextView c = tv(v, 14, vc, true);
        c.setGravity(Gravity.END);
        r.addView(a, new LinearLayout.LayoutParams(0, -2, 0.42f));
        r.addView(c, new LinearLayout.LayoutParams(0, -2, 0.58f));
        b.addView(r);
        return c;
    }

    void animIn(View v, int i) {
        v.setAlpha(0);
        v.setTranslationY(dp(26));
        v.animate().alpha(1).translationY(0).setStartDelay(60L * i).setDuration(450)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        frame = new FrameLayout(this);
        frame.setBackgroundColor(BG);

        homeSv = new ScrollView(this);
        homeSv.setVerticalScrollBarEnabled(false);
        home = new LinearLayout(this);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setPadding(dp(20), dp(44), dp(20), dp(32));
        homeSv.addView(home);
        frame.addView(homeSv, new FrameLayout.LayoutParams(-1, -1));

        // Header
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        logo.setBackground(box(CARD, 14, 0, 0));
        logo.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        logo.setClipToOutline(true);
        head.addView(logo, new LinearLayout.LayoutParams(dp(56), dp(56)));
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(dp(14), 0, 0, 0);
        ht.addView(tv("Root Check", 24, TXT, true));
        ht.addView(tv("by JerronTech  \u2022  v1.0", 12, SUB, false));
        head.addView(ht);
        home.addView(head);

        // Status card
        LinearLayout sc = new LinearLayout(this);
        sc.setOrientation(LinearLayout.VERTICAL);
        sc.setGravity(Gravity.CENTER);
        sc.setPadding(dp(20), dp(32), dp(20), dp(32));
        statusBg = box(CARD, 24, SUB, 2);
        sc.setBackground(statusBg);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, -2);
        slp.topMargin = dp(24);
        sc.setLayoutParams(slp);
        TextView lbl = tv("ROOT STATUS", 12, SUB, true);
        lbl.setLetterSpacing(.15f);
        statusBig = tv("Checking...", 32, TXT, true);
        statusBig.setPadding(0, dp(8), 0, dp(6));
        statusSub = tv("Scanning your device", 13, SUB, false);
        statusSub.setGravity(Gravity.CENTER);
        sc.addView(lbl);
        sc.addView(statusBig);
        sc.addView(statusSub);
        home.addView(sc);

        // Buttons
        checkBtn = button("Check Again", true);
        checkBtn.setOnClickListener(v -> runCheck());
        tutBtn = button("How to Root", false);
        tutBtn.setVisibility(View.GONE);
        tutBtn.setOnClickListener(v -> openTut(true));
        TextView copyBtn = button("Copy Info", false);
        copyBtn.setOnClickListener(v -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                    .setPrimaryClip(ClipData.newPlainText("RootCheck", checkReport + "\n" + deviceReport));
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show();
        });
        home.addView(checkBtn);
        home.addView(tutBtn);
        home.addView(copyBtn);

        home.addView(section("Root Checks"));
        checksBox = card();
        home.addView(checksBox);
        home.addView(section("Device Status"));
        deviceBox = card();
        home.addView(deviceBox);

        TextView foot = tv("Made by JerronTech", 12, SUB, false);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(28), 0, 0);
        home.addView(foot);

        buildTutorial();
        setContentView(frame);

        fillDevice();
        for (int i = 0; i < home.getChildCount(); i++) animIn(home.getChildAt(i), i);
        runCheck();
    }

    // ---------- Root detection ----------
    String run(int ms, String... cmd) {
        try {
            java.lang.Process p = Runtime.getRuntime().exec(cmd);
            long end = System.currentTimeMillis() + ms;
            while (true) {
                try {
                    p.exitValue();
                    break;
                } catch (IllegalThreadStateException e) {
                    if (System.currentTimeMillis() > end) {
                        p.destroy();
                        return "";
                    }
                    Thread.sleep(50);
                }
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String ln;
            while ((ln = r.readLine()) != null) sb.append(ln).append('\n');
            return sb.toString().trim();
        } catch (Exception e) {
            return "";
        }
    }

    void runCheck() {
        if (busy) return;
        busy = true;
        statusBig.setText("Checking...");
        statusBig.setTextColor(TXT);
        statusSub.setText("Scanning your device");
        statusBg.setStroke(dp(2), SUB);
        pulse = ObjectAnimator.ofFloat(statusBig, "alpha", 1f, .3f);
        pulse.setDuration(600);
        pulse.setRepeatCount(ValueAnimator.INFINITE);
        pulse.setRepeatMode(ValueAnimator.REVERSE);
        pulse.start();

        new Thread(() -> {
            String[] paths = {"/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
                    "/system/sd/xbin/su", "/data/local/xbin/su", "/data/local/bin/su",
                    "/system/app/Superuser.apk", "/sbin/.magisk", "/data/adb/magisk", "/data/adb/ksu"};
            boolean bin = false;
            for (String s : paths) {
                if (new File(s).exists()) { bin = true; break; }
            }
            if (!bin && !run(2000, "which", "su").isEmpty()) bin = true;
            String id = run(3500, "su", "-c", "id");
            boolean access = id.contains("uid=0");
            String[] pk = {"com.topjohnwu.magisk", "io.github.vvb2060.magisk", "me.weishu.kernelsu",
                    "eu.chainfire.supersu", "com.koushikdutta.superuser", "com.noshufou.android.su",
                    "com.thirdparty.superuser", "org.lsposed.manager"};
            String apps = "";
            for (String p : pk) {
                try {
                    getPackageManager().getPackageInfo(p, 0);
                    apps += (apps.isEmpty() ? "" : ", ") + p.substring(p.lastIndexOf('.') + 1);
                } catch (PackageManager.NameNotFoundException ignored) {
                }
            }
            boolean keys = Build.TAGS != null && Build.TAGS.contains("test-keys");
            final boolean rooted = bin || access || !apps.isEmpty();
            final boolean fBin = bin, fAcc = access, fKeys = keys;
            final String fApps = apps;
            try { Thread.sleep(900); } catch (Exception ignored) { }

            ui.post(() -> {
                if (pulse != null) pulse.cancel();
                statusBig.setAlpha(1f);
                checksBox.removeAllViews();
                addRow(checksBox, "su binary", fBin ? "Found" : "Not found", fBin ? ACC : SUB);
                addRow(checksBox, "Root access", fAcc ? "Granted" : "No access", fAcc ? ACC : SUB);
                addRow(checksBox, "Root apps", fApps.isEmpty() ? "None" : fApps, fApps.isEmpty() ? SUB : ACC);
                addRow(checksBox, "Test-keys build", fKeys ? "Yes" : "No", fKeys ? WARN : SUB);
                int c = rooted ? ACC : WARN;
                statusBig.setText(rooted ? "ROOTED" : "NOT ROOTED");
                statusBig.setTextColor(c);
                statusSub.setText(rooted ? "Superuser access detected" : "No root access found on this device");
                statusBg.setStroke(dp(2), c);
                statusBig.setScaleX(.8f);
                statusBig.setScaleY(.8f);
                statusBig.animate().scaleX(1f).scaleY(1f).setDuration(500)
                        .setInterpolator(new OvershootInterpolator()).start();
                checksBox.setAlpha(0);
                checksBox.animate().alpha(1).setDuration(400).start();
                if (!rooted) {
                    if (tutBtn.getVisibility() != View.VISIBLE) {
                        tutBtn.setAlpha(0);
                        tutBtn.setVisibility(View.VISIBLE);
                        tutBtn.animate().alpha(1).setDuration(400).start();
                    }
                } else {
                    tutBtn.setVisibility(View.GONE);
                }
                checkReport = "Root: " + (rooted ? "ROOTED" : "NOT ROOTED") + "\nsu binary: " + fBin
                        + "\nroot access: " + fAcc + "\napps: " + fApps + "\ntest-keys: " + fKeys;
                busy = false;
            });
        }).start();
    }

    // ---------- Device info ----------
    String gb(double b) { return String.format(Locale.US, "%.1f GB", b / 1073741824.0); }

    void fillDevice() {
        StringBuilder r = new StringBuilder();
        String name = null;
        try { name = Settings.Global.getString(getContentResolver(), "device_name"); } catch (Exception ignored) { }
        if (name == null || name.isEmpty()) name = Build.MODEL;
        String[][] rows = new String[16][];
        int n = 0;
        rows[n++] = new String[]{"Device Name", name};
        rows[n++] = new String[]{"Model", Build.MANUFACTURER + " " + Build.MODEL + " (" + Build.DEVICE + ")"};
        StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
        double tot = stat.getTotalBytes(), fr = stat.getAvailableBytes();
        rows[n++] = new String[]{"Storage", gb(fr) + " free of " + gb(tot)};
        rows[n++] = new String[]{"OS Version", Build.DISPLAY};
        rows[n++] = new String[]{"Android Version", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"};
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) getSystemService(ACTIVITY_SERVICE)).getMemoryInfo(mi);
        rows[n++] = new String[]{"RAM", gb(mi.availMem) + " free of " + gb(mi.totalMem)};
        rows[n++] = new String[]{"GPU", "Detecting..."};
        String bb = Build.getRadioVersion();
        rows[n++] = new String[]{"Baseband", (bb == null || bb.isEmpty()) ? "Unknown" : bb};
        rows[n++] = new String[]{"Kernel", System.getProperty("os.version")};
        Intent bi = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        String bat = "Unknown";
        if (bi != null) {
            int lv = bi.getIntExtra("level", -1), scl = bi.getIntExtra("scale", 100);
            int st = bi.getIntExtra("status", 0);
            boolean ch = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            bat = (lv * 100 / scl) + "%" + (ch ? " (charging)" : "") + "  "
                    + (bi.getIntExtra("temperature", 0) / 10) + "\u00B0C";
        }
        rows[n++] = new String[]{"Battery", bat};
        rows[n++] = new String[]{"Security Patch", Build.VERSION.SECURITY_PATCH};
        rows[n++] = new String[]{"CPU", Build.HARDWARE + " \u2022 " + Build.SUPPORTED_ABIS[0] + " \u2022 "
                + Runtime.getRuntime().availableProcessors() + " cores"};
        DisplayMetrics dm = getResources().getDisplayMetrics();
        rows[n++] = new String[]{"Screen", dm.widthPixels + "x" + dm.heightPixels + " @ " + dm.densityDpi + "dpi"};
        rows[n++] = new String[]{"Bootloader", Build.BOOTLOADER};
        long up = SystemClock.elapsedRealtime() / 1000;
        rows[n++] = new String[]{"Uptime", (up / 3600) + "h " + ((up % 3600) / 60) + "m"};
        for (int i = 0; i < n; i++) {
            TextView v = addRow(deviceBox, rows[i][0], rows[i][1], TXT);
            if (rows[i][0].equals("GPU")) gpuVal = v;
            r.append(rows[i][0]).append(": ").append(rows[i][1]).append('\n');
        }
        deviceReport = r.toString();
        new Thread(() -> {
            final String g = gpu();
            ui.post(() -> {
                gpuVal.setText(g);
                deviceReport = deviceReport.replace("GPU: Detecting...", "GPU: " + g);
            });
        }).start();
    }

    String gpu() {
        try {
            EGLDisplay d = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
            int[] v = new int[2];
            EGL14.eglInitialize(d, v, 0, v, 1);
            EGLConfig[] cf = new EGLConfig[1];
            int[] num = new int[1];
            EGL14.eglChooseConfig(d, new int[]{EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_NONE}, 0, cf, 0, 1, num, 0);
            EGLContext cx = EGL14.eglCreateContext(d, cf[0], EGL14.EGL_NO_CONTEXT,
                    new int[]{EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE}, 0);
            EGLSurface sf = EGL14.eglCreatePbufferSurface(d, cf[0],
                    new int[]{EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE}, 0);
            EGL14.eglMakeCurrent(d, sf, sf, cx);
            String s = GLES20.glGetString(GLES20.GL_RENDERER);
            EGL14.eglMakeCurrent(d, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            EGL14.eglDestroySurface(d, sf);
            EGL14.eglDestroyContext(d, cx);
            EGL14.eglTerminate(d);
            return s == null ? "Unknown" : s;
        } catch (Throwable t) {
            return "Unknown";
        }
    }

    // ---------- Tutorial ----------
    void buildTutorial() {
        tutSv = new ScrollView(this);
        tutSv.setBackgroundColor(BG);
        tutSv.setVerticalScrollBarEnabled(false);
        tutSv.setVisibility(View.GONE);
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(dp(20), dp(44), dp(20), dp(32));
        tutSv.addView(t);

        TextView back = tv("\u2039  Back", 16, ACC, true);
        back.setPadding(0, dp(6), dp(20), dp(14));
        back.setOnClickListener(v -> openTut(false));
        t.addView(back);
        t.addView(tv("How to Root", 28, TXT, true));

        LinearLayout w = card();
        w.setBackground(box(CARD, 20, WARN, 2));
        w.setPadding(dp(18), dp(14), dp(18), dp(14));
        w.addView(tv("Warning", 14, WARN, true));
        TextView wt = tv("Rooting can void your warranty, erase your data and may brick your phone. "
                + "Back up first and continue at your own risk.", 13, TXT, false);
        wt.setPadding(0, dp(4), 0, 0);
        w.addView(wt);
        t.addView(w);

        String[][] steps = {
                {"Back up your data", "Unlocking the bootloader wipes the phone."},
                {"Enable developer options", "Settings > About phone > tap Build number 7 times. Then turn on OEM unlocking and USB debugging."},
                {"Unlock the bootloader", "Connect to a PC with ADB/fastboot, run: adb reboot bootloader, then: fastboot flashing unlock. Some brands (Xiaomi, Huawei, etc.) need an official unlock tool or code."},
                {"Get your boot image", "Download your exact stock firmware and extract boot.img (or init_boot.img on newer devices)."},
                {"Patch it with Magisk", "Install the Magisk app from its official GitHub. Tap Install > Select and Patch a File > choose the boot image."},
                {"Flash the patched image", "adb reboot bootloader, then: fastboot flash boot magisk_patched.img (use init_boot if that is what you patched), then: fastboot reboot."},
                {"Verify", "Open Magisk to confirm, then run Root Check again. Samsung uses Odin instead of fastboot; search your exact model on XDA for device-specific steps."}
        };
        for (int i = 0; i < steps.length; i++) {
            LinearLayout c = card();
            c.setPadding(dp(18), dp(14), dp(18), dp(14));
            c.addView(tv("STEP " + (i + 1), 11, ACC, true));
            TextView h = tv(steps[i][0], 16, TXT, true);
            h.setPadding(0, dp(3), 0, dp(3));
            c.addView(h);
            c.addView(tv(steps[i][1], 13, SUB, false));
            t.addView(c);
        }
        frame.addView(tutSv, new FrameLayout.LayoutParams(-1, -1));
    }

    void openTut(boolean open) {
        tutOpen = open;
        int w = frame.getWidth();
        if (open) {
            tutSv.setVisibility(View.VISIBLE);
            tutSv.scrollTo(0, 0);
            tutSv.setTranslationX(w);
            tutSv.animate().translationX(0).setDuration(380)
                    .setInterpolator(new DecelerateInterpolator(1.6f)).start();
            homeSv.animate().translationX(-w / 4f).alpha(.3f).setDuration(380).start();
        } else {
            tutSv.animate().translationX(w).setDuration(320).setInterpolator(new AccelerateInterpolator())
                    .withEndAction(() -> tutSv.setVisibility(View.GONE)).start();
            homeSv.animate().translationX(0).alpha(1f).setDuration(320).start();
        }
    }

    @Override
    public void onBackPressed() {
        if (tutOpen) openTut(false);
        else super.onBackPressed();
    }
                        }
