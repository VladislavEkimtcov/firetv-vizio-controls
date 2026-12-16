package io.github.vladislavekimtcov.vizioir;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Vizio NEC IR catalog, grouped into device families that share one command set.
 *
 * <p>Vizio has used one NEC command map for its sound bars (address 0x00) since about 2015 and one
 * for its TVs (address 0x04) since the VX era, so a family lists every model we know shares the
 * codes. Codes come from Lucaslhm/Flipper-IRDB (CC0); tests/irdb holds the source captures and
 * NecIrTest checks every code here against them. Tested on real hardware: the 2020+ 5.1 family (a
 * Vizio M512a-H6) and the compact family (an SB3821-D6). No Android dependencies, so the host tests can load it.
 */
public final class Catalog {
  private Catalog() {}

  public enum Kind {
    SOUNDBAR("Sound bar"),
    TV("TV"),
    BLURAY("Blu-ray player");

    public final String label;

    Kind(String label) {
      this.label = label;
    }
  }

  public enum Icon { QUICK, SOUND, SPEAKERS, LEVELS, INPUTS, POWER, SYSTEM, MENUS, CHANNELS, APPS, PLAYBACK, NUMBERS }

  /** Fire TV remote keys that remote pass-through forwards. */
  public enum Key { UP, DOWN, LEFT, RIGHT, OK, BACK, PLAY_PAUSE, REWIND, FAST_FORWARD }

  public static final class Code {
    public final int addr;
    public final int cmd;
    public final String label;
    public final String caption;
    public final String explanation;
    /** ARGB colour of the bar's input LED for this code, or 0. */
    public final int led;
    public final String ledName;
    /** True when the device resets its audio settings on this code. */
    public final boolean resets;

    Code(int addr, int cmd, String label, String caption, String explanation,
        int led, String ledName, boolean resets) {
      this.addr = addr;
      this.cmd = cmd;
      this.label = label;
      this.caption = caption;
      this.explanation = explanation;
      this.led = led;
      this.ledName = ledName;
      this.resets = resets;
    }

    Code withLed(int color, String name) {
      return new Code(addr, cmd, label, caption, explanation, color, name, resets);
    }

    Code resetting() {
      return new Code(addr, cmd, label, caption, explanation, led, ledName, true);
    }

    public String hex() {
      return String.format(Locale.US, "0x%02X · 0x%02X", addr, cmd);
    }

    public int pair() {
      return ((addr & 0xFF) << 8) | (cmd & 0xFF);
    }
  }

  public abstract static class Control {
    public final String id;
    public final String title;
    public final String caption;
    public final String explanation;

    Control(String id, String title, String caption, String explanation) {
      this.id = id;
      this.title = title;
      this.caption = caption;
      this.explanation = explanation;
    }
  }

  /** One code on one tile. */
  public static final class Action extends Control {
    public final Code code;
    public final boolean confirm;

    Action(Code code, boolean confirm) {
      super(String.format(Locale.US, "a%02x%02x", code.addr, code.cmd),
          code.label, code.caption, code.explanation);
      this.code = code;
      this.confirm = confirm;
    }
  }

  public static final class Option {
    public final String label;
    public final Code code;

    Option(String label, Code code) {
      this.label = label;
      this.code = code;
    }
  }

  /** A setting with discrete codes per value (Virtual:X On / Off). The app shows the last value sent. */
  public static final class Choice extends Control {
    public final List<Option> options;

    Choice(String id, String title, String caption, String explanation, Option... options) {
      super(id, title, caption, explanation);
      this.options = Collections.unmodifiableList(Arrays.asList(options));
    }
  }

  /** A level with step-down and step-up codes. tally: the app counts the steps it sent. */
  public static final class Stepper extends Control {
    public final Code down;
    public final Code up;
    public final boolean tally;

    Stepper(String id, String title, String caption, String explanation, Code down, Code up, boolean tally) {
      super(id, title, caption, explanation);
      this.down = down;
      this.up = up;
      this.tally = tally;
    }
  }

  public static final class Step {
    public final Code code;
    public final String label;
    public final long pauseAfterMs;

    Step(Code code, String label, long pauseAfterMs) {
      this.code = code;
      this.label = label;
      this.pauseAfterMs = pauseAfterMs;
    }
  }

  /** Several codes in a row. */
  public static final class Preset extends Control {
    public final List<Step> steps;

    Preset(String id, String title, String caption, String explanation, Step... steps) {
      super(id, title, caption, explanation);
      this.steps = Collections.unmodifiableList(Arrays.asList(steps));
    }

    /** Fits the four buttons the Power-button fallback can program. */
    public boolean flashable() {
      return steps.size() <= 4;
    }

    public long durationMs() {
      long t = 0;
      for (int i = 0; i < steps.size() - 1; i++) t += steps.get(i).pauseAfterMs;
      return t;
    }
  }

  public static final class Keypad extends Control {
    /** Row-major, three per row; null leaves a gap. */
    public final List<Code> keys;

    Keypad(String id, String title, Code... keys) {
      super(id, title, "", "");
      this.keys = Collections.unmodifiableList(Arrays.asList(keys));
    }
  }

  /** The card that starts remote pass-through (the profile's keys map). */
  public static final class PassThrough extends Control {
    PassThrough(String title, String caption, String explanation) {
      super("pass", title, caption, explanation);
    }
  }

  public static final class Note extends Control {
    Note(String text) {
      super("note", "", text, "");
    }
  }

  public static final class Category {
    public final String id;
    public final String title;
    public final String subtitle;
    public final Icon icon;
    public final List<Control> controls;

    Category(String id, String title, String subtitle, Icon icon, Control... controls) {
      this.id = id;
      this.title = title;
      this.subtitle = subtitle;
      this.icon = icon;
      this.controls = Collections.unmodifiableList(Arrays.asList(controls));
    }
  }

  public static final class Profile {
    public final String id;
    public final Kind kind;
    public final String name;
    public final String shortName;
    /** The model it was tested on, or null while unconfirmed. */
    public final String testedOn;
    public final String summary;
    public final String source;
    public final List<String> models;
    public final String keywords;
    public final int address;
    public final List<Category> categories;
    public final Map<Key, Code> keys;
    private final String hay;
    private final String compactHay;

    Profile(String id, Kind kind, String name, String shortName, String testedOn, String summary,
        String source, List<String> models, String keywords, int address,
        List<Category> categories, Map<Key, Code> keys) {
      this.id = id;
      this.kind = kind;
      this.name = name;
      this.shortName = shortName;
      this.testedOn = testedOn;
      this.summary = summary;
      this.source = source;
      this.models = Collections.unmodifiableList(models);
      this.keywords = keywords;
      this.address = address;
      this.categories = Collections.unmodifiableList(categories);
      this.keys = Collections.unmodifiableMap(keys);
      StringBuilder sb = new StringBuilder();
      sb.append(name).append(' ').append(shortName).append(' ').append(kind.label).append(' ')
          .append(summary).append(' ').append(keywords).append(' ')
          .append(String.format(Locale.US, "0x%02x", address));
      for (String m : models) sb.append(' ').append(m);
      this.hay = sb.toString().toLowerCase(Locale.US);
      this.compactHay = compact(hay);
    }

