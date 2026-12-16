package io.github.vladislavekimtcov.vizioir;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Multi-device Vizio 38 kHz NEC IR command catalog (Flipper-IRDB verified).
 *
 * <p>Hardware status: Vizio M512a-H6 / V51x-J6 profile has been tested live on a Vizio M512a-H6
 * soundbar via Fire TV remote 94:C7:A8:01:EB:16 (instant_blast). Other Vizio soundbars, TVs, and
 * Blu-Ray players are sourced from Lucaslhm/Flipper-IRDB and marked unverified on hardware.
 */
public final class VizioCodes {

  public static final class Code {
    public final String id;
    public final String label;
    public final String detail;
    public final String explanation;
    public final int addr;
    public final int cmd;

    public Code(String id, String label, String detail, String explanation, int addr, int cmd) {
      this.id = id;
      this.label = label;
      this.detail = detail;
      this.explanation = explanation;
      this.addr = addr;
      this.cmd = cmd;
    }

    public String hex() {
      return String.format("0x%02X / 0x%02X", addr, cmd);
    }
  }

  public static final class Section {
    public final String title;
    public final List<Code> codes;

    Section(String title, List<Code> codes) {
      this.title = title;
      this.codes = codes;
    }
  }

  public static final class Preset {
    public final String title;
    public final String detail;
    public final String badge;
    public final String hexSummary;
    public final String explanation;
    public final List<Code> steps;
    public final long delayAfterFirstMs;
    public final boolean supportsFlash4Button;
    public final String doneMessage;

    Preset(
        String title,
        String detail,
        String badge,
        String hexSummary,
        String explanation,
        List<Code> steps,
        long delayAfterFirstMs,
        boolean supportsFlash4Button,
        String doneMessage) {
      this.title = title;
      this.detail = detail;
      this.badge = badge;
      this.hexSummary = hexSummary;
      this.explanation = explanation;
      this.steps = Collections.unmodifiableList(steps);
      this.delayAfterFirstMs = delayAfterFirstMs;
      this.supportsFlash4Button = supportsFlash4Button;
      this.doneMessage = doneMessage;
    }
  }

  public static final class Profile {
    public final String id;
    public final String name;
    public final String shortName;
    public final String category;
    public final boolean tested;
    public final String testedStatus;
    public final String summary;
    public final List<Preset> presets;
    public final List<Section> sections;

    Profile(
        String id,
        String name,
        String shortName,
        String category,
        boolean tested,
        String testedStatus,
        String summary,
        List<Preset> presets,
        List<Section> sections) {
      this.id = id;
      this.name = name;
      this.shortName = shortName;
      this.category = category;
      this.tested = tested;
      this.testedStatus = testedStatus;
      this.summary = summary;
      this.presets = Collections.unmodifiableList(presets);
      this.sections = Collections.unmodifiableList(sections);
    }
  }

  // --- Shared Vizio Soundbar NEC codes (address 0x00) ---
  public static final Code EQ_DIRECT = new Code(
      "EQ_DIRECT",
      "EQ: Direct",
      "Flat curve, zero stereo upmixing",
      "Sets the soundbar EQ preset to Direct for a flat frequency response with zero artificial stereo upmixing. Each incoming PCM or bitstream channel plays 1:1 on its intended speaker; best for music and uncolored 5.1/Atmos.",
      0x00,
      0x8C);
  public static final Code EQ_MOVIE = new Code(
      "EQ_MOVIE",
      "EQ: Movie",
      "Cinema curve + upmix",
      "Selects the Movie EQ preset: applies a cinema-tuned frequency curve (emphasized bass and dialogue) and upmixes stereo sources across center, surround, and height speakers.",
      0x00,
      0x67);
  public static final Code EQ_MUSIC = new Code(
      "EQ_MUSIC",
      "EQ: Music",
      "Music curve + upmix",
      "Selects the Music EQ preset: shapes bass/treble for music listening and blends stereo channels into the rear speakers unless Direct is chosen.",
      0x00,
      0x66);
  public static final Code EQ_GAME = new Code(
      "EQ_GAME",
      "EQ: Game",
      "Game EQ mode",
      "Selects the Game EQ preset: emphasizes midrange positional cues and impact effects for console or PC gaming.",
      0x00,
      0xE1);

  public static final Code VRTX_OFF = new Code(
      "VRTX_OFF",
      "Virtual:X Off",
      "Disable DTS spatial virtualization",
      "Turns off DTS Virtual:X psychoacoustic processing so the bar stops synthesizing fake overhead height or surround width from stereo or 5.1 mixes.",
      0x00,
      0xA3);
  public static final Code VRTX_ON = new Code(
      "VRTX_ON",
      "Virtual:X On",
      "Enable DTS Virtual:X",
      "Enables DTS Virtual:X spatial processing to simulate overhead height and a wider wraparound soundstage on stereo or standard 5.1 sources.",
      0x00,
      0x85);

  public static final Code TRUVOL_OFF = new Code(
      "TRUVOL_OFF",
      "TruVolume Off",
      "Disable loudness compression",
      "Turns off DTS TruVolume automatic loudness leveling so quiet dialogue is not boosted and loud peaks are not squashed, preserving full source dynamics.",
      0x00,
      0x42);
  public static final Code TRUVOL_ON = new Code(
      "TRUVOL_ON",
      "TruVolume On",
      "Enable loudness leveling",
      "Enables DTS TruVolume automatic loudness leveling to keep quiet speech and loud commercials or action scenes at a steady volume.",
      0x00,
      0x28);

  public static final Code NIGHT_OFF = new Code(
      "NIGHT_OFF",
      "Night Mode Off",
      "Disable night dynamic compression",
      "Disables Night Mode dynamic range compression and restores normal subwoofer and bass output for full-range playback.",
      0x00,
      0x62);
  public static final Code NIGHT_ON = new Code(
      "NIGHT_ON",
      "Night Mode On",
      "Enable night compression",
      "Enables Night Mode: compresses sudden volume spikes and attenuates deep subwoofer bass so explosions do not travel through walls late at night.",
      0x00,
      0x61);

