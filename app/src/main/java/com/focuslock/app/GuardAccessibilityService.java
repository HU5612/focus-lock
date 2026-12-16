package com.focuslock.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * 只做一件事：发现前台窗口变了，就把全屏遮罩重新顶到最上面。
 * 悬浮窗本身已经能盖住绝大多数界面，这个服务是保险。
 */
public class GuardAccessibilityService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null) return;
        if (event.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (!SessionStore.isActive(this)) return;
        LockService.reassert(this);
    }

    @Override
    public void onInterrupt() {
    }
}
