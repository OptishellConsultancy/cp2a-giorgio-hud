# Android Auto tap map (CP2A-PRO, 1280x480)

Coordinates for `adb shell input tap X Y`, found by driving the box live over
wireless ADB while a real Android Auto session was active. This is how the
knob-tilt/Back fix works: these taps go through Android's normal input path
and are never grabbed by the native knob/remote daemon, the same way a plain
USB mouse reaches the sidebar. See README.md "Known issues" for why tilt and
Back can't do this today.

**Rule #1: never send `KEYCODE_BACK` or `KEYCODE_HOME`.** Confirmed twice,
synthetic or physical: both exit Android Auto entirely back to the box's own
launcher. Every "go back" move below uses the screen's own visible back
arrow instead.

**Rule #2: coordinates shift a little between facets.** The bottom-right
sidebar icon (map's "all apps"/search/media shortcut) was seen to open
different things — the media panel, or Search — depending on what was
already on screen. Treat the numbers below as "typical for the default map
view", confirm with a screenshot before wiring a button to one blind.

## Map screen (default/idle), full-screen or split with media

| Target | Approx (x,y) | Result |
|---|---|---|
| App launcher / Android Auto icon (box home screen) | 100, 252 | Relaunches Android Auto, resumes exactly where it left off |
| Work/Home shortcut icon, top-left of facet row | 915, 55 | Opens a route-preview card (ETA, "Go now", alt routes) for that saved place |
| Saved places (bookmark icon) | 995–1007, 55 | List of saved places (Home, Work, named contacts' addresses) |
| Search ("Where to?") | 1081, 55 | Search screen: Categories / Home / Work / Saved places / Recent |
| Settings (gear icon) | 1152–1157, 55 | Driving preferences, Navigation, Passes and permits, Vehicle details, General... |
| Sidebar: top circular icon | 1240, 164 | Toggles full-screen map vs. split view (not an assistant shortcut) |
| Notification badge (status area, top-right) | ≈1240, 97 | Opens the notification/messaging center: message preview, Play aloud / Reply (voice) / Mute per item, Clear all. Tapping it marks the count as read |
| Sidebar: Spotify icon | 1240, 232 | Opens full Spotify browse UI: Home / Recents / Browse / Library tabs, playlist tiles, in-app search |
| Sidebar: phone icon | 1240, 300 | Opens Phone panel: Favourites / Recent / Contacts / More, call log |
| Sidebar: zoom icon | 1153–1157, 350 | Expands to recenter / "−" / "+" controls |
| Sidebar: zoom "+" | 1153, 425 | Zoom in (no visible effect on this box's demo/test map data) |
| Sidebar: mic icon | 1240, 366 | Opens Google Assistant voice overlay; "X" top-right (≈1240,48) closes it |
| Sidebar: app grid icon | 1240, 436 | Inconsistent: opened media panel once, Search another time — depends on current facet |
| Top-left circular icon (always present) | 30, 30 | Returns to the default split view (map + last media) from a facet like Phone |
| Any screen's own back arrow | varies, usually ≈(55–70, 55–65) | Normal in-screen back — always prefer this over Back/Home keys |

**Bottom sidebar icon (1240,436):** it shows either nine dots (opens the app
launcher) or a split-view symbol (returns to split view from full-screen map,
the launcher, or Spotify now playing). The `app/` Back service relies on this.

**Spotify "Jam" button (≈1024,58 on now playing):** one tap starts a shared
session. Never tap there blind.

## Route preview card (after tapping a Work/Home/saved-place shortcut)

| Target | Approx (x,y) | Result |
|---|---|---|
| "Go now" | ≈212, 310 | Starts full turn-by-turn navigation immediately |
| Alt-route fork icon | ≈440, 310 | Expands alternate routes with ETA badges ("Best" etc.) |
| Back arrow | ≈69–70, 64 | Returns to the map (can take two taps — first tap sometimes lands on the alt-route button if the card has grown) |

## Active turn-by-turn navigation

| Target | Approx (x,y) | Result |
|---|---|---|
| Cancel (X) on the ETA card, bottom-left | ≈73, 414 | Cancels navigation, returns to idle map |
| Search icon, top-right | ≈995, 55 | (present, not individually tested here) |
| Alt-route icon, top-right | ≈1072, 55 | (present, not individually tested here) |
| Mute/sound icon, top-right | ≈1152, 55 | (present, not individually tested here) |

## Phone panel

| Target | Approx (x,y) | Result |
|---|---|---|
| Favourites / Recent / Contacts / More tabs | row at y≈55–85 | Switch tabs within the phone panel |
| Call log entry | varies | Shown under Recent |
| Return to map | tap top-left circular icon (30, 30) | No in-panel back arrow was found — this panel is a persistent facet, not a pushed screen |

## Search screen

| Target | Approx (x,y) | Result |
|---|---|---|
| "Where to?" text field | ≈795, 58 | Opens keyboard (not tested further) |
| Categories / Home / Work / Saved places / Recent | rows below, y≈145 onward | Shortcuts and history |
| Mic in search bar | ≈1040, 58 | Likely opens voice search (not tested) |
| Back arrow | ≈469, 58 | Returns to the map |

## Gaps: not yet confirmed, or impossible to confirm from the bench

Compared against what real (projected) Android Auto exposes, this sweep
covers Maps/navigation, Settings, Saved places/Search, Phone, Assistant,
notifications/messaging, and media browsing — the main facets. Still open:

- **In-call screen** (mute, hang-up) — confirmed working, caught from an
  unplanned real call. Shows contact/number, call timer, mute toggle, red
  hang-up button; sidebar phone icon turns red/active during a call.
- **Incoming-call ringing screen** (before answer, with accept/decline) —
  still not confirmed. One attempt answered too fast (<2s) for a 2s-interval
  capture to catch it; a second, faster-interval attempt was planned using
  a free "ring my phone" site (callmyphone.org / helloairdial.com) but both
  sites cap free test calls at ~4 per 24h, and the quota was used up before
  a call landed. Retry tomorrow once the quota resets, with a capture
  interval under 0.5s.
- **Voice reply to a message** — the "Reply" action on a notification was
  seen but not pressed, to avoid sending anything on the user's behalf.
- **Deeper Settings submenus** (Navigation, Passes and permits, Vehicle
  details, General) were opened once but not drilled into.
- **Categories** inside Search, and typing into the "Where to?" field,
  were seen but not exercised.
- **Steering-wheel buttons as a separate HID device**, if the car has any
  wired independently of the rotary knob (e.g. dedicated answer/hang-up or
  track-skip buttons) — this sweep only ever tested the knob/remote
  (`7-1: 2.4G INPUT DEVICE`). If such buttons exist and are a different
  physical device, they might not be grabbed at all, or might be grabbed
  the same way — unknown until checked against `/sys/bus/usb/devices` with
  the car running and those specific buttons pressed.
- **Whether every tap target survives a reboot/reconnect** — coordinates
  were only verified within one session; screen layout could shift with a
  different phone, a different connected media app, or an AA update.

None of these are expected to break the overall approach (everything found
so far goes through the same ungrabbed tap path), but they're unverified,
not confirmed safe or working.

## What this proves

A single external button, scripted to fire one of these taps via
`adb shell input tap` (or an on-box equivalent once packaged as an app),
can reach anything in this table — including the sidebar, Settings, Phone,
Search, Saved places, and starting/cancelling real navigation — none of
which tilt can reach today. The next step is picking which 2–4 of these
destinations are worth a dedicated button/cycle, and building the on-box
trigger service described in README.md "Installing your own app".