  private static final Code SRND_ON = new Code(
      "SRND_ON",
      "Surround On",
      "Keep rears active (5.1/Atmos)",
      "Keeps the wired rear satellite speakers active for discrete 5.1/5.1.2 surround playback (or surround upmixing when an upmixing EQ preset is enabled).",
      0x00,
      0x23);
  private static final Code SRND_OFF = new Code(
      "SRND_OFF",
      "Surround Off",
      "Front bar + sub only (no rears)",
      "Disables the rear surround channels so playback uses only the front soundbar (L/C/R) and wireless subwoofer. Use when no rear satellites are connected.",
      0x00,
      0x24);
  private static final Code SRND_DUAL = new Code(
      "SRND_DUAL",
      "Surround Dual",
      "Mono L+R mirror to rears",
      "Mirrors the front Left and Right stereo mix onto the rear satellite speakers so stereo music fills the entire room evenly.",
      0x00,
      0x9B);
  private static final Code SRND_FRNT = new Code(
      "SRND_FRNT",
      "Surround Front",
      "Rears placed in front of room",
      "Optimizes surround mixing and timing for rooms where the satellite speakers are placed up front beside the TV instead of behind the couch.",
      0x00,
      0xE2);
  private static final Code HEIGHT_ON = new Code(
      "HEIGHT_ON",
      "Height On",
      "Enable up-firing Atmos drivers",
      "Enables the soundbar's physical upward-firing height drivers for Dolby Atmos, DTS:X, or Virtual:X overhead channels.",
      0x00,
      0xF9);
  private static final Code HEIGHT_OFF = new Code(
      "HEIGHT_OFF",
      "Height Off",
      "Disable up-firing drivers",
      "Turns off the upward-firing height drivers, restricting playback strictly to the horizontal ear-level channels.",
      0x00,
      0xFA);

  private static final Code BASS_DN = new Code(
      "BASS_DN",
      "Bass -",
      "Decrease bass trim",
      "Steps the global low-frequency bass tone trim down by one notch (shown on the front LED bar), reducing warmth and mid-bass punch.",
      0x00,
      0x6A);
  private static final Code BASS_UP = new Code(
      "BASS_UP",
      "Bass +",
      "Increase bass trim",
      "Steps the global low-frequency bass tone trim up by one notch (shown on the front LED bar), adding low-end warmth and weight.",
      0x00,
      0x6B);
  private static final Code TREBLE_DN = new Code(
      "TREBLE_DN",
      "Treble -",
      "Decrease treble trim",
      "Steps the high-frequency treble tone trim down by one notch, softening brightness, sibilance, and sharp high-frequency transients.",
      0x00,
      0x68);
  private static final Code TREBLE_UP = new Code(
      "TREBLE_UP",
      "Treble +",
      "Increase treble trim",
      "Steps the high-frequency treble tone trim up by one notch, adding crispness, air, and upper-harmonic detail.",
      0x00,
      0x69);
  private static final Code SUB_DN = new Code(
      "SUB_DN",
      "Subwoofer -",
      "Decrease sub level",
      "Lowers the wireless subwoofer channel gain by one step relative to the soundbar, dialing back deep sub-bass and LFE rumble.",
      0x00,
      0x51);
  private static final Code SUB_UP = new Code(
      "SUB_UP",
      "Subwoofer +",
      "Increase sub level",
      "Raises the wireless subwoofer channel gain by one step relative to the soundbar, increasing deep sub-bass and LFE impact.",
      0x00,
      0x4D);
  private static final Code CENTER_DN = new Code(
      "CENTER_DN",
      "Center -",
      "Decrease center channel",
      "Lowers the dedicated center speaker gain by one step relative to Left/Right, reducing vocal prominence in 5.1/Atmos mixes.",
      0x00,
      0x6E);
  private static final Code CENTER_UP = new Code(
      "CENTER_UP",
      "Center +",
      "Increase center channel",
      "Raises the dedicated center speaker gain by one step relative to Left/Right, making spoken dialogue clearer in 5.1/Atmos mixes.",
      0x00,
      0x70);
  private static final Code DIALOGUE_DN = new Code(
      "DIALOGUE_DN",
      "Dialogue -",
      "Decrease dialogue boost",
      "Steps the vocal-frequency dialogue clarity boost down by one notch toward a neutral, unboosted midrange.",
      0x00,
      0xE0);
  private static final Code DIALOGUE_UP = new Code(
      "DIALOGUE_UP",
      "Dialogue +",
      "Increase dialogue boost",
      "Steps the vocal-frequency dialogue clarity boost up by one notch so voices cut through background music and sound effects.",
      0x00,
      0xDF);
  private static final Code SURRLVL_DN = new Code(
      "SURRLVL_DN",
      "Surround Lvl -",
      "Decrease rear satellite level",
      "Lowers the rear satellite speaker volume trim by one step relative to the front bar.",
      0x00,
      0x6C);
  private static final Code SURRLVL_UP = new Code(
      "SURRLVL_UP",
      "Surround Lvl +",
      "Increase rear satellite level",
      "Raises the rear satellite speaker volume trim by one step relative to the front bar (helpful if the couch sits closer to the front).",
      0x00,
      0x6D);
  private static final Code SURRBAL_DN = new Code(
      "SURRBAL_DN",
      "Surround Bal -",
      "Shift rear balance left",
      "Shifts rear satellite Left/Right balance one step toward the Left surround channel to compensate for asymmetric seating.",
      0x00,
      0xB4);
  private static final Code SURRBAL_UP = new Code(
      "SURRBAL_UP",
      "Surround Bal +",
      "Shift rear balance right",
      "Shifts rear satellite Left/Right balance one step toward the Right surround channel to compensate for asymmetric seating.",
      0x00,
      0xB3);
  private static final Code HEIGHTLVL_DN = new Code(
      "HEIGHTLVL_DN",
      "Height Lvl -",
      "Decrease height level",
      "Lowers the upward-firing height driver gain by one step relative to ear-level speakers.",
      0x00,
      0xA0);
  private static final Code HEIGHTLVL_UP = new Code(
      "HEIGHTLVL_UP",
      "Height Lvl +",
      "Increase height level",
      "Raises the upward-firing height driver gain by one step to accentuate overhead Atmos and DTS:X effects.",
      0x00,
      0xB0);
  private static final Code AV_DELAY_DN = new Code(
      "AV_DELAY_DN",
      "AV Delay -",
      "Decrease lip-sync delay",
      "Reduces audio lip-sync delay by one step (plays audio earlier) when sound trails behind on-screen lip movement.",
      0x00,
      0x71);
  private static final Code AV_DELAY_UP = new Code(
      "AV_DELAY_UP",
      "AV Delay +",
      "Increase lip-sync delay",
      "Increases audio lip-sync delay by one step (holds audio later) when sound arrives slightly ahead of the picture.",
      0x00,
      0xD6);

