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

## Alternative being considered: Raspberry Pi 5, camera and scrcpy

No wiring tap. Nothing here is tested.

- A Pi 5, hidden in the storage compartment behind the knob, watches the hand on the
  knob with a camera and sends tilts with `adb shell input keyevent`.
- A small USB touchscreen on the Pi shows the box with
  [scrcpy](https://github.com/Genymobile/scrcpy) over wireless ADB and sends touches
  back. This replaces the idea of a second camera watching the car's screen.
- Two cameras on the Pi already work (set up for depth). First knob test: record rest,
  right, up and down with the hand on the knob, and see if they can be told apart.
- Before buying a screen: with Android Auto showing, run `scrcpy` on the Mac
  (`brew install scrcpy`). Does Android Auto appear and respond to clicks? (verify)
- Still to check: the Pi staying connected to the box in the car (box hotspot, verify),
  finding the new ADB port after a reboot, heat in the closed compartment, and whether
  the touchscreen needs HDMI as well as USB.

## Alternative being considered: ring magnet and 3-axis Hall sensor

Reads knob tilt with no wiring tap and no camera. Nothing here is tested.

- A ring magnet (magnetised top to bottom) around the knob, and a
  [TLV493D](https://www.infineon.com/part/TLV493D-A1B6) sensor held still beside the
  knob's base, on an ESP32 (I²C, 3.3 V; Arduino library "XENSIV TLx493D").
- Idea: turning the knob should leave the field about the same, while a tilt moves the
  magnet nearer to or farther from the sensor. (verify)
- Bench test first: log the three readings for rest, tilt right, up, down, press and
  turning. Only design a holder if they can be told apart.
- Open: does a tilt move the magnet far enough; holding the sensor without glue; the
  ring not getting in the way; ESP32 key presses reaching Android Auto.
- Not this: an AS5600 encoder in a cap on the knob. It reads rotation, not tilt, and
  if the cap holds the sensor, sensor and magnet turn together and read nothing.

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

Parts question answered (2027-01-01): no 3.3 V level shifter needed; list is in the knob logger design, "Hardware". In-car use also needs a 12 V to 5 V converter (verify rating). Next step unchanged: key event test above.