    public boolean tested() {
      return testedOn != null;
    }

    /** Every code on this profile's controls, once each, in screen order. */
    public List<Code> codes() {
      Map<Integer, Code> out = new LinkedHashMap<>();
      for (Category c : categories) {
        for (Code code : codesOf(c)) {
          if (!out.containsKey(code.pair())) out.put(code.pair(), code);
        }
      }
      return new ArrayList<>(out.values());
    }

    /** Codes on a category's own controls (presets and pass-through only reuse them). */
    public static List<Code> codesOf(Category c) {
      List<Code> out = new ArrayList<>();
      for (Control ctl : c.controls) {
        if (ctl instanceof Action) {
          out.add(((Action) ctl).code);
        } else if (ctl instanceof Choice) {
          for (Option o : ((Choice) ctl).options) out.add(o.code);
        } else if (ctl instanceof Stepper) {
          out.add(((Stepper) ctl).down);
          out.add(((Stepper) ctl).up);
        } else if (ctl instanceof Keypad) {
          for (Code k : ((Keypad) ctl).keys) {
            if (k != null) out.add(k);
          }
        }
      }
      return out;
    }

    /** The Choice that holds this code, or null. */
    public Choice choiceFor(Code code) {
      for (Category c : categories) {
        for (Control ctl : c.controls) {
          if (!(ctl instanceof Choice)) continue;
          for (Option o : ((Choice) ctl).options) {
            if (o.code.pair() == code.pair()) return (Choice) ctl;
          }
        }
      }
      return null;
    }

    public boolean matches(String query) {
      if (query == null) return true;
      String q = query.trim().toLowerCase(Locale.US);
      if (q.isEmpty()) return true;
      for (String token : q.split("\\s+")) {
        String ct = compact(token);
        if (hay.contains(token)) continue;
        if (!ct.isEmpty() && compactHay.contains(ct)) continue;
        return false;
      }
      return true;
    }

    /** The model number the query names (for "your model" labels), or null. */
    public String matchedModel(String query) {
      if (query == null) return null;
      String whole = compact(query);
      if (whole.length() >= 3) {
        for (String m : models) {
          if (compact(m).contains(whole)) return m;
        }
      }
      String best = null;
      int bestLen = 0;
      for (String token : query.trim().split("\\s+")) {
        String ct = compact(token);
        if (ct.length() < 3 || ct.length() <= bestLen) continue;
        for (String m : models) {
          if (compact(m).contains(ct)) {
            best = m;
            bestLen = ct.length();
            break;
          }
        }
      }
      return best;
    }
  }

  static String compact(String s) {
    StringBuilder sb = new StringBuilder(s.length());
    for (int i = 0; i < s.length(); i++) {
      char ch = Character.toLowerCase(s.charAt(i));
      if ((ch >= 'a' && ch <= 'z') || (ch >= '0' && ch <= '9')) sb.append(ch);
    }
    return sb.toString();
  }

  // ---------------------------------------------------------------------------------------------
  // Builders

  private static Code sb(int cmd, String label, String caption, String explanation) {
    return new Code(0x00, cmd, label, caption, explanation, 0, null, false);
  }

  private static Code tv(int cmd, String label, String caption, String explanation) {
    return new Code(0x04, cmd, label, caption, explanation, 0, null, false);
  }

  private static Action act(Code c) {
    return new Action(c, false);
  }

  private static Action confirm(Code c) {
    return new Action(c, true);
  }

  private static Option opt(String label, Code c) {
    return new Option(label, c);
  }

  private static Step st(Code c, String label) {
    return new Step(c, label, 800L);
  }

  private static Step st(Code c, String label, long pauseAfterMs) {
    return new Step(c, label, pauseAfterMs);
  }

  // LED colours from Vizio's M512a-H6 manual (2021, "Using the Remote").
  private static final int LED_MAGENTA = 0xFFFF4FD8;
  private static final int LED_YELLOW = 0xFFFFD84A;
  private static final int LED_RED = 0xFFFF5A5A;
  private static final int LED_BLUE = 0xFF4A9DFF;
  private static final int LED_ORANGE = 0xFFFF9A3C;
  private static final int LED_GREEN = 0xFF4ADE80;
  private static final int LED_VIOLET = 0xFFB18CFF;

  // ---------------------------------------------------------------------------------------------
  // Sound bars, NEC address 0x00. Command map shared by every Vizio bar from ~2015 on
  // (Flipper-IRDB: Vizio_V51-H6, Vizio_V51x-J6, Vizio_SB3651_E6, Vizio_SB4051-C0).

  public static final Code EQ_DIRECT = sb(0x8C, "EQ: Direct", "Flat, no upmixing",
      "No EQ curve and no upmixing: you hear the source as it was mixed. With stereo content and Surround off, the bar plays plain 2.1.");
  public static final Code EQ_MOVIE = sb(0x67, "EQ: Movie", "Cinema curve",
      "Vizio's movie preset: a cinema EQ curve. On 5.1 bars with Surround on, stereo is upmixed to simulated 5.1.");
  public static final Code EQ_MUSIC = sb(0x66, "EQ: Music", "Music curve",
      "Vizio's music preset: a music EQ curve. On 2020+ 5.1 bars with Surround on, stereo gets DTS Virtual:X processing.");
  public static final Code EQ_GAME = sb(0xE1, "EQ: Game", "Game curve",
      "Vizio's game preset, tuned for game sound effects.");

  public static final Code VX_OFF = sb(0xA3, "Virtual:X Off", "No virtual height",
      "Turns DTS Virtual:X off: every input plays without simulated height or surround.");
  public static final Code VX_ON = sb(0x85, "Virtual:X On", "Virtual height & width",
      "Turns DTS Virtual:X on: simulated overhead and surround sound on every input.");
  public static final Code TRUVOL_OFF = sb(0x42, "TruVolume Off", "Full dynamics",
      "Turns DTS TruVolume off, so quiet and loud passages keep their full range. Vizio's own default is Off.");
  public static final Code TRUVOL_ON = sb(0x28, "TruVolume On", "Even out loudness",
      "Turns DTS TruVolume on: evens out volume jumps between shows, scenes and ads.");
  public static final Code NIGHT_OFF = sb(0x62, "Night Mode Off", "Full bass",
      "Turns Night Mode off: full bass and dynamics.");
  public static final Code NIGHT_ON = sb(0x61, "Night Mode On", "Quieter bass",
      "Lowers the bass for late-night listening. 2020+ bars switch it off again after a power cycle.");