  public static final Code INFO = new Code(
      "INFO",
      "Info (Speak Status)",
      "Announce input + audio format",
      "Prompts the soundbar to speak aloud its currently active input (e.g., HDMI eARC or HDMI In) and detected audio format / EQ mode.",
      0x00,
      0x1B);
  private static final Code HDMI_EARC = new Code(
      "HDMI_EARC",
      "Input: HDMI eARC",
      "Switch to eARC/ARC (Magenta)",
      "Switches the soundbar input to HDMI eARC/ARC (Magenta LED) to play audio returned from the TV over HDMI.",
      0x00,
      0x9A);
  private static final Code HDMI_IN = new Code(
      "HDMI_IN",
      "Input: HDMI In",
      "Switch to bar HDMI In (Yellow)",
      "Switches the soundbar input to its direct HDMI In port (Yellow LED) for a PC or player wired straight into the bar for uncompressed 5.1/Atmos.",
      0x00,
      0xAB);
  private static final Code OPTICAL = new Code(
      "OPTICAL",
      "Input: Optical",
      "Switch to Optical (Red)",
      "Switches the soundbar input to the Optical TOSLINK port (Red LED) for 2.0 PCM or compressed Dolby/DTS optical audio.",
      0x00,
      0xC8);
  private static final Code COAX_DIG = new Code(
      "COAX_DIG",
      "Input: Digital Coax",
      "Switch to Coaxial digital input",
      "Switches the soundbar input to the orange Digital Coaxial S/PDIF jack for PCM or Dolby/DTS bitstream audio.",
      0x00,
      0xC9);
  private static final Code USB_IN = new Code(
      "USB",
      "Input: USB",
      "Switch to USB audio port",
      "Switches the soundbar input to its rear USB port to play WAV/MP3 audio directly from a USB flash drive.",
      0x00,
      0xA1);
  private static final Code BLUETOOTH = new Code(
      "BLUETOOTH",
      "Input: Bluetooth",
      "Switch to Bluetooth (Blue)",
      "Switches the soundbar input to Bluetooth wireless audio (Blue LED) to play audio streamed from a paired phone or computer.",
      0x00,
      0x22);
  private static final Code AUX = new Code(
      "AUX",
      "Input: AUX",
      "Switch to 3.5 mm AUX (Green)",
      "Switches the soundbar input to the 3.5 mm analog stereo AUX jack (Green LED). Separate from AUX VA.",
      0x00,
      0xB1);
  private static final Code AUX_VA = new Code(
      "AUX_VA",
      "Input: AUX VA",
      "3.5 mm Voice Assistant input",
      "Switches to the dedicated 3.5 mm AUX VA voice-assistant pass-through jack (avoid if using regular AUX or HDMI eARC).",
      0x00,
      0xB2);
  private static final Code LAST_INPUT = new Code(
      "LAST_INPUT",
      "Last Input",
      "Jump to previous audio input",
      "Toggles the soundbar directly back to the previously active audio input without cycling through unused ports.",
      0x00,
      0xAA);
  private static final Code INPUT_SRCH = new Code(
      "INPUT_SRCH",
      "Input Search",
      "Auto-scan for active signal",
      "Tells the soundbar to scan its inputs sequentially and lock onto the first port receiving an active audio signal.",
      0x00,
      0xEA);
  private static final Code VOL_DN = new Code(
      "VOL_DN",
      "Volume -",
      "Soundbar volume down",
      "Decreases the soundbar master volume by one step via direct IR (independent of TV CEC volume).",
      0x00,
      0x45);
  private static final Code VOL_UP = new Code(
      "VOL_UP",
      "Volume +",
      "Soundbar volume up",
      "Increases the soundbar master volume by one step via direct IR (independent of TV CEC volume).",
      0x00,
      0x41);
  private static final Code MUTE = new Code(
      "MUTE",
      "Mute",
      "Soundbar mute toggle",
      "Toggles soundbar audio mute on or off via direct IR.",
      0x00,
      0x48);
  private static final Code POWER = new Code(
      "POWER",
      "Power Toggle",
      "Soundbar power on/off",
      "Toggles the soundbar between On and Standby via IR without sending a Bluetooth power command to the TV.",
      0x00,
      0x40);
  private static final Code PLAY_PAUSE = new Code(
      "PLAY_PAUSE",
      "Play / Pause / OK",
      "Transport play/pause or confirm",
      "Toggles playback over Bluetooth or USB audio, or acts as OK on models with menu prompts.",
      0x00,
      0x8E);
  private static final Code PREV_TRK = new Code(
      "PREV",
      "Previous Track",
      "Skip back on Bluetooth/USB",
      "Skips to the previous track when playing audio over Bluetooth AVRCP or USB.",
      0x00,
      0x8A);
  private static final Code NEXT_TRK = new Code(
      "NEXT",
      "Next Track",
      "Skip forward on Bluetooth/USB",
      "Skips to the next track when playing audio over Bluetooth AVRCP or USB.",
      0x00,
      0x8B);
  private static final Code BT_PAIR = new Code(
      "BT_PAIR",
      "Bluetooth Pair",
      "Enter Bluetooth pairing mode",
      "Puts the soundbar into Bluetooth discovery/pairing mode (flashing white/blue LEDs) so a new phone or PC can pair.",
      0x00,
      0x6F);
  private static final Code LINK_ENABLE = new Code(
      "LINK_ENABLE",
      "Sub / Rear Link",
      "Pair wireless subwoofer",
      "Initiates wireless 5.8 GHz pairing between the soundbar and its wireless subwoofer (use if the sub link LED blinks).",
      0x00,
      0x87);
  private static final Code SPKR_TEST = new Code(
      "SPKR_TEST",
      "Speaker Test",
      "Sweep test tone per speaker",
      "Plays Vizio's built-in channel check tone/voice sequentially through Left, Center, Right, Surround, and Subwoofer speakers.",
      0x00,
      0xAC);
  private static final Code VZTV_ON = new Code(
      "VZTV_ON",
      "Vizio TV Remote On",
      "Accept Vizio TV volume IR",
      "Allows a standard Vizio TV IR remote to adjust this soundbar's volume and mute directly.",
      0x00,
      0x1E);
  private static final Code VZTV_OFF = new Code(
      "VZTV_OFF",
      "Vizio TV Remote Off",
      "Ignore Vizio TV volume IR",
      "Stops the soundbar from reacting to Vizio TV IR volume/mute codes when using CEC or another remote.",
      0x00,
      0x1F);
  public static final Code ECOPWR_OFF = new Code(
      "ECOPWR_OFF",
      "EcoPower Off",
      "Disable auto-standby on silence",
      "Disables EcoPower auto-standby so the soundbar stays awake instead of powering down after ~15 minutes of silence (prevents clipped audio on wake).",
      0x00,
      0x27);
  private static final Code ECOPWR_ON = new Code(
      "ECOPWR_ON",
      "EcoPower On",
      "Auto-standby after silence",
      "Enables EcoPower auto-standby so the soundbar automatically powers down after ~15 minutes with no incoming audio.",
      0x00,
      0x26);
  private static final Code PWRLED_OFF = new Code(
      "PWRLED_OFF",
      "Power LED Off",
      "Turn off front status LED",
      "Turns off the front-facing power/status LED during normal playback (still lights briefly when volume or settings change).",
      0x00,
      0x21);
  private static final Code PWRLED_ON = new Code(
      "PWRLED_ON",
      "Power LED On",
      "Turn on front status LED",
      "Keeps the front-facing power/status LED illuminated while the soundbar is powered on.",
      0x00,
      0x20);
  public static final Code RST_AUDIO = new Code(
      "RST_AUDIO",
      "Reset Audio",
      "Zero trims & EQ (keeps BT pairs)",
      "Resets all manual channel trims, tone controls, EQ, and audio processing back to factory defaults (confirmed by 3x front LED flashes) while keeping Bluetooth device pairings intact.",
      0x00,
      0x80);
  private static final Code RESET_ALL = new Code(
      "RESET_ALL",
      "Factory Reset All",
      "Wipes audio + Bluetooth pairs",
      "Performs a full soundbar reset: zeros all audio trims/EQ AND clears saved Bluetooth device pairings (use Reset Audio 0x80 instead if you only want to reset sound).",
      0x00,
      0x63);

