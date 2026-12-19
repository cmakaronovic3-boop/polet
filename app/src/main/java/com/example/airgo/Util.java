package com.example.airgo;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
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

    /** Включать режим полёта только когда VPN не активен (по умолчанию — да). */
    static boolean noVpnOnly(Context c) {
        return prefs(c).getBoolean("novpn", true);
    }

    static void setNoVpnOnly(Context c, boolean v) {
        prefs(c).edit().putBoolean("novpn", v).apply();
    }

    /** true, если сейчас есть активное VPN-подключение. Нужен ACCESS_NETWORK_STATE. */
    @SuppressWarnings("deprecation")
    static boolean isVpnActive(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            for (Network n : cm.getAllNetworks()) {
                NetworkCapabilities nc = cm.getNetworkCapabilities(n);
                if (nc != null && nc.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return true;
            }
        } catch (Exception ignored) { }
        return false;
    }

    /** Включает/выключает режим полёта: WRITE_SECURE_SETTINGS, а также Shizuku или root, если доступны. */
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

        final String cmd = "cmd connectivity airplane-mode " + (on ? "enable" : "disable");
        new Thread(() -> {
            if (ShizukuHelper.granted()) ShizukuHelper.run(cmd);
        }).start();

        try {
            Runtime.getRuntime().exec(new String[]{"su", "-c", cmd});
        } catch (Exception ignored) { }
        return ok;
    }
}