  static final Code SURR_ON = sb(0x23, "Surround On", "Rear speakers on",
      "Rear speakers play the surround channels: full 5.1 with Dolby and DTS content.");
  static final Code SURR_OFF = sb(0x24, "Surround Off", "Rear speakers off",
      "Rear speakers off; the bar and sub play everything. Stereo in EQ Direct then comes out as plain 2.1.");
  static final Code SURR_DUAL = sb(0x9B, "Surround Dual", "Rears repeat front L/R",
      "Rear speakers repeat the front left and right channels: stereo all around the room.");
  static final Code SURR_FRONT = sb(0xE2, "Surround Front", "Rears placed up front",
      "For rear speakers placed at the front of the room. A V-Series remote setting.");
  static final Code HEIGHT_ON = sb(0xF9, "Height On", "Up-firing speakers on",
      "The up-firing speakers play the height channels of Dolby Atmos and DTS:X. Only on bars that have them (M512a-H6, Elevate).");
  static final Code HEIGHT_OFF = sb(0xFA, "Height Off", "Up-firing speakers off",
      "The up-firing speakers go quiet and everything plays from ear level.");
  static final Code SPK_TEST = sb(0xAC, "Speaker test", "A voice per speaker",
      "A voice names each speaker in turn (front left, center, right, rears, heights), then the sub plays noise. Checks the wiring.");
  static final Code SUB_LINK = sb(0x87, "Pair subwoofer", "Wireless sub link",
      "Starts wireless pairing with the subwoofer. Use it when the sub's link light blinks.");

  static final Code BASS_DN = sb(0x6A, "Bass −", "One step down", "Lowers the bass by one step.");
  static final Code BASS_UP = sb(0x6B, "Bass +", "One step up", "Raises the bass by one step.");
  static final Code TREBLE_DN = sb(0x68, "Treble −", "One step down", "Lowers the treble by one step.");
  static final Code TREBLE_UP = sb(0x69, "Treble +", "One step up", "Raises the treble by one step.");
  static final Code SUB_DN = sb(0x51, "Subwoofer −", "One step down", "Lowers the subwoofer level by one step.");
  static final Code SUB_UP = sb(0x4D, "Subwoofer +", "One step up", "Raises the subwoofer level by one step.");
  static final Code CENTER_DN = sb(0x6E, "Center −", "One step down", "Lowers the center speaker level by one step.");
  static final Code CENTER_UP = sb(0x70, "Center +", "One step up", "Raises the center speaker level by one step.");
  static final Code DIALOG_DN = sb(0xE0, "Dialogue −", "One step down", "Lowers dialogue enhancement by one step.");
  static final Code DIALOG_UP = sb(0xDF, "Dialogue +", "One step up", "Raises dialogue enhancement by one step.");
  static final Code SLVL_DN = sb(0x6C, "Surround level −", "One step down", "Lowers the rear speaker level by one step.");
  static final Code SLVL_UP = sb(0x6D, "Surround level +", "One step up", "Raises the rear speaker level by one step.");
  static final Code SBAL_DN = sb(0xB4, "Surround balance −", "One step", "Moves the rear speaker balance one step (Vizio's minus).");
  static final Code SBAL_UP = sb(0xB3, "Surround balance +", "One step", "Moves the rear speaker balance one step (Vizio's plus).");
  static final Code HLVL_DN = sb(0xA0, "Height level −", "One step down", "Lowers the up-firing speaker level by one step.");
  static final Code HLVL_UP = sb(0xB0, "Height level +", "One step up", "Raises the up-firing speaker level by one step.");
  static final Code AVD_DN = sb(0x71, "AV delay −", "Less delay", "Removes one step of audio delay (lip sync).");
  static final Code AVD_UP = sb(0xD6, "AV delay +", "More delay", "Adds one step of audio delay (lip sync).");
  public static final Code RESET_AUDIO = sb(0x80, "Reset audio", "Levels & effects to factory",
      "Resets the audio settings (EQ, effects, every level) to factory. Bluetooth pairings stay. All LEDs flash 3 times.").resetting();
  static final Code RESET_ALL = sb(0x63, "Factory reset", "Erases everything",
      "Erases every setting, unpairs all Bluetooth devices and forgets learned TV remotes. All LEDs flash 3 times.").resetting();

  static final Code IN_ARC = sb(0x9A, "HDMI ARC / eARC", "Sound from the TV",
      "Plays the sound coming back from the TV over HDMI ARC or eARC: the usual input when the bar is cabled to the TV.");
  static final Code IN_HDMI = sb(0xAB, "HDMI In", "Device plugged into the bar",
      "The bar's own HDMI input, for a player or PC plugged into the bar. Video passes through to the TV.");
  static final Code IN_OPT = sb(0xC8, "Optical", "TOSLINK",
      "The digital optical (TOSLINK) input.");
  static final Code IN_COAX = sb(0xC9, "Coaxial", "Digital coax",
      "The digital coaxial input (orange RCA jack).");
  static final Code IN_BT = sb(0x22, "Bluetooth", "Phone or computer",
      "Bluetooth audio from a paired phone, tablet or computer.");
  static final Code IN_USB = sb(0xA1, "USB", "Music files",
      "Plays audio files from a USB drive.");
  static final Code IN_AUX = sb(0xB1, "AUX", "3.5 mm analog",
      "The 3.5 mm analog input.");
  static final Code IN_AUXVA = sb(0xB2, "AUX VA", "Voice-assistant jack",
      "The 3.5 mm input meant for a voice-assistant speaker such as an Echo Dot.");
  static final Code IN_AUX2 = sb(0xB2, "AUX 2", "Second analog input",
      "The second analog input on bars that have two.");
  static final Code IN_LAST = sb(0xAA, "Previous input", "Back to the last one",
      "Switches back to the input you were using before.");
  static final Code IN_SEARCH = sb(0xEA, "Input search", "Find the active input",
      "Scans the inputs and stops at the first one with a signal, like holding INPUT.");
  static final Code BT_PAIR = sb(0x6F, "Bluetooth pairing", "Pair a new device",
      "Puts the bar into Bluetooth pairing mode so a new phone or computer can connect.");

  static final Code POWER = sb(0x40, "Power", "On / standby",
      "Turns the bar on, or back to standby.");
  static final Code VOL_DN = sb(0x45, "Volume −", "One step down", "Turns the bar's own volume down one step.");
  static final Code VOL_UP = sb(0x41, "Volume +", "One step up", "Turns the bar's own volume up one step.");
  static final Code MUTE = sb(0x48, "Mute", "On / off", "Mutes or unmutes the bar.");
  static final Code PLAY = sb(0x8E, "Play / pause", "Bluetooth & USB",
      "Play or pause for Bluetooth and USB audio. In the bar's own menu it is OK.");
  static final Code PREV = sb(0x8A, "Previous track", "Bluetooth & USB",
      "Previous track for Bluetooth and USB audio.");
  static final Code NEXT = sb(0x8B, "Next track", "Bluetooth & USB",
      "Next track for Bluetooth and USB audio.");

