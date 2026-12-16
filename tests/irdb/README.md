# Source captures

Unmodified IR captures from [Lucaslhm/Flipper-IRDB](https://github.com/Lucaslhm/Flipper-IRDB)
(CC0 1.0), the source of every code in the app. `NecIrTest` decodes them (parsed NEC entries and
raw 38 kHz NEC timings) and fails if the catalog holds a code that none of them contains.

File names are `<Flipper-IRDB folder>--<file>`:

| File | Flipper-IRDB path |
|---|---|
| `SoundBars--Vizio_*.ir` | `SoundBars/Vizio/Vizio_*.ir` |
| `SoundBars--VIZIO_VHT-SOUNDBAR.ir` | `_Converted_/IR_Plus/V/VIZIO/VHT-SOUNDBAR.ir` |
| `TVs--Vizio_*.ir` | `TVs/Vizio/Vizio_*.ir` |
| `TVs--VIZIO_Discrete.ir`, `TVs--VIZIO_TV-Generic.ir` | `_Converted_/IR_Plus/V/VIZIO/` |
| `Blu-Ray--Vizio_*.ir` | `Blu-Ray/Vizio/Vizio_*.ir` |
| `Blu-Ray--VIZIO_BluRay.ir` | `_Converted_/IR_Plus/V/VIZIO/BluRay.ir` |

Known quirks the catalog works around:

- `Vizio_V51x-J6.ir` has two copy-paste slips (`Center -` = `0x70`, `EcoPower On` = `0x8E`);
  `Vizio_V51-H6.ir` and the SB files agree on `0x6E` and `0x26`.
- `Vizio_V405-H19.ir` was labelled by trying codes: its `Restart` (`0x25`) is the discrete
  Power Off in both VIZIO code lists, and its `Onscreen Console` (`0x20` / `0x21`) is Mute On / Off.
- `SoundBars/Vizio/Vizio_Soundbar.ir` is an LED light-strip remote, not a sound bar, and is not used.
