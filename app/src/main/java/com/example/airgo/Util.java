package com.example.airgo;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.provider.Settings;

import java.util.HashSet;
import java.util.Set;

public class Util {
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("airgo", Context.MODE_PRIVATE);
    }

    static String getRaw(Context c) {
        return prefs(c).getString("targets", "");
    }

    static void saveRaw(Context c, String raw) {
        prefs(c).edit().putString("targets", raw).apply();
    }

    static Set<String> targets(Context c) {
        Set<String> s = new HashSet<>();
        for (String p : getRaw(c).split("[,\\s;]+")) {
            if (!p.trim().isEmpty()) s.add(p.trim());
        }
        return s;
    }

    /** Включает/выключает режим полёта. Сначала через WRITE_SECURE_SETTINGS, потом через root. */
    static boolean setAirplane(Context c, boolean on) {
        boolean ok = false;
        try {
            ok = Settings.Global.putInt(c.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, on ? 1 : 0);
            try {
                Intent i = new Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED);
                i.putExtra("state", on);
                c.sendBroadcast(i);
            } catch (Exception ignored) { }
        } catch (Exception ignored) { }
        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c",
                    "cmd connectivity airplane-mode " + (on ? "enable" : "disable")});
        } catch (Exception ignored) { }
        return ok;
    }
}
