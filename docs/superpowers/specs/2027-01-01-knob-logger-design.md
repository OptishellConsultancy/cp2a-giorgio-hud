# Listen-only knob logger: design for approval

Date: 2027-01-01, revision 3. Status: **approved as the logger design, nothing built.**

**Tap point: TBD.** Nobody has yet reached the EMCM connector on this car, so any
build plan is conditional on the access check (milestone 0). This approval
does not approve an in-car install, which waits on milestone 0.

## Why

Tilt right, up and down do not reach the box through CarPlay. A bridge could add
them, but only if we can read them somewhere. This logger answers one question:
**for each knob action, which wire shows it: EMCM LIN (pin 2), BH-CAN (pins 4/5),
or neither?**

Not in scope: sending anything to the car, the bridge, Wi-Fi, the box app.

## EMCM connector

From Alfa's Giulia infotainment PDF
([source](https://forum.clubalfa.it/attachments/multimedia-giulia-pdf.283823)).

| Pin | Function | Logger |
|---|---|---|
| 1 | +30 (permanent battery) | **do not touch** |
| 2 | LIN | tap |
| 3 | Ground | tap (or chassis) |
| 4 | BH-CAN H | tap |
| 5 | BH-CAN L | tap |
| 6, 7, 10 | Not connected | |
| 8 | Volume knob supply | do not touch |
| 9 | Ground | |

Pin 2 probably runs to the volume knob, which is also on LIN (*verify*). Which
module is the LIN master is unknown.

## Options considered

| Option | For | Against |
|---|---|---|
| **A. One ESP32 reads both (picked)** | One log, one clock; can grow into the bridge | Needs firmware |
| B. USB logic analyser | Shows raw waveforms | Still needs transceivers or level circuits; LIN and CAN decoding by hand |
| C. Ready-made USB-CAN plus a LIN sniffer | Less assembly | Two logs with separate clocks |

For LIN: the first build uses a **TJA1021 transceiver module**, not a bare
resistor divider; no divider is part of this design. The transceiver has a proper receive threshold and gives clean edges.
Its cost: it contains a transmitter, so "cannot transmit" rests on how it is
wired, where a divider could not transmit at all.

## Hardware

- ESP32 DevKit (ESP32-WROOM-32), powered by USB from the Mac.
- SN65HVD230 CAN module (3.3 V), **120 ohm resistor removed**, with its RS pin
  reachable (a pin or jumper, or lift the resistor that ties RS to ground).
- TJA1021 LIN module, **master resistor (1 kΩ) removed or disabled**.
- 10 kΩ pull-up, 1 A inline fuses, insulated back-probe pins.

| From | To |
|---|---|
| EMCM pin 4, fused | CAN module CANH |
| EMCM pin 5, fused | CAN module CANL |
| CAN CRX | ESP32 GPIO 21 |
| CAN CTX (chip pin D) | ESP32 3V3 |
| CAN RS | ESP32 3V3 |
| EMCM pin 2, fused | LIN module LIN |
| LIN VBAT | 12 V accessory socket, fused (**never EMCM pin 1**) |
| LIN RXD | ESP32 GPIO 16, with 10 kΩ pull-up to 3V3 |
| LIN TXD | ESP32 3V3 |
| LIN SLP_N | ESP32 GPIO 17 |
| EMCM pin 3 or chassis | ESP32 GND, both module grounds, 12 V ground |

### Why it should not talk to the car

**CAN** ([SN65HVD230 datasheet](https://www.ti.com/lit/ds/symlink/sn65hvd230.pdf)):
- RS above 0.75 × VCC is the chip's listen-only standby: driver off, receiver on.
- D is the transmit input: low = dominant, high or open = recessive. Tying it to
  3V3 is a second layer.
- The ESP32 controller is also set to listen-only: no acknowledgements or error
  frames. The firmware assigns its transmit signal to an unconnected pin.

**LIN** ([TJA1021 datasheet](https://www.nxp.com/docs/en/data-sheet/TJA1021.pdf)):
- The transceiver has no listen-only mode that still receives.
- TXD high (2 V or more) keeps the transmitter output recessive. It is wired to
  3V3, not to a UART.
- SLP_N high selects Normal mode, where it receives. The ESP32 raises it after
  boot; the chip pulls it low otherwise.
- With the master resistor gone it loads the bus like any other LIN slave, with
  its internal 30 kΩ pull-up.

RXD is open-drain, so the 10 kΩ sets its high level to 3.3 V. **Check that the
module does not also pull RXD to 5 V** before connecting the ESP32.

## Firmware and logging

- CAN at 125 kbit/s, through the ESP32's CAN (TWAI) controller (*verify* the
  speed; it comes from community projects for this car).
- LIN on UART1, receive only. Speed unknown: measure the shortest pulse, then set
  19200, 10417 or 9600. LIN breaks split the frames.
- Both are interrupt-driven; nothing is polled or bit-banged.
- One monotonic clock for both buses: the ESP32's microsecond timer, written as milliseconds. CAN is
  stamped in the receive interrupt. LIN is stamped when its task handles the
  break, which may lag by a few milliseconds (*verify*); actions are seconds apart.
- Buffers: 256 CAN frames, 2 KB LIN receive buffer, one task writing to USB at
  460800 baud.
- A status line each second: counts, errors and **dropped messages**. A very busy
  CAN bus could exceed the USB speed; any drop means rerun faster.

## Mac capture script

One bash script, like `tools/dongle.sh`. It records the log and prompts for each
action, marking its start and end in the log:

1. 10 s idle baseline.
2. Rotary: turn left, turn right, short press, long press, tilt left, right, up, down.
3. Volume knob: turn up, turn down, press, tilt left, tilt right.
4. Each action three times.

The log comes back to the PC, where each action is compared with the baseline.

## Milestones

Each must pass before the next starts, except that milestone 1 may run in
parallel with milestone 0.

### 0. Access check (car, no electronics)

Follow the trim steps below with ignition off. Find the EMCM connector, photograph
it and read its pin numbers. Do not probe or pierce anything.

**Pass:** the connector's wire side can be reached with a probe, with room to work.

Nothing is bought or built until this passes, unless you choose to run the bench
test in parallel. The in-car work waits either way. If it fails, either another LIN tap
point is found first, or the design is cut to CAN on the OBD port and approved
again.

**Trim.** From a
[Giulia owner's guide with photos](https://inkocraft.weebly.com/center-console-dismantling.html):

1. Pull up the coin holder.
2. Pull the rear finisher with the air vents backwards (4 clips).
3. Remove the armrest (2 Torx screws, 1 hex).
4. Lift the cover panel gently from the back (4 metal clips, 2 plastic hooks;
   mind 2 small hooks at the front). Unlock the parking brake switch connector by
   pushing its red lock outwards.

The guide ends there. **Whether the EMCM connector is reachable at that point is
unverified.** I found no other place to tap pin 2.

### 1. Bench, no car

Extra parts: a second ESP32 as sender, with its own TJA1021 (master resistor
**fitted**) and SN65HVD230; a 12 V supply; a temporary 120 Ω at the logger end.

Pass:
- Logger receives the sender's known CAN and LIN frames, `drop=0`.
- With the sender expecting acknowledgements, it reports none: the logger is not
  acknowledging.
- LIN stays high at 12 V while the logger boots, resets and is flashed.
- RS and D on the CAN module read 3.3 V; RXD never exceeds 3.3 V.

The sender otherwise runs in self-test mode, which needs no acknowledgement.

### 2. Car, OBD port only (no trim removal)

Logger CAN on OBD pins 3 and 11 (*verify* these carry BH-CAN on this car). If the
knob actions appear here, CAN needs no console work. LIN has no OBD access.

### 3. Car, EMCM connector

Remove the trim as in milestone 0, then follow the probe procedure.

## Probe procedure

**Tools:** a multimeter and insulated back-probe pins. No bare needles. A
ready-made breakout is better if one fits this connector (none identified).

**Rules**

- Black meter lead clipped to chassis ground first, so only one probe is ever near
  the connector.
- Never have bare metal on pins 1 and 2 at the same time. Fit one pin at a time.
- Do not pierce wires.

**Orientation.** Read the pin numbers moulded on the connector. You probe from the
wire side, which mirrors the view of the mating face. Photograph it and mark pin 1.

**Unplugged first, if it unplugs safely** (ignition off; unplugging may store a
fault code, *verify*). On the car-side half, check pins 1, 3, 9 and 4-5. Pin 2
may read 0 V unplugged if the module drives that bus, so judge it plugged in.
Plug back in before logging.

**Expected readings**

| Pin | State | Expect |
|---|---|---|
| 1 | Ignition off | Battery voltage, about 12 V |
| 3, 9 | Car asleep | Near 0 Ω to chassis |
| 4 to 5 | Car asleep | About 60 Ω (*verify*: assumes normal CAN termination) |
| 2 | Plugged in, ignition on | 60 % to 100 % of battery voltage |

Pin 2 idles near battery voltage and is pulled low during frames. A meter shows
the average, so it may read a little under idle; it cannot show the low level.
Decoded frames starting `55` are the pass for that. Near 0 V, or above battery
voltage, means stop. So does any other reading that differs from the table.

**Connecting.** Ignition off. Ground first, then 12 V to the LIN module, then
pins 2, 4 and 5 one at a time. Check no probe touches another. Ignition on, Mac on
battery.

## Risks

- **Pin 1 is live battery, next to pin 2.** Use insulated probes and fit one at a
  time. The inline fuses protect leads, but **not against a probe bridging pins 1
  and 2 at the connector**.
- Do not pierce wires; back-probe.
- Trim clips and hooks can break.

## How we read the result

| Result | Next step |
|---|---|
| Actions show on BH-CAN at OBD | Bridge can use OBD; no console tap needed |
| Actions show on BH-CAN at EMCM only | Bridge taps CAN at the console |
| Actions show on LIN only | Design the bridge around a LIN tap |
| Split between CAN and LIN | Bridge reads both |
| Neither | Check the probes against known traffic, then look for another path |
