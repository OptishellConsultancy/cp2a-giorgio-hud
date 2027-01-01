---
date: 2026-12-29T22:05:10.776Z
project: cp2a-giorgio-hud
session: 3a77bee8
schema_version: 1
next_steps_count: 5
has_blockers: false
keywords: carlinkit, mac-test, dongle.sh, dsp, zda4.8, knob mode, back button, u2aw
headline: Fullscreen Android Auto + live telemetry HUD, 2018 Giulia, via Carlinkit dongle. Fix knob tilt, Back, audio; new DSP mus
---

# Latest (2027-01-01): pushed docs/resume.md (commit 527c438) — read that first
**Done:** resume note, logger spec and plan committed and pushed to public main (user approved). Resume on the Mac
over wireless ADB.
**Next:** follow docs/resume.md (key event test into Android Auto).
**Failed:** nothing.

# Earlier (2027-01-01): unit is the CP2A-PRO Android box (see docs/notes.md) — read this first
**Done:** user confirms a mouse gives a pointer. docs/notes.md already says the unit is a CP2A-PRO full Android box
(runs its own AA host, presents to the car as CarPlay). The CP2A-dongle research below (carlinkit.com 4.0 CP2A page,
"wired Android 6.0+") is a DIFFERENT product; do not rely on it. Read docs/notes.md before any more hardware research.
**Next:** user cables the phone into the spare port (does the box's AA use it? unverified), and/or plays a downloaded
track on the box itself (no phone wireless hop if it reaches the car; unverified).
**Also:** "link adapter" meant the planned ESP32 LIN intercept (knob tap), hidden with the box. It stays the plan;
independent of the audio path. It would take the spare USB port if it talks to the box over USB.
Suggested offline downloads on the box for the audio test.
User idea: phone cabled into the spare port + ESP32 wireless to the box. Suggested Bluetooth LE HID keyboard
(no app needed for input) over Wi-Fi; wired AA on the box and key handling inside AA are both untested.
User has a Rii i6 keyboard (2.4 GHz receiver or Bluetooth model, not yet said). Test given: arrows/Enter/Esc in box
Settings, then in Android Auto.
**Failed:** researching the wrong device family.

# Earlier (2027-01-01): dongle spare port confirmed (mouse on it)
**Done:** user says the Carlinkit has a spare USB port, currently used for a mouse.
**Next:** user swaps the mouse for the phone (data cable) and reports: Android Auto starts? full screen? knob tilt/Back?
Still audio fine with phone Wi-Fi off? Also get what the mouse does on screen and the unit's model label.
**Failed:** nothing.

# Earlier (2027-01-01): audio path — can Carlinkit take a wired phone?
**Done:** checked in chat. Carlinkit already feeds the car over USB; the lossy part is phone-to-dongle wireless
(one bench test, bestcaraudio.com, Samsung S9: cut near 17 kHz). carlinkit.com/carlinkit4.0-cp2a lists "Wired
connection: Android 6.0+" and a USB female port; how the phone plugs in and what the car then shows is not explained
there. Unverified on the user's unit (model U2AW vs U2AC still unconfirmed). Seller-page/forum checks only, no test.
**Next:** user checks whether the dongle has a spare port and what happens with the phone cabled into it (the CP2A
manual on that page may answer it). Milestone 0 photos still awaited.
**Failed:** nothing.

# Earlier (2027-01-01): MMI box options researched
**Done:** web research on aftermarket MMI boxes (seller pages and forum excerpts; not tested, videos not checked),
reported in chat. IMI-1000 from £465 (integratedautomotive.co.uk); HC Customs £239.99; R_PROJEKT €289.99 (audio via
AUX); SAEL Brescia fitted only (AUX). No seller page checked claims tilt or Back. One owner on
stelvioforum.com/threads/carplay-android-auto-piggyback.12873 says knob push right works; another on that thread
could not get it to do anything. So tilt is unproven on any box.
**Next:** still waiting on milestone 0 photos and pass/fail. If the user wants the box route, ask a seller whether
tilt right/up/down and Back work in Android Auto on a 2018 Giulia, and whether audio goes via AUX.
**Failed:** nothing.

# Earlier (2027-01-01): waiting on milestone 0 photos
**Done:** looked for the milestone 0 photos and result (none attached, no image files in the repo) and asked for them
(chat, or `photos/` in the repo; JPG/PNG). Recapped IMI-1000 as the MMI alternative (from the notes below, not rechecked).
**Next:** get the photos and pass/fail, then review them against the spec's milestone 0 section.
**Failed:** nothing.

# Earlier (2027-01-01): milestone 0 steps given, IMI-1000 research done
**Done:** gave the user the milestone 0 steps, photo list and pass/fail (from the spec). Nothing built or bought.
IMI-1000 research (web + text of its install guide and setup manual; pictures and videos not checked): no tilt
mapping or Giulia tilt report found; climate pop-up probably hidden in AA (inference); no climate-panel
connection; fits only at the head unit, so some knob actions probably reach its 48-pin plug (inference, possible
second tap point). Seller message drafted in chat to contact@integratedautomotive.co.uk; Claude contacted nobody.
**Next:** wait for the user's milestone 0 photos and pass/fail (and any seller reply). Then rewrite the plan
(superpowers:writing-plans). If milestone 0 fails, consider the head unit plug before cutting to OBD CAN.

# Earlier: design revision 3 APPROVED
Next: the user does milestone 0 (ignition off, remove trim, find EMCM connector, photograph, check
orientation and reach). Then rewrite the build plan (superpowers:writing-plans); the old plan is on hold.
Bench test may run in parallel only if the user chooses. No in-car install before milestone 0 passes.

# Earlier: design revision 3
Revision 3 adds: tap point TBD, milestone 0 access check (nothing bought or built until it passes),
probe procedure with expected pin readings, TJA1021 only (no divider). Next: user's approval, then
the user does milestone 0; only then rewrite the plan.

# Earlier: design revision 2

A review rejected revision 1. Revision 2 of `docs/superpowers/specs/2027-01-01-knob-logger-design.md`
has: HVD230 RS+D high, TJA1021 for LIN, owner's trim guide (EMCM connector reachability unverified),
pin checks, fuses, bench milestone, then OBD, then EMCM. The plan is marked on hold.
**Next:** get the user's approval, then rewrite the plan (superpowers:writing-plans). Build nothing.

# Older: knob logger plan (on hold)

**Done:** design `docs/superpowers/specs/2027-01-01-knob-logger-design.md` (user approved) and plan
`docs/superpowers/plans/2027-01-01-knob-logger.md` (self-reviewed against the spec). Nothing built, run or committed.
**Next:** ask the user to review the plan and pick an execution method: native (superpowers:executing-plans,
recommended: 4 small tasks) or subagent-driven. Do not build before they answer.
**Notes:** no ESP32 toolchain or host gcc on the PC; the plan uses Docker images (not yet tried).

# Earlier (2027-01-01): Phase 2 knob bridge review

**Done** (review only, nothing built). The user sent a plan: ESP32 taps the knob bus and sends events to the box / `hud-back.apk`.
Checked against Alfa's Giulia infotainment PDF (pinout tables only, wiring diagram not traced):
https://forum.clubalfa.it/attachments/multimedia-giulia-pdf.283823
- EMCM (rotary) pins: 2 LIN, 4/5 BH-CAN, 1 permanent battery, 8/9 volume knob supply. Volume knob: +30, LIN, ground.
- So pin 2 LIN is most likely the volume knob (verify); rotary events most likely go out on BH-CAN.
- BH-CAN: OBD pins 3 and 11, 125 kbit/s (from BACCAble/GiUCAN; verify knob messages appear there, else tap EMCM 4/5).
- Bridge should add only tilt right/up/down (rest already reaches the box; avoids doubles).
- ESP32 is 2.4 GHz only; USB serial over the power cable may beat Wi-Fi (verify). No added LIN pull-up.
- User confirms tilt right/up do not map into CarPlay via the Carlinkit box, so no car test of that needed.

**Next:** write up the step 1 design for a listen-only BH-CAN logger (ESP32 + SN65HVD230, its 120 ohm resistor removed,
log to a Mac over USB while working each knob action). Use superpowers:brainstorming; the user has not yet approved it.

**Last message from the user:** "ESP32 via CAN can't read the knob controls" (typo-laden; unclear if a doubt or a test
result). Answered: ESP32 reads CAN with a transceiver; unproven part is whether knob messages are visible at the OBD
port. Ask what they tried before writing the logger design.

**Then asked:** "knob controls aren't readable via CAN, are they?" Answered: unknown. Web search found no decoded knob
ID and no report that it can't be done. Same PDF page also lists a mini USB connector after the EMCM pinout (purpose
unclear, verify at the connector) — could be the knob's path instead of CAN.

