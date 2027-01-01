---
date: 2027-01-01T03:04:08.665Z
project: cp2a-giorgio-hud
session: da83e616
schema_version: 1
next_steps_count: 4
has_blockers: false
keywords: resume.md, cp2a-pro, esp32, lin intercept, adb keyevent, knob tilt, rii i6, android auto
headline: Goal: knob tilt right/up/down into Android Auto on CP2A-PRO Android box, 2018 Giulia, keeping best audio path for new DS
---

# Session Handoff Snapshot
> **Generated:** 01/01/2027, 03:04:08

## 🎯 High-Level Objective
* **Goal:** Goal: knob tilt right/up/down into Android Auto on CP2A-PRO Android box, 2018 Giulia, keeping best audio path for new DSP; fullscreen AA + telemetry HUD later. Resume on Mac over wireless ADB.

## 📌 Current State & Next Steps
* **Status:** Docs pushed. Nothing tested on box or car. Untested: key events reaching Android Auto, wired phone on box spare port, box-local audio to car speakers, knob wire (LIN pin 2 vs BH-CAN pins 4/5). Milestone 0 photos not received.
* **Next Action:** On Mac: git pull, follow docs/resume.md — adb shell input keyevent 19/20/21/22/66/4 in box Settings, then in Android Auto

### Remaining Queue
- [ ] Repeat with user's Rii i6 keyboard (ask receiver or Bluetooth model)
- [ ] Test phone cabled into box spare port and a downloaded track played on box
- [ ] Milestone 0: ignition off, reach EMCM connector, photograph; no probing

## 🛠️ Modified Files Delta
* docs/resume.md: new, next-session steps
* docs/superpowers/specs/2027-01-01-knob-logger-design.md: now committed
* docs/superpowers/plans/2027-01-01-knob-logger.md: now committed

## 🚫 Failed Approaches (DO NOT RETRY)
* Approach: researched embedded-Linux CP2A dongle pages for wired-phone support → Result: wrong device, unit is Android box → Lesson: read docs/notes.md before hardware research

## 🔑 Crucial Context & Implicit Rules
* Repo OptishellConsultancy/cp2a-giorgio-hud is PUBLIC; ask before pushing, no personal info
* Sister repo at D:\REPOS\AlfaRomeo-ETM (public, OptishellConsultancy)
* Mark unverified facts as verify
* User can only use a Mac for testing
* CLAUDE.md, AGENTS.md, .handoff/ left uncommitted as local notes

## Key Decisions
- Decision: ESP32 knob intercept stays the plan, wireless to box, hidden — Reason: tilt cannot come through CarPlay; candidate Bluetooth LE HID keyboard, avoids custom receiver app (untested)
- Decision: test key passthrough into Android Auto before buying parts — Reason: unproven whether box forwards keys
- Decision: MMI interface box set aside — Reason: no seller page checked claims tilt/Back; some use AUX audio, others car Bluetooth

## 🙋 User Contribution (human-authored)
Reported spare USB port with mouse and on-screen pointer; corrected that plan is ESP32 LIN intercept; proposed phone cabled to box with ESP32 wireless; offered Rii i6 keyboard; approved commit and push.

## 🙋 User Decisions (made by the human)
- **Commit and push resume note, spec and plan to public main**
- **Resume on Mac with wireless debugging**

## Summary
Read docs/resume.md first. Researched MMI boxes and audio paths; established unit is CP2A-PRO full Android box (docs/notes.md), not CP2A dongle; wrote resume note; committed and pushed it with knob logger spec and plan (commit 527c438, public main).

---
*A short hint surfaces on session start; full context loads only if your next prompt matches a keyword above, or via manual `/handoff-resume`. The same record is available as a sibling `.json` file for external tools.*