  public static final Code INFO = sb(0x1B, "Info", "Bar says input & format",
      "The bar says its current input and the audio format playing, and shows them on its LEDs. Needs voice prompts on.");
  static final Code ECO_OFF = sb(0x27, "EcoPower Off", "Stay on",
      "Auto-standby off: the bar stays on through silence.");
  static final Code ECO_ON = sb(0x26, "EcoPower On", "Auto-standby",
      "Auto-standby on: the bar goes to standby by itself after a while with no audio.");
  static final Code LED_ON = sb(0x20, "Power LED On", "LED & voice prompts on",
      "Turns the power LED and the bar's voice prompts on.");
  static final Code LED_OFF = sb(0x21, "Power LED Off", "LED & voice prompts off",
      "Turns the power LED and the bar's voice prompts off.");
  static final Code VZTV_ON = sb(0x1E, "Vizio TV remote On", "Listen to a Vizio TV remote",
      "Lets a Vizio TV remote turn the bar on (with TV Volume Up) and change its volume.");
  static final Code VZTV_OFF = sb(0x1F, "Vizio TV remote Off", "Ignore Vizio TV remotes",
      "The bar ignores Vizio TV remotes.");

  // Compact and older bars (XRS321 remote, VHT) use toggles instead of discrete on/off codes.
  static final Code L_EQ = sb(0x66, "EQ", "Next preset",
      "Same as the EQ button on the original remote: steps through the bar's EQ presets.");
  static final Code L_TRUVOL = sb(0x4C, "TruVolume", "Toggle on / off",
      "Same as the TVOL button: turns TruVolume loudness leveling on or off.");
  static final Code L_SURROUND = sb(0x50, "TruSurround / Virtual:X", "Toggle on / off",
      "Same as the TSHD or Virtual:X button: turns the bar's virtual surround on or off.");
  static final Code L_BASS = sb(0x02, "Bass", "Bass adjust",
      "Same as the BASS button on the original remote.");
  static final Code L_TREBLE = sb(0x03, "Treble", "Treble adjust",
      "Same as the TREBLE button on the original remote.");
  static final Code L_INPUT = sb(0x44, "Input", "Next input",
      "Steps to the next input, like the INPUT button.");

  // ---------------------------------------------------------------------------------------------
  // Shared sound bar controls

  private static Choice eqChoice(boolean withGame) {
    return withGame
        ? new Choice("eq", "EQ mode", "Sound preset",
            "Vizio's EQ presets. Direct is the only one without an EQ curve or upmixing.",
            opt("Direct", EQ_DIRECT), opt("Movie", EQ_MOVIE), opt("Music", EQ_MUSIC), opt("Game", EQ_GAME))
        : new Choice("eq", "EQ mode", "Sound preset",
            "Vizio's EQ presets. Direct is the only one without an EQ curve or upmixing.",
            opt("Direct", EQ_DIRECT), opt("Movie", EQ_MOVIE), opt("Music", EQ_MUSIC));
  }

  private static final Choice VIRTUAL_X = new Choice("vx", "Virtual:X", "DTS virtual surround & height",
      "DTS Virtual:X simulates height and surround speakers with processing.",
      opt("Off", VX_OFF), opt("On", VX_ON));
  private static final Choice TRUVOLUME = new Choice("truvol", "TruVolume", "DTS loudness leveling",
      "DTS TruVolume squeezes the dynamic range so the volume stays even.",
      opt("Off", TRUVOL_OFF), opt("On", TRUVOL_ON));
  private static final Choice NIGHT = new Choice("night", "Night mode", "Less bass, late at night",
      "Night Mode lowers the bass so it doesn't carry through walls.",
      opt("Off", NIGHT_OFF), opt("On", NIGHT_ON));
  private static final Choice HEIGHT = new Choice("height", "Height speakers", "Up-firing Atmos drivers",
      "The up-firing speakers on M512a-H6 and Elevate. Other bars ignore this.",
      opt("On", HEIGHT_ON), opt("Off", HEIGHT_OFF));
  private static final Choice ECO = new Choice("eco", "EcoPower", "Auto-standby on silence",
      "Whether the bar goes to standby by itself when no audio plays for a while.",
      opt("Off", ECO_OFF), opt("On", ECO_ON));
  private static final Choice LED = new Choice("led", "Power LED & voice", "Front LED and spoken prompts",
      "On 2020+ bars this one setting covers both the power LED and the voice prompts.",
      opt("On", LED_ON), opt("Off", LED_OFF));
  private static final Choice VZTV = new Choice("vztv", "Vizio TV remote", "Bar follows a Vizio TV remote",
      "Whether a Vizio TV remote can wake the bar and change its volume.",
      opt("On", VZTV_ON), opt("Off", VZTV_OFF));

  private static Stepper level(String id, String title, String caption, String explanation, Code down, Code up) {
    return new Stepper(id, title, caption, explanation, down, up, true);
  }

  private static final Stepper BASS = level("bass", "Bass", "Tone",
      "Bass tone control, one step per press. The bar's LEDs show the level: the two center LEDs are 0.", BASS_DN, BASS_UP);
  private static final Stepper TREBLE = level("treble", "Treble", "Tone",
      "Treble tone control, one step per press. The bar's LEDs show the level: the two center LEDs are 0.", TREBLE_DN, TREBLE_UP);
  private static final Stepper SUB = level("sub", "Subwoofer", "Level",
      "Subwoofer level relative to the bar. The two center LEDs are 0.", SUB_DN, SUB_UP);
  private static final Stepper CENTER = level("center", "Center", "Level",
      "Center speaker level, mostly dialogue in 5.1 content. The two center LEDs are 0.", CENTER_DN, CENTER_UP);
  private static final Stepper DIALOGUE = level("dialogue", "Dialogue", "Voice boost",
      "Dialogue enhancement: lifts the voice range. The bottom LED is 0 (off).", DIALOG_DN, DIALOG_UP);
  private static final Stepper SURR_LEVEL = level("surrlvl", "Surround level", "Rear speakers",
      "Rear speaker level. Surround must be on.", SLVL_DN, SLVL_UP);
  private static final Stepper SURR_BAL = level("surrbal", "Surround balance", "Rear left vs right",
      "Balance between the left and right rear speakers, for an off-center seat.", SBAL_DN, SBAL_UP);
  private static final Stepper HEIGHT_LEVEL = level("heightlvl", "Height level", "Up-firing speakers",
      "Up-firing speaker level, to suit the ceiling height and how far away you sit.", HLVL_DN, HLVL_UP);
  private static final Stepper AV_DELAY = level("avdelay", "AV delay", "Lip sync",
      "Holds the sound back when it arrives before the picture. The bottom LED is no delay.", AVD_DN, AVD_UP);
  private static final Stepper VOLUME = new Stepper("volume", "Volume", "The bar's own volume",
      "The bar's own volume. Your Fire TV remote's volume buttons may already do this.", VOL_DN, VOL_UP, false);
  private static final Stepper SUB_PLAIN = new Stepper("sub", "Subwoofer", "Level (VHT bars)",
      "Subwoofer level, on bars that have a level button for it.", SUB_DN, SUB_UP, false);

