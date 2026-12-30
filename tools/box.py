#!/usr/bin/env python3
"""Collect or change settings on the Android box, from a Mac on its Wi-Fi.

    python3 tools/box.py                          # collect: port scan, plus ADB info if open
    python3 tools/box.py keys                     # record what the knob and Back send, 40 s
    python3 tools/box.py set system NAME VALUE    # change one setting (asks first)
    python3 tools/box.py delete system NAME       # remove a setting that did not exist before

Options: --host ADDRESS (default: the Wi-Fi router), --port N (ADB, default 5555).
Collect and keys change no settings. Reports are saved in the current folder.
Lines that look like names, passwords or serial numbers are redacted; check a
report before sharing it all the same.
"""

import argparse
import collections
import concurrent.futures
import errno
import re
import shutil
import socket
import subprocess
import sys
import time

SENSITIVE = re.compile(
    r"ssid|psk|passw|passphrase|wifi_ap|softap|hotspot|bluetooth_name|bluetooth_address|"
    r"device_name|android_id|serial|imei|token|account|e-?mail",
    re.IGNORECASE,
)
MAC = re.compile(r"\b(?:[0-9a-f]{2}:){5}[0-9a-f]{2}\b", re.IGNORECASE)
SAFE = re.compile(r"[A-Za-z0-9_.-]+")

report = []


def say(text=""):
    print(text, flush=True)
    report.append(text)


def redact(text):
    out, hiding = [], False
    for line in text.splitlines():
        line = MAC.sub("<mac>", line)
        key = re.match(r"\[?[\w.:/-]+\]?(=|: )", line)
        if SENSITIVE.search(line):
            line = (line[: key.end()] if key else "") + "<redacted>"
            hiding = bool(key)
        elif key:
            hiding = False
        elif hiding:
            continue  # rest of a multi-line value
        out.append(line)
    return "\n".join(out)


def run(*cmd, timeout=30):
    try:
        done = subprocess.run(cmd, capture_output=True, timeout=timeout)
    except subprocess.TimeoutExpired:
        return "(timed out)"
    except OSError as e:
        return f"(could not run: {e})"
    return (done.stdout + done.stderr).decode("utf-8", "replace").strip()


def router():
    ports = run("networksetup", "-listallhardwareports")
    found = re.search(r"Hardware Port: Wi-Fi\nDevice: (\w+)", ports)
    return run("ipconfig", "getoption", found.group(1) if found else "en0", "router")


def probe(host, port):
    try:
        with socket.create_connection((host, port), timeout=1.5):
            return port, "open"
    except ConnectionRefusedError:
        return port, "closed"
    except socket.timeout:
        return port, "timeout"
    except OSError as e:
        return port, errno.errorcode.get(e.errno, str(e))


def http_get(host, port):
    try:
        with socket.create_connection((host, port), timeout=3) as s:
            s.sendall(f"GET / HTTP/1.0\r\nHost: {host}\r\n\r\n".encode())
            return s.recv(2000).decode("utf-8", "replace")
    except OSError as e:
        return f"(no reply: {e})"


def scan(host):
    say(f"Checking the main ports on {host}.")
    for port in (22, 23, 80, 443, 5555, 8080):
        say(f"  port {port}: {probe(host, port)[1]}")
    say("Scanning all other ports. This can take 10 minutes.")
    results = {}
    with concurrent.futures.ThreadPoolExecutor(200) as pool:
        for first in range(1, 65536, 4096):
            block = range(first, min(first + 4096, 65536))
            results.update(pool.map(lambda p: probe(host, p), block))
            found = [p for p in block if results[p] == "open"]
            print(f"  {block[-1] * 100 // 65535}% done {found or ''}", flush=True)
    say(f"Totals: {dict(collections.Counter(results.values()))}")
    opened = sorted(p for p, r in results.items() if r == "open")
    say(f"Open ports: {opened or 'none'}")
    for port in opened:
        if port != 5555:
            say(f"\n--- HTTP GET / on port {port} ---")
            say(redact(http_get(host, port)))