  // --- Shared sections ---
  private static final Section M512A_EQ_SECTION = new Section("EQ & Sound Processing", Arrays.asList(
      EQ_DIRECT, VRTX_OFF, TRUVOL_OFF, NIGHT_OFF,
      EQ_MOVIE, VRTX_ON, EQ_MUSIC, TRUVOL_ON, EQ_GAME, NIGHT_ON));

  private static final Section SB3651_EQ_SECTION = new Section("EQ & Sound Processing", Arrays.asList(
      EQ_DIRECT, TRUVOL_OFF, NIGHT_OFF, EQ_MOVIE, TRUVOL_ON, NIGHT_ON, EQ_MUSIC));

  private static final Section M512A_TRIMS_SECTION = new Section("Manual EQ & Channel Trims", Arrays.asList(
      BASS_DN, BASS_UP, TREBLE_DN, TREBLE_UP,
      SUB_DN, SUB_UP, CENTER_DN, CENTER_UP,
      DIALOGUE_DN, DIALOGUE_UP, SURRLVL_DN, SURRLVL_UP,
      SURRBAL_DN, SURRBAL_UP, HEIGHTLVL_DN, HEIGHTLVL_UP,
      AV_DELAY_DN, AV_DELAY_UP));

  private static final Section V51_TRIMS_SECTION = new Section("Manual EQ & Channel Trims", Arrays.asList(
      BASS_DN, BASS_UP, TREBLE_DN, TREBLE_UP,
      SUB_DN, SUB_UP, CENTER_DN, CENTER_UP,
      DIALOGUE_DN, DIALOGUE_UP, SURRLVL_DN, SURRLVL_UP,
      SURRBAL_DN, SURRBAL_UP, AV_DELAY_DN, AV_DELAY_UP));

  private static final Section SB3651_TRIMS_SECTION = new Section("Manual EQ & Channel Trims", Arrays.asList(
      BASS_DN, BASS_UP, TREBLE_DN, TREBLE_UP,
      SUB_DN, SUB_UP, CENTER_DN, CENTER_UP,
      SURRLVL_DN, SURRLVL_UP, SURRBAL_DN, SURRBAL_UP,
      AV_DELAY_DN, AV_DELAY_UP));

