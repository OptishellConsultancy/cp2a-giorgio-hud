# cp2a-giorgio-hud

Fullscreen Android Auto and a live vehicle telemetry HUD on the ETM (i.MX6QP head unit) of a 2018 Alfa Romeo Giulia (Giorgio platform), pursued through a Carlinkit box plugged into the factory wired-CarPlay port.

**Status:** the unit has been identified and opened up for read/write access over ADB. The rotary-knob and Back-button bugs have been root-caused to a specific native component, but not fixed: the fix needs root, and this unit doesn't respond to the standard software routes to get it. No firmware has been flashed. A live telemetry HUD has not been attempted yet, but a real path to one is now confirmed (see [Installing your own app](#installing-your-own-app)).

## Relationship to AlfaRomeo-ETM

[AlfaRomeo-ETM](https://github.com/OptishellConsultancy/AlfaRomeo-ETM) is the sister project. It pursues the same goal through modified ETM firmware, which is blocked on OEM signing. This repo tries the other side of the USB cable: an accessory box that we own and can modify, with no OEM signature needed.

## The unit: Carlinkit CP2A-PRO

This is **not** the embedded-Linux CP2A dongle the rest of the Carlinkit ecosystem (and most of the prior art below) is written about. It is a full Android box. Confirmed by direct inspection (not from marketing material):

| Item | Value |
|---|---|
| Model (About screen) | Carlinkit CP2A-PRO |
| Vendor OS | "BigBootOS 2.0.0" |
| Android version | 12 (`ro.build.version.release=12`), `userdebug` build, `SP1A.211105.004` |
| Build fingerprint | `google/crosshatch/crosshatch:12/SP1A.211105.004/builder07012024:userdebug/release-keys` (note: a Pixel 3 codename baked into a generic board image — common for unofficial Android builds, not evidence of real Pixel hardware) |
| SoC | Allwinner **H618** (`ro.product.board=exdroid`, `ro.board.platform=apollo`) |
| OS build string | `h618.a12.1825.202607012022` / internal `20260701.202340` |
| Display | 1280×480 physical, 160 DPI |
| RAM / storage | ~2 GB RAM, 16 GB storage |
| SELinux | **Permissive** (`getenforce` → `Permissive`) — policy violations are logged, not blocked |
| Root | **No.** `su` is not present. `/system` is mounted read-only (`ro`) with no writable overlay found |
| `/etc/uuid_sign`-style activation file | Not checked on this unit; the embedded-Linux dongles' lock risk may not apply the same way here |

Everything in the rest of this README that is specific to the embedded-Linux CP2A/CPC200-2Air (the "Hardware: Carlinkit 4.0" and "Dongle firmware already analysed" sections, `tools/dongle.py`, `tools/dongle.sh`, `192.168.50.2`/`server.cgi`) describes a **different device family** and does not apply to this unit. It's kept below for reference in case a reader has that other hardware.

## How this unit gets fullscreen

Confirmed by direct observation, not inferred: this box does **not** do a conventional "dongle relays AA/CarPlay between phone and ETM" job. Instead:

1. It runs an Android Auto **host** stack internally (`com.android.auto`, vendor build `LY_raalink-release`, not Google's app) that receives the real phone's Android Auto session and renders it on the box's own internal display.
2. A `ScreenRecord` process captures that internal display and re-encodes it to H.264.
3. The box presents itself to the ETM over USB as an **iPhone running CarPlay** (Apple's iAP2 accessory protocol — confirmed from live `iAP2`/`carlife` log traffic, `ScreenPlayerStart`, `createVideoPlayer`, etc.), and streams the recorded Android Auto screen to the car as a CarPlay video feed.

This is very likely *why* fullscreen works at all: the ETM's hardcoded 800×480 limits described below are specific to its **native Android Auto** profile (`bcm_aap`). CarPlay is a separate code path in the ETM and isn't shown to share those limits. The box sidesteps the Android-Auto-specific restriction by never presenting as Android Auto to the car at all — regardless of whether the phone plugged into the box is an Android phone or an iPhone, the ETM always sees CarPlay.

This explains the project's fullscreen goal for *this* hardware, but says nothing about whether the same trick is available through firmware changes alone on other dongles.

### Fullscreen through native Android Auto is unproven (background, other dongles)

For a dongle that actually negotiates a native Android Auto session with the ETM (unlike this box), the dongle and phone cannot solve fullscreen by themselves, because the ETM fixes the Android Auto size on its own side. The sister project's static analysis of ETM firmware `090.000.061` found four independent places:

| Owner | What is fixed |
|---|---|
| Advertised profile (`bcm_aap`) | `addSupportedConfiguration(1,1,0,0,160,0,10000)`: 800×480, 30 FPS, no margins, 160 DPI |
| Decoder (`h264StreamingInit`) | 800×480, one width/height pair used for both the H.264 input and the output rectangle |
| Compositor (`ilmG25.conf`) | Layer 300 and surface 30 at 800×480 |
| HMI (HTML5) | A 480×480 sidebar on the right of the 1280×480 display |

The sister project's candidate for native fullscreen is Android Auto at 1280×720 with a 240-pixel total vertical margin, cropped to 1280×480. It needs ETM changes and has not been run on the car. Details: [CL05–CL07](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL05_CL07_Findings.md), [CL08–CL10](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL08_CL10_Findings.md), [CL11–CL13](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL11_CL13_Findings.md).

## Getting access: the hidden developer route

The reseller's claim that "the system is closed" is **misleading, not false** — Developer Options is genuinely hidden from the normal Settings app on this build, but a documented-elsewhere trick (originally reported for other H618-based CarPlay boxes, now confirmed working on this exact CP2A-PRO) opens it:

1. **Settings → About → OS Version**, tap it **5 times**. This unlocks an **Engineering Mode** entry.
2. Open **Engineering Mode**, scroll to the bottom, open **Factory Production Setup**.
3. Enter password **`126`** if asked. (The real stored password, found later via `getprop`, is `persist.ly.factory.pwd` = `20230429` — both appear to work; `126` is the generic code reported for several unrelated vendors' boxes.)
4. Inside, the **Back Entry** tab has a **wired/wireless ADB toggle**. It was already set to **wireless ADB**.
5. With the box joined to a Wi-Fi network (its own hotspot is one option, but note it can't be its own hotspot *and* join another network at the same time — this chip doesn't do concurrent AP+STA, so the two are mutually exclusive; a phone's hotspot works for a bench/Mac-based session), `adb connect <box-ip>:<port>` succeeds — **with no pairing code prompt at all**, once the Mac's key had been trusted once over USB. See [Security note](#security-note) below.

The box's advertised ADB port changes on every reboot/reconnect (confirmed: seen at least 4 different port numbers across one session) and is discoverable via `adb mdns services` once on the same network. `tools/box.py` automates the scan/collect/keys/set/delete steps described in its own docstring; `tools/box_scan.py` no longer exists, its job is folded into `tools/box.py collect`.

Via this route the box's own Settings app, its package list (Netflix, YouTube, Google Play Store, a file manager, etc.) and its app-install gate are all directly inspectable and, within limits, controllable — see below.

### The "closed system" claim, checked

- `pm list packages -3` initially showed **zero** user-installed apps, and `adb install` of an unsigned APK failed with `INSTALL_FAILED_INVALID_APK: disable install new package`.
- That error traces to one system property: **`persist.ly.app.install`**, found set to `false`.
- Setting it to `true` (`adb shell setprop persist.ly.app.install true`) immediately allowed a normal `adb install` to succeed. Confirmed end-to-end with a small F-Droid test app (installed, confirmed present, then uninstalled again).
- This property survived being read back after the install succeeded; `persist.` properties are meant to survive a reboot (not independently re-verified across an actual reboot in this session).
- **Decision: left enabled** (`persist.ly.app.install=true`) at the user's request, specifically so a telemetry HUD app can be installed in a future session.

This directly contradicts "third-party apps can't be installed" as a blanket claim. It's gated by one easily-flipped property, not by a real app allowlist, code signing requirement, or locked bootloader.

### Security note

Wireless debugging on this unit accepted a connection from a Mac with **no pairing code and no on-box confirmation dialog**, once that Mac's ADB key had been authorized a single time over a USB connection. That means: anyone who can get this box onto the same Wi-Fi network as a machine whose key it has ever trusted gets a full, unauthenticated root-adjacent shell (shell UID, not root, but full settings/app read-write as shown above). *Verify* whether this persists indefinitely or expires; not tested.

## Installing your own app

Confirmed possible (see above), not yet attempted for anything beyond a disposable test app. This changes the project's Track B meaningfully: a custom telemetry HUD doesn't have to run only on the *phone's* side of an Android Auto session — it's now confirmed installable **directly on the box itself**, as an ordinary Android app with the box's own launcher icon, so long as `persist.ly.app.install` stays `true`. Open questions, not yet answered:

- Whether such an app can be shown as an overlay *during* an active CarPlay/Android-Auto relay (the relay owns the display being screen-recorded), or only as a separate launcher app the user switches to.
- Whether it can read anything about the live Android Auto session (the box's own OBD2/CAN access is unrelated and still depends on the sister project's SGW research, see below).

## Android Auto Patcher (`app/`)

A small app for the box. Tilting the Giulia's knob left drops Android Auto to the
box's home screen; the patcher brings it straight back and then:

- on map + music: moves the knob to the small player (play, previous, next)
- tilt again: opens the apps page, where the knob reaches any app
- in any other app or menu: returns to map + music

Tilt left again as soon as Android Auto reappears (within 2.5 s) to stay on the
box's home screen. Only turn, press and tilt left reach the box; tilt right, up
and down send nothing.

![Android Auto Patcher title screen](docs/images/patcher-top.png)
![Android Auto Patcher instructions](docs/images/patcher-details.png)

Build and install (see the header of `app/build.sh` for the two tools needed):

```sh
app/build.sh
adb install -r --no-incremental app/build/hud-back.apk
adb shell pm grant hud.back android.permission.WRITE_SECURE_SETTINGS
adb shell am start -n hud.back/.MainActivity   # opening it switches it on
```

The permission lets the app change protected system settings; it uses it only to
switch its own accessibility service on. The box does not send added apps the
startup broadcast, so set this once on the box, or the patcher stays off after a
restart: **Settings → Personalization → Startup Settings → Choose Apps to Launch
on Startup → Specify Mode → Android Auto Patcher**. It then switches itself on
and opens Android Auto.

## Known issues

### Rotary knob tilt does not work, and Back/OPTION exits to the home screen

Both bugs were reproduced and root-caused directly on the live unit, with the knob wired into the car and an active phone session running (confirmed over iAP2/CarPlay, carrying an internally-rendered Android Auto session — see above). Method: isolate one physical gesture at a time, clear `logcat`, perform the gesture, dump the log, repeat.

**What works correctly, as a baseline.** Rotate and the physical OPTION/Back button both produce a clean, fully-traceable chain when tested against the box's own local UI (e.g. its Settings app):

```
lyhid (native, PID 434): doEvent → recognizes a wheel delta (rotate) or keyboard keycode 0x224 (Back)
 → carlife (same PID): CmdServer.ParsingContent → COMMAND_HID_EVENT, decodes a generic keycode (2=rotate, 4=Back)
 → BoxMotionEventBus (Java, com.ly.logic): doActionKeyEvent
 → injected via InputManagerService.injectInputEvent as a real Android KeyEvent
 → the focused app receives it (e.g. Settings moves radio-button focus on rotate, or calls onBackPressed on Back)
```

**What happens during an actual Android-Auto-via-CarPlay session.** Neither tilt nor Back produces that chain at all — not a different, wrong decode, but **no trace whatsoever** in `logcat`, at any level, for the physical press. The visible result (confirmed by screenshot) is the whole session exiting to the box's own home launcher.

One isolated tilt capture, before the session had otherwise settled, showed the input instead hitting a completely different, native-only path:

```
carlife: HUChangeMode ... screen:2(old screen:1) → videoStop → SessionTeardownStream "teardown screen"
```

i.e. the car-facing video session itself being torn down and restarted, bypassing Android's input stack entirely.

**Root cause, as far as this session got:** the native daemon handling this (`lylinkservice -p=LYH618`, running as PID 434, backing both the `lyhid`/`carlife` log tags) contains a function named `OnAAKnobEventCB` and another named `doTouchPadDirect`, alongside a log format string `doEvent touchpad size=%d action=%s` that was never actually observed firing in any capture taken. A separate vendor Java class, `com.liaoyuan.rcarplay.touchpad`, exists in `com.ly.logic`. This matches the sister project's own prior hypothesis almost exactly: **directional input is very likely converted to raw touchpad coordinates and sent straight to the car**, bypassing this box's local Android key-event path, and the car's own CarPlay/ETM compositor is what decides a touchpad position means "exit" — which would put the real fix outside this box's reach entirely, on the ETM side.

**Tried and reverted, neither changed the behaviour** (confirmed with screenshots before/after, same home-launcher exit both times):
- `persist.ly.key.switch.aa.cp` (found referenced in `com.ly.logic`, name suggests "switch AA/CP key handling"; was unset, tried `1`, reverted to unset)
- `settings put system ly_key_mode 1` (was `0`, tied to `isKeyMode`/`queryKeyMode` in vendor code; reverted to `0`)
- No equivalent of the embedded-dongle's "Knob Mode → ALL" web toggle exists in this box's exposed UI. The Engineering-Mode "Config" tab is an app-visibility blacklist, "Cmd" is a logcat runner, "Other" is a single "clear private data" button — none are HID-related. `com.liaoyuan.mylink` (the pairing/session app) has no settings screen in its code at all.

**What a real fix needs:** root. `/system` is read-only and there is no `su`. The standard `adb reboot bootloader` and `adb reboot fastboot` commands each cause a genuine reboot (confirmed via low `uptime` after each) but land back in normal Android every time — this unit doesn't expose fastboot/fastbootd through the usual software route. Other H618-based boxes have reportedly been rooted via Magisk-patched `boot.img` over real fastboot ([writeup](https://etd.ohiolink.edu/acprod/odb_etd/ws/send_file/send?accession=osu1721409456103959&disposition=inline), [XDA thread](https://xdaforums.com/t/magisk-on-h618-boxes-w-o-twrp.4601731/#post-88707133)), but that needs a bootloader that actually answers fastboot, which this specific unit has not been shown to have — it may need a physical button-hold-on-power-on sequence (Allwinner FEL mode) that is undocumented for this exact model. Not attempted, to avoid bricking the unit without a known-good recovery path.

**If this gets picked up again:** the concrete starting point is `/system/bin/lylinkservice` (pulled, 539 KB, stripped 32-bit ARM ELF). The functions/strings to search from are `OnAAKnobEventCB`, `doTouchPadDirect`, `getPowerKeyMode`, and the `doEvent knob ...` / `doEvent touchpad ...` log formats. This is exactly the sister project's "Track A" reverse-engineering effort, just aimed at this binary instead of the embedded-Linux dongle's firmware.

### Audio quality and latency vs. wired AA

Not yet compared. The user is installing a Phoenix Gold ZDA4.8 DSP fed from the factory head unit; a wireless-vs-wired Android Auto comparison is planned once that's in, and is still pending. Background logs captured during testing show the audio path going `carlife → iAP2 ControlSession → HU`, consistent with the general "wireless dongle re-encodes/relays, wired doesn't" architecture described below — not yet independently verified for latency or quality on this unit.

This remains architectural rather than a simple bug. Wired AA sends uncompressed digital audio over USB. A wireless session receives audio over its own Wi-Fi link, compressed, then re-encodes or relays it to the car. There is no "disable DSP" switch that removes this.

Config-level mitigations **not yet tried on this unit** (*verify* applicability — these were documented for the embedded-Linux CP2A family, not confirmed present here):

| Where | Setting | Notes |
|---|---|---|
| `192.168.50.100` | Audio Streaming Mode | Likely N/A on this Android box; *verify* |
| `192.168.50.2` | Category ("CD") | Likely N/A on this Android box; *verify* |
| Autokit app | Audio Channel (Beta): Box or Bluetooth | Not confirmed present on this box's UI |
| Phone (Android) | Disable Absolute Volume | Still applicable, phone-side setting |

## Live telemetry (OBD2)

Unchanged from before this session — not yet attempted. [ObdGraphs](https://github.com/tzebrowski/ObdGraphs) (Apache-2.0) remains the concrete starting point: an Android/Kotlin app with native Alfa Romeo 2.0 GME (Giulia/Stelvio) support, existing Android Auto dashboards, and a documented custom-PID extension guide. Reads live OBD2 over ELM327/STNxxxx adapters (Bluetooth, Wi-Fi, USB), independent of any dongle firmware work.

The sister project already has a [parser for ObdGraphs trip exports](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/tools/verification/a90_obdgraphs.py) (2.0 GME) covering these signals:

| ID | Signal |
|---|---|
| 7001 | Measured Boost Pressure |
| 7018 | Engine Oil Pressure |
| 7021 | Atmospheric pressure |
| 7028 | Measured Engine Torque |

The car's Security Gateway (SGW) blocks diagnostic writes from the OBD port. The sister project's [research notes](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/External_Research_Sources.md) place read-only UDS polling past the SGW too, so *verify* whether an adapter can read these values without an SGW bypass cable. [AlfaRaceX-Framework](https://github.com/AriotaG/AlfaRaceX-Framework) is a related CAN/UDS project for the same platform.

Given the confirmed ability to install apps on the box itself (above), ObdGraphs — or a custom app built on the same approach — is now a candidate to run **on the box**, not just the phone. Not attempted.

## Tracks (updated)

| | Track A: fix the box/ETM's input handling | Track B: custom app | Track C: install directly on the box |
|---|---|---|---|
| Status | Root cause found (`lylinkservice`), fix blocked on root | Not attempted | Confirmed possible (`persist.ly.app.install`) |
| Risk | Needs root (no known-safe route found yet); real reverse engineering after that | Low | Low — app install/uninstall only, confirmed reversible |
| Fullscreen | N/A (already solved for this unit, see above) | Does not solve it on its own | N/A |
| Live telemetry | Not addressed | Real OBD2 data in the existing AA window (phone-side) | Real OBD2 data as a native app on the box |
| Knob, Back and audio | The only route to root causes | Not addressed | Not addressed |

## Prior art

| Project | What it gives us |
|---|---|
| [ludwig-v/wireless-carplay-dongle-reverse-engineering](https://github.com/ludwig-v/wireless-carplay-dongle-reverse-engineering) | Root through a custom image flash; firmware unpack/repack until Carlinkit hardened packing (2021.03.06) and the kernel (anti-strace); cross-device flashing with a chip programmer — all for the **embedded-Linux** dongle family, not this unit |
| [lvalen91/CPC200-CCPA_resources](https://github.com/lvalen91/CPC200-CCPA_resources) | Deep docs on the related A15W/CCPA and C2Air variants — also embedded-Linux, not this unit |
| [muvatec/switch-phone-aa](https://github.com/muvatec/switch-phone-aa) | A shipped Android app with its own screen inside the AA session (BLE phone switching) on an unmodified CPC200-2Air — confirms the dongle-to-head-unit USB protocol is AOA plus Android Auto **for that device family**; not confirmed applicable here, since this unit uses CarPlay/iAP2 toward the car instead |
| [ludwig-v discussion #205](https://github.com/ludwig-v/wireless-carplay-dongle-reverse-engineering/discussions/205) | A real recovery: patching a Broadcom driver chip-ID whitelist in IDA and hand-assembling firmware — embedded-Linux family |
| [tzebrowski/ObdGraphs](https://github.com/tzebrowski/ObdGraphs) (Apache-2.0) | Still the concrete starting point for live telemetry, see above |
| [a university write-up of Magisk-rooting a similar Android CarPlay box](https://etd.ohiolink.edu/acprod/odb_etd/ws/send_file/send?accession=osu1721409456103959&disposition=inline), [XDA: Magisk on H618 boxes](https://xdaforums.com/t/magisk-on-h618-boxes-w-o-twrp.4601731/#post-88707133) | The documented root route for this unit's SoC family — not yet reproduced here, see Known Issues |

## Hardware: Carlinkit 4.0 (CP2A) — a *different* device, kept for reference

> [!NOTE]
> Everything below this point describes the **embedded-Linux CP2A/CPC200-2Air dongle family**, researched before this unit was identified as an Android box. **It does not apply to the CP2A-PRO unit this repo is now tracking.** Kept in case it's useful background for a reader with that other hardware.

| Item | Detail |
|---|---|
| Model | Carlinkit 4.0, product code CPC200-2Air ("2air", CP2A) |
| SoC | NXP/Freescale i.MX6 UltraLite, ARM Cortex-A7 (ARMv7). Not the ETM's i.MX6QP, and not this unit's Allwinner H618 |
| Flash | 16 MB SPI NOR, Macronix MX25L12835F. The chip is fake-marked "ATMEL AT91SAM9260" (known obfuscation) |
| RAM | About 1 Gb, Micron or SK Hynix |
| Wi-Fi/BT | Depends on revision: Realtek RTL8822BS/CS/8733BS, NXP/Marvell IW416, or Broadcom BCM4358 family |
| OS | Embedded Linux, about 3.14 |
| Web UI | Boa 0.94, CGI config at `/cgi-bin/server.cgi` |
| Firmware family | Likely `U2AC_AUTOKIT` ("2air", 2025.12 lineage, modular "HWFS" firmware, HAB signing era 3). *Verify on the unit* |

*Verify* the model name too: ludwig-v discussion #205 is titled "CarlinKit 5.0 CPC200-2air", while this table has the 2air as Carlinkit 4.0.

> [!WARNING]
> **"C2Air" is not CP2A.** A "C2Air"-branded adapter is built on a different platform: Allwinner V821 (RISC-V), AICSemi AIC8800 Wi-Fi and Tina Linux. It shares nothing with CP2A despite the similar name. Identify a unit by its SoC before touching flash, never by product name.

*Verify* first which model this is. The ludwig-v repo lists **4.0 as `U2AW`** and **5.0 as `U2AC`**, and Carlinkit's [2air page](https://www.carlinkit.com/2air) calls the 2air a 5.0. So "4.0" and "CPC200-2Air / `U2AC`" above probably describe different devices.

### Dongle firmware already analysed (embedded-Linux family, not this unit)

The sister project did a read-only analysis of **U2AW**`_AUTOKIT` firmware ([CL02–CL04](https://github.com/OptishellConsultancy/AlfaRomeo-ETM/blob/main/docs/ETM_Carlinkit_CL02_CL04_Findings.md)). This is not the `U2AC` family listed above, so *verify* which one applies before reusing any of it.

- The 2025.10.31.1346 update image decodes with ludwig-v's published [`FirmwareU2AW.sh`](https://github.com/ludwig-v/wireless-carplay-dongle-reverse-engineering/blob/master/Firmware_Tools/FirmwareU2AW.sh). It is an overlay archive, not a full flash dump.
- `ARMAndroidAuto`, the binary Track A most needs to read, is still packed. Unpacking it for that version is not complete.
- The dongle's configuration table has `AndroidAutoWidth` (up to 1920), `AndroidAutoHeight` (up to 1080) and `ScreenDPI` keys. What reads the width and height keys is unresolved.

### Embedded-Linux dongle's own knob/Back/audio notes (not this unit)

- **Config fix (untested, different device):** set **Knob Mode → ALL** in the dongle's web backend at `192.168.50.2`, if the option is there. [Carlinkit's rotary FAQ](https://www.carlinkit.com/faq_detail/34.html) documents this for the CP2A/CP2A-T/4.0 line specifically.
- `tools/dongle.py` and `tools/dongle.sh` talk to that `192.168.50.2` web backend. They are **not applicable to the CP2A-PRO** this repo now tracks (confirmed: that unit has no such web service; use `tools/box.py` instead).

## Risks

- **Wrong-variant flashing.** Confusing CP2A, CCPA/A15W and the RISC-V C2Air is a known way to brick *those* units. Not directly relevant here unless this unit's SoC (Allwinner H618) is ever targeted for flashing.
- **This unit's own flashing risk, if root is pursued:** no known-good fastboot/FEL entry procedure has been confirmed for the CP2A-PRO. Attempting a Magisk-patched `boot.img` flash without first confirming a recovery path (FEL mode, a second known-good image) risks a hard brick.
- **No activation-lock file confirmed** on this unit yet (unlike `/etc/uuid_sign` on the embedded-Linux family) — unknown whether an equivalent exists.
- **Open wireless ADB with no pairing prompt.** See [Security note](#security-note).
- **`persist.ly.app.install=true` left enabled.** Intentional, at the user's request, to allow installing a telemetry app later. Means any future tester with ADB access (see above) can also install arbitrary apps.
- **What is at stake.** The box is purchased accessory hardware, not a manufacturer-authenticated vehicle ECU, so there is no OEM-signing wall on the Alfa Romeo side. The cost of a mistake, short of actual flashing, is limited to needing a factory reset of the box; flashing mistakes could brick it.
