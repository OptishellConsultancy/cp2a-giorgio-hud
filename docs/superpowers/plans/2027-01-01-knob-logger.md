# Listen-only knob logger Implementation Plan

> **On hold:** written against revision 1 of the design. Rewrite it after revision 2 is approved. Do not execute.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Log EMCM LIN (pin 2) and BH-CAN (pins 4/5) while each knob action is worked, and report which wire shows it.

**Architecture:** An ESP32 reads both buses and prints one text line per message over USB. A bash script on the Mac captures the lines and sends marker commands that the ESP32 echoes back, so markers and traffic share one clock and one stream. A Python script on the PC compares each action's window with an idle baseline.

**Tech Stack:** ESP-IDF 5.5 in Docker (`espressif/idf:v5.5.7`), C; host C tests in Docker (`gcc:14`); bash 3.2 on macOS; Python 3.10 standard library.

**Spec:** [../specs/2027-01-01-knob-logger-design.md](../specs/2027-01-01-knob-logger-design.md)

## Global Constraints

- Listen only: CAN module CTX tied to 3V3, never to the ESP32; TWAI `enable_listen_only`; LIN input is the 100 kΩ / 30 kΩ divider only.
- CAN 125 kbit/s. LIN candidates 9600, 10417, 19200.
- SN65HVD230 120 Ω resistor removed.
- The Mac gets no installs, except a USB-serial driver if its chip needs one.
- USB serial 460800 baud, the same constant in firmware and script.
- No commits or pushes until the user says so. Each "Commit" step waits for that.
- Unproven facts are marked *verify*.

## Pins

| Signal | ESP32 GPIO |
|---|---|
| CAN RX (module CRX) | 21 |
| TWAI TX (required by the driver, **left unconnected**) | 22 |
| LIN RX (divider midpoint) | 16 |

## Line format

`<ms>` is milliseconds since boot. Hex is upper case.

```
<ms> C <id> <data>      id: 3 digits standard, 8 extended; data: "-" if empty, "R" if remote frame
<ms> L <bytes>          one LIN frame: 55 PID data... checksum
<ms> S can=<n> lin=<n> drop=<n> err=<n> baud=<n>     every 1 s, totals since boot; baud=0 while measuring
<ms> M <text>           echo of a marker
```

Commands to the ESP32, one per line: `M <text>` (marker, up to 40 characters), `B <baud>` (force LIN baud).

## Review Focus

- CAN payloads with rolling counters or checksums: they must not be reported as knob changes (Task 3).
- A lossy log (`drop` above 0): the report must say so at the top (Task 3).
- Boot noise, cut-off or garbled lines: skipped and counted, never a crash (Task 3).
- Ignition off at boot, so LIN is silent: the logger keeps measuring and CAN keeps logging (Task 2).
- No serial port, or more than one, on the Mac: the script stops with a clear message (Task 4).

## Files

```
logger/main/logline.{h,c}     pure: line formatting, LIN baud pick, LIN frame assembly
logger/main/main.c            hardware: TWAI, UART, GPIO timing, commands
logger/main/CMakeLists.txt, logger/CMakeLists.txt, logger/sdkconfig.defaults
logger/test/test_logline.c    host tests
tools/knoblog.sh              Mac capture script
tools/knoblog.py              PC analysis
tools/test_knoblog.py         tests for the analysis and the script
```

---

### Task 1: Pure line logic

**Files:**
- Create: `logger/main/logline.h`, `logger/main/logline.c`
- Test: `logger/test/test_logline.c`

**Interfaces:**
- Produces:
  - `int fmt_can(char *out, size_t n, uint32_t ms, uint32_t id, bool ext, bool rtr, const uint8_t *data, uint8_t len);` returns length written, no newline
  - `int fmt_lin(char *out, size_t n, uint32_t ms, const uint8_t *data, uint8_t len);`
  - `uint32_t lin_pick_baud(uint32_t min_pulse_us);` returns 9600, 10417, 19200, or 0 if none is within 3 % of one bit time
  - `typedef struct { uint8_t buf[16]; uint8_t len; uint32_t start_ms; } lin_frame_t;`
  - `void lin_push(lin_frame_t *f, uint32_t ms, uint8_t byte);` ignores leading `0x00` before `0x55`; drops bytes past 16
  - `int lin_flush(lin_frame_t *f, char *out, size_t n);` returns 0 if empty, else formats and resets

- [ ] **Step 1: Write the failing tests** (plain `assert`, one `main`)

