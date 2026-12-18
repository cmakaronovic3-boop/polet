package com.example.airgo;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

import java.util.Set;

public class AirService extends AccessibilityService {
    private String last = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        CharSequence p = e.getPackageName();
        if (p == null) return;
        String pkg = p.toString();
        if (pkg.equals(last)) return;
        last = pkg;
        Set<String> t = Util.targets(this);
        if (t.contains(pkg)) Util.setAirplane(this, true);
    }

    @Override
    public void onInterrupt() { }
}
