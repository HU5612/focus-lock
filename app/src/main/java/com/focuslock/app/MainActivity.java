package com.focuslock.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

public class MainActivity extends Activity {

    private static final int[] PRESETS = {15, 25, 45, 60, 90, 120};

    private final Button[] chips = new Button[PRESETS.length];

    private LinearLayout chipRow;
    private EditText etCustom;
    private TextView tvEnd;
    private Button segGentle, segNormal, segIron;
    private TextView tvStrictHint, tvPenalty;
    private Button btnStart, btnReset;
    private TextView tvOverlayStatus, tvAccStatus, tvBatteryStatus;
    private Button btnOverlay, btnAcc, btnBattery;
    private TextView tvStreak, tvDone, tvHours, tvQuit;
    private LinearLayout cardExcuse, listExcuse, cardHistory, listHistory;

    private int minutes = 45;
    private String strict = "normal";
    private long armedAt = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        chipRow = findViewById(R.id.chipRow);
        etCustom = findViewById(R.id.etCustom);
        tvEnd = findViewById(R.id.tvEnd);
        segGentle = findViewById(R.id.segGentle);
        segNormal = findViewById(R.id.segNormal);
        segIron = findViewById(R.id.segIron);
        tvStrictHint = findViewById(R.id.tvStrictHint);
        tvPenalty = findViewById(R.id.tvPenalty);
        btnStart = findViewById(R.id.btnStart);
        btnReset = findViewById(R.id.btnReset);
        tvOverlayStatus = findViewById(R.id.tvOverlayStatus);
        tvAccStatus = findViewById(R.id.tvAccStatus);
        tvBatteryStatus = findViewById(R.id.tvBatteryStatus);
        btnOverlay = findViewById(R.id.btnOverlay);
        btnAcc = findViewById(R.id.btnAcc);
        btnBattery = findViewById(R.id.btnBattery);
        tvStreak = findViewById(R.id.tvStreak);
        tvDone = findViewById(R.id.tvDone);
        tvHours = findViewById(R.id.tvHours);
        tvQuit = findViewById(R.id.tvQuit);
        cardExcuse = findViewById(R.id.cardExcuse);
        listExcuse = findViewById(R.id.listExcuse);
        cardHistory = findViewById(R.id.cardHistory);
        listHistory = findViewById(R.id.listHistory);

        buildChips();
        wirePermissionButtons();

        segGentle.setOnClickListener(v -> setStrict("gentle"));
        segNormal.setOnClickListener(v -> setStrict("normal"));
        segIron.setOnClickListener(v -> setStrict("iron"));

