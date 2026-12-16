# FireTV Vizio Controls

Standalone no-root Fire TV D-pad app for sending 38 kHz NEC IR commands to Vizio soundbars, TVs, and Blu-Ray players from the paired Alexa Voice Remote via Fire OS's `com.amazon.device.bluetoothkeymaplib/.service.KeyMapService` (`jsltodo-jpg/firetv-remote-tricks` technique, `Lucaslhm/Flipper-IRDB` codes).

## Equipment Profiles
- **Vizio M512a-H6 / V51x-J6 (5.1.2)** — **Tested on Vizio M512a-H6** (verified live via Fire TV remote `94:C7:A8:01:EB:16`, `instant_blast`).
- **Vizio V51-H6 (5.1 Soundbar)** — `NEC 0x00` (*Unverified on hardware, Flipper-IRDB*).
- **Vizio SB3651-E6 / SB4051-C0 / SB4551 (5.1 Classic / SmartCast)** — `NEC 0x00` (*Unverified on hardware, Flipper-IRDB*).
- **Vizio SB362An-F6 / XRS321-C (2.0 / 2.1 / 3.1 Compact)** — `NEC 0x00` legacy toggle codes (*Unverified on hardware, Flipper-IRDB*).
- **Vizio TV (SmartCast / Classic)** — `NEC 0x04` (*Unverified on hardware, Flipper-IRDB*).
- **Vizio Blu-Ray (VBR220 / VBR333)** — `NEC 0x00` (*Unverified on hardware, Flipper-IRDB*).

## Features
- **First-load equipment chooser + search + header switcher (`Device` button):** presents the soundbar/equipment choice on first launch with live search filtering (by model, layout, or NEC address) and lets you change models anytime from the top bar.
- **Instant Blast mode (default):** fires `instant_blast` (`{"InstantFire":[...]}`) immediately when you press OK—no button table edits.
- **Flash Power fallback mode (`Menu` key or top-right button):** maps the selected command onto the remote's `Power` slot (or maps up to 4 preset codes onto `Power`, `Mute`, `Vol+`, `Vol-`), omitting `BT_KEYPRESS` on `Power` so pressing it does not toggle the TV.
- **What This IR Emission Does panel (always visible at the bottom):** updates as you navigate with the D-pad to show the full plain-English explanation, category, and NEC hex code(s) for every preset, IR command, and header control.
- **IR Guide (`IR Guide` button in header):** read-only scrollable reference listing every preset and NEC command for the selected equipment.

## Build, test, install
Bare Android SDK (`platforms;android-25`, `build-tools;34.0.0`, JDK 17), no Gradle:
```sh
./test.sh
./build.sh
ADB_SERIAL=10.0.0.12:5555 ./install.sh            # install without waking the TV
ADB_SERIAL=10.0.0.12:5555 ./install.sh --launch   # install and open on screen
```
