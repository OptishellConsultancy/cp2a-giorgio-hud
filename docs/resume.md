# Resume here (written 2027-01-01)

Goal: get knob tilt right, up and down into Android Auto on the CP2A-PRO box, and
keep the best audio path. Background: [notes.md](notes.md). Box access from a Mac:
[MAC-TEST.md](../MAC-TEST.md).

## Plan

An ESP32 taps the knob wiring and sends events to the box wirelessly, hidden with
the box. Candidate: the ESP32 acts as a Bluetooth LE keyboard. Design and plan for
the first step (a listen-only logger):
[spec](superpowers/specs/2027-01-01-knob-logger-design.md),
[plan](superpowers/plans/2027-01-01-knob-logger.md).

## Next session, over wireless ADB

Do this parked. First test: does a key press reach Android Auto at all?

1. Connect as in MAC-TEST.md (`adb mdns services`, then `adb connect <box-ip>:<port>`).
2. With the box's **Settings** app open, run `adb shell input keyevent 20` (down).
   The highlight should move.
3. With **Android Auto** showing, run each of these and note what happens:

   | Key | Command |
   |---|---|
   | Up | `adb shell input keyevent 19` |
   | Down | `adb shell input keyevent 20` |
   | Left | `adb shell input keyevent 21` |
   | Right | `adb shell input keyevent 22` |
   | Enter | `adb shell input keyevent 66` |
   | Back | `adb shell input keyevent 4` |

4. Repeat with the Rii i6 keyboard. Injected ADB keys and a real keyboard may not
   behave the same. `adb shell getevent -lp` should list the keyboard.

If the arrows move around Android Auto, the ESP32 route can work. If they only work
in Settings, solve that before buying parts. The Android Auto Patcher changes what
Back does, so note whether it is switched on.

## Also open

- **Wired phone:** plug the phone into the box's spare port with a data cable. Does
  Android Auto start over it and keep playing with phone Wi-Fi off? Untested.
- **Box-local audio:** play a downloaded track on the box. Does it reach the car
  speakers? Untested.
- **Knob wire:** not proven. EMCM pin 2 (LIN) may only be the volume knob; the rotary
  may be on BH-CAN (pins 4/5). Milestone 0 in the spec (reach the connector and
  photograph it, ignition off, no probing) is still to be done.

## Ruled out or set aside

- Aftermarket MMI interface boxes: no seller page checked claims tilt or Back works,
  and some send audio through AUX.
- The embedded-Linux CP2A dongle pages and tools: a different device from this box.
