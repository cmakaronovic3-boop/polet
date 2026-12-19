package com.example.airgo;

import android.content.pm.PackageManager;

import java.lang.reflect.Method;

import rikka.shizuku.Shizuku;

/** Обёртка над Shizuku: запуск команд от имени shell. */
public class ShizukuHelper {
    private static Shizuku.OnRequestPermissionResultListener listener;

    static boolean available() {
        try {
            return Shizuku.pingBinder();
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean granted() {
        try {
            return Shizuku.pingBinder()
                    && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
        } catch (Throwable t) {
            return false;
        }
    }

    static void request(int code) {
        try {
            Shizuku.requestPermission(code);
        } catch (Throwable ignored) { }
    }

    static void listen(final Runnable onGranted) {
        try {
            listener = (code, result) -> {
                if (result == PackageManager.PERMISSION_GRANTED) onGranted.run();
            };
            Shizuku.addRequestPermissionResultListener(listener);
        } catch (Throwable ignored) { }
    }

    static void unlisten() {
        try {
            if (listener != null) Shizuku.removeRequestPermissionResultListener(listener);
        } catch (Throwable ignored) { }
        listener = null;
    }

    /** Выполняет команду через Shizuku. Вызывать не из UI-потока. */
    static boolean run(String cmd) {
        try {
            Method m = Shizuku.class.getDeclaredMethod("newProcess",
                    String[].class, String[].class, String.class);
            m.setAccessible(true);
            Process p = (Process) m.invoke(null,
                    new Object[]{new String[]{"sh", "-c", cmd}, null, null});
            return p.waitFor() == 0;
        } catch (Throwable t) {
            return false;
        }
    }
}
