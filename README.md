# AirGo
Включает режим полёта при открытии выбранных приложений — только если VPN не активен (опцию можно отключить).

## Сборка
Во вкладке Actions скачай APK (artifact `AirGo-debug`).

## Нужные разрешения
1. `android.permission.WRITE_SECURE_SETTINGS` — выдаётся один раз по ADB:
   `adb shell pm grant com.example.airgo android.permission.WRITE_SECURE_SETTINGS`
2. Служба спец. возможностей «AirGo» — Настройки → Спец. возможности → AirGo → Включить
   (Android 13+: Приложения → AirGo → ⋮ → «Разрешить ограниченные настройки»).
3. `android.permission.ACCESS_NETWORK_STATE` — выдаётся автоматически (нужно для проверки VPN).

В приложении этот список показывается с отметками ✔/✘.