class Adb:
    def __init__(self, host, port):
        self.path = shutil.which("adb")
        self.target = f"{host}:{port}"

    def connect(self):
        if not self.path:
            say("adb is not installed. While online: brew install --cask android-platform-tools")
            return False
        say(run(self.path, "connect", self.target))
        print("If the box asks to allow debugging, tap Allow (waiting up to 60 s).")
        for _ in range(30):
            if run(self.path, "-s", self.target, "get-state") == "device":
                return True
            time.sleep(2)
        say("ADB did not connect.")
        return False

    def shell(self, command, timeout=30):
        return run(self.path, "-s", self.target, "shell", command, timeout=timeout)


COLLECT = [
    "getprop",
    "wm size",
    "wm density",
    "settings list system",
    "settings list secure",
    "settings list global",
    "pm list packages -f",
    "dumpsys input",
    "getevent -pl",
    "ls -l /system/usr/keylayout /vendor/usr/keylayout",
]


def collect(adb):
    for command in COLLECT:
        say(f"\n=== {command} ===")
        say(redact(adb.shell(command)))


def keys(adb):
    start = adb.shell("date '+%m-%d %H:%M:%S.000'")
    input("Press Enter, then: tilt up, down, left, right; rotate both ways; click; Back. ")
    print("Recording for 40 seconds...")
    say("\n=== getevent -lt (40 s) ===")
    say(redact(adb.shell("timeout 40 getevent -lt", timeout=60)))
    say("\n=== log lines about keys and input ===")
    log = adb.shell(f"logcat -d -v time -T '{start}'", timeout=60)
    wanted = re.compile(r"key|knob|input|rotary|dpad|steer", re.IGNORECASE)
    say(redact("\n".join(l for l in log.splitlines() if wanted.search(l))))


def change(adb, namespace, name, value):
    old = adb.shell(f"settings get {namespace} {name}")
    say(f"{namespace} {name} is now: {old}")
    action = f"put {namespace} {name} {value}" if value is not None else f"delete {namespace} {name}"
    if input(f"Run 'settings {action}'? Type yes: ") != "yes":
        say("Nothing changed.")
        return
    say(adb.shell(f"settings {action}"))
    say(f"{namespace} {name} is now: {adb.shell(f'settings get {namespace} {name}')}")
    if old == "null":
        say(f"To undo: python3 tools/box.py delete {namespace} {name}")
    else:
        say(f"To undo: python3 tools/box.py set {namespace} {name} '{old}'")


def main():
    parser = argparse.ArgumentParser(usage=__doc__)
    parser.add_argument("command", nargs="*")
    parser.add_argument("--host")
    parser.add_argument("--port", type=int, default=5555)
    args = parser.parse_args()
    command = args.command or ["collect"]
    wanted = {"collect": 1, "keys": 1, "set": 4, "delete": 3}
    if wanted.get(command[0]) != len(command):
        sys.exit(__doc__)
    if command[0] in ("set", "delete"):
        if command[1] not in ("system", "secure", "global"):
            sys.exit("The second word must be system, secure or global.")
        if not all(SAFE.fullmatch(word) for word in command[2:]):
            sys.exit("Names and values may only use letters, numbers, dot, dash and underscore.")
        if SENSITIVE.search(command[2]):
            sys.exit("This script does not change names or passwords.")

    host = args.host or router()
    if not host:
        sys.exit("No router found. Join the box's Wi-Fi, wait a few seconds and run again.")
    say(f"{time.ctime()}  {' '.join(command)}  box: {host}")
    adb = Adb(host, args.port)
    try:
        if command[0] == "collect":
            scan(host)
            if probe(host, args.port)[1] != "open":
                say(f"\nADB port {args.port} is not open, so no settings were read.")
            elif adb.connect():
                collect(adb)
        elif adb.connect():
            if command[0] == "keys":
                keys(adb)
            else:
                change(adb, command[1], command[2], command[3] if command[0] == "set" else None)
    finally:
        name = f"box-{command[0]}-{int(time.time())}.txt"
        with open(name, "w", encoding="utf-8") as f:
            f.write("\n".join(report) + "\n")
        print(f"\nSaved to {name}. Reconnect to your normal Wi-Fi.")


if __name__ == "__main__":
    main()