**Latest:** user pasted a rebuttal (knob is on LIN, OBD CAN cannot see it). Checked: PDF gives no destination for EMCM
pin 2; retrieved ETM pins (A1-A16, C7-C12, USB1/2; not the whole table) show BH-CAN on A9/A11 and no LIN; OBD also
carries BH-CAN on 3/11. Neither bus is proven. Proposed: listen-only on BOTH EMCM pin 2 and pins 4/5, turning the
rotary then the volume knob. This replaces the CAN-only "Next" above; awaiting the user's view.

**Failed/rejected:** the plan's LIN tap on EMCM pin 2, Wi-Fi as the only option, ESP32 as sole event source.

# Session Handoff Snapshot
> **Generated:** 29/12/2026, 22:05:10

## 🎯 High-Level Objective
* **Goal:** Fullscreen Android Auto + live telemetry HUD, 2018 Giulia, via Carlinkit dongle. Fix knob tilt, Back, audio; new DSP must not be limited by dongle.

## 📌 Current State & Next Steps
* **Status:** Mac test steps + bash script pushed to private repo main, so user can test (Mac only). Never run on Mac or dongle; signatures matched Python with stand-in md5/curl. DSP question answered from web research. Waiting on user's test output.
* **Next Action:** Get user's MAC-TEST.md output (Wi-Fi names/passwords removed); interpret current settings