  private static final Note LEVELS_NOTE = new Note(
      "The number counts the steps this app sent since its last Reset audio. The bar's LEDs show the real level.");

  private static final Preset PURE_SOUND = new Preset("pure", "Pure sound", "Every Vizio effect off",
      "Turns off all of Vizio's sound processing: EQ Direct, Virtual:X off, TruVolume off, Night Mode off. Levels and Bluetooth pairings stay.",
      st(EQ_DIRECT, "EQ Direct"), st(VX_OFF, "Virtual:X off"), st(TRUVOL_OFF, "TruVolume off"), st(NIGHT_OFF, "Night off"));
  private static final Preset CLEAN_SLATE = new Preset("clean", "Clean slate", "Factory audio, then Pure sound",
      "Resets the audio settings to factory (every level to 0, pairings kept), waits 2 s, applies Pure sound, then the bar announces its input.",
      st(RESET_AUDIO, "Reset audio", 2000L), st(EQ_DIRECT, "EQ Direct"), st(VX_OFF, "Virtual:X off"),
      st(TRUVOL_OFF, "TruVolume off"), st(NIGHT_OFF, "Night off"), st(INFO, "Info"));
  private static final Preset LATE_NIGHT = new Preset("late", "Late night", "Quieter bass, even volume",
      "Night Mode on and TruVolume on: less bass and fewer sudden jumps in volume. Pure sound undoes it.",
      st(NIGHT_ON, "Night on"), st(TRUVOL_ON, "TruVolume on"));
  private static final Preset PURE_SOUND_CLASSIC = new Preset("pure", "Pure sound", "Every Vizio effect off",
      "Turns off Vizio's sound processing: EQ Direct, TruVolume off, Night Mode off. Levels and Bluetooth pairings stay.",
      st(EQ_DIRECT, "EQ Direct"), st(TRUVOL_OFF, "TruVolume off"), st(NIGHT_OFF, "Night off"));

  private static Category powerVolume() {
    return new Category("power", "Power & volume", "Power, volume and Bluetooth/USB playback", Icon.POWER,
        act(POWER), act(MUTE), VOLUME, act(PLAY), act(PREV), act(NEXT));
  }

  // ---------------------------------------------------------------------------------------------
  // Sound bar families

  public static final Profile BAR_51 = new Profile(
      "m512a_h6",
      Kind.SOUNDBAR,
      "M-Series, V-Series & Elevate 5.1",
      "5.1 / Atmos bar",
      "M512a-H6",
      "5.1, 5.1.2 and 5.1.4 bars from 2020 on, plus the 2018–19 Atmos bars.",
      "Codes: Flipper-IRDB captures of the V51-H6 and V51x-J6 remotes. Tested on an M512a-H6.",
      Arrays.asList("M512a-H6", "M51a-H6", "M51ax-J6", "V51-H6", "V51x-J6", "P514a-H6 (Elevate)",
          "M512E-K6", "SV510X-0806", "SL512X-0806", "SB36512-F6", "SB46514-F6", "SB36514-G6"),
      "soundbar sound bar atmos dts:x 5.1.2 5.1.4 elevate m-series v-series lcd remote",
      0x00,
      Arrays.asList(
          new Category("quick", "Quick fixes", "One press, several codes", Icon.QUICK,
              PURE_SOUND, CLEAN_SLATE, LATE_NIGHT),
          new Category("sound", "Sound", "The effects Vizio only puts on its remote", Icon.SOUND,
              eqChoice(true), VIRTUAL_X, TRUVOLUME, NIGHT),
          new Category("speakers", "Speakers", "Rear and height speakers", Icon.SPEAKERS,
              new Choice("surround", "Surround", "What the rear speakers play",
                  "Surround mode for the rear speakers.",
                  opt("On", SURR_ON), opt("Off", SURR_OFF), opt("Dual", SURR_DUAL), opt("Front", SURR_FRONT)),
              HEIGHT, act(SPK_TEST)),
          new Category("levels", "Levels", "Tone, channel levels and lip sync", Icon.LEVELS,
              LEVELS_NOTE, BASS, TREBLE, SUB, CENTER, DIALOGUE, SURR_LEVEL, SURR_BAL, HEIGHT_LEVEL, AV_DELAY,
              act(RESET_AUDIO)),
          new Category("inputs", "Inputs", "Straight to any input, no cycling", Icon.INPUTS,
              act(IN_ARC.withLed(LED_MAGENTA, "Magenta")), act(IN_HDMI.withLed(LED_YELLOW, "Yellow")),
              act(IN_OPT.withLed(LED_RED, "Red")), act(IN_BT.withLed(LED_BLUE, "Blue")),
              act(IN_USB.withLed(LED_ORANGE, "Orange")), act(IN_AUX.withLed(LED_GREEN, "Green")),
              act(IN_AUXVA.withLed(LED_VIOLET, "Violet")), act(IN_LAST), act(IN_SEARCH), act(BT_PAIR)),
          powerVolume(),
          new Category("system", "System", "Standby, LED, prompts and resets", Icon.SYSTEM,
              act(INFO), ECO, LED, VZTV, confirm(RESET_ALL))),
      Collections.<Key, Code>emptyMap());

  public static final Profile BAR_21 = new Profile(
      "bar_21_2020",
      Kind.SOUNDBAR,
      "V-Series & M-Series 2.1",
      "2.1 bar",
      null,
      "2.0 and 2.1 bars from 2020 on: same codes as the 5.1 bars, without rear or height speakers.",
      "Codes: the 2020+ Vizio command set (Flipper-IRDB V51-H6 / V51x-J6). Not yet confirmed on a 2.1 bar.",
      Arrays.asList("V21-H8", "V21d-J8", "V21x-J8", "M21d-H8", "M215a-J6"),
      "soundbar sound bar 2.1 2.0 v-series m-series all-in-one",
      0x00,
      Arrays.asList(
          new Category("quick", "Quick fixes", "One press, several codes", Icon.QUICK,
              PURE_SOUND, CLEAN_SLATE, LATE_NIGHT),
          new Category("sound", "Sound", "The effects Vizio only puts on its remote", Icon.SOUND,
              eqChoice(true), VIRTUAL_X, TRUVOLUME, NIGHT),
          new Category("levels", "Levels", "Tone, subwoofer, dialogue and lip sync", Icon.LEVELS,
              LEVELS_NOTE, BASS, TREBLE, SUB, DIALOGUE, AV_DELAY, act(RESET_AUDIO)),
          new Category("inputs", "Inputs", "Straight to any input, no cycling", Icon.INPUTS,
              act(IN_ARC), act(IN_HDMI), act(IN_OPT), act(IN_BT), act(IN_USB), act(IN_AUX),
              act(IN_LAST), act(IN_SEARCH), act(BT_PAIR)),
          powerVolume(),
          new Category("system", "System", "Standby, LED, prompts and resets", Icon.SYSTEM,
              act(INFO), ECO, LED, VZTV, confirm(RESET_ALL))),
      Collections.<Key, Code>emptyMap());