  // --- Profiles ---
  public static final Profile M512A_H6 = new Profile(
      "m512a_h6",
      "Vizio M512a-H6 / V51x-J6 (5.1.2)",
      "M512a-H6",
      "Soundbar · 5.1.2 Atmos / DTS:X",
      true,
      "Tested on Vizio M512a-H6",
      "5.1.2 Dolby Atmos / DTS:X soundbar (and V51x-J6). Verified live on M512a-H6 via Fire TV remote instant_blast.",
      Arrays.asList(
          new Preset(
              "Kill All Processing (4-step)",
              "Direct EQ + Virtual:X Off + TruVolume Off + Night Off",
              "4 codes",
              "0x8C · 0xA3 · 0x42 · 0x62",
              "Strips all Vizio sound shaping in 4 steps (EQ: Direct, Virtual:X Off, TruVolume Off, Night Mode Off) while keeping existing channel trims and Bluetooth pairings. Instant Blast fires all 4 codes 800 ms apart; Flash Power maps them onto Power, Mute, Vol+, and Vol-.",
              Arrays.asList(EQ_DIRECT, VRTX_OFF, TRUVOL_OFF, NIGHT_OFF),
              0L,
              true,
              "Killed processing (Direct EQ, Virtual:X Off, TruVolume Off, Night Off)."),
          new Preset(
              "Clean Slate + Kill Processing",
              "Reset Audio → Kill Processing → EcoPwr Off → Info",
              "7 codes",
              "0x80 → 0x8C · 0xA3 · 0x42 · 0x62 · 0x27 · 0x1B",
              "Sends Reset Audio (0x80) and waits 2 s for the 3x front LED flash (zeroing all trims while keeping Bluetooth pairings), then fires EQ: Direct, Virtual:X Off, TruVolume Off, Night Mode Off, EcoPower Off, and Info so the bar announces its input and Direct status.",
              Arrays.asList(RST_AUDIO, EQ_DIRECT, VRTX_OFF, TRUVOL_OFF, NIGHT_OFF, ECOPWR_OFF, INFO),
              2000L,
              false,
              "Clean Slate + Kill complete (Reset Audio -> Direct EQ -> Offs -> EcoPwr Off -> Info).")
      ),
      Arrays.asList(
          M512A_EQ_SECTION,
          new Section("Speakers & Topology", Arrays.asList(
              SRND_ON, SRND_OFF, HEIGHT_ON, HEIGHT_OFF, SRND_DUAL, SRND_FRNT)),
          M512A_TRIMS_SECTION,
          new Section("Inputs, Power & Utility", Arrays.asList(
              INFO, HDMI_EARC, HDMI_IN, OPTICAL, BLUETOOTH, USB_IN, AUX, AUX_VA, LAST_INPUT,
              VOL_DN, VOL_UP, MUTE, POWER, PLAY_PAUSE, PREV_TRK, NEXT_TRK,
              BT_PAIR, SPKR_TEST, ECOPWR_OFF, ECOPWR_ON, PWRLED_OFF, PWRLED_ON,
              RST_AUDIO, RESET_ALL))
      ));

  public static final Profile V51_H6 = new Profile(
      "v51_h6",
      "Vizio V51-H6 (5.1 Soundbar)",
      "V51-H6",
      "Soundbar · 5.1",
      false,
      "Unverified on V51-H6 (Flipper-IRDB)",
      "Vizio 5.1 V-Series soundbar (no height channels or HDMI In passthrough). Uses Vizio_V51-H6.ir NEC codes.",
      Arrays.asList(
          new Preset(
              "Kill All Processing (4-step)",
              "Direct EQ + Virtual:X Off + TruVolume Off + Night Off",
              "4 codes",
              "0x8C · 0xA3 · 0x42 · 0x62",
              "Strips V51-H6 sound shaping in 4 steps (EQ: Direct, Virtual:X Off, TruVolume Off, Night Mode Off) while keeping existing trims and Bluetooth pairings.",
              Arrays.asList(EQ_DIRECT, VRTX_OFF, TRUVOL_OFF, NIGHT_OFF),
              0L,
              true,
              "Killed processing (Direct EQ, Virtual:X Off, TruVolume Off, Night Off)."),
          new Preset(
              "Clean Slate + Kill Processing",
              "Reset Audio → Kill Processing → EcoPwr Off → Info",
              "7 codes",
              "0x80 → 0x8C · 0xA3 · 0x42 · 0x62 · 0x27 · 0x1B",
              "Sends Reset Audio (0x80), waits 2 s, then fires EQ: Direct, Virtual:X Off, TruVolume Off, Night Mode Off, EcoPower Off, and Info.",
              Arrays.asList(RST_AUDIO, EQ_DIRECT, VRTX_OFF, TRUVOL_OFF, NIGHT_OFF, ECOPWR_OFF, INFO),
              2000L,
              false,
              "Clean Slate + Kill complete (Reset Audio -> Direct EQ -> Offs -> EcoPwr Off -> Info).")
      ),
      Arrays.asList(
          M512A_EQ_SECTION,
          new Section("Speakers & Topology", Arrays.asList(
              SRND_ON, SRND_OFF, SRND_DUAL, SRND_FRNT)),
          V51_TRIMS_SECTION,
          new Section("Inputs, Power & Utility", Arrays.asList(
              INFO, HDMI_EARC, OPTICAL, BLUETOOTH, USB_IN, AUX, AUX_VA, INPUT_SRCH,
              VOL_DN, VOL_UP, MUTE, POWER, PLAY_PAUSE, PREV_TRK, NEXT_TRK,
              SPKR_TEST, VZTV_ON, VZTV_OFF, ECOPWR_OFF, ECOPWR_ON, PWRLED_OFF, PWRLED_ON,
              RST_AUDIO, RESET_ALL))
      ));