```c
fmt_can(b,sizeof b,12,0x2EF,false,false,(uint8_t[]){0x01,0xAB},2); assert(!strcmp(b,"12 C 2EF 01AB"));
fmt_can(b,sizeof b,12,0x1E340000,true,false,NULL,0);              assert(!strcmp(b,"12 C 1E340000 -"));
fmt_can(b,sizeof b,12,0x005,false,true,NULL,0);                   assert(!strcmp(b,"12 C 005 R"));
fmt_lin(b,sizeof b,7,(uint8_t[]){0x55,0x42,0x10},3);              assert(!strcmp(b,"7 L 554210"));
assert(lin_pick_baud(52)==19200); assert(lin_pick_baud(96)==10417);
assert(lin_pick_baud(104)==9600); assert(lin_pick_baud(30)==0); assert(lin_pick_baud(0)==0);

lin_frame_t f = {0};
assert(lin_flush(&f,b,sizeof b)==0);
lin_push(&f,5,0x00); lin_push(&f,6,0x55); lin_push(&f,7,0x42);
assert(lin_flush(&f,b,sizeof b)>0); assert(!strcmp(b,"6 L 5542"));
for (int i=0;i<20;i++) lin_push(&f,9,0x11);
assert(f.len==16);
```

- [ ] **Step 2: Run and see it fail**

Run (PowerShell, repo root): `docker run --rm -v "${PWD}/logger:/w" -w /w gcc:14 sh -c "gcc -Wall -Werror -Imain test/test_logline.c main/logline.c -o /tmp/t && /tmp/t && echo OK"`
Expected: fails to compile (no `logline.h`). If Docker is not running, start Docker Desktop.

- [ ] **Step 3: Implement** the functions above.
- [ ] **Step 4: Run the same command.** Expected: `OK`.
- [ ] **Step 5: Commit** `feat: add knob logger line formatting`

### Task 2: Firmware

**Files:**
- Create: `logger/main/main.c`, `logger/main/CMakeLists.txt`, `logger/CMakeLists.txt`, `logger/sdkconfig.defaults`
- Modify: `.gitignore` (add `logger/build/`, `logger/sdkconfig`, `logger/knoblog.bin`)

**Interfaces:**
- Consumes: all of `logline.h`.
- Produces: `logger/knoblog.bin` (merged image, flash at `0x0`) speaking the line format and commands above.

- [ ] **Step 1: Check the APIs** against the ESP-IDF 5.5 docs before writing: `esp_twai.h` / `esp_twai_onchip.h` (component `esp_driver_twai`), UART event queue with `UART_BREAK`.
- [ ] **Step 2: Write the firmware.**
  - Console and bootloader log output off in `sdkconfig.defaults`, so UART0 carries only log lines.
  - CAN: `twai_new_node_onchip` with `bit_timing.bitrate = 125000`, `flags.enable_listen_only = true`. The receive ISR only queues the frame (queue length 256); a full queue increments `drop`.
  - LIN baud: GPIO edge interrupt on pin 16 records the shortest pulse. After 200 edges, `lin_pick_baud`; on 0, reset and measure again. Never block CAN while waiting. `B <baud>` skips this.
  - LIN receive: UART1, RX only, no TX pin assigned. `UART_BREAK` or 10 ms idle calls `lin_flush`. UART overflow increments `drop`.
  - One task writes all output, so lines never interleave. `err` counts UART frame errors plus TWAI bus errors.
- [ ] **Step 3: Build**

```powershell
docker run --rm -v "${PWD}/logger:/project" -w /project espressif/idf:v5.5.7 sh -c "idf.py set-target esp32 build && idf.py merge-bin -o /project/knoblog.bin"
```

Expected: exit 0, no warnings from `main/`, `logger/knoblog.bin` exists. If the tag does not exist, use the newest `v5.5.x` tag and update this plan.

- [ ] **Step 4: Confirm nothing can transmit.** Search `logger/main/` for `twai_node_transmit` (no hits) and check `uart_set_pin` for UART1 passes no TX pin.
- [ ] **Step 5: Commit** `feat: add listen-only knob logger firmware`

### Task 3: Analysis script

**Files:**
- Create: `tools/knoblog.py`
- Test: `tools/test_knoblog.py`

**Interfaces:**
- Consumes: the line format; markers `start <action> <rep>` and `stop <action> <rep>`, baseline action `idle`.
- Produces:
  - `parse(lines) -> tuple[list[tuple[int,str,list[str]]], int]` (records as `(ms, kind, fields)`, count of skipped lines)
  - `analyse(records) -> dict[str, list[tuple[str,str,int,list[int]]]]`: action → `(bus, id, byte_index, new_values)`
  - CLI `python tools/knoblog.py <logfile>`

