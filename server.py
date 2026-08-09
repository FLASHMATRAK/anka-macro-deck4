#!/usr/bin/env python3
import json
import os
import subprocess
import threading
from pathlib import Path

from flask import Flask, jsonify, request
import pyautogui

ROOT = Path(__file__).resolve().parent
BUTTONS_FILE = ROOT / "buttons.json"
SETTINGS_FILE = ROOT / "settings.json"
PROFILES_DIR = ROOT / "profiles"

app = Flask(__name__)
lock = threading.Lock()


def load_json(path, fallback):
    if not path.exists():
        path.write_text(json.dumps(fallback, indent=2, ensure_ascii=False), encoding="utf-8")
    with path.open("r", encoding="utf-8") as f:
        return json.load(f)


def save_json(path, data):
    tmp = path.with_suffix(path.suffix + ".tmp")
    tmp.write_text(json.dumps(data, indent=2, ensure_ascii=False), encoding="utf-8")
    tmp.replace(path)


def buttons():
    with lock:
        return load_json(BUTTONS_FILE, [])


def settings():
    return load_json(SETTINGS_FILE, {"allowed_commands": {}})


def find_button(button_id):
    return next((b for b in buttons() if b.get("id") == button_id), None)


def press_button(button):
    action = button.get("type")
    value = button.get("value")

    if action == "text":
        pyautogui.write(str(value), interval=0.01)
    elif action == "key":
        pyautogui.press(str(value).lower())
    elif action == "hotkey":
        if not isinstance(value, list):
            raise ValueError("hotkey value bir liste olmalı")
        pyautogui.hotkey(*(str(k).lower() for k in value))
    elif action == "command":
        allowed = settings().get("allowed_commands", {})
        command_id = str(value)
        command = allowed.get(command_id)
        if not command:
            raise ValueError("Bu komut settings.json içinde izinli değil")
        subprocess.Popen(command, cwd=ROOT, shell=False)
    else:
        raise ValueError(f"Bilinmeyen action: {action}")


@app.get("/health")
def health():
    return jsonify({"ok": True, "name": "ANKA Macro Pad", "version": "2.0"})


@app.get("/buttons")
def get_buttons():
    return jsonify(buttons())


@app.put("/buttons")
def put_buttons():
    data = request.get_json(silent=True)
    if not isinstance(data, list):
        return jsonify({"ok": False, "error": "JSON array gerekli"}), 400
    for b in data:
        if not all(k in b for k in ("id", "name", "type", "value")):
            return jsonify({"ok": False, "error": "Geçersiz buton"}), 400
        if b["type"] not in {"text", "hotkey", "key", "command"}:
            return jsonify({"ok": False, "error": "Geçersiz type"}), 400
    with lock:
        save_json(BUTTONS_FILE, data)
    return jsonify({"ok": True, "buttons": data})


@app.post("/press")
def press():
    data = request.get_json(silent=True) or {}
    button = find_button(str(data.get("id", "")))
    if not button:
        return jsonify({"ok": False, "error": "Button not found"}), 404
    try:
        press_button(button)
        return jsonify({"ok": True})
    except Exception as exc:
        return jsonify({"ok": False, "error": str(exc)}), 400


@app.get("/profiles")
def get_profiles():
    PROFILES_DIR.mkdir(exist_ok=True)
    result = []
    for path in sorted(PROFILES_DIR.glob("*.json")):
        data = load_json(path, {"id": path.stem, "name": path.stem, "buttons": []})
        result.append({"id": path.stem, "name": data.get("name", path.stem)})
    return jsonify(result)


@app.post("/profile")
def activate_profile():
    data = request.get_json(silent=True) or {}
    profile_id = str(data.get("id", ""))
    path = PROFILES_DIR / f"{profile_id}.json"
    if not path.exists():
        return jsonify({"ok": False, "error": "Profile not found"}), 404
    profile = load_json(path, {})
    profile_buttons = profile.get("buttons", [])
    if not isinstance(profile_buttons, list):
        return jsonify({"ok": False, "error": "Profile buttons invalid"}), 400
    with lock:
        save_json(BUTTONS_FILE, profile_buttons)
    return jsonify({"ok": True, "profile": profile_id, "buttons": profile_buttons})


if __name__ == "__main__":
    host = os.environ.get("ANKA_HOST", "0.0.0.0")
    port = int(os.environ.get("ANKA_PORT", "5000"))
    print(f"ANKA Macro Pad server: http://{host}:{port}")
    app.run(host=host, port=port, debug=False)
