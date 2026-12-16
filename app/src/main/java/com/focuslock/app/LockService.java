package com.focuslock.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;

/**
 * 计时 + 全屏悬浮遮罩。
 * 会话写进 SharedPreferences，Service 被杀后由无障碍 / 重启广播重新拉起。
 */
public class LockService extends Service {

    public static final String ACTION_START = "com.focuslock.action.START";
    public static final String ACTION_ABORT = "com.focuslock.action.ABORT";
    public static final String ACTION_REASSERT = "com.focuslock.action.REASSERT";

    private static final String CHANNEL = "lock";
    private static final int NOTI_ID = 1001;

    private static LockService instance;
    private static boolean suppressed = false;

    private WindowManager wm;
    private View overlay;
    private TextView tvTime, tvQuote, tvMeta;

    private final Handler h = new Handler(Looper.getMainLooper());
    private long lastQuoteAt = 0L;
    private boolean ticking = false;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            long end = SessionStore.endAt(LockService.this);
            if (end <= 0L) {
                ticking = false;
                stopSelf();
                return;
            }
            long left = end - System.currentTimeMillis();
            if (left <= 0L) {
                ticking = false;
                finishSession("completed", null);
                return;
            }
            paint(left);
            h.postDelayed(this, 1000);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        instance = this;
        String action = intent == null ? null : intent.getAction();

        startForegroundCompat();

        if (ACTION_START.equals(action)) {
            int minutes = intent.getIntExtra("minutes", 25);
            String strict = intent.getStringExtra("strict");
            if (strict == null) strict = "normal";
            long now = System.currentTimeMillis();
            long planned = Math.max(1, minutes) * 60000L;
            SessionStore.start(this, now, now + planned, planned, strict);
            ensureOverlay();
            startTick();
        } else if (ACTION_ABORT.equals(action)) {
            finishSession("aborted", intent.getStringExtra("excuse"));
        } else {
            if (SessionStore.isActive(this)) {
                ensureOverlay();
                startTick();
            } else {
                stopSelf();
            }
        }
        return START_STICKY;
    }

    private void startTick() {
        if (ticking) return;
        ticking = true;
        h.removeCallbacks(tick);
        h.post(tick);
    }

    /* ==================== 悬浮遮罩 ==================== */

    private void ensureOverlay() {
        if (suppressed) return;
        if (!SessionStore.isActive(this)) return;
        if (overlay == null) showOverlay();
    }

    private void showOverlay() {
        if (overlay != null || wm == null) return;
        if (!Settings.canDrawOverlays(this)) return;

        Context themed = new ContextThemeWrapper(this, R.style.AppTheme);
        View v = LayoutInflater.from(themed).inflate(R.layout.overlay_lock, null);

        tvTime = v.findViewById(R.id.ovTime);
        tvQuote = v.findViewById(R.id.ovQuote);
        tvMeta = v.findViewById(R.id.ovMeta);
        Button early = v.findViewById(R.id.ovEarly);
        early.setOnClickListener(x -> openUnlock());

        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                type,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                        | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;

        try {
            wm.addView(v, lp);
            overlay = v;
            lastQuoteAt = 0L;
            paint(Math.max(0L, SessionStore.endAt(this) - System.currentTimeMillis()));
        } catch (Exception e) {
            overlay = null;
        }
    }

    private void removeOverlay() {
        if (overlay == null) return;
        try {
            wm.removeView(overlay);
        } catch (Exception ignored) {
        }
        overlay = null;
        tvTime = null;
        tvQuote = null;
        tvMeta = null;
    }

    private void paint(long left) {
        if (overlay == null) return;
        if (tvTime != null) tvTime.setText(Fmt.time(left));
        if (tvMeta != null) {
            tvMeta.setText("共 " + Math.round(SessionStore.planned(this) / 60000.0)
                    + " 分钟 · 离开 " + SessionStore.violations(this) + " 次");
        }
        long now = System.currentTimeMillis();
        if (tvQuote != null && now - lastQuoteAt > 12000L) {
            lastQuoteAt = now;
            tvQuote.setText(Quotes.pickOther(Quotes.LOCK, String.valueOf(tvQuote.getText())));
        }
    }

    private void openUnlock() {
        Intent i = new Intent(this, UnlockActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(i);
        } catch (Exception ignored) {
        }
    }

    /* ==================== 结束 ==================== */

    private void finishSession(String status, String excuse) {
        long now = System.currentTimeMillis();
        long start = SessionStore.startAt(this);
        long planned = SessionStore.planned(this);
        if (start <= 0L || planned <= 0L) {
            cleanup();
            return;
        }
        if (now >= SessionStore.endAt(this)) status = "completed";
        long actual = Math.max(0L, Math.min(now - start, planned));
        SessionStore.finish(this, status, actual, excuse);
        cleanup();
    }

    private void cleanup() {
        h.removeCallbacks(tick);
        ticking = false;
        suppressed = false;
        removeOverlay();
        try {
            stopForeground(true);
        } catch (Exception ignored) {
        }
        stopSelf();
    }

    @Override
    public void onDestroy() {
        h.removeCallbacks(tick);
        removeOverlay();
        if (instance == this) instance = null;
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    /* ==================== 通知 ==================== */

    private void startForegroundCompat() {
        Notification n = buildNotification();
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTI_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        } else {
            startForeground(NOTI_ID, n);
        }
    }

    private Notification buildNotification() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26 && nm != null) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "锁定状态", NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }

        Intent open = new Intent(this, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);

        b.setSmallIcon(R.drawable.ic_stat_lock)
                .setContentTitle("锁定中 · " + Rules.name(SessionStore.strict(this)))
                .setContentText("到点自动解开，提前退出要过三重验证")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(pi)
                .setWhen(SessionStore.endAt(this))
                .setUsesChronometer(true);

        if (Build.VERSION.SDK_INT >= 24) b.setChronometerCountDown(true);

        return b.build();
    }

    /* ==================== 给外部调用 ==================== */

    /** UnlockActivity 在前台时把遮罩收起来，离开时再放回去 */
    public static void setSuppressed(boolean s) {
        suppressed = s;
        LockService inst = instance;
        if (inst == null) return;
        if (s) inst.removeOverlay();
        else inst.ensureOverlay();
    }

    /** 无障碍服务发现前台应用变了，就把遮罩顶回去 */
    public static void reassert(Context c) {
        LockService inst = instance;
        if (inst != null) {
            if (!SessionStore.isActive(c)) {
                inst.cleanup();
                return;
            }
            inst.ensureOverlay();
            inst.startTick();
            return;
        }
        if (SessionStore.isActive(c)) {
            try {
                c.startForegroundService(new Intent(c, LockService.class).setAction(ACTION_REASSERT));
            } catch (Exception ignored) {
            }
        }
    }
}
