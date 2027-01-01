# Knob tilt reader: ring magnet and one Hall sensor

Date: 2027-01-01. Status: approved 2027-01-01. Nothing here is tested.

## Intent

Get tilt **right, up and down** into Android Auto on the CP2A-PRO box. The car's
CarPlay description of the knob has no fields for these ([notes](../../notes.md)),
so they have to be read from the knob itself.

## Goals

- Detect right, up and down, and send each as one arrow key press.
- No tap into the car's wiring, no camera, nothing glued, and small enough to look
  like part of the car.

## Not goals

- Left tilt (Back): the Android Auto Patcher already handles it.
- Turning and pressing: the car already sends these. The reader must ignore them.
- Screen touch, and the telemetry HUD.

It has failed, even if it technically works, if it sends a key the driver did not
ask for, or gets in the way of turning, pressing or tilting.

## Approaches

| Approach | Trade-off |
|---|---|
| **One sensor, diagonal to the knob (chosen)** | Smallest; two tilts could look alike |
| Two sensors a quarter-turn apart | Clearer directions and better rejection of stray fields; more wiring and probably an I²C multiplexer |

Chosen on 2027-01-01: one sensor. A second is added only if stage 1 readings overlap.

Set aside: AS5600 encoder in a knob cap (reads rotation, not tilt), camera (hand hides
the knob, needs a Pi 5), LIN/CAN wiring tap (the [logger design](2027-01-01-knob-logger-design.md)
stays as the fallback).

## Parts

- Ring magnet, magnetised top to bottom (axial), sized to grip the knob by friction.
- [TLV493D-A1B6](https://www.infineon.com/part/TLV493D-A1B6) 3-axis Hall sensor
  breakout, I²C, 3.3 V. Arduino library: "XENSIV TLx493D".
- ESP32 with Bluetooth LE, to act as a keyboard. USB power from a laptop for stage 1.

## How it works

The sensor stays still, diagonally behind the knob (rear right). The magnet turns and
tilts with the knob. A ring magnetised top to bottom should give nearly the same
reading as it turns, while each tilt moves it differently relative to the sensor.
(verify)

## Stage 0: checks at the car

1. Knob diameter, and the space around and under it for a ring.
2. Does a tilt rock the knob or slide it, and how far?
3. With Android Auto showing, do right, up and down do nothing today?
4. `adb shell input keyevent 19`, `20` and `22`: do they move around Android Auto?
   If not, stop: no sensor helps until keys get in.

## Stage 1: can the sensor tell them apart?

ESP32 prints the three field readings to the laptop with a label for each trial. No
Bluetooth and no holder.

- Poses: rest, right, up, down, left, press, and turning through a full circle.
- 20 trials of each tilt, repeated with the knob at three different turn positions
  and after taking the ring off and refitting it twice.
- Try more than one ring size and sensor distance. Readings must stay inside the
  sensor's range.

**Pass:** every logged right, up and down can be told apart from each other and from
rest, left, press and turning, with a clear gap between the groups. Failing that, try
the second sensor. Failing that, stop.

## Stage 2: the fitted reader

Only after stages 0 and 1 pass.

- At power-up, record the resting reading. Follow slow drift only while the knob is
  still.
- A tilt counts when the change from rest is close to a recorded tilt. Anything else
  sends nothing.
- One press per tilt: the knob must return to rest before the next.
- Keys over Bluetooth LE keyboard: up, down and right arrows.
- Unplugged or failed, the car's knob behaves exactly as it does now.

## Risks

- The tilt may move the magnet too little to read.
- Turning may change the reading if the ring is uneven or off-centre.
- Nearby magnets (a phone mount) and the car's heading may shift the reading.
- A friction-fit ring may creep. It must not be able to jam the knob or drop into the
  gear selector area.

## Left to the builder

Holder shape and mounting without glue, cable routing, ESP32 model and Bluetooth
keyboard library, thresholds (from stage 1 data), and how the ESP32 is powered in the
car.
