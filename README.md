# Kandove Cleaner

Minimalist one-tap Android home-screen shortcuts designed for senior phones and simple launchers (like Minimo Launcher):

- **Очистити все (Clear All Tasks):** Closes all recent tasks just like the system Recents "Clear all" button while keeping Telegram, Viber, and WhatsApp calls working.
- **Заблокувати екран (Lock Screen):** Instantly locks and turns off the screen.
- **Вимкнути телефон (Power Off):** Shows a large, high-contrast **Yes / No** confirmation dialog before safely shutting down the phone.

## How It Works
- **Root mode (recommended):** Uses Android's native `ActivityTaskManager.removeTask()`, `input keyevent 26`, and `svc power shutdown` via `su`. Instantaneous with zero UI flicker.
- **No-root fallback (Accessibility Service):** Uses Accessibility global actions (`GLOBAL_ACTION_RECENTS`, `GLOBAL_ACTION_LOCK_SCREEN`, `GLOBAL_ACTION_POWER_DIALOG`).

## Build
Built automatically via GitHub Actions (`.github/workflows/build.yml`). Download the ready-to-install APK from **Actions → Artifacts**.
