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
    public final int addr;
    public final int cmd;

    public Code(String id, String label, String detail, int addr, int cmd) {
      this.id = id;
      this.label = label;
      this.detail = detail;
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

  public static final Code EQ_DIRECT =
      new Code("EQ_DIRECT", "EQ: Direct", "Flat curve, zero stereo upmixing", 0x00, 0x8C);
  public static final Code VRTX_OFF =
      new Code("VRTX_OFF", "Virtual:X Off", "Disable DTS spatial virtualization", 0x00, 0xA3);
  public static final Code TRUVOL_OFF =
      new Code("TRUVOL_OFF", "TruVolume Off", "Disable loudness compression", 0x00, 0x42);
  public static final Code NIGHT_OFF =
      new Code("NIGHT_OFF", "Night Mode Off", "Disable night dynamic compression", 0x00, 0x62);
  public static final Code RST_AUDIO =
      new Code("RST_AUDIO", "Reset Audio", "Zero trims & EQ (keeps BT pairs)", 0x00, 0x80);
  public static final Code ECOPWR_OFF =
      new Code("ECOPWR_OFF", "EcoPower Off", "Disable auto-standby on silence", 0x00, 0x27);
  public static final Code INFO =
      new Code("INFO", "Info (Speak Status)", "Announce input + audio format", 0x00, 0x1B);

  public static final List<Section> SECTIONS = Collections.unmodifiableList(Arrays.asList(
      new Section("EQ & Sound Processing", Arrays.asList(
          EQ_DIRECT,
          VRTX_OFF,
          TRUVOL_OFF,
          NIGHT_OFF,
          new Code("EQ_MOVIE", "EQ: Movie", "Cinema curve + upmix", 0x00, 0x67),
          new Code("VRTX_ON", "Virtual:X On", "Enable DTS Virtual:X", 0x00, 0x85),
          new Code("EQ_MUSIC", "EQ: Music", "Music curve + upmix", 0x00, 0x66),
          new Code("TRUVOL_ON", "TruVolume On", "Enable loudness leveling", 0x00, 0x28),
          new Code("EQ_GAME", "EQ: Game", "Game EQ mode", 0x00, 0xE1),
          new Code("NIGHT_ON", "Night Mode On", "Enable night compression", 0x00, 0x61)
      )),
      new Section("Speakers & Topology", Arrays.asList(
          new Code("SRND_ON", "Surround On", "Keep rears active (5.1/Atmos)", 0x00, 0x23),
          new Code("SRND_OFF", "Surround Off", "Front bar + sub only (no rears)", 0x00, 0x24),
          new Code("HEIGHT_ON", "Height On", "Enable up-firing Atmos drivers", 0x00, 0xF9),
          new Code("HEIGHT_OFF", "Height Off", "Disable up-firing drivers", 0x00, 0xFA),
          new Code("SRND_DUAL", "Surround Dual", "Mono L+R mirror to rears", 0x00, 0x9B),
          new Code("SRND_FRNT", "Surround Front", "Rears placed in front of room", 0x00, 0xE2)
      )),
      new Section("Manual EQ & Channel Trims", Arrays.asList(
          new Code("BASS_DN", "Bass -", "Decrease bass trim", 0x00, 0x6A),
          new Code("BASS_UP", "Bass +", "Increase bass trim", 0x00, 0x6B),
          new Code("TREBLE_DN", "Treble -", "Decrease treble trim", 0x00, 0x68),
          new Code("TREBLE_UP", "Treble +", "Increase treble trim", 0x00, 0x69),
          new Code("SUB_DN", "Subwoofer -", "Decrease sub level", 0x00, 0x51),
          new Code("SUB_UP", "Subwoofer +", "Increase sub level", 0x00, 0x4D),
          new Code("CENTER_DN", "Center -", "Decrease center channel", 0x00, 0x6E),
          new Code("CENTER_UP", "Center +", "Increase center channel", 0x00, 0x70),
          new Code("DIALOGUE_DN", "Dialogue -", "Decrease dialogue boost", 0x00, 0xE0),
          new Code("DIALOGUE_UP", "Dialogue +", "Increase dialogue boost", 0x00, 0xDF),
          new Code("SURRLVL_DN", "Surround Lvl -", "Decrease rear satellite level", 0x00, 0x6C),
          new Code("SURRLVL_UP", "Surround Lvl +", "Increase rear satellite level", 0x00, 0x6D),
          new Code("HEIGHTLVL_DN", "Height Lvl -", "Decrease height level", 0x00, 0xA0),
          new Code("HEIGHTLVL_UP", "Height Lvl +", "Increase height level", 0x00, 0xB0),
          new Code("AV_DELAY_DN", "AV Delay -", "Decrease lip-sync delay", 0x00, 0x71),
          new Code("AV_DELAY_UP", "AV Delay +", "Increase lip-sync delay", 0x00, 0xD6)
      )),
      new Section("Inputs, Power & Utility", Arrays.asList(
          INFO,
          new Code("HDMI_EARC", "Input: HDMI eARC", "Switch to eARC/ARC (Magenta)", 0x00, 0x9A),
          new Code("HDMI_IN", "Input: HDMI In", "Switch to bar HDMI In (Yellow)", 0x00, 0xAB),
          new Code("OPTICAL", "Input: Optical", "Switch to Optical (Red)", 0x00, 0xC8),
          new Code("BLUETOOTH", "Input: Bluetooth", "Switch to Bluetooth (Blue)", 0x00, 0x22),
          new Code("AUX", "Input: AUX", "Switch to 3.5 mm AUX (Green)", 0x00, 0xB1),
          new Code("VOL_DN", "Volume -", "Soundbar volume down", 0x00, 0x45),
          new Code("VOL_UP", "Volume +", "Soundbar volume up", 0x00, 0x41),
          new Code("MUTE", "Mute", "Soundbar mute toggle", 0x00, 0x48),
          new Code("POWER", "Power Toggle", "Soundbar power on/off", 0x00, 0x40),
          ECOPWR_OFF,
          new Code("ECOPWR_ON", "EcoPower On", "Auto-standby after silence", 0x00, 0x26),
          new Code("PWRLED_OFF", "Power LED Off", "Turn off front status LED", 0x00, 0x21),
          new Code("PWRLED_ON", "Power LED On", "Turn on front status LED", 0x00, 0x20),
          RST_AUDIO
      ))
  ));

  private VizioCodes() {}
}
