package com.example.airgo;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.*;

import java.util.*;

public class MainActivity extends Activity {
    EditText et;
    TextView status;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        ScrollView sv = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);
        sv.addView(root);

        status = new TextView(this);
        root.addView(status);

        TextView l = new TextView(this);
        l.setText("\nПриложения-триггеры (пакеты через запятую):");
        root.addView(l);

        et = new EditText(this);
        et.setText(Util.getRaw(this));
        root.addView(et);

        root.addView(btn("Выбрать из установленных", v -> pick()));
        root.addView(btn("Сохранить", v -> {
            Util.saveRaw(this, et.getText().toString());
            Toast.makeText(this, "Сохранено", Toast.LENGTH_SHORT).show();
        }));
        root.addView(btn("Включить спец. возможности (сервис AirGo)", v ->
                startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))));
        root.addView(btn("Тест: включить режим полёта", v -> {
            boolean ok = Util.setAirplane(this, true);
            Toast.makeText(this, ok ? "Записано" : "Нет прав (см. статус)", Toast.LENGTH_SHORT).show();
        }));
        root.addView(btn("Тест: выключить режим полёта", v -> Util.setAirplane(this, false)));

        setContentView(sv);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean perm = checkSelfPermission("android.permission.WRITE_SECURE_SETTINGS")
                == PackageManager.PERMISSION_GRANTED;
        String en = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean acc = en != null && en.contains(getPackageName());
        status.setText("WRITE_SECURE_SETTINGS: " + (perm ? "выдано ✔" : "НЕ выдано ✘") +
                "\nСервис слежения: " + (acc ? "включён ✔" : "выключен ✘") +
                (perm ? "" : "\n\nВыдай права по ADB:\nadb shell pm grant " + getPackageName() +
                        " android.permission.WRITE_SECURE_SETTINGS"));
    }

    Button btn(String t, View.OnClickListener c) {
        Button b = new Button(this);
        b.setText(t);
        b.setOnClickListener(c);
        return b;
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