        etCustom.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                String v = s.toString().trim();
                if (!v.isEmpty()) {
                    try {
                        int m = Integer.parseInt(v);
                        if (m > 0) {
                            minutes = Math.min(480, m);
                            paintChips(-1);
                            refreshEnd();
                            resetStartButton();
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        });

        btnStart.setOnClickListener(v -> onStartClicked());

        btnReset.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("清空所有数据？")
                .setMessage("连续记录、借口墙、历史都会删掉，且不能恢复。")
                .setNegativeButton("算了", null)
                .setPositiveButton("清空", (d, w) -> {
                    if (SessionStore.isActive(this)) {
                        toast("锁定中不能清空");
                        return;
                    }
                    SessionStore.resetAll(this);
                    refresh();
                })
                .show());

        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 9);
        }

        setStrict("normal");
        paintChips(45);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    /* ==================== 时长 ==================== */

    private void buildChips() {
        chipRow.removeAllViews();
        for (int i = 0; i < PRESETS.length; i++) {
            Button b = new Button(this);
            b.setText(String.valueOf(PRESETS[i]));
            b.setTextSize(14f);
            b.setAllCaps(false);
            b.setBackgroundResource(R.drawable.bg_chip);
            b.setTextColor(getColor(R.color.muted));
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setPadding(0, 0, 0, 0);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Fmt.dp(this, 44), 1f);
            lp.setMargins(Fmt.dp(this, 3), 0, Fmt.dp(this, 3), 0);
            chipRow.addView(b, lp);
            final int min = PRESETS[i];
            b.setOnClickListener(v -> {
                minutes = min;
                etCustom.setText("");
                paintChips(min);
                refreshEnd();
                resetStartButton();
            });
            chips[i] = b;
        }
    }

    private void paintChips(int selected) {
        for (int i = 0; i < chips.length; i++) {
            boolean on = PRESETS[i] == selected;
            chips[i].setBackgroundResource(on ? R.drawable.bg_chip_on : R.drawable.bg_chip);
            chips[i].setTextColor(getColor(on ? R.color.ink : R.color.muted));
        }
    }

    private void refreshEnd() {
        long end = System.currentTimeMillis() + minutes * 60000L;
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", Locale.CHINA);
        int penalty = SessionStore.penalty(this);
        String extra = penalty > 0 ? "（含加时 " + penalty + " 分钟）" : "";
        tvEnd.setText("结束于 " + f.format(new java.util.Date(end)) + extra);
    }

    /* ==================== 难度 ==================== */

    private void setStrict(String key) {
        strict = key;
        Button[] all = {segGentle, segNormal, segIron};
        String[] keys = {"gentle", "normal", "iron"};
        for (int i = 0; i < all.length; i++) {
            boolean on = keys[i].equals(key);
            all[i].setBackgroundResource(on ? R.drawable.bg_seg_on : R.drawable.bg_seg);
            all[i].setTextColor(getColor(on ? R.color.text : R.color.muted));
        }
        tvStrictHint.setText(Rules.desc(key));
    }

    /* ==================== 开始 ==================== */

    private void onStartClicked() {
        if (SessionStore.isActive(this)) {
            toast("已经在锁定中");
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            toast("先开启「显示在其他应用上层」，否则锁不住别的 App");
            return;
        }
        long now = System.currentTimeMillis();
        if (now - armedAt > 4500) {
            armedAt = now;
            btnStart.setText("再点一次 · 锁定 " + minutes + " 分钟");
            btnStart.setBackgroundResource(R.drawable.bg_primary_armed);
            btnStart.postDelayed(this::resetStartButton, 5000);
            return;
        }
        int penalty = SessionStore.penalty(this);
        Intent i = new Intent(this, LockService.class);
        i.setAction(LockService.ACTION_START);
        i.putExtra("minutes", minutes + penalty);
        i.putExtra("strict", strict);
        SessionStore.setPenalty(this, 0);
        startForegroundService(i);
        finish();
    }

    private void resetStartButton() {
        armedAt = 0L;
        if (SessionStore.isActive(this)) {
            btnStart.setText("正在锁定中…");
            btnStart.setBackgroundResource(R.drawable.bg_primary_armed);
            btnStart.setEnabled(false);
            return;
        }
        btnStart.setEnabled(true);
        btnStart.setText("开始锁定");
        btnStart.setBackgroundResource(R.drawable.bg_primary);
    }

    /* ==================== 权限 ==================== */

    private void wirePermissionButtons() {
        btnOverlay.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
                } catch (Exception e2) {
                    toast("请手动到 设置 → 应用 → 特殊权限 里开启悬浮窗");
                }
            }
        });

        btnAcc.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            } catch (Exception e) {
                toast("请手动到 设置 → 无障碍 里开启「锁 · 专注守护」");
            }
        });

        btnBattery.setOnClickListener(v -> {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (pm != null && pm.isIgnoringBatteryOptimizations(getPackageName())) {
                toast("已经豁免了，不用再设置");
                return;
            }
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                try {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                } catch (Exception e2) {
                    toast("请手动到 设置 → 电池 → 省电策略 里选「无限制」");
                }
            }
        });
    }

    private boolean accessibilityOn() {
        String enabled = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (enabled == null) return false;
        return enabled.contains(getPackageName() + "/" + GuardAccessibilityService.class.getName())
                || enabled.contains(getPackageName() + "/.GuardAccessibilityService");
    }

    /* ==================== 刷新 ==================== */

    private void refresh() {
        boolean overlay = Settings.canDrawOverlays(this);
        boolean acc = accessibilityOn();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean battery = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());

        tvOverlayStatus.setText(overlay ? "✓ 已开启" : "未开启 · 必填");
        tvOverlayStatus.setTextColor(getColor(overlay ? R.color.ok : R.color.muted));
        btnOverlay.setText(overlay ? "设置" : "去开启");

        tvAccStatus.setText(acc ? "✓ 已开启" : "未开启 · 强烈建议");
        tvAccStatus.setTextColor(getColor(acc ? R.color.ok : R.color.muted));
        btnAcc.setText(acc ? "设置" : "去开启");

        tvBatteryStatus.setText(battery ? "✓ 已豁免" : "未设置 · 建议");
        tvBatteryStatus.setTextColor(getColor(battery ? R.color.ok : R.color.muted));
        btnBattery.setText(battery ? "设置" : "去设置");

        tvStreak.setText(String.valueOf(SessionStore.streak(this)));
        tvDone.setText(String.valueOf(SessionStore.completed(this)));
        tvHours.setText(String.format(Locale.US, "%.1f", SessionStore.totalMs(this) / 3600000.0));
        tvQuit.setText(String.valueOf(SessionStore.aborted(this)));

        int penalty = SessionStore.penalty(this);
        if (penalty > 0) {
            tvPenalty.setVisibility(View.VISIBLE);
            tvPenalty.setText("上次提前解锁：下一次锁定会自动加时 " + penalty + " 分钟。");
        } else {
            tvPenalty.setVisibility(View.GONE);
        }

        renderExcuses();
        renderHistory();
        refreshEnd();
        resetStartButton();
    }

    private void renderExcuses() {
        JSONArray arr = SessionStore.excuses(this);
        listExcuse.removeAllViews();
        cardExcuse.setVisibility(arr.length() == 0 ? View.GONE : View.VISIBLE);
        for (int i = 0; i < arr.length() && i < 6; i++) {
            try {
                JSONObject o = arr.getJSONObject(i);
                boolean ok = "completed".equals(o.optString("outcome"));
                TextView t = new TextView(this);
                t.setText(Fmt.stamp(o.optLong("at")) + " · " + (ok ? "你等到了铃响" : "提前解锁")
                        + "\n「" + o.optString("text") + "」");
                t.setTextSize(12.5f);
                t.setTextColor(getColor(R.color.text2));
                t.setLineSpacing(Fmt.dp(this, 2), 1f);
                t.setPadding(0, Fmt.dp(this, 8), 0, Fmt.dp(this, 8));
                listExcuse.addView(t);
            } catch (Exception ignored) {
            }
        }
    }

    private void renderHistory() {
        JSONArray arr = SessionStore.history(this);
        listHistory.removeAllViews();
        cardHistory.setVisibility(arr.length() == 0 ? View.GONE : View.VISIBLE);
        for (int i = 0; i < arr.length() && i < 6; i++) {
            try {
                JSONObject o = arr.getJSONObject(i);
                boolean ok = "completed".equals(o.optString("status"));
                long mins = Math.round(o.optLong("ms") / 60000.0);
                TextView t = new TextView(this);
                t.setText(Fmt.stamp(o.optLong("at")) + "   " + mins + " 分钟   " + (ok ? "完成" : "放弃"));
                t.setTextSize(12f);
                t.setTextColor(getColor(ok ? R.color.ok : R.color.danger));
                t.setPadding(0, Fmt.dp(this, 6), 0, Fmt.dp(this, 6));
                listHistory.addView(t);
            } catch (Exception ignored) {
            }
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
