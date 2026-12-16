# Vizio M512a-H6 IR (Fire TV D-pad app)

Standalone no-root Fire TV app for sending Vizio M512a-H6 / V51x-J6 38 kHz NEC IR commands from the paired Alexa Voice Remote via Fire OS's `com.amazon.device.bluetoothkeymaplib/.service.KeyMapService` (`jsltodo-jpg/firetv-remote-tricks` technique, `Flipper-IRDB` V51-H6 / V51x-J6 codes).

## Features
- **Instant Blast mode (default):** fires `instant_blast` (`{"InstantFire":[...]}`) immediately when you press OK—no button table edits.
- **Flash Power fallback mode (`Menu` key or top-right button):** maps the selected command onto the remote's `Power` slot (or maps all 4 Kill Processing codes onto `Power`, `Mute`, `Vol+`, `Vol-`), omitting `BT_KEYPRESS` on `Power` so pressing it does not toggle the TV.
- **One-click presets:**
  - *Kill All Processing (4-step):* `EQ_DIRECT` (`0x8C`), `VRTX_OFF` (`0xA3`), `TRUVOL_OFF` (`0x42`), `NIGHT_OFF` (`0x62`).
  - *Clean Slate + Kill Processing:* `RST_AUDIO` (`0x80`) → 2 s → `EQ_DIRECT` → `VRTX_OFF` → `TRUVOL_OFF` → `NIGHT_OFF` → `ECOPWR_OFF` (`0x27`) → `INFO` (`0x1B`).
- **What This IR Emission Does area (always visible at the bottom):** updates as you navigate with the D-pad to show the full plain-English explanation, category, and NEC hex code(s) for every preset, IR command, and mode toggle.
- **IR Guide (`IR Guide` button in header):** read-only scrollable reference listing every preset and all 47 NEC commands with their full explanations.
- Full manual EQ, level trims, surround/height topology, input switching, and power/LED controls.

## Build, test, install
Bare Android SDK (`platforms;android-25`, `build-tools;34.0.0`, JDK 17), no Gradle:
```sh
./test.sh
./build.sh
ADB_SERIAL=10.0.0.12:5555 ./install.sh            # install without waking the TV
ADB_SERIAL=10.0.0.12:5555 ./install.sh --launch   # install and open on screen
```
