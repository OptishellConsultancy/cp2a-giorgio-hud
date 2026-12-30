# cp2a-giorgio-hud

Android Auto on a 2018 Alfa Romeo Giulia, through a Carlinkit CP2A-PRO box
plugged into the car's wired CarPlay port. The box is a small Android 12
computer, so it can run our own apps.

## Android Auto Patcher

In Android Auto, tilting the car's knob left (Back) used to drop you to the box's
home screen. The patcher brings Android Auto straight back and uses the tilt to
move around it.

![The patcher's screen, animated](docs/images/patcher.gif)

*Drawn on a computer from the app's code, not recorded in the car. The box's
screen is shorter, so there you scroll with the knob.*

| Knob | What it does |
|---|---|
| Turn | Move the highlight |
| Press | Choose |
| Tilt left on the map | Go to the small music player |
| Tilt left again | Open the apps page |
| Tilt left on any other screen | Back to map and music |
| Tilt right, up, down | Nothing: the car does not send them |

Tilting left twice quickly (within 2.5 s) is meant to leave you on the box's home
screen. This has not been tried in the car yet.

## Install

You need the box reachable over wireless ADB ([how to get there](docs/notes.md#getting-access-the-hidden-developer-route))
and the build tools listed at the top of [app/build.sh](app/build.sh).

```sh
app/build.sh
adb install -r --no-incremental app/build/hud-back.apk
adb shell pm grant hud.back android.permission.WRITE_SECURE_SETTINGS
adb shell am start -n hud.back/.MainActivity   # opening it switches it on
```

Then, once, on the box, so it comes back after a restart: **Settings →
Personalization → Startup Settings → Choose Apps to Launch on Startup → Specify
Mode → Android Auto Patcher**.

> **Security:** the box accepts wireless ADB from a trusted computer without a
> pairing code. See the [security note](docs/notes.md#security-note).

## In this repository

| Path | What is there |
|---|---|
| [app/](app/) | The patcher's source |
| [docs/notes.md](docs/notes.md) | The box, how it works, findings and risks |
| [docs/android-auto-tap-map.md](docs/android-auto-tap-map.md) | Where things are on the Android Auto screen |
| [tools/](tools/) | Box settings and dongle scripts, and the GIF maker |
| [MAC-TEST.md](MAC-TEST.md) | Test steps from a Mac |
