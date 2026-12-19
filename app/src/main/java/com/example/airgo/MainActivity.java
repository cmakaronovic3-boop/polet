package com.example.airgo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends Activity {
    static final int BG = 0xFF000000, CARD = 0xFF121212, FIELD = 0xFF1E1E1E,
            ACCENT = 0xFF00E5A0, TXT = 0xFFFFFFFF, SUB = 0xFF9E9E9E, BAD = 0xFFFF5252;
    static final String WSS = "android.permission.WRITE_SECURE_SETTINGS";
    static final String ADB_CMD = "adb shell pm grant com.example.airgo android.permission.WRITE_SECURE_SETTINGS";

    EditText et;
    LinearLayout permBox;
    TextView vpnStatus;

    int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable round(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    TextView text(String s, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    LinearLayout card(String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(16), dp(16), dp(16));
        c.setBackground(round(CARD, 16));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(12);
        c.setLayoutParams(lp);
        if (title != null) c.addView(text(title, 16, ACCENT, true));
        return c;
    }

    Button btn(String t, boolean primary, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(t);
        b.setAllCaps(false);
        b.setTextColor(primary ? Color.BLACK : TXT);
        b.setBackground(round(primary ? ACCENT : FIELD, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(8);
        b.setLayoutParams(lp);
        b.setOnClickListener(l);
        return b;
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(24), dp(16), dp(24));
        sv.addView(root);

        root.addView(text("AirGo", 32, TXT, true));
        TextView sub = text("Режим полёта при запуске выбранных приложений", 14, SUB, false);
        sub.setPadding(0, dp(4), 0, dp(16));
        root.addView(sub);

        // --- Разрешения ---
        LinearLayout c1 = card("Необходимые разрешения");
        permBox = new LinearLayout(this);
        permBox.setOrientation(LinearLayout.VERTICAL);
        c1.addView(permBox);
        root.addView(c1);

        // --- Условие VPN ---
        LinearLayout c2 = card("Условие");
        Switch sw = new Switch(this);
        sw.setText("Включать режим полёта только без VPN");
        sw.setTextColor(TXT);
        sw.setTextSize(15);
        sw.setPadding(0, dp(10), 0, dp(4));
        sw.setChecked(Util.noVpnOnly(this));
        sw.setThumbTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{ACCENT, SUB}));
        sw.setTrackTintList(new ColorStateList(
                new int[][]{{android.R.attr.state_checked}, {}},
                new int[]{0x8000E5A0, 0xFF444444}));
        sw.setOnCheckedChangeListener((btnView, on) -> {
            Util.setNoVpnOnly(this, on);
            refreshVpn();
        });
        c2.addView(sw);
        vpnStatus = text("", 13, SUB, false);
        c2.addView(vpnStatus);
        TextView hint = text("Если VPN активен, приложение не включит режим полёта (иначе VPN оборвётся).", 12, SUB, false);
        hint.setPadding(0, dp(4), 0, 0);
        c2.addView(hint);
        root.addView(c2);

        // --- Приложения ---
        LinearLayout c3 = card("Приложения-триггеры");
        TextView l = text("Пакеты через запятую:", 13, SUB, false);
        l.setPadding(0, dp(8), 0, dp(6));
        c3.addView(l);
        et = new EditText(this);
        et.setText(Util.getRaw(this));
        et.setTextColor(TXT);
        et.setHintTextColor(SUB);
        et.setHint("com.example.app,com.other.app");
        et.setTextSize(14);
        et.setBackground(round(FIELD, 10));
        et.setPadding(dp(12), dp(10), dp(12), dp(10));
        c3.addView(et);
        c3.addView(btn("Выбрать из установленных", false, x -> pick()));
        c3.addView(btn("Сохранить", true, x -> {
            Util.saveRaw(this, et.getText().toString());
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        }));
        root.addView(c3);

        // --- Тест ---
        LinearLayout c4 = card("Проверка");
        c4.addView(btn("Тест: включить режим полёта", false, x -> {
            boolean ok = Util.setAirplane(this, true);
            Toast.makeText(this, ok ? "Записано" : "Нет прав (см. разрешения)", Toast.LENGTH_SHORT).show();
        }));
        c4.addView(btn("Тест: выключить режим полёта", false, x -> Util.setAirplane(this, false)));
        root.addView(c4);

        setContentView(sv);

        ShizukuHelper.listen(() -> grantViaShizuku());
    }

    @Override
    protected void onDestroy() {
        ShizukuHelper.unlisten();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshPerms();
        refreshVpn();
    }

    void permRow(String name, boolean ok, String desc) {
        TextView t = text((ok ? "✔ " : "✘ ") + name, 14, ok ? ACCENT : BAD, true);
        t.setPadding(0, dp(12), 0, dp(2));
        permBox.addView(t);
        permBox.addView(text(desc, 12, SUB, false));
    }

    void grantViaShizuku() {
        if (!ShizukuHelper.available()) {
            Toast.makeText(this, "Shizuku не запущен. Откройте Shizuku и запустите его.", Toast.LENGTH_LONG).show();
            return;
        }
        if (!ShizukuHelper.granted()) {
            ShizukuHelper.request(100);
            Toast.makeText(this, "Разрешите доступ AirGo в окне Shizuku", Toast.LENGTH_LONG).show();
            return;
        }
        final String pkg = getPackageName();
        new Thread(() -> {
            boolean ok = ShizukuHelper.run("pm grant " + pkg + " " + WSS);
            runOnUiThread(() -> {
                Toast.makeText(this, ok ? "Право выдано" : "Не удалось выдать право", Toast.LENGTH_LONG).show();
                refreshPerms();
            });
        }).start();
    }

    void refreshPerms() {
        permBox.removeAllViews();

        boolean wss = checkSelfPermission(WSS) == PackageManager.PERMISSION_GRANTED;
        String en = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean acc = en != null && en.contains(getPackageName());
        boolean net = checkSelfPermission("android.permission.ACCESS_NETWORK_STATE")
                == PackageManager.PERMISSION_GRANTED;

        permRow("1. android.permission.WRITE_SECURE_SETTINGS", wss,
                "Нужно, чтобы включать режим полёта. Выдаётся один раз: кнопкой ниже через Shizuku или командой ADB.");
        if (!wss) {
            permBox.addView(btn("Выдать через Shizuku (без ADB)", true, x -> grantViaShizuku()));
            boolean up = ShizukuHelper.available();
            TextView st = text("Shizuku: " + (up ? "запущен, доступ для AirGo " + (ShizukuHelper.granted() ? "выдан" : "не выдан") : "не запущен"), 12, SUB, false);
            st.setPadding(0, dp(6), 0, dp(8));
            permBox.addView(st);

            TextView cmd = text(ADB_CMD, 12, TXT, false);
            cmd.setTypeface(Typeface.MONOSPACE);
            cmd.setTextIsSelectable(true);
            cmd.setBackground(round(FIELD, 8));
            cmd.setPadding(dp(10), dp(8), dp(10), dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = dp(6);
            cmd.setLayoutParams(lp);
            permBox.addView(cmd);
            permBox.addView(btn("Скопировать команду ADB", false, x -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(ClipData.newPlainText("adb", ADB_CMD));
                Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show();
            }));
        }

        permRow("2. Служба спец. возможностей «AirGo»", acc,
                "Нужна, чтобы видеть, какое приложение открыто. Настройки → Спец. возможности → Установленные службы → AirGo → Включить. "
                        + "Если переключатель серый (Android 13+): Настройки → Приложения → AirGo → ⋮ → «Разрешить ограниченные настройки».");
        if (!acc) {
            permBox.addView(btn("Открыть спец. возможности", true, x ->
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        }

        permRow("3. android.permission.ACCESS_NETWORK_STATE", net,
                "Нужно, чтобы определять, включён ли VPN. Выдаётся автоматически при установке, делать ничего не нужно.");

        TextView note = text("Вместо пункта 1 можно использовать root-доступ (su). Если доступ в Shizuku выдан, режим полёта переключается и через него.", 12, SUB, false);
        note.setPadding(0, dp(12), 0, 0);
        permBox.addView(note);
    }

    void refreshVpn() {
        boolean vpn = Util.isVpnActive(this);
        vpnStatus.setText("VPN сейчас: " + (vpn ? "включён" : "выключен"));
        vpnStatus.setTextColor(vpn ? BAD : ACCENT);
    }

    void pick() {
        PackageManager pm = getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> list = pm.queryIntentActivities(i, 0);
        final List<String[]> apps = new ArrayList<>();
        for (ResolveInfo r : list) {
            apps.add(new String[]{r.loadLabel(pm).toString(), r.activityInfo.packageName});
        }
        Collections.sort(apps, (a, c) -> a[0].compareToIgnoreCase(c[0]));
        final Set<String> cur = new HashSet<>();
        for (String p : et.getText().toString().split("[,\\s;]+")) if (!p.isEmpty()) cur.add(p);
        String[] names = new String[apps.size()];
        boolean[] checked = new boolean[apps.size()];
        for (int k = 0; k < apps.size(); k++) {
            names[k] = apps.get(k)[0];
            checked[k] = cur.contains(apps.get(k)[1]);
        }
        new AlertDialog.Builder(this)
                .setTitle("Выбери приложения")
                .setMultiChoiceItems(names, checked, (d, which, is) -> checked[which] = is)
                .setPositiveButton("OK", (d, w) -> {
                    StringBuilder sb = new StringBuilder();
                    for (int k = 0; k < apps.size(); k++) {
                        if (checked[k]) {
                            if (sb.length() > 0) sb.append(",");
                            sb.append(apps.get(k)[1]);
                        }
                    }
                    et.setText(sb.toString());
                    Util.saveRaw(this, sb.toString());
                })
                .setNegativeButton("Отмена", null)
                .show();
    }
}
