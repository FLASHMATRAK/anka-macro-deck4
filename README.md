# ANKA Macro Pad v2

Android 9+ / Kotlin / Jetpack Compose + Linux PC Python/Flask server.

## 1. PC server

```bash
sudo apt install python3 python3-venv
cd AnkaMacroPad
python3 -m venv .venv
source .venv/bin/activate
pip install flask pyautogui
python server.py
```

Server default: `0.0.0.0:5000`

Linux desktop automation may require a working X11 session. On Wayland, pyautogui/keyboard injection can be restricted.

## 2. Android build

Requirements:
- JDK 21 (the project targets Java 17 bytecode, so JDK 21 is fine)
- Android SDK 35
- Gradle 8.7

From the project directory:

```bash
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

APK:
`app/build/outputs/apk/debug/app-debug.apk`

## 3. Wi-Fi

Run the PC server and find the PC LAN IP:

```bash
ip addr
```

Enter that IP in ANKA > Settings. Default port is 5000.

PC and phone must be on the same LAN.

## 4. USB mode

Android apps cannot create an ADB reverse tunnel by themselves without additional privileged/root access. Use the PC's adb command:

```bash
adb reverse tcp:5000 tcp:5000
```

Then select USB mode in ANKA. The app will connect to `127.0.0.1:5000`.

USB debugging must be enabled and the phone authorized.

## 5. buttons.json

All buttons live on the PC. The phone downloads them from `GET /buttons`.

Supported types:
- `text`
- `key`
- `hotkey`
- `command`

`command` is deliberately allowlisted through `settings.json`; the phone cannot send arbitrary shell commands.

## 6. Profiles

Profiles live in `profiles/*.json`. The active profile is copied into `buttons.json`.

Example:
`profiles/default.json`

## API

- `GET /health`
- `GET /buttons`
- `PUT /buttons`
- `POST /press`
- `GET /profiles`
- `POST /profile`

## Notes

The Edge panel requires Android's "draw over other apps" permission.
The current edge panel opens by tapping the handle. The handle view is also prepared as the base for swipe expansion.