  public static final Profile SB3651_E6 = new Profile(
      "sb3651_e6",
      "Vizio SB3651-E6 / SB4051-C0 / SB4551",
      "SB3651 / SB4051",
      "Soundbar · 5.1 SmartCast / Classic",
      false,
      "Unverified on hardware (Flipper-IRDB)",
      "SmartCast & classic 5.1 Vizio soundbars (SB3651-E6, SB4051-C0, SB4551). Includes Digital Coax input and wireless Sub Link.",
      Arrays.asList(
          new Preset(
              "Kill Processing (3-step)",
              "Direct EQ + TruVolume Off + Night Off",
              "3 codes",
              "0x8C · 0x42 · 0x62",
              "Disables EQ coloring, DTS TruVolume compression, and Night Mode compression on SB3651/SB4051 soundbars while keeping trims and pairings.",
              Arrays.asList(EQ_DIRECT, TRUVOL_OFF, NIGHT_OFF),
              0L,
              true,
              "Killed processing (Direct EQ, TruVolume Off, Night Off)."),
          new Preset(
              "Factory Reset + Kill Processing",
              "Reset All → Direct EQ → TruVol Off → Night Off → EcoPwr Off",
              "5 codes",
              "0x63 → 0x8C · 0x42 · 0x62 · 0x27",
              "Sends Factory Reset (0x63 — clears trims AND Bluetooth pairings), waits 2 s, then sets Direct EQ, TruVolume Off, Night Off, and EcoPower Off.",
              Arrays.asList(RESET_ALL, EQ_DIRECT, TRUVOL_OFF, NIGHT_OFF, ECOPWR_OFF),
              2000L,
              false,
              "Factory Reset + Kill complete.")
      ),
      Arrays.asList(
          SB3651_EQ_SECTION,
          new Section("Speakers & Topology", Arrays.asList(SRND_ON, SRND_OFF)),
          SB3651_TRIMS_SECTION,
          new Section("Inputs, Power & Utility", Arrays.asList(
              HDMI_EARC, HDMI_IN, OPTICAL, COAX_DIG, BLUETOOTH, USB_IN, AUX, AUX_VA,
              VOL_DN, VOL_UP, MUTE, POWER, PLAY_PAUSE, PREV_TRK, NEXT_TRK,
              BT_PAIR, LINK_ENABLE, SPKR_TEST, VZTV_ON, VZTV_OFF, ECOPWR_OFF, ECOPWR_ON,
              RESET_ALL))
      ));

  public static final Profile SB362AN_F6 = new Profile(
      "sb362an_f6",
      "Vizio SB362An-F6 / XRS321-C (2.0 / 2.1 / 3.1)",
      "SB362An / XRS321",
      "Soundbar · 2.0 / 2.1 / 3.1 Compact",
      false,
      "Unverified on hardware (Flipper-IRDB)",
      "Compact Vizio 2.0/2.1/3.1 soundbars that use legacy toggle NEC codes for TruVolume (0x4C), TruSurround/Virtual:X (0x50), Bass (0x02), and Treble (0x03).",
      Collections.emptyList(),
      Arrays.asList(
          new Section("Compact Bar Audio & EQ", Arrays.asList(
              new Code("SB_EQ", "EQ Cycle", "Cycle soundbar EQ preset",
                  "Cycles through the compact bar's built-in EQ modes (Movie / Music / Direct depending on model).", 0x00, 0x66),
              new Code("SB_TVOL", "TruVolume Toggle", "Toggle DTS TruVolume (0x4C)",
                  "Toggles DTS TruVolume loudness leveling on or off on SB362An-F6 / XRS321-C compact bars.", 0x00, 0x4C),
              new Code("SB_TSHD", "TruSurround / Virtual:X", "Toggle spatial processing (0x50)",
                  "Toggles DTS TruSurround HD / Virtual:X spatial widening on compact Vizio soundbars.", 0x00, 0x50),
              new Code("SB_BASS", "Bass Adjust", "Select/step bass level (0x02)",
                  "Selects or steps the bass adjustment mode on legacy Vizio 2.0/2.1/3.1 soundbars.", 0x00, 0x02),
              new Code("SB_TREB", "Treble Adjust", "Select/step treble level (0x03)",
                  "Selects or steps the treble adjustment mode on legacy Vizio 2.0/2.1/3.1 soundbars.", 0x00, 0x03)
          )),
          new Section("Power, Volume & Playback", Arrays.asList(
              POWER,
              new Code("SB_INPUT", "Cycle Input", "Cycle audio inputs (0x44)",
                  "Cycles through available physical and wireless audio inputs on the compact soundbar.", 0x00, 0x44),
              BLUETOOTH, VOL_DN, VOL_UP, MUTE, PLAY_PAUSE, PREV_TRK, NEXT_TRK))
      ));

