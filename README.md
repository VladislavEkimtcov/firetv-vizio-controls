# Lost your Vizio remote? Use your Fire TV remote instead

**FireTV Vizio Controls** is a free app for Fire TV that turns the infrared blaster already inside
your Fire TV remote into a full Vizio remote. Change your Vizio sound bar's EQ, Virtual:X,
TruVolume, Night Mode, bass, treble, subwoofer, center and surround levels, switch inputs, and
drive a Vizio TV's own settings menu, all with the Alexa Voice Remote in your hand. No root, no
extra hardware, no internet permission.

<p align="center">
  <img src="docs/screens/sound.png" alt="FireTV Vizio Controls on a TV: Sound page with EQ mode Direct, Virtual:X Off, TruVolume Off and Night mode Off, each marked as the last value sent" width="860">
</p>

## So you've lost the Vizio remote but you have a Fire TV

Vizio puts most of its sound bar settings only on the bar's own infrared remote. There's no menu
on screen, often no app, and the bar has just four or five buttons. Lose the remote (or buy a used bar
without one) and you're stuck with whatever EQ, virtual surround, loudness leveling and channel
levels it was left on.

Fire TV's *Equipment Control* can teach your Fire TV remote the bar's **power, volume and mute**.
Nothing else. But the remote's IR blaster can send any code, and Fire OS will fire one on request.
This app knows every Vizio code and sends the one you pick, through the remote, straight at the
bar:

- **Sound:** EQ mode (**Direct**, Movie, Music, Game), **DTS Virtual:X** on/off, **DTS TruVolume**
  on/off, **Night Mode** on/off.
- **Speakers:** surround on, off, dual or front; **height (Atmos up-firing) speakers** on/off;
  speaker test.
- **Levels:** bass, treble, subwoofer, center, dialogue, surround level and balance, height level,
  **AV delay (lip sync)**, each a step at a time, with a count of the steps sent.
- **Inputs, one press each:** HDMI ARC/eARC, HDMI In, optical, coaxial, Bluetooth, USB, AUX,
  AUX VA. No cycling past inputs you don't use.
- **System:** Info (the bar says its input and audio format), EcoPower auto-standby, power LED and
  voice prompts, Vizio TV remote on/off, Bluetooth pairing, **Reset audio**, factory reset (asks
  first).
- **Quick fixes:** **Pure sound** turns off every Vizio effect in one press (EQ Direct, Virtual:X
  off, TruVolume off, Night off). **Clean slate** resets the audio to factory first.

Lost the remote for a **Vizio TV** instead, with a Fire TV Stick plugged into it? The TV family
has discrete **power on / power off**, direct **HDMI 1–4**, picture mode, aspect, captions,
channels and the number pad, and **remote pass-through**: your Fire TV remote's arrows, OK and
Back drive the Vizio TV's own settings menu. There's a family for Vizio **Blu-ray players** too.

<p align="center">
  <img src="docs/screens/quick-fixes.png" alt="Quick fixes: Pure sound, Clean slate and Late night, each listing the codes it sends" width="420">
  <img src="docs/screens/levels.png" alt="Levels: bass, treble, subwoofer, center, dialogue and surround steppers" width="420">
</p>
<p align="center">
  <img src="docs/screens/inputs.png" alt="Inputs: HDMI ARC/eARC, HDMI In, optical, Bluetooth, USB, AUX and AUX VA, each with the bar's LED colour" width="420">
  <img src="docs/screens/pass-through.png" alt="Remote pass-through: a D-pad showing the Fire TV remote's Right key sent to a Vizio TV" width="420">
</p>
<p align="center">
  <img src="docs/screens/picker.png" alt="First launch: Which Vizio do you have? Search by model number, families of sound bars, TVs and Blu-ray players" width="420">
  <img src="docs/screens/code-reference.png" alt="Code reference: every NEC code for the device with what it does" width="420">
</p>

## Which Vizio models work

