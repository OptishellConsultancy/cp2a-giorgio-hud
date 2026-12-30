# Test on a Mac: read (and carefully change) the box's settings

This covers the **Carlinkit CP2A-PRO Android box** this repo now tracks. It is not the embedded-Linux CP2A dongle; if you have that hardware instead, the old `tools/dongle.sh`/`tools/dongle.py` route (see README) is for you, not this file.

Confirmed working end-to-end on this unit. Requires `adb` (install once, while online: `brew install --cask android-platform-tools`).

## 1. Unlock the hidden developer menu (one-time, on the box itself)

1. **Settings → About → OS Version**, tap it **5 times**.
2. Open the new **Engineering Mode** entry, scroll to the bottom, open **Factory Production Setup**.
3. Password: try `126` first; if rejected, `20230429`.
4. Open the **Back Entry** tab. Confirm it says **wireless ADB** (not wired). If it says wired, tap "switch to wireless ADB" — this is a real change, so only do it if you mean to.

You only need to do this once; it stays unlocked.

## 2. Get the box and the Mac on the same Wi-Fi

The box cannot be its own Wi-Fi hotspot *and* join another network at the same time. For a bench session, join the box to a phone's hotspot (or any other Wi-Fi), and join the Mac to the same network. Your car's own use (the box's own hotspot, or wired CarPlay) is unaffected once you switch it back afterwards.

## 3. Connect

```sh
adb mdns services
```

Look for a line like:

```
adb-XXXXXXXXXXXX-XXXXXX	_adb-tls-connect._tcp	<box-ip>:<port>
```

Then:

```sh
adb connect <box-ip>:<port>
adb devices   # should show the box as "device", not "offline"
```

No pairing code is needed once a Mac's key has been trusted once (confirmed: this unit asks for **no** confirmation at all over Wi-Fi). The advertised port changes on every reboot/reconnect — re-run `adb mdns services` each time.

## 4. Read-only checks

```sh
python3 tools/box.py                 # port scan + settings/app dump, saved to box-collect-*.txt
python3 tools/box.py keys            # records what the knob/Back send, while you work the controls
```

Reports are saved in the current folder and are git-ignored (`box-*.txt`). Lines that look like Wi-Fi names, MACs or serial numbers are redacted, but check a report before sharing it anywhere.

## 5. Changing something

```sh
python3 tools/box.py set system NAME VALUE
python3 tools/box.py delete system NAME
```

This shows the current value, asks you to type `yes`, makes the change, and prints the exact command to undo it. Use `adb shell getprop`/`setprop` directly for system **properties** (different from `settings`); `tools/box.py` only covers `settings`. Note the old value yourself before changing a property by hand.

## Known state, as of this testing session

- `persist.ly.app.install` is currently **`true`** (changed from `false`, left enabled on purpose — see README, "Installing your own app").
- No other persistent setting was left changed; `persist.ly.key.switch.aa.cp` and `settings system ly_key_mode` were both tested and reverted.
- No root. `/system` is read-only, no `su`. `adb reboot bootloader` / `adb reboot fastboot` both just reboot the box back into normal Android.