  public static final Profile VIZIO_TV = new Profile(
      "vizio_tv",
      "Vizio TV (SmartCast / Classic)",
      "Vizio TV",
      "TV · NEC Address 0x04",
      false,
      "Unverified on hardware (Flipper-IRDB)",
      "Standard Vizio TV NEC code set (address 0x04, shared across V405-H19, V705-G1, M70Q6, E-Series, and XRT remotes).",
      Collections.emptyList(),
      Arrays.asList(
          new Section("Power & Inputs", Arrays.asList(
              new Code("TV_PWR", "TV Power", "Toggle Vizio TV power",
                  "Powers the Vizio television on or places it in standby (NEC address 0x04, command 0x08).", 0x04, 0x08),
              new Code("TV_INPUT", "Input Cycle", "Open/cycle TV inputs",
                  "Opens the on-screen Input picker and cycles through connected Vizio TV inputs.", 0x04, 0x2F),
              new Code("TV_HDMI1", "Input: HDMI 1", "Direct jump to HDMI 1",
                  "Switches the Vizio TV directly to HDMI 1 without opening the input menu.", 0x04, 0x81),
              new Code("TV_HDMI2", "Input: HDMI 2", "Direct jump to HDMI 2",
                  "Switches the Vizio TV directly to HDMI 2 without opening the input menu.", 0x04, 0x82),
              new Code("TV_HDMI3", "Input: HDMI 3", "Direct jump to HDMI 3",
                  "Switches the Vizio TV directly to HDMI 3 without opening the input menu.", 0x04, 0x83),
              new Code("TV_COMP", "Input: Component", "Direct jump to Component/AV",
                  "Switches the Vizio TV directly to the Component / Composite analog input.", 0x04, 0x71),
              new Code("TV_USB", "Input: USB", "Direct jump to USB media",
                  "Switches the Vizio TV directly to its USB media player input.", 0x04, 0xF0),
              new Code("TV_CAST", "SmartCast / WatchFree", "Open Vizio Cast screen",
                  "Switches to Vizio's SmartCast / Cast input screen.", 0x04, 0x1C),
              new Code("TV_RESTART", "Restart TV", "Reboot SmartCast TV",
                  "Triggers a soft reboot of Vizio SmartCast TVs (useful if CEC or ARC hangs).", 0x04, 0x25)
          )),
          new Section("Volume, Channels & Picture", Arrays.asList(
              new Code("TV_VOLDN", "TV Volume -", "Decrease TV volume",
                  "Lowers the Vizio TV's speaker/CEC volume by one step.", 0x04, 0x03),
              new Code("TV_VOLUP", "TV Volume +", "Increase TV volume",
                  "Raises the Vizio TV's speaker/CEC volume by one step.", 0x04, 0x02),
              new Code("TV_MUTE", "TV Mute", "Toggle TV mute",
                  "Mutes or unmutes the Vizio TV audio output.", 0x04, 0x09),
              new Code("TV_CHDN", "Channel -", "Previous TV channel",
                  "Steps down one tuner channel or page.", 0x04, 0x01),
              new Code("TV_CHUP", "Channel +", "Next TV channel",
                  "Steps up one tuner channel or page.", 0x04, 0x00),
              new Code("TV_PREV", "Last Channel", "Jump to previous channel",
                  "Returns to the previously tuned television channel.", 0x04, 0x1A),
              new Code("TV_PIC", "Picture Mode", "Cycle picture preset",
                  "Cycles Vizio TV picture modes (Calibrated, Calibrated Dark, Standard, Vivid, Game).", 0x04, 0x67),
              new Code("TV_ASPECT", "Aspect Ratio", "Cycle wide/zoom aspect",
                  "Cycles screen aspect ratio modes (Normal, Wide, Stretch, Zoom).", 0x04, 0x77),
              new Code("TV_CC", "Closed Captions", "Toggle/cycle captions",
                  "Toggles or cycles Closed Captions on Vizio TVs.", 0x04, 0x39)
          )),
          new Section("D-Pad & Menus", Arrays.asList(
              new Code("TV_HOME", "Home", "Open SmartCast Home",
                  "Opens the Vizio SmartCast Home launcher.", 0x04, 0x2D),
              new Code("TV_MENU", "Menu", "Open TV settings menu",
                  "Opens the Vizio TV main picture/audio/system settings menu.", 0x04, 0x4F),
              new Code("TV_OPTS", "Options", "Open context options",
                  "Opens context options in SmartCast or on-screen menus.", 0x04, 0x43),
              new Code("TV_INFO", "Info", "Show resolution & audio info",
                  "Displays the top info banner showing current input, resolution, HDR, and audio format.", 0x04, 0x1B),
              new Code("TV_STATUS", "System Status", "Show TV status banner",
                  "Opens Vizio's status / signal diagnostic overlay.", 0x04, 0x62),
              new Code("TV_UP", "Up", "D-pad Up", "Navigates upward inside Vizio TV menus.", 0x04, 0x45),
              new Code("TV_DN", "Down", "D-pad Down", "Navigates downward inside Vizio TV menus.", 0x04, 0x46),
              new Code("TV_LEFT", "Left", "D-pad Left", "Navigates left inside Vizio TV menus.", 0x04, 0x47),
              new Code("TV_RIGHT", "Right", "D-pad Right", "Navigates right inside Vizio TV menus.", 0x04, 0x48),
              new Code("TV_OK", "OK / Enter", "Confirm menu selection",
                  "Selects or confirms the highlighted item in Vizio TV menus.", 0x04, 0x44),
              new Code("TV_BACK", "Back", "Previous menu screen",
                  "Returns to the previous menu or screen on a Vizio TV.", 0x04, 0x4A),
              new Code("TV_EXIT", "Exit", "Close all TV menus",
                  "Closes any open Vizio TV menu or banner.", 0x04, 0x49)
          )),
          new Section("Number Pad", Arrays.asList(
              new Code("TV_0", "Digit 0", "Number 0", "Sends digit 0 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x10),
              new Code("TV_1", "Digit 1", "Number 1", "Sends digit 1 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x11),
              new Code("TV_2", "Digit 2", "Number 2", "Sends digit 2 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x12),
              new Code("TV_3", "Digit 3", "Number 3", "Sends digit 3 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x13),
              new Code("TV_4", "Digit 4", "Number 4", "Sends digit 4 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x14),
              new Code("TV_5", "Digit 5", "Number 5", "Sends digit 5 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x15),
              new Code("TV_6", "Digit 6", "Number 6", "Sends digit 6 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x16),
              new Code("TV_7", "Digit 7", "Number 7", "Sends digit 7 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x17),
              new Code("TV_8", "Digit 8", "Number 8", "Sends digit 8 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x18),
              new Code("TV_9", "Digit 9", "Number 9", "Sends digit 9 for channel entry or PIN codes on Vizio TVs.", 0x04, 0x19),
              new Code("TV_DASH", "Dash (-)", "Digital sub-channel separator",
                  "Enters the '-' separator for ATSC over-the-air sub-channels (e.g., 12-1).", 0x04, 0xFF)
          ))
      ));

  public static final Profile VIZIO_BLURAY = new Profile(
      "vizio_bluray",
      "Vizio Blu-Ray (VBR220 / VBR333)",
      "Vizio Blu-Ray",
      "Blu-Ray Player · NEC Address 0x00",
      false,
      "Unverified on hardware (Flipper-IRDB)",
      "Vizio VBR220 / VBR333 Blu-Ray & DVD player NEC codes (address 0x00).",
      Collections.emptyList(),
      Arrays.asList(
          new Section("Power, Disc & Streams", Arrays.asList(
              new Code("BD_PWR", "Power", "Toggle Blu-Ray power",
                  "Powers the Vizio Blu-Ray player on or places it in standby.", 0x00, 0x08),
              new Code("BD_EJECT", "Eject", "Open/close disc tray",
                  "Opens or closes the optical disc tray on the Blu-Ray player.", 0x00, 0x3D),
              new Code("BD_MENU", "Disc Menu", "Open disc top menu",
                  "Opens the Blu-Ray or DVD disc's main menu.", 0x00, 0x4E),
              new Code("BD_POPUP", "Pop-Up / Title Menu", "Open overlay pop-up menu",
                  "Opens the in-movie Blu-Ray pop-up menu or DVD title menu.", 0x00, 0x56),
              new Code("BD_AUDIO", "Audio Track", "Cycle disc audio streams",
                  "Cycles available audio tracks/languages on the currently playing disc.", 0x00, 0x0B),
              new Code("BD_SUB", "Subtitles", "Cycle disc subtitles",
                  "Cycles or turns off subtitle tracks on the currently playing disc.", 0x00, 0x5C),
              INFO,
              new Code("BD_CANCEL", "Cancel / Clear", "Cancel entry or dismiss",
                  "Cancels numeric input or dismisses an on-screen Blu-Ray dialog.", 0x00, 0x2B)
          )),
          new Section("Playback & Navigation", Arrays.asList(
              new Code("BD_PLAY", "Play / Pause", "Play or pause disc",
                  "Starts or pauses Blu-Ray/DVD playback.", 0x00, 0x33),
              new Code("BD_STOP", "Stop", "Stop disc playback",
                  "Stops playback cleanly and returns to the player idle screen.", 0x00, 0x30),
              new Code("BD_REW", "Rewind", "Fast reverse scan",
                  "Scans backward through the current title (press repeatedly to step speed).", 0x00, 0x35),
              new Code("BD_FF", "Fast Forward", "Fast forward scan",
                  "Scans forward through the current title (press repeatedly to step speed).", 0x00, 0x36),
              new Code("BD_UP", "Up", "D-pad Up", "Navigates up in player or disc menus.", 0x00, 0x59),
              new Code("BD_DN", "Down", "D-pad Down", "Navigates down in player or disc menus.", 0x00, 0x46),
              new Code("BD_LEFT", "Left", "D-pad Left", "Navigates left in player or disc menus.", 0x00, 0x47),
              new Code("BD_RIGHT", "Right", "D-pad Right", "Navigates right in player or disc menus.", 0x00, 0x5B),
              new Code("BD_OK", "OK / Enter", "Confirm menu item",
                  "Confirms the selected disc or player menu option.", 0x00, 0x4F),
              new Code("BD_PREV", "Return / Back", "Go back in disc menu",
                  "Returns to the previous player menu screen.", 0x00, 0x4A)
          )),
          new Section("Number Pad", Arrays.asList(
              new Code("BD_0", "Digit 0", "Number 0", "Sends digit 0 for chapter/title selection.", 0x00, 0x10),
              new Code("BD_1", "Digit 1", "Number 1", "Sends digit 1 for chapter/title selection.", 0x00, 0x11),
              new Code("BD_2", "Digit 2", "Number 2", "Sends digit 2 for chapter/title selection.", 0x00, 0x12),
              new Code("BD_3", "Digit 3", "Number 3", "Sends digit 3 for chapter/title selection.", 0x00, 0x13),
              new Code("BD_4", "Digit 4", "Number 4", "Sends digit 4 for chapter/title selection.", 0x00, 0x14),
              new Code("BD_5", "Digit 5", "Number 5", "Sends digit 5 for chapter/title selection.", 0x00, 0x15),
              new Code("BD_6", "Digit 6", "Number 6", "Sends digit 6 for chapter/title selection.", 0x00, 0x16),
              new Code("BD_7", "Digit 7", "Number 7", "Sends digit 7 for chapter/title selection.", 0x00, 0x17),
              new Code("BD_8", "Digit 8", "Number 8", "Sends digit 8 for chapter/title selection.", 0x00, 0x18),
              new Code("BD_9", "Digit 9", "Number 9", "Sends digit 9 for chapter/title selection.", 0x00, 0x19)
          ))
      ));

  public static final List<Profile> PROFILES = Collections.unmodifiableList(Arrays.asList(
      M512A_H6,
      V51_H6,
      SB3651_E6,
      SB362AN_F6,
      VIZIO_TV,
      VIZIO_BLURAY));

  public static final Profile DEFAULT_PROFILE = M512A_H6;
  public static final List<Section> SECTIONS = M512A_H6.sections;

  public static Profile findProfile(String id) {
    if (id == null) return null;
    for (Profile p : PROFILES) {
      if (p.id.equals(id)) return p;
    }
    return null;
  }

  /** Returns all profiles matching every whitespace-separated token in query (case-insensitive). */
  public static List<Profile> filterProfiles(String query) {
    if (query == null || query.trim().isEmpty()) {
      return PROFILES;
    }
    String[] tokens = query.trim().toLowerCase(Locale.US).split("\\s+");
    List<Profile> matches = new ArrayList<>();
    for (Profile p : PROFILES) {
      String haystack = (p.name + " " + p.shortName + " " + p.id + " " + p.category + " "
          + p.testedStatus + " " + p.summary).toLowerCase(Locale.US);
      boolean allMatch = true;
      for (String token : tokens) {
        if (!haystack.contains(token)) {
          allMatch = false;
          break;
        }
      }
      if (allMatch) {
        matches.add(p);
      }
    }
    return Collections.unmodifiableList(matches);
  }

  private VizioCodes() {}
}