Vizio has used one IR command set for its sound bars since about 2015, and one for its TVs for
longer than that. The app groups models into families that share codes. Pick yours by model
number on first launch; it's on a label on the back or underneath.

| Family | Models | Status |
|---|---|---|
| **M-Series, V-Series & Elevate 5.1** (5.1, 5.1.2, 5.1.4) | M512a-H6, M51a-H6, M51ax-J6, V51-H6, V51x-J6, P514a-H6 (Elevate), M512E-K6, SV510X-0806, SL512X-0806, SB36512-F6, SB46514-F6, SB36514-G6 | **Tested on an M512a-H6** |
| **V-Series & M-Series 2.1** | V21-H8, V21d-J8, V21x-J8, M21d-H8, M215a-J6 | Same codes, not yet confirmed |
| **SB-series 5.1 & 2.1 (2015–2019)**, XRS500 / XRS551 remotes | SB3651-E6, SB4051-C0, SB4051-D5, SB3851-C0, SB3851-D0, SB4551-D5, SB4451-C0, SB3621n-E8, SB3621n-F8, SB3251n-E0, SB3830-D0, SB3820-C6, SB2821-D6, SB2920-C6, S4251w-B4, S4221w-C4, S3851w-D4 | Not yet confirmed |
| **Compact & older bars**, XRS321 remote (toggle buttons) | SB3821-D6, SB3821-C6, SB362An-F6, SB3220n-F6, SB2020n-G6, SB2020n-H6, SB3830-C6, S3821w-C0, S4220w-E4, S2120w-E0, S2920w-C0, VHT215, VHT510 | **Tested on an SB3821-D6** |
| **Vizio TVs** (SmartCast and older: D, E, M, P, V-Series, OLED, Quantum) | V405-H19, V705-G1, M70Q6-J03, D43-C1, E70U-D3, E190VA, VX32L and the rest | Not yet confirmed |
| **Vizio Blu-ray players** | VBR220, VBR333 | Not yet confirmed |

"Not yet confirmed" means the codes come from captures of that family's remotes, but nobody has
reported back from that hardware yet. A device ignores codes it doesn't use, so trying a family
is harmless. **Tried it on your model? [Open an issue](../../issues)** with the model number and
what worked, and it'll be marked tested.

## What you need

- A **Fire TV** (Fire TV Stick, Cube, or a Fire TV Edition TV). Tested on Fire OS 8.1; older
  Fire OS versions are untested.
- An **Alexa Voice Remote with TV buttons** (power, volume, mute). Those buttons are infrared;
  that IR LED is what the app uses. Remotes without TV buttons, like the Alexa Voice Remote Lite,
  have no IR blaster.
- Line of sight from the remote to the Vizio device, as with its own remote.