Rules: CAN key is the id; LIN key is the second byte (PID), with the remaining bytes as payload. A byte position with more than 8 distinct values in the baseline is noise and is ignored. A change counts when it shows in at least 2 of the repeats. An id never seen in the baseline is reported with `byte_index = -1`.

- [ ] **Step 1: Write the failing tests** (`unittest`), building logs in the test:
  - `test_changed_byte_reported`: baseline `2EF 0000`, three `tilt_up` windows with `2EF 0004` → `[("C","2EF",1,[4])]`.
  - `test_counter_byte_ignored`: byte 0 takes 16 values in the baseline and new ones in the action → no entry for byte 0.
  - `test_one_off_ignored`: a change in 1 of 3 repeats → empty list.
  - `test_new_lin_id`: PID `C1` appears only in windows → `("L","C1",-1,[])`.
  - `test_bad_lines_skipped`: `"garbage"`, `"12 C 2E"`, `""` → no exception, skipped count 2 (blank lines are not counted).
  - `test_drops_warned`: a log whose last `S` line has `drop=3` → output starts with `WARNING: 3 messages dropped`.
- [ ] **Step 2:** `python -m unittest tools/test_knoblog.py` → fails on import.
- [ ] **Step 3: Implement.** Output per action: one line per change, or `nothing changed`. Also print total frames per bus, so a dead bus is obvious.
- [ ] **Step 4:** Same command → all pass.
- [ ] **Step 5: Commit** `feat: add knob log analysis`

### Task 4: Mac capture script and test steps

**Files:**
- Create: `tools/knoblog.sh`, `logger/README.md`
- Modify: `tools/test_knoblog.py`, `.gitignore` (add `knoblog-*.txt`)

**Interfaces:**
- Consumes: commands `M <text>`; markers as Task 3 reads them.
- Produces: `bash tools/knoblog.sh [port]` writing `knoblog-<timestamp>.txt`.

- [ ] **Step 1: Write the failing tests.** Run the script with `subprocess` and `KNOBLOG_PORTS` (overrides the `/dev/cu.usbserial* /dev/cu.wchusbserial* /dev/cu.SLAB*` glob):
  - `test_no_port`: pattern matching nothing → exit 1, stderr contains `No serial port`.
  - `test_two_ports`: two files → exit 1, stderr contains `More than one`.
- [ ] **Step 2:** `python -m unittest tools/test_knoblog.py` → the two new tests fail.
- [ ] **Step 3: Write the script** in the style of `tools/dongle.sh` (bash 3.2, no installs).
  - `exec 3<>"$port"`, then `stty 460800 raw -echo <&3` while it stays open (*verify* macOS accepts the speed); `cat <&3 >> "$log" &`, killed by process id on exit.
  - Wait until an `S` line arrives (10 s, else stop with `No data from the logger`).
  - Actions, in order: `idle` (10 s, once), then each of `rot_left rot_right rot_press rot_hold rot_tilt_left rot_tilt_right rot_tilt_up rot_tilt_down vol_up vol_down vol_press vol_tilt_left vol_tilt_right` three times. For each: prompt, wait for Enter, send `M start <a> <n>`, 4 s, send `M stop <a> <n>`.
- [ ] **Step 4:** Tests pass.
- [ ] **Step 5: Write `logger/README.md`** for a Mac user: parts list, wiring diagram from the spec, flashing `knoblog.bin` at `0x0` with [esptool-js](https://espressif.github.io/esptool-js/) in Chrome, the driver check for CP210x or CH340 boards (*verify*), the bench check, the car steps and the spec's Risks section, including pin 1 next to pin 2.
- [ ] **Step 6: Commit** `feat: add Mac knob capture script and steps`

### Task 5: Bench check, then car (user, on the Mac)

Needs the hardware. Nothing here can be done from the PC.

- [ ] **Step 1:** Get `knoblog.bin` to the Mac, flash it, run `bash tools/knoblog.sh`. Expected: `S` lines with `can=0 lin=0 drop=0`.
- [ ] **Step 2:** Meter: module CTX reads 3.3 V; the 120 Ω resistor is gone (CANH to CANL is not about 120 Ω with the module unconnected). Touch the LIN input lead to 3V3, then ground, a few times: `err` or `L` lines change, showing the input is live.
- [ ] **Step 3:** In the car, ignition off: fit probes, measure pin 2 and ground. Ignition on: run the script. Expected: `can=` rising, and `baud=` non-zero if pin 2 carries LIN.
- [ ] **Step 4:** Send the log file back. Run `python tools/knoblog.py <log>` and apply the spec's result table.
