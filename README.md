# cp2a-giorgio-hud

Fullscreen Android Auto and a live vehicle telemetry HUD on the ETM (i.MX6QP head unit) of a 2018 Alfa Romeo Giulia (Giorgio platform), pursued through the Carlinkit CP2A wireless dongle, a custom Android Auto app run through it, or both.

**Status:** research only. There is no code yet. The hardware facts and findings below are a handover from earlier research; anything marked *verify* has not been confirmed against the physical unit.

## Relationship to AlfaRomeo-ETM

[AlfaRomeo-ETM](https://github.com/OptishellConsultancy/AlfaRomeo-ETM) is the sister project. It pursues the same goal through modified ETM firmware, which is blocked on OEM signing. This repo tries the other side of the USB cable: an accessory dongle that we own and can modify, with no OEM signature needed.

## Fullscreen is unproven

The dongle and phone cannot solve fullscreen by themselves, because the ETM fixes the Android Auto size on its own side. The sister project's static analysis of ETM firmware `090.000.061` found four independent places:

| Owner | What is fixed |
|---|---|
| Advertised profile (`bcm_aap`) | `addSupportedConfiguration(1,1,0,0,160,0,10000)`: 800×480, 30 FPS, no margins, 160 DPI |
| Decoder (`h264StreamingInit`) | 800×480, one width/height pair used for both the H.264 input and the output rectangle |
| Compositor (`ilmG25.conf`) | Layer 300 and surface 30 at 800×480 |
| HMI (HTML5) | A 480×480 sidebar on the right of the 1280×480 display |

The dongle does not negotiate any of them. Fullscreen through this project is therefore speculative. It would need evidence that the dongle can change what reaches the screen despite all four.

The sister project's candidate for native fullscreen is Android Auto at 1280×720 with a 240-pixel total vertical margin, cropped to 1280×480. It needs ETM changes and has not been run on the car. Details: [CL05–CL07](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL05_CL07_Findings.md), [CL08–CL10](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL08_CL10_Findings.md), [CL11–CL13](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL11_CL13_Findings.md).

## Hardware: Carlinkit 4.0 (CP2A)

| Item | Detail |
|---|---|
| Model | Carlinkit 4.0, product code CPC200-2Air ("2air", CP2A) |
| SoC | NXP/Freescale i.MX6 UltraLite, ARM Cortex-A7 (ARMv7). Not the ETM's i.MX6QP |
| Flash | 16 MB SPI NOR, Macronix MX25L12835F. The chip is fake-marked "ATMEL AT91SAM9260" (known obfuscation) |
| RAM | About 1 Gb, Micron or SK Hynix |
| Wi-Fi/BT | Depends on revision: Realtek RTL8822BS/CS/8733BS, NXP/Marvell IW416, or Broadcom BCM4358 family |
| OS | Embedded Linux, about 3.14 |
| Web UI | Boa 0.94, CGI config at `/cgi-bin/server.cgi` |
| Firmware family | Likely `U2AC_AUTOKIT` ("2air", 2025.12 lineage, modular "HWFS" firmware, HAB signing era 3). *Verify on the unit* |

*Verify* the model name too: ludwig-v discussion #205 is titled "CarlinKit 5.0 CPC200-2air", while this table has the 2air as Carlinkit 4.0.

*Verify* the flash, RAM, Wi-Fi/BT chip and firmware version on the actual unit before relying on any of them.

> [!WARNING]
> **"C2Air" is not CP2A.** A "C2Air"-branded adapter is built on a different platform: Allwinner V821 (RISC-V), AICSemi AIC8800 Wi-Fi and Tina Linux. It shares nothing with CP2A despite the similar name. Identify a unit by its SoC before touching flash, never by product name.

*Verify* first which model this is. The ludwig-v repo lists **4.0 as `U2AW`** and **5.0 as `U2AC`**, and Carlinkit's [2air page](https://www.carlinkit.com/2air) calls the 2air a 5.0. So "4.0" and "CPC200-2Air / `U2AC`" above probably describe different devices.

## Dongle firmware already analysed

The sister project did a read-only analysis of **U2AW**`_AUTOKIT` firmware ([CL02–CL04](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL02_CL04_Findings.md)). This is not the `U2AC` family listed above, so *verify* which one the unit runs before reusing any of it.

- The 2025.10.31.1346 update image decodes with ludwig-v's published [`FirmwareU2AW.sh`](https://github.com/ludwig-v/wireless-carplay-dongle-reverse-engineering/blob/master/Firmware_Tools/FirmwareU2AW.sh). It is an overlay archive, not a full flash dump.
- `ARMAndroidAuto`, the binary Track A most needs to read, is still packed. Unpacking it for that version is not complete.
- The dongle's configuration table has `AndroidAutoWidth` (up to 1920), `AndroidAutoHeight` (up to 1080) and `ScreenDPI` keys. What reads the width and height keys is unresolved.

## Prior art

| Project | What it gives us |
|---|---|
| [ludwig-v/wireless-carplay-dongle-reverse-engineering](https://github.com/ludwig-v/wireless-carplay-dongle-reverse-engineering) | Root through a custom image flash; firmware unpack/repack until Carlinkit hardened packing (2021.03.06) and the kernel (anti-strace); cross-device flashing with a chip programmer (ASProgrammer, XGEcu, Raspberry Pi) and a tested compatibility matrix |
| [lvalen91/CPC200-CCPA_resources](https://github.com/lvalen91/CPC200-CCPA_resources) | Deep docs on the related A15W/CCPA and C2Air variants: box codes, firmware diffs, web settings API, a confirmed USB Zero-Length-Packet bug in AA and CarPlay (fix untested), and a custom firmware build guide for the RISC-V variant (an approach template, not directly portable) |
| [muvatec/switch-phone-aa](https://github.com/muvatec/switch-phone-aa) | A shipped Android app with its own screen inside the AA session (BLE phone switching) on an unmodified CPC200-2Air. Its docs confirm the dongle-to-head-unit USB protocol is AOA plus Android Auto, and that `/etc/uuid_sign` is a manufacturer activation file |
| [ludwig-v discussion #205](https://github.com/ludwig-v/wireless-carplay-dongle-reverse-engineering/discussions/205) | A real recovery: patching a Broadcom driver chip-ID whitelist in IDA and hand-assembling firmware from mixed sources with `dd`. The dongle is hackable, but it takes real reverse engineering, not just reflashing another stock image |
| [tzebrowski/ObdGraphs](https://github.com/tzebrowski/ObdGraphs) (Apache-2.0) | Android/Kotlin app with native Alfa Romeo 2.0 GME (Giulia/Stelvio) support, existing Android Auto dashboards and a documented custom-PID extension guide with an example branch. Reads live OBD2 over ELM327/STNxxxx adapters (Bluetooth, Wi-Fi, USB) |

ObdGraphs can read data such as oil pressure, boost and torque ("Tier 2"), which the ETM's own `CPxyVehicle` feed ("Tier 1") cannot reach. It is the concrete starting point for the live data half of the goal and depends on no dongle firmware work.

The sister project already has a [parser for ObdGraphs trip exports](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/tools/verification/a90_obdgraphs.py) (2.0 GME) covering these signals:

| ID | Signal |
|---|---|
| 7001 | Measured Boost Pressure |
| 7018 | Engine Oil Pressure |
| 7021 | Atmospheric pressure |
| 7028 | Measured Engine Torque |

The car's Security Gateway (SGW) blocks diagnostic writes from the OBD port. The sister project's [research notes](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/External_Research_Sources.md) place read-only UDS polling past the SGW too, so *verify* whether an adapter can read these values without an SGW bypass cable. [AlfaRaceX-Framework](https://github.com/AriotaG/AlfaRaceX-Framework) is a related CAN/UDS project for the same platform.

## Tracks (open decision)

Neither track is committed to yet. They are not mutually exclusive.

| | Track A: modify the dongle firmware | Track B: custom Android Auto app |
|---|---|---|
| Approach | Root the CP2A and investigate whether its AA relay or compositing step can affect the resolution or aspect handed to the ETM | Unmodified dongle plus a custom AA app built on ObdGraphs |
| Risk | Higher: a bricked or locked dongle | Lower, with proven precedent for an app running through this dongle family |
| Fullscreen | Unproven | Does not solve it |
| Live telemetry | Not addressed by itself | Real OBD2 data in the existing AA window |
| Knob, Back-button and audio issues | The only route to their root causes | Not addressed |

## Known issues

Earlier troubleshooting found config-level settings to try for the knob tilt and audio problems. Only firmware work (Track A) can address root causes.

### Rotary knob tilt does not work

Through AA/CarPlay projection, the knob's directional input (left, right, up, down tilt) does not work correctly. Rotate and click do.

- **Config fix (untested on this car):** set **Knob Mode → ALL** in the dongle's web backend at `192.168.50.2`, if the option is there.
- **Track A question:** what in the dongle's HID/input translation layer drops the directional events?
- **Lead:** in the ETM's `bcm_aap`, rotate and tilt take different paths ([CL10](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL08_CL10_Findings.md#cl10--input-domains)). Rotate is sent as relative input. The D-pad is sent as positions on a 1023×1023 touchpad. A dongle that relays the first and mishandles the second would produce this symptom. This is a hypothesis; nothing has been traced through the dongle.

### Rotary Back exits to the Carlinkit home screen

The rotary controller's Back command leaves Android Auto for the Carlinkit home screen, including in Waze/Spotify split-screen. Android Auto wired directly, without the dongle, handles Back correctly. A USB mouse works through the dongle.

- **To try (untested):** note the current firmware version and settings, set **Knob Mode → ALL**, reconnect, then test Back in Waze, Spotify and split-screen. Restore the old setting if nothing changes. [Carlinkit's rotary FAQ](https://www.carlinkit.com/faq_detail/34.html) covers rotary navigation in general, not this exact symptom.
- **Track A question:** how does the dongle translate the Back key, and why does it act on it itself instead of passing it to Android Auto?

### Audio quality and latency are worse than wired AA

This is architectural rather than a bug. Wired AA sends uncompressed digital audio over USB. A wireless dongle receives audio over its own Wi-Fi link, compressed (for example AAC-LC for media), then re-encodes or relays it to the car. There is no "disable DSP" switch that removes this.

Config-level mitigations to try (*verify* the effect of each):

| Where | Setting | Notes |
|---|---|---|
| `192.168.50.100` | Audio Streaming Mode | Changes the decode/transmission method; aimed at noise, stutter and no-sound problems |
| `192.168.50.2` | Category | Try "CD" (16-bit, 44.1 kHz). A compatibility toggle, not a true quality control |
| Autokit app | Audio Channel (Beta): Box or Bluetooth | Bluetooth sends audio over the head unit's own Bluetooth instead of the dongle's Wi-Fi relay. Worth an A/B test |
| Phone (Android) | Disable Absolute Volume | Avoids double attenuation |

**Track A target:** reverse engineer the audio relay/transcode path, for example to see whether it can pass through less compressed audio.

## Risks

- **Wrong-variant flashing.** Confusing CP2A, CCPA/A15W and the RISC-V C2Air is a known way to brick a unit.
- **Activation lock.** `/etc/uuid_sign` is a manufacturer activation file. Flashing custom firmware risks a locked dongle, which is a separate failure from a hard brick.
- **Hardened firmware.** Some projection binaries are packed, and later firmware blocks dynamic analysis (no `strace`). Expect to need static disassembly (IDA or Ghidra) beyond basic repacking.
- **What is at stake.** The dongle is purchased accessory hardware, not a manufacturer-authenticated vehicle ECU, so there is no OEM-signing wall. The cost of a mistake is a bricked or locked dongle.