Tested on a Fire TV Edition TV (AFTHY7ABBA, Fire OS 8.1) with an Alexa Voice Remote
(PID 0x0424) against a Vizio M512a-H6 and a Vizio SB3821-D6. The underlying method is also known to work on a Fire TV
Stick 4K Max ([firetv-remote-tricks](https://github.com/jsltodo-jpg/firetv-remote-tricks)).

## Install

**With the Downloader app (no computer needed):** install *Downloader* from the Amazon Appstore,
allow it to install unknown apps (Settings › My Fire TV › Developer options), and open this URL
in it:

```
https://github.com/VladislavEkimtcov/firetv-vizio-controls/releases/latest/download/firetv-vizio-controls.apk
```

**With ADB:** turn on ADB debugging on the Fire TV, then

```sh
adb connect <fire-tv-ip>:5555
adb install firetv-vizio-controls.apk
```

It shows up in *Your Apps* as **FireTV Vizio Controls**.

## Using it

| On the remote | Does |
|---|---|
| ▲ ▼ on the left | pick a category; the page follows as you move |
| ▶ or OK | into the controls |
| OK on a control | the remote sends that code. Hold OK on **−** or **+** to repeat |
| ◀ from the controls | back to the categories |
| ▲ from the top | the device picker, the code reference and settings |
| ☰ Menu | **Full reference from manual** for the focused control, plus settings (remote, sending, device) |
| Back | cancels codes still going out; then back to the categories; then out |

The panel at the bottom explains what the focused control does, with its NEC code and a **☰ for more details** hint. Press **☰ Menu** › **Full reference from manual** for the manual's exact LED patterns, input cycles, beep cues, and model notes. Next to it the status shows each code as it goes to the remote.

IR is one-way: the bar can't tell the app what it's set to. So the app shows **the last value it
sent** (the dot on a setting) and **how many steps it sent** for each level, counted from the last
*Reset audio*. The bar's own LEDs show the real level when you change it.

## FAQ

**Can I change Vizio sound bar settings without the remote?** Without a remote, only power,
volume and input on the bar's own buttons. This app sends the rest from your Fire TV remote.

**How do I turn off Virtual:X, TruVolume or Night Mode without the Vizio remote?** Sound page,
or Quick fixes › **Pure sound** for all of them plus EQ Direct at once.

**How do I get into a Vizio TV's settings menu without its remote?** TV family › Menus ›
**Remote pass-through**, then press *Settings*, or use the Settings tile. ☰ Menu hands the remote
back to the Fire TV.

**Does it change how my Fire TV remote works?** No. Codes go out with Fire OS's *instant blast*,
which stores nothing on the remote; its power, volume and mute stay as they were. (Settings has a
fallback for remotes that ignore instant codes. It programs the remote's Power button instead,
and Fire TV restores the button later. That fallback hasn't been tested on hardware.)

**Why is there a delay?** The remote's Bluetooth link sleeps between presses. The first code after
a pause takes about 2 s; the next ones go out about every half second.

**Nothing happens.** Point the remote at the device; check that your remote has TV buttons; try
another family in the picker (top bar); press *Info* on a sound bar, which should make it speak.

## How it works

Fire OS gives the remote its IR button tables through a system app,
`com.amazon.device.bluetoothkeymaplib`. Its `KeyMapService` is exported without a permission, so
an ordinary app can ask it to `instant_blast` an IR frame: the remote fires it once over its IR
LED and keeps nothing. The app encodes each Vizio code as a 38 kHz NEC frame (address and command
bytes, LSB first, in the service's 10 µs units), the same format Amazon writes for Equipment
Control.

Every code comes from [Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB) (CC0). The source
captures are in [`tests/irdb`](tests/irdb), and the tests decode them and fail if the app holds a
code that no capture contains. That check caught Flipper-IRDB's two copy-paste slips in the
V51x-J6 file and a TV code labelled *Restart* that is really the discrete Power Off.

Plain Java and Android views: no Gradle, no libraries, about 130 KB.

## Build from source

Bare Android SDK (`platforms;android-25`, `build-tools;34.0.0`) and JDK 17:

```sh
./test.sh                                   # catalog, NEC encoding, every code against tests/irdb
./build.sh                                  # build/vizio-ir.apk, signed with release.keystore
ADB_SERIAL=<fire-tv-ip>:5555 ./install.sh --launch
```

`build.sh` creates `release.keystore` on first run (git-ignored). Back it up: updates have to be
signed with the same key. `tools/banner.py` redraws the launcher banner.

## Credits and license

MIT, see [LICENSE](LICENSE). IR codes from [Lucaslhm/Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB)
(CC0 1.0). The `KeyMapService` method from
[jsltodo-jpg/firetv-remote-tricks](https://github.com/jsltodo-jpg/firetv-remote-tricks) (MIT).
LED colours and settings behaviour from Vizio's M512a-H6 user manual.

Not affiliated with, endorsed by or sponsored by VIZIO, Inc. or Amazon. VIZIO, SmartCast, Fire TV,
Alexa, DTS, Virtual:X, TruVolume and Dolby Atmos are trademarks of their owners and are used here
only to say what the app works with.