### Remaining Queue
- [ ] Knob Mode ALL in web page, test tilt and Back, reread saved value
- [ ] Confirm model U2AW vs U2AC, fix README hardware table
- [ ] DSP setup: check phone app connects before fitting; flat head-unit tone; compare wireless vs wired AA
- [ ] Check Dynamic Sounds reply re ZDT-QL1 harness and fused power feed, if user asks

## 🛠️ Modified Files Delta
* MAC-TEST.md: new, paste-in read-only test steps
* tools/dongle.sh: new, Mac settings read/set script
* README.md, tools/dongle.py, .gitignore: first commit, pushed

## 🔑 Crucial Context & Implicit Rules
* Sister repo at D:\REPOS\AlfaRomeo-ETM (public, OptishellConsultancy)
* Mark unverified facts as verify
* User can only use a Mac for testing
* CLAUDE.md, AGENTS.md, .handoff/ left uncommitted as local notes

## Key Decisions
- Decision: settings script before custom firmware — Reason: no known cause for tilt/Back; flashing risks brick/activation lock
- Decision: confirm model from unit before any flash — Reason: ludwig-v lists 4.0=U2AW, 5.0=U2AC; handover 4.0/2air/U2AC looks mixed
- Decision: tools/dongle.sh (bash, curl, md5) alongside dongle.py — Reason: user only has Mac; no installs needed
- Decision: DSP (Phoenix Gold ZDA4.8) does not constrain dongle — Reason: fed from factory head unit speaker wires; limits are wireless compression and head-unit tone shaping

## 🙋 User Contribution (human-authored)
Stated Mac-only; asked for new file beside README and git push; will test; raised new DSP concern.

---
*A short hint surfaces on session start; full context loads only if your next prompt matches a keyword above, or via manual `/handoff-resume`. The same record is available as a sibling `.json` file for external tools.*