  public static final Profile BAR_CLASSIC = new Profile(
      "sb_classic",
      Kind.SOUNDBAR,
      "SB-series 5.1 & 2.1 (2015–2019)",
      "SB-series bar",
      null,
      "Sound bars that came with the XRS500 / XRS551 remotes, with discrete EQ, TruVolume and level codes.",
      "Codes: Flipper-IRDB captures of the SB3651-E6 and SB4051-C0. Not yet confirmed on hardware.",
      Arrays.asList("SB3651-E6", "SB4051-C0", "SB4051-D5", "SB3851-C0", "SB3851-D0", "SB4551-D5", "SB4451-C0",
          "SB3621n-E8", "SB3621n-F8", "SB3251n-E0", "SB3830-D0", "SB3820-C6", "SB2821-D6", "SB2920-C6",
          "S4251w-B4", "S4221w-C4", "S3851w-D4"),
      "soundbar sound bar 5.1 2.1 xrs500 xrs551 xrs351",
      0x00,
      Arrays.asList(
          new Category("quick", "Quick fixes", "One press, several codes", Icon.QUICK,
              PURE_SOUND_CLASSIC,
              new Preset("late", "Late night", "Quieter bass, even volume",
                  "Night Mode on and TruVolume on: less bass and fewer sudden jumps in volume. Pure sound undoes it.",
                  st(NIGHT_ON, "Night on"), st(TRUVOL_ON, "TruVolume on"))),
          new Category("sound", "Sound", "The effects Vizio only puts on its remote", Icon.SOUND,
              eqChoice(false), TRUVOLUME, NIGHT),
          new Category("speakers", "Speakers", "Rear speakers and the wireless sub", Icon.SPEAKERS,
              new Choice("surround", "Surround", "Rear speakers",
                  "Whether the rear speakers play.", opt("On", SURR_ON), opt("Off", SURR_OFF)),
              act(SPK_TEST), act(SUB_LINK)),
          new Category("levels", "Levels", "Tone, channel levels and lip sync", Icon.LEVELS,
              LEVELS_NOTE, BASS, TREBLE, SUB, CENTER, SURR_LEVEL, SURR_BAL, AV_DELAY),
          new Category("inputs", "Inputs", "Straight to any input, no cycling", Icon.INPUTS,
              act(IN_ARC), act(IN_HDMI), act(IN_OPT), act(IN_COAX), act(IN_BT), act(IN_USB),
              act(IN_AUX), act(IN_AUX2), act(BT_PAIR)),
          powerVolume(),
          new Category("system", "System", "Standby, TV remote and reset", Icon.SYSTEM,
              ECO, VZTV, confirm(RESET_ALL))),
      Collections.<Key, Code>emptyMap());

  public static final Profile BAR_COMPACT = new Profile(
      "bar_compact",
      Kind.SOUNDBAR,
      "Compact & older bars (XRS321 remote)",
      "Compact bar",
      "SB3821-D6",
      "2.0 / 2.1 bars whose small remote has toggle buttons (TVOL, TSHD, BASS, TREBLE), and VHT bars.",
      "Codes: Flipper-IRDB captures of the SB362An-F6, the XRS321-C remote and a VHT bar. Tested on an SB3821-D6.",
      Arrays.asList("SB3821-D6", "SB3821-C6", "SB362An-F6", "SB3220n-F6", "SB2020n-G6", "SB2020n-H6", "SB3830-C6",
          "S3821w-C0", "S4220w-E4", "S2120w-E0", "S2920w-C0", "VHT215", "VHT510"),
      "soundbar sound bar 2.0 2.1 xrs321 xrs321-c xrs321n xrs320 toggle",
      0x00,
      Arrays.asList(
          new Category("sound", "Sound", "The original remote's toggle buttons", Icon.SOUND,
              act(L_EQ), act(L_TRUVOL), act(L_SURROUND), act(L_BASS), act(L_TREBLE), SUB_PLAIN),
          new Category("inputs", "Inputs", "Input and Bluetooth", Icon.INPUTS,
              act(L_INPUT), act(IN_BT)),
          powerVolume()),
      Collections.<Key, Code>emptyMap());

  // ---------------------------------------------------------------------------------------------
  // TVs, NEC address 0x04 (Flipper-IRDB: V405-H19, V705-G1, M70Q6-J03, D43-C1, E70U-D3, E190VA,
  // XRT122/136 remotes, and the VIZIO "Discrete" list for power on/off and HDMI 4).

  static final Code TV_POWER = tv(0x08, "Power", "On / off toggle", "Turns the TV on or off, like the remote's power button.");
  static final Code TV_ON = tv(0x2A, "Power on", "Discrete on", "Turns the TV on, and does nothing if it is already on.");
  static final Code TV_OFF = tv(0x25, "Power off", "Discrete off", "Turns the TV off, and does nothing if it is already off.");
  static final Code TV_INPUT = tv(0x2F, "Input", "Input list", "Opens the input list and steps through it.");
  static final Code TV_HDMI1 = tv(0x81, "HDMI 1", "Direct", "Switches straight to HDMI 1.");
  static final Code TV_HDMI2 = tv(0x82, "HDMI 2", "Direct", "Switches straight to HDMI 2.");
  static final Code TV_HDMI3 = tv(0x83, "HDMI 3", "Direct", "Switches straight to HDMI 3.");
  static final Code TV_HDMI4 = tv(0x84, "HDMI 4", "Direct", "Switches straight to HDMI 4, on TVs that have one.");
  static final Code TV_COMP = tv(0x71, "Component / AV", "Older TVs", "Switches straight to the component / AV input on TVs that have one.");
  static final Code TV_MEDIA = tv(0xF0, "USB / media", "Media player", "Opens the USB media player on TVs that have one.");
  static final Code TV_VOL_DN = tv(0x03, "Volume −", "One step down", "Turns the TV volume down one step.");
  static final Code TV_VOL_UP = tv(0x02, "Volume +", "One step up", "Turns the TV volume up one step.");
  static final Code TV_MUTE = tv(0x09, "Mute", "On / off", "Mutes or unmutes the TV.");
  static final Code TV_PIC = tv(0x67, "Picture mode", "Next preset", "Steps through the picture modes (Calibrated, Standard, Vivid, Game and so on).");
  static final Code TV_ASPECT = tv(0x77, "Aspect / wide", "Next zoom", "Steps through the aspect ratio modes (Normal, Stretch, Panoramic, Zoom).");
  static final Code TV_CC = tv(0x39, "Captions", "CC on / off", "Turns closed captions on or off.");
  static final Code TV_SLEEP = tv(0x0E, "Sleep timer", "Older TVs", "Steps through the sleep timer on TVs with a Sleep button.");
  static final Code TV_MENU = tv(0x4F, "Settings", "TV menu", "Opens the TV's settings menu: picture, audio, inputs, system. Most models from 2016 on.");
  static final Code TV_MENU_OLD = tv(0x43, "Menu (older TVs)", "Options on SmartCast", "Opens the menu on older Vizio TVs; on SmartCast TVs it opens Options.");
  static final Code TV_HOME = tv(0x2D, "Home", "SmartCast home", "Opens SmartCast Home (the V button on older remotes).");
  static final Code TV_INFO = tv(0x1B, "Info", "Input & resolution", "Shows the info banner: input, resolution and format.");
  static final Code TV_BACK = tv(0x4A, "Back", "One screen back", "Goes back one screen in the TV's menus.");
  static final Code TV_EXIT = tv(0x49, "Exit", "Close menus", "Closes the TV's menus and banners.");
  static final Code TV_UP = tv(0x45, "Up", "Arrow", "Moves up in the TV's menus.");
  static final Code TV_DOWN = tv(0x46, "Down", "Arrow", "Moves down in the TV's menus.");
  static final Code TV_LEFT = tv(0x47, "Left", "Arrow", "Moves left in the TV's menus.");
  static final Code TV_RIGHT = tv(0x48, "Right", "Arrow", "Moves right in the TV's menus.");
  static final Code TV_OK = tv(0x44, "OK", "Select", "Selects the highlighted item in the TV's menus.");
  static final Code TV_CH_DN = tv(0x01, "Channel −", "Previous channel", "Goes down one channel.");
  static final Code TV_CH_UP = tv(0x00, "Channel +", "Next channel", "Goes up one channel.");
  static final Code TV_LAST = tv(0x1A, "Last channel", "Jump back", "Jumps back to the previous channel.");
  static final Code TV_DASH = tv(0xFF, "–", "Sub-channel dash", "The dash in over-the-air sub-channels such as 4-1.");
  static final Code TV_PLAYPAUSE = tv(0x37, "Play / pause", "Media", "Play or pause in the TV's own media player and apps.");
  static final Code TV_REW = tv(0x35, "Rewind", "Media", "Rewinds in the TV's own media player and apps.");
  static final Code TV_FF = tv(0x36, "Fast forward", "Media", "Fast-forwards in the TV's own media player and apps.");

  private static Code tvDigit(int d) {
    return tv(0x10 + d, String.valueOf(d), "Digit", "Types " + d + " for channel numbers and PINs.");
  }

  private static Code tvApp(int cmd, String name) {
    return tv(cmd, name, "SmartCast app", "Opens " + name + " on the TV, like its button on the Vizio remote.");
  }

  private static Map<Key, Code> keys(Code up, Code down, Code left, Code right, Code ok, Code back,
      Code playPause, Code rewind, Code fastForward) {
    Map<Key, Code> m = new EnumMap<>(Key.class);
    m.put(Key.UP, up);
    m.put(Key.DOWN, down);
    m.put(Key.LEFT, left);
    m.put(Key.RIGHT, right);
    m.put(Key.OK, ok);
    m.put(Key.BACK, back);
    m.put(Key.PLAY_PAUSE, playPause);
    m.put(Key.REWIND, rewind);
    m.put(Key.FAST_FORWARD, fastForward);
    return m;
  }

  public static final Profile TV = new Profile(
      "vizio_tv",
      Kind.TV,
      "Vizio TVs",
      "Vizio TV",
      null,
      "Every Vizio TV, from older VX, E and D models to current SmartCast sets: one code set.",
      "Codes: Flipper-IRDB captures of 13 Vizio TVs and remotes, and Vizio's discrete code list. Not yet confirmed on hardware.",
      Arrays.asList("SmartCast", "D-Series", "E-Series", "M-Series", "P-Series", "V-Series", "OLED", "Quantum",
          "V405-H19", "V705-G1", "M70Q6-J03", "D43-C1", "E70U-D3", "E190VA", "VX32L"),
      "tv television smartcast xrt122 xrt135 xrt136 xrt140r xrt150 xrt260 menu settings",
      0x04,
      Arrays.asList(
          new Category("power", "Power & inputs", "Discrete power and direct inputs", Icon.POWER,
              act(TV_POWER), act(TV_ON), act(TV_OFF), act(TV_INPUT), act(TV_HDMI1), act(TV_HDMI2),
              act(TV_HDMI3), act(TV_HDMI4), act(TV_COMP), act(TV_MEDIA)),
          new Category("menus", "Menus", "Get into the TV's own settings", Icon.MENUS,
              new PassThrough("Remote pass-through",
                  "Your Fire TV remote drives the TV's menus",
                  "Your Fire TV remote's arrows, OK, Back and play keys go to the TV as Vizio codes. The ☰ Menu button stops it."),
              act(TV_MENU), act(TV_HOME), act(TV_INFO), act(TV_MENU_OLD), act(TV_BACK), act(TV_EXIT),
              act(TV_UP), act(TV_DOWN), act(TV_OK), act(TV_LEFT), act(TV_RIGHT)),
          new Category("picture", "Picture & sound", "Picture mode, aspect, captions, volume", Icon.SOUND,
              act(TV_PIC), act(TV_ASPECT), act(TV_CC), act(TV_SLEEP), act(TV_MUTE),
              new Stepper("volume", "Volume", "TV speakers", "The TV's own volume.", TV_VOL_DN, TV_VOL_UP, false)),
          new Category("channels", "Channels", "Tuner channels and the number pad", Icon.CHANNELS,
              new Stepper("channel", "Channel", "Up and down", "Changes the tuner channel.", TV_CH_DN, TV_CH_UP, false),
              act(TV_LAST),
              new Keypad("keypad", "Numbers", tvDigit(1), tvDigit(2), tvDigit(3), tvDigit(4), tvDigit(5),
                  tvDigit(6), tvDigit(7), tvDigit(8), tvDigit(9), TV_DASH, tvDigit(0), null)),
          new Category("apps", "Apps", "SmartCast TVs, 2016 on", Icon.APPS,
              act(tvApp(0xEB, "Netflix")), act(tvApp(0xEA, "Prime Video")), act(tvApp(0x1F, "Disney+")),
              act(tvApp(0xF9, "Hulu")), act(tvApp(0x51, "Peacock")), act(tvApp(0x5A, "Tubi")),
              act(tvApp(0x60, "Pluto TV")), act(tvApp(0xF7, "WatchFree+")), act(tvApp(0x6F, "Xumo Play")),
              act(tvApp(0xEC, "Vudu")))),
      keys(TV_UP, TV_DOWN, TV_LEFT, TV_RIGHT, TV_OK, TV_BACK, TV_PLAYPAUSE, TV_REW, TV_FF));

  // ---------------------------------------------------------------------------------------------
  // Blu-ray, NEC address 0x00 (Flipper-IRDB: VBR220, VBR333, VIZIO BluRay list).

  static final Code BD_POWER = sb(0x08, "Power", "On / standby", "Turns the player on, or back to standby.");
  static final Code BD_EJECT = sb(0x3D, "Eject", "Open / close", "Opens or closes the disc tray.");
  static final Code BD_PLAY = sb(0x33, "Play / pause", "Disc", "Plays or pauses the disc.");
  static final Code BD_STOP = sb(0x30, "Stop", "Disc", "Stops playback.");
  static final Code BD_REW = sb(0x35, "Rewind", "Scan back", "Scans backwards; press again for faster.");
  static final Code BD_FF = sb(0x36, "Fast forward", "Scan ahead", "Scans forwards; press again for faster.");
  static final Code BD_PREV = sb(0x2E, "Previous chapter", "Skip back", "Skips back to the previous chapter.");
  static final Code BD_NEXT = sb(0x32, "Next chapter", "Skip ahead", "Skips ahead to the next chapter.");
  static final Code BD_HOME = sb(0x2D, "Home", "Player home", "Opens the player's home screen.");
  static final Code BD_MENU = sb(0x4E, "Disc menu", "Top menu", "Opens the disc's top menu.");
  static final Code BD_POPUP = sb(0x56, "Pop-up menu", "Title menu", "Opens the Blu-ray pop-up menu, or a DVD's title menu.");
  static final Code BD_SETUP = sb(0x2C, "Setup", "Player settings", "Opens the player's setup menu.");
  static final Code BD_INFO = sb(0x1B, "Info", "Disc & title info", "Shows the playback info: title, chapter, time.");
  static final Code BD_RETURN = sb(0x4A, "Return", "One screen back", "Goes back one screen in the player's menus.");
  static final Code BD_UP = sb(0x59, "Up", "Arrow", "Moves up in the player's menus.");
  static final Code BD_DOWN = sb(0x46, "Down", "Arrow", "Moves down in the player's menus.");
  static final Code BD_LEFT = sb(0x47, "Left", "Arrow", "Moves left in the player's menus.");
  static final Code BD_RIGHT = sb(0x5B, "Right", "Arrow", "Moves right in the player's menus.");
  static final Code BD_OK = sb(0x4F, "OK", "Select", "Selects the highlighted item in the player's menus.");
  static final Code BD_AUDIO = sb(0x0B, "Audio track", "Next track", "Steps through the disc's audio tracks and languages.");
  static final Code BD_SUBS = sb(0x5C, "Subtitles", "Next subtitle", "Steps through the disc's subtitles, and off.");
  static final Code BD_REPEAT = sb(0x31, "Repeat", "Chapter / title", "Steps through the repeat modes.");
  static final Code BD_RES = sb(0x5F, "Resolution", "Output resolution", "Steps through the player's HDMI output resolutions.");
  static final Code BD_CANCEL = sb(0x2B, "Clear", "Cancel input", "Clears a typed number or closes a dialog.");

  private static Code bdDigit(int d) {
    return sb(0x10 + d, String.valueOf(d), "Digit", "Types " + d + " for chapter and title numbers.");
  }

  public static final Profile BLURAY = new Profile(
      "vizio_bluray",
      Kind.BLURAY,
      "Vizio Blu-ray players",
      "Vizio Blu-ray",
      null,
      "Vizio's Blu-ray players, including the Wi-Fi models.",
      "Codes: Flipper-IRDB captures of the VBR220 and VBR333, and the VIZIO BluRay list. Not yet confirmed on hardware.",
      Arrays.asList("VBR220", "VBR333"),
      "blu-ray bluray blu ray dvd disc player",
      0x00,
      Arrays.asList(
          new Category("playback", "Playback", "Transport and the disc tray", Icon.PLAYBACK,
              act(BD_PLAY), act(BD_STOP), act(BD_EJECT), act(BD_REW), act(BD_FF), act(BD_POWER),
              act(BD_PREV), act(BD_NEXT)),
          new Category("menus", "Menus", "Disc menus and the player's own", Icon.MENUS,
              new PassThrough("Remote pass-through",
                  "Your Fire TV remote drives the player",
                  "Your Fire TV remote's arrows, OK, Back and play keys go to the player as Vizio codes. The ☰ Menu button stops it."),
              act(BD_MENU), act(BD_POPUP), act(BD_HOME), act(BD_SETUP), act(BD_INFO), act(BD_RETURN),
              act(BD_UP), act(BD_DOWN), act(BD_OK), act(BD_LEFT), act(BD_RIGHT)),
          new Category("audio", "Audio & subtitles", "Tracks, subtitles, repeat, resolution", Icon.SOUND,
              act(BD_AUDIO), act(BD_SUBS), act(BD_REPEAT), act(BD_RES), act(BD_CANCEL)),
          new Category("numbers", "Numbers", "Chapter and title numbers", Icon.NUMBERS,
              new Keypad("keypad", "Numbers", bdDigit(1), bdDigit(2), bdDigit(3), bdDigit(4), bdDigit(5),
                  bdDigit(6), bdDigit(7), bdDigit(8), bdDigit(9), null, bdDigit(0), null))),
      keys(BD_UP, BD_DOWN, BD_LEFT, BD_RIGHT, BD_OK, BD_RETURN, BD_PLAY, BD_REW, BD_FF));

  // ---------------------------------------------------------------------------------------------

  public static final List<Profile> PROFILES = Collections.unmodifiableList(Arrays.asList(
      BAR_51, BAR_21, BAR_CLASSIC, BAR_COMPACT, TV, BLURAY));

  public static final Profile DEFAULT = BAR_51;

  /** Finds a profile by id, including ids saved by 0.2.x. */
  public static Profile findProfile(String id) {
    if (id == null) return null;
    for (Profile p : PROFILES) {
      if (p.id.equals(id)) return p;
    }
    switch (id) {
      case "v51_h6":
        return BAR_51;
      case "sb3651_e6":
        return BAR_CLASSIC;
      case "sb362an_f6":
        return BAR_COMPACT;
      default:
        return null;
    }
  }

  /** Profiles matching every whitespace-separated token of query (case and punctuation ignored). */
  public static List<Profile> search(String query) {
    List<Profile> out = new ArrayList<>();
    for (Profile p : PROFILES) {
      if (p.matches(query)) out.add(p);
    }
    return Collections.unmodifiableList(out);
  }
}
