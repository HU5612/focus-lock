package com.focuslock.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** 重启手机不算逃课：开机后把还没结束的会话接回去。 */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (!Intent.ACTION_BOOT_COMPLETED.equals(action)) return;
        if (!SessionStore.isActive(context)) return;
        try {
            Intent i = new Intent(context, LockService.class);
            i.setAction(LockService.ACTION_REASSERT);
            context.startForegroundService(i);
        } catch (Exception ignored) {
        }
    }
}
