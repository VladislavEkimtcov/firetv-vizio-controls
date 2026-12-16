package io.github.vladislavekimtcov.vizioir;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Vizio M512a-H6 / V51-H6 / V51x-J6 38 kHz NEC command catalog (address 0x00). */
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

  public static final Code EQ_DIRECT = new Code(
      "EQ_DIRECT",
      "EQ: Direct",
      "Flat curve, zero stereo upmixing",
      "Sets the soundbar EQ preset to Direct for a flat frequency response with zero artificial stereo upmixing. Each incoming PCM or bitstream channel plays 1:1 on its intended speaker; best for music and uncolored 5.1/Atmos.",
      0x00,
      0x8C);
  public static final Code VRTX_OFF = new Code(
      "VRTX_OFF",
      "Virtual:X Off",
      "Disable DTS spatial virtualization",
      "Turns off DTS Virtual:X psychoacoustic processing so the bar stops synthesizing fake overhead height or surround width from stereo or 5.1 mixes.",
      0x00,
      0xA3);
  public static final Code TRUVOL_OFF = new Code(
      "TRUVOL_OFF",
      "TruVolume Off",
      "Disable loudness compression",
      "Turns off DTS TruVolume automatic loudness leveling so quiet dialogue is not boosted and loud peaks are not squashed, preserving full source dynamics.",
      0x00,
      0x42);
  public static final Code NIGHT_OFF = new Code(
      "NIGHT_OFF",
      "Night Mode Off",
      "Disable night dynamic compression",
      "Disables Night Mode dynamic range compression and restores normal subwoofer and bass output for full-range playback.",
      0x00,
      0x62);
  public static final Code RST_AUDIO = new Code(
      "RST_AUDIO",
      "Reset Audio",
      "Zero trims & EQ (keeps BT pairs)",
      "Resets all manual channel trims, tone controls, EQ, and audio processing back to factory defaults (confirmed by 3x front LED flashes) while keeping Bluetooth device pairings intact.",
      0x00,
      0x80);
  public static final Code ECOPWR_OFF = new Code(
      "ECOPWR_OFF",
      "EcoPower Off",
      "Disable auto-standby on silence",
      "Disables EcoPower auto-standby so the soundbar stays awake instead of powering down after ~15 minutes of silence (prevents clipped audio on wake).",
      0x00,
      0x27);
  public static final Code INFO = new Code(
      "INFO",
      "Info (Speak Status)",
      "Announce input + audio format",
      "Prompts the soundbar to speak aloud its currently active input (e.g., HDMI eARC or HDMI In) and detected audio format / EQ mode.",
      0x00,
      0x1B);

  public static final List<Section> SECTIONS = Collections.unmodifiableList(Arrays.asList(
      new Section("EQ & Sound Processing", Arrays.asList(
          EQ_DIRECT,
          VRTX_OFF,
          TRUVOL_OFF,
          NIGHT_OFF,
          new Code(
              "EQ_MOVIE",
              "EQ: Movie",
              "Cinema curve + upmix",
              "Selects the Movie EQ preset: applies a cinema-tuned frequency curve (emphasized bass and dialogue) and upmixes stereo sources across center, surround, and height speakers.",
              0x00,
              0x67),
          new Code(
              "VRTX_ON",
              "Virtual:X On",
              "Enable DTS Virtual:X",
              "Enables DTS Virtual:X spatial processing to simulate overhead height and a wider wraparound soundstage on stereo or standard 5.1 sources.",
              0x00,
              0x85),
          new Code(
              "EQ_MUSIC",
              "EQ: Music",
              "Music curve + upmix",
              "Selects the Music EQ preset: shapes bass/treble for music listening and blends stereo channels into the rear speakers unless Direct is chosen.",
              0x00,
              0x66),
          new Code(
              "TRUVOL_ON",
              "TruVolume On",
              "Enable loudness leveling",
              "Enables DTS TruVolume automatic loudness leveling to keep quiet speech and loud commercials or action scenes at a steady volume.",
              0x00,
              0x28),
          new Code(
              "EQ_GAME",
              "EQ: Game",
              "Game EQ mode",
              "Selects the Game EQ preset: emphasizes midrange positional cues and impact effects for console or PC gaming.",
              0x00,
              0xE1),
          new Code(
              "NIGHT_ON",
              "Night Mode On",
              "Enable night compression",
              "Enables Night Mode: compresses sudden volume spikes and attenuates deep subwoofer bass so explosions do not travel through walls late at night.",
              0x00,
              0x61)
      )),
      new Section("Speakers & Topology", Arrays.asList(
          new Code(
              "SRND_ON",
              "Surround On",
              "Keep rears active (5.1/Atmos)",
              "Keeps the wired rear satellite speakers active for discrete 5.1/5.1.2 surround playback (or surround upmixing when an upmixing EQ preset is enabled).",
              0x00,
              0x23),
          new Code(
              "SRND_OFF",
              "Surround Off",
              "Front bar + sub only (no rears)",
              "Disables the rear surround channels so playback uses only the front soundbar (L/C/R) and wireless subwoofer. Use when no rear satellites are connected.",
              0x00,
              0x24),
          new Code(
              "HEIGHT_ON",
              "Height On",
              "Enable up-firing Atmos drivers",
              "Enables the soundbar's physical upward-firing height drivers for Dolby Atmos, DTS:X, or Virtual:X overhead channels.",
              0x00,
              0xF9),
          new Code(
              "HEIGHT_OFF",
              "Height Off",
              "Disable up-firing drivers",
              "Turns off the upward-firing height drivers, restricting playback strictly to the horizontal ear-level channels.",
              0x00,
              0xFA),
          new Code(
              "SRND_DUAL",
              "Surround Dual",
              "Mono L+R mirror to rears",
              "Mirrors the front Left and Right stereo mix onto the rear satellite speakers so stereo music fills the entire room evenly.",
              0x00,
              0x9B),
          new Code(
              "SRND_FRNT",
              "Surround Front",
              "Rears placed in front of room",
              "Optimizes surround mixing and timing for rooms where the satellite speakers are placed up front beside the TV instead of behind the couch.",
              0x00,
              0xE2)
      )),
      new Section("Manual EQ & Channel Trims", Arrays.asList(
          new Code(
              "BASS_DN",
              "Bass -",
              "Decrease bass trim",
              "Steps the global low-frequency bass tone trim down by one notch (shown on the front LED bar), reducing warmth and mid-bass punch.",
              0x00,
              0x6A),
          new Code(
              "BASS_UP",
              "Bass +",
              "Increase bass trim",
              "Steps the global low-frequency bass tone trim up by one notch (shown on the front LED bar), adding low-end warmth and weight.",
              0x00,
              0x6B),
          new Code(
              "TREBLE_DN",
              "Treble -",
              "Decrease treble trim",
              "Steps the high-frequency treble tone trim down by one notch, softening brightness, sibilance, and sharp high-frequency transients.",
              0x00,
              0x68),
          new Code(
              "TREBLE_UP",
              "Treble +",
              "Increase treble trim",
              "Steps the high-frequency treble tone trim up by one notch, adding crispness, air, and upper-harmonic detail.",
              0x00,
              0x69),
          new Code(
              "SUB_DN",
              "Subwoofer -",
              "Decrease sub level",
              "Lowers the wireless subwoofer channel gain by one step relative to the soundbar, dialing back deep sub-bass and LFE rumble.",
              0x00,
              0x51),
          new Code(
              "SUB_UP",
              "Subwoofer +",
              "Increase sub level",
              "Raises the wireless subwoofer channel gain by one step relative to the soundbar, increasing deep sub-bass and LFE impact.",
              0x00,
              0x4D),
          new Code(
              "CENTER_DN",
              "Center -",
              "Decrease center channel",
              "Lowers the dedicated center speaker gain by one step relative to Left/Right, reducing vocal prominence in 5.1/Atmos mixes.",
              0x00,
              0x6E),
          new Code(
              "CENTER_UP",
              "Center +",
              "Increase center channel",
              "Raises the dedicated center speaker gain by one step relative to Left/Right, making spoken dialogue clearer in 5.1/Atmos mixes.",
              0x00,
              0x70),
          new Code(
              "DIALOGUE_DN",
              "Dialogue -",
              "Decrease dialogue boost",
              "Steps the vocal-frequency dialogue clarity boost down by one notch toward a neutral, unboosted midrange.",
              0x00,
              0xE0),
          new Code(
              "DIALOGUE_UP",
              "Dialogue +",
              "Increase dialogue boost",
              "Steps the vocal-frequency dialogue clarity boost up by one notch so voices cut through background music and sound effects.",
              0x00,
              0xDF),
          new Code(
              "SURRLVL_DN",
              "Surround Lvl -",
              "Decrease rear satellite level",
              "Lowers the rear satellite speaker volume trim by one step relative to the front bar.",
              0x00,
              0x6C),
          new Code(
              "SURRLVL_UP",
              "Surround Lvl +",
              "Increase rear satellite level",
              "Raises the rear satellite speaker volume trim by one step relative to the front bar (helpful if the couch sits closer to the front).",
              0x00,
              0x6D),
          new Code(
              "HEIGHTLVL_DN",
              "Height Lvl -",
              "Decrease height level",
              "Lowers the upward-firing height driver gain by one step relative to ear-level speakers.",
              0x00,
              0xA0),
          new Code(
              "HEIGHTLVL_UP",
              "Height Lvl +",
              "Increase height level",
              "Raises the upward-firing height driver gain by one step to accentuate overhead Atmos and DTS:X effects.",
              0x00,
              0xB0),
          new Code(
              "AV_DELAY_DN",
              "AV Delay -",
              "Decrease lip-sync delay",
              "Reduces audio lip-sync delay by one step (plays audio earlier) when sound trails behind on-screen lip movement.",
              0x00,
              0x71),
          new Code(
              "AV_DELAY_UP",
              "AV Delay +",
              "Increase lip-sync delay",
              "Increases audio lip-sync delay by one step (holds audio later) when sound arrives slightly ahead of the picture.",
              0x00,
              0xD6)
      )),
      new Section("Inputs, Power & Utility", Arrays.asList(
          INFO,
          new Code(
              "HDMI_EARC",
              "Input: HDMI eARC",
              "Switch to eARC/ARC (Magenta)",
              "Switches the soundbar input to HDMI eARC/ARC (Magenta LED) to play audio returned from the TV over HDMI 1.",
              0x00,
              0x9A),
          new Code(
              "HDMI_IN",
              "Input: HDMI In",
              "Switch to bar HDMI In (Yellow)",
              "Switches the soundbar input to its direct HDMI In port (Yellow LED) for a PC or player wired straight into the bar for uncompressed 5.1/Atmos.",
              0x00,
              0xAB),
          new Code(
              "OPTICAL",
              "Input: Optical",
              "Switch to Optical (Red)",
              "Switches the soundbar input to the Optical TOSLINK port (Red LED) for 2.0 PCM or compressed Dolby/DTS optical audio.",
              0x00,
              0xC8),
          new Code(
              "BLUETOOTH",
              "Input: Bluetooth",
              "Switch to Bluetooth (Blue)",
              "Switches the soundbar input to Bluetooth wireless audio (Blue LED) to play audio streamed from a paired phone or computer.",
              0x00,
              0x22),
          new Code(
              "AUX",
              "Input: AUX",
              "Switch to 3.5 mm AUX (Green)",
              "Switches the soundbar input to the 3.5 mm analog stereo AUX jack (Green LED). Separate from the AUX VA voice-assistant input.",
              0x00,
              0xB1),
          new Code(
              "VOL_DN",
              "Volume -",
              "Soundbar volume down",
              "Decreases the soundbar master volume by one step via direct IR (independent of TV CEC volume).",
              0x00,
              0x45),
          new Code(
              "VOL_UP",
              "Volume +",
              "Soundbar volume up",
              "Increases the soundbar master volume by one step via direct IR (independent of TV CEC volume).",
              0x00,
              0x41),
          new Code(
              "MUTE",
              "Mute",
              "Soundbar mute toggle",
              "Toggles soundbar audio mute on or off via direct IR.",
              0x00,
              0x48),
          new Code(
              "POWER",
              "Power Toggle",
              "Soundbar power on/off",
              "Toggles the soundbar between On and Standby via IR without sending a Bluetooth power command to the TV.",
              0x00,
              0x40),
          ECOPWR_OFF,
          new Code(
              "ECOPWR_ON",
              "EcoPower On",
              "Auto-standby after silence",
              "Enables EcoPower auto-standby so the soundbar automatically powers down after ~15 minutes with no incoming audio.",
              0x00,
              0x26),
          new Code(
              "PWRLED_OFF",
              "Power LED Off",
              "Turn off front status LED",
              "Turns off the front-facing power/status LED during normal playback (still lights briefly when volume or settings change).",
              0x00,
              0x21),
          new Code(
              "PWRLED_ON",
              "Power LED On",
              "Turn on front status LED",
              "Keeps the front-facing power/status LED illuminated while the soundbar is powered on.",
              0x00,
              0x20),
          RST_AUDIO
      ))
  ));

  private VizioCodes() {}
}
