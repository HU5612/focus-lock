package com.focuslock.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.Random;

/**
 * 三重验证：
 * 1 复述 → 2 冷却 + 理由 + 算术 → 3 按住代价
 */
public class UnlockActivity extends Activity {

    private static final int P_WAIT = 0;
    private static final int P_GATE1 = 1;
    private static final int P_GATE2 = 2;
    private static final int P_GATE3 = 3;
    private static final int P_DONE = 4;

    private View panelWait, panelGate1, panelGate2, panelGate3, panelDone, panelReason;
    private TextView stepLabel, waitNum, gate1Sentence, gate1Count, cdNum, reasonCount;
    private TextView mathText, gate2Err, gate3Excuse, gate3Cost, holdLabel, doneTitle, doneSub, doneExcuse;
    private EditText etSentence, etReason, etMath;
    private Button btnGate1, btnGate2, btnHold, btnDoneClose, btnBack;
    private ProgressBar pbHold;

    private final Handler h = new Handler(Looper.getMainLooper());
    private final Random rnd = new Random();

    private Runnable ticker;
    private Runnable holdTicker;

    private String strict = "normal";
    private String target = "";
    private String excuse = "";
    private int gate = P_WAIT;
    private boolean reasonOpen = false;
    private int mathAnswer = 0;
    private boolean finished = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_unlock);

        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true);

        strict = SessionStore.strict(this);
        target = Quotes.pick(Quotes.SENTENCE);

        panelWait = findViewById(R.id.panelWait);
        panelGate1 = findViewById(R.id.panelGate1);
        panelGate2 = findViewById(R.id.panelGate2);
        panelGate3 = findViewById(R.id.panelGate3);
        panelDone = findViewById(R.id.panelDone);
        panelReason = findViewById(R.id.panelReason);

        stepLabel = findViewById(R.id.stepLabel);
        waitNum = findViewById(R.id.waitNum);
        gate1Sentence = findViewById(R.id.gate1Sentence);
        gate1Count = findViewById(R.id.gate1Count);
        cdNum = findViewById(R.id.cdNum);
        reasonCount = findViewById(R.id.reasonCount);
        mathText = findViewById(R.id.mathText);
        gate2Err = findViewById(R.id.gate2Err);
        gate3Excuse = findViewById(R.id.gate3Excuse);
        gate3Cost = findViewById(R.id.gate3Cost);
        doneTitle = findViewById(R.id.doneTitle);
        doneSub = findViewById(R.id.doneSub);
        doneExcuse = findViewById(R.id.doneExcuse);

        etSentence = findViewById(R.id.etSentence);
        etReason = findViewById(R.id.etReason);
        etMath = findViewById(R.id.etMath);

        btnGate1 = findViewById(R.id.btnGate1);
        btnGate2 = findViewById(R.id.btnGate2);
        btnHold = findViewById(R.id.btnHold);
        holdLabel = btnHold;
        btnDoneClose = findViewById(R.id.btnDoneClose);
        btnBack = findViewById(R.id.btnBack);

        pbHold = findViewById(R.id.pbHold);

        btnBack.setOnClickListener(v -> finish());
        btnDoneClose.setOnClickListener(v -> finish());

        gate1Sentence.setText("「" + target + "」");
        gate1Count.setText("0 / " + Fmt.chars(target));

        etSentence.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                String t = Fmt.key(target);
                String v = Fmt.key(s.toString());
                gate1Count.setText(Math.min(v.length(), t.length()) + " / " + t.length());
                btnGate1.setEnabled(t.length() > 0 && v.equals(t));
            }
        });

        btnGate1.setOnClickListener(v -> {
            if (!btnGate1.isEnabled()) return;
            gate = P_GATE2;
            showPanel(P_GATE2);
            startCooldown();
        });

        etReason.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                int n = Fmt.chars(s.toString());
                reasonCount.setText(Math.min(n, 999) + " / 20");
                if (n >= 20) gate2Err.setText("");
            }
        });

        btnGate2.setOnClickListener(v -> submitReason());

        btnHold.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    startHold();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    cancelHold();
                    return true;
                default:
                    return false;
            }
        });

        gate3Cost.setText("");
    }

    @Override
    protected void onResume() {
        super.onResume();
        LockService.setSuppressed(true);
        if (finished) return;
        if (gate == P_WAIT) startWait();
        else if (gate == P_GATE2 && !reasonOpen) startCooldown();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopTicker();
        if (!finished) LockService.setSuppressed(false);
    }

    @Override
    protected void onDestroy() {
        stopTicker();
        if (!finished) LockService.setSuppressed(false);
        super.onDestroy();
    }

    /* ==================== 面板 ==================== */

    private void showPanel(int p) {
        panelWait.setVisibility(p == P_WAIT ? View.VISIBLE : View.GONE);
        panelGate1.setVisibility(p == P_GATE1 ? View.VISIBLE : View.GONE);
        panelGate2.setVisibility(p == P_GATE2 ? View.VISIBLE : View.GONE);
        panelGate3.setVisibility(p == P_GATE3 ? View.VISIBLE : View.GONE);
        panelDone.setVisibility(p == P_DONE ? View.VISIBLE : View.GONE);

        if (p == P_WAIT) stepLabel.setText("冷静期");
        else if (p == P_GATE1) stepLabel.setText("第一重 · 复述");
        else if (p == P_GATE2) stepLabel.setText("第二重 · 冷却");
        else if (p == P_GATE3) stepLabel.setText("第三重 · 代价");
        else stepLabel.setText("结束");
    }

    /* ==================== 计时 ==================== */

    private void stopTicker() {
        if (ticker != null) {
            h.removeCallbacks(ticker);
            ticker = null;
        }
        if (holdTicker != null) {
            h.removeCallbacks(holdTicker);
            holdTicker = null;
        }
    }

    private void countdown(int seconds, final TextView targetView, final Runnable done) {
        stopTicker();
        final long end = System.currentTimeMillis() + seconds * 1000L;
        ticker = new Runnable() {
            @Override
            public void run() {
                long left = end - System.currentTimeMillis();
                if (left <= 0) {
                    targetView.setText("0");
                    ticker = null;
                    done.run();
                    return;
                }
                targetView.setText(String.valueOf((left + 999) / 1000));
                h.postDelayed(this, 200);
            }
        };
        h.post(ticker);
    }

    private void startWait() {
        gate = P_WAIT;
        showPanel(P_WAIT);
        countdown(Rules.waitSec(strict), waitNum, () -> {
            gate = P_GATE1;
            showPanel(P_GATE1);
            etSentence.requestFocus();
        });
    }

    private void startCooldown() {
        reasonOpen = false;
        gate = P_GATE2;
        panelReason.setVisibility(View.GONE);
        showPanel(P_GATE2);
        countdown(Rules.cooldownSec(strict), cdNum, () -> {
            reasonOpen = true;
            panelReason.setVisibility(View.VISIBLE);
            newMath();
            etReason.requestFocus();
        });
    }

    private void newMath() {
        int a = 23 + rnd.nextInt(66);
        int b = 17 + rnd.nextInt(62);
        mathAnswer = a + b;
        mathText.setText(a + " + " + b + " =");
        etMath.setText("");
    }

    private void submitReason() {
        String text = etReason.getText().toString().trim();
        int n = Fmt.chars(text);
        if (n < 20) {
            gate2Err.setText("还差 " + (20 - n) + " 个字。理由都懒得写，说明它没那么重要。");
            return;
        }
        int ans;
        try {
            ans = Integer.parseInt(etMath.getText().toString().trim());
        } catch (Exception e) {
            ans = Integer.MIN_VALUE;
        }
        if (ans != mathAnswer) {
            gate2Err.setText("算错了。先让脑子回来。");
            newMath();
            return;
        }
        excuse = text;
        gate = P_GATE3;
        showPanel(P_GATE3);
        gate3Excuse.setText("「" + excuse + "」");
        gate3Cost.setText("连续 " + SessionStore.streak(this) + " 天的记录清零（当前 "
                + SessionStore.streak(this) + " 天）\n这次记为「放弃」，写进历史\n下一段锁定 "
                + Rules.penaltyMin(strict) + " 分钟起，可累积");
        holdLabel.setText("按住 " + Rules.holdSec(strict) + " 秒");
    }

    /* ==================== 按住 ==================== */

    private void startHold() {
        final int dur = Rules.holdSec(strict) * 1000;
        final long start = SystemClock.uptimeMillis();
        pbHold.setProgress(0);
        holdTicker = new Runnable() {
            @Override
            public void run() {
                long left = dur - (SystemClock.uptimeMillis() - start);
                if (left <= 0) {
                    holdTicker = null;
                    pbHold.setProgress(100);
                    holdLabel.setText("……");
                    complete();
                    return;
                }
                pbHold.setProgress((int) ((dur - left) * 100 / dur));
                holdLabel.setText("还剩 " + ((left + 999) / 1000) + " 秒");
                h.postDelayed(this, 50);
            }
        };
        h.post(holdTicker);
    }

    private void cancelHold() {
        if (holdTicker != null) {
            h.removeCallbacks(holdTicker);
            holdTicker = null;
        }
        pbHold.setProgress(0);
        holdLabel.setText("按住 " + Rules.holdSec(strict) + " 秒");
    }

    private void complete() {
        if (finished) return;
        finished = true;
        stopTicker();

        boolean late = System.currentTimeMillis() >= SessionStore.endAt(this);

        Intent i = new Intent(this, LockService.class);
        i.setAction(LockService.ACTION_ABORT);
        i.putExtra("excuse", excuse);
        try {
            startService(i);
        } catch (Exception ignored) {
        }

        gate = P_DONE;
        showPanel(P_DONE);
        doneTitle.setText(late ? "锁开了。" : "你打开了它。");
        doneSub.setText(late ? "时间到了。这一次是它赢，不是你逃。" : "不是失败，只是又一次选择了「立刻」。");
        doneExcuse.setText("你写下的理由是：「" + excuse + "」\n—— 它已经钉在借口墙上了。");
    }
}
