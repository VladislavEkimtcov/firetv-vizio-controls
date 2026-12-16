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

  /** Full manual reference for a control or code: what it does, how the device shows it, and notes. */
  public static final class Manual {
    public final String effect;
    public final String feedback;
    public final String notes;

    Manual(String effect, String feedback, String notes) {
      this.effect = effect;
      this.feedback = feedback;
      this.notes = notes;
    }
  }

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
    public final Manual manual;

    Code(int addr, int cmd, String label, String caption, String explanation,
        int led, String ledName, boolean resets, Manual manual) {
      this.addr = addr;
      this.cmd = cmd;
      this.label = label;
      this.caption = caption;
      this.explanation = explanation;
      this.led = led;
      this.ledName = ledName;
      this.resets = resets;
      this.manual = manual;
    }

    Code withLed(int color, String name) {
      return new Code(addr, cmd, label, caption, explanation, color, name, resets, manual);
    }

    Code withManual(Manual m) {
      return new Code(addr, cmd, label, caption, explanation, led, ledName, resets, m);
    }

    Code resetting() {
      return new Code(addr, cmd, label, caption, explanation, led, ledName, true, manual);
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
    public final Manual manual;

    Control(String id, String title, String caption, String explanation, Manual manual) {
      this.id = id;
      this.title = title;
      this.caption = caption;
      this.explanation = explanation;
      this.manual = manual;
    }
  }

  /** Follow-up button served in a pop-up after an action enters a temporary mode. */
  public static final class FollowUpButton {
    public final String label;
    public final String caption;
    public final Code code;
    public final boolean repeat;

    FollowUpButton(String label, String caption, Code code, boolean repeat) {
      this.label = label;
      this.caption = caption;
      this.code = code;
      this.repeat = repeat;
    }
  }

  /** Pop-up prompt + buttons shown right after an action that requires follow-up presses. */
  public static final class FollowUp {
    public final String title;
    public final String hint;
    public final List<FollowUpButton> buttons;

    FollowUp(String title, String hint, FollowUpButton... buttons) {
      this.title = title;
      this.hint = hint;
      this.buttons = Collections.unmodifiableList(Arrays.asList(buttons));
    }
  }

  /** One code on one tile. */
  public static final class Action extends Control {
    public final Code code;
    public final boolean confirm;
    public final FollowUp followUp;

    Action(Code code, boolean confirm) {
      this(code, confirm, null);
    }

    Action(Code code, boolean confirm, FollowUp followUp) {
      super(String.format(Locale.US, "a%02x%02x", code.addr, code.cmd),
          code.label, code.caption, code.explanation, code.manual);
      this.code = code;
      this.confirm = confirm;
      this.followUp = followUp;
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

    Choice(String id, String title, String caption, String explanation, Manual manual, Option... options) {
      super(id, title, caption, explanation, manual);
      this.options = Collections.unmodifiableList(Arrays.asList(options));
    }

    Choice withManual(Manual m) {
      return new Choice(id, title, caption, explanation, m, options.toArray(new Option[0]));
    }
  }

  /** A level with step-down and step-up codes. tally: the app counts the steps it sent. */
  public static final class Stepper extends Control {
    public final Code down;
    public final Code up;
    public final boolean tally;

    Stepper(String id, String title, String caption, String explanation, Manual manual, Code down, Code up, boolean tally) {
      super(id, title, caption, explanation, manual);
      this.down = down;
      this.up = up;
      this.tally = tally;
    }

    Stepper withManual(Manual m) {
      return new Stepper(id, title, caption, explanation, m, down, up, tally);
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

    Preset(String id, String title, String caption, String explanation, Manual manual, Step... steps) {
      super(id, title, caption, explanation, manual);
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

    Keypad(String id, String title, Manual manual, Code... keys) {
      super(id, title, "", "", manual);
      this.keys = Collections.unmodifiableList(Arrays.asList(keys));
    }
  }

  /** The card that starts remote pass-through (the profile's keys map). */
  public static final class PassThrough extends Control {
    PassThrough(String title, String caption, String explanation, Manual manual) {
      super("pass", title, caption, explanation, manual);
    }
  }

  public static final class Note extends Control {
    Note(String text) {
      super("note", "", text, "", null);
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

  private static Manual man(String effect, String feedback) {
    return new Manual(effect, feedback, null);
  }

  private static Manual man(String effect, String feedback, String notes) {
    return new Manual(effect, feedback, notes);
  }

  private static Code sb(int cmd, String label, String caption, String explanation, Manual manual) {
    return new Code(0x00, cmd, label, caption, explanation, 0, null, false, manual);
  }

  private static Code tv(int cmd, String label, String caption, String explanation, Manual manual) {
    return new Code(0x04, cmd, label, caption, explanation, 0, null, false, manual);
  }

  private static Action act(Code c) {
    return new Action(c, false);
  }

  private static Action act(Code c, FollowUp followUp) {
    return new Action(c, false, followUp);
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
      "No EQ curve and no upmixing: you hear the source as it was mixed. With stereo content and Surround off, the bar plays plain 2.1.",
      man("Bypasses Vizio's EQ curve and stereo upmixing so the source plays as mixed. With stereo content and Surround Off, outputs pure 2.1 (no center or rears).",
          "2020+ bars (M512a-H6, V51-H6, V21-H8): all 12 LEDs stay unlit/dim. SB-series (SB3651-E6): 6 center LEDs flash/dim. Pressing Info speaks the active EQ mode.",
          "Recommended baseline for music and faithful 5.1/Atmos playback."));
  public static final Code EQ_MOVIE = sb(0x67, "EQ: Movie", "Cinema curve",
      "Vizio's movie preset: a cinema EQ curve. On 5.1 bars with Surround on, stereo is upmixed to simulated 5.1.",
      man("Vizio's default cinema EQ preset. With Surround On on 5.1 bars, stereo audio is upmixed to simulated 5.1 surround.",
          "6 center LEDs light solid white (3 unlit at top, 3 unlit at bottom) for a few seconds.",
          "Movie mode is active by default after a reset."));
  public static final Code EQ_MUSIC = sb(0x66, "EQ: Music", "Music curve",
      "Vizio's music preset: a music EQ curve. On 2020+ 5.1 bars with Surround on, stereo gets DTS Virtual:X processing.",
      man("Vizio's music EQ preset. On 2020+ 5.1 bars with Surround On, applies DTS Virtual:X processing to stereo; on SB3651-E6, plays 3.1 surround.",
          "6 center LEDs turn off (dark gap between the 3 unlit LEDs at top and bottom).",
          "Note: on compact XRS321 bars, 0x66 acts as a Movie ↔ Music toggle instead of a discrete Music code."));
  public static final Code EQ_GAME = sb(0xE1, "EQ: Game", "Game curve",
      "Vizio's game preset, tuned for game sound effects.",
      man("Tuned for video game effects and spatial cues on 2020+ bars (M-Series and V-Series). Older SB-series bars ignore this code.",
          "6 center LEDs flash/dim (3 unlit at top, 3 unlit at bottom)."));

  public static final Code VX_OFF = sb(0xA3, "Virtual:X Off", "No virtual height",
      "Turns DTS Virtual:X off: every input plays without simulated height or surround.",
      man("Disables DTS Virtual:X processing so inputs play without simulated overhead height or virtual surround.",
          "Center LEDs turn off (dark gap between the outer unlit LEDs at top and bottom).",
          "On 2020+ 5.1 bars, EQ Music with Surround On may still apply Virtual:X to stereo unless you also set EQ Direct."));
  public static final Code VX_ON = sb(0x85, "Virtual:X On", "Virtual height & width",
      "Turns DTS Virtual:X on: simulated overhead and surround sound on every input.",
      man("Enables DTS Virtual:X on all inputs to simulate overhead height and wider surround sound, even on stereo or 5.1 tracks without Atmos/DTS:X.",
          "Center LEDs light solid white (4–6 middle LEDs lit, outer LEDs unlit)."));
  public static final Code TRUVOL_OFF = sb(0x42, "TruVolume Off", "Full dynamics",
      "Turns DTS TruVolume off, so quiet and loud passages keep their full range. Vizio's own default is Off.",
      man("Disables DTS TruVolume loudness leveling so quiet passages and loud peaks keep their full dynamic range.",
          "Center LEDs turn off (dark gap between the outer unlit LEDs at top and bottom).",
          "Off is Vizio's factory default."));
  public static final Code TRUVOL_ON = sb(0x28, "TruVolume On", "Even out loudness",
      "Turns DTS TruVolume on: evens out volume jumps between shows, scenes and ads.",
      man("Enables DTS TruVolume: compresses sudden volume spikes (commercials, explosions) and lifts quiet dialogue for a steady volume level.",
          "Center LEDs light solid white (4–6 middle LEDs lit, outer LEDs unlit)."));
  public static final Code NIGHT_OFF = sb(0x62, "Night Mode Off", "Full bass",
      "Turns Night Mode off: full bass and dynamics.",
      man("Disables Night Mode so bass and dynamics play at full level.",
          "Center LEDs turn off (dark gap between the outer unlit LEDs at top and bottom)."));
  public static final Code NIGHT_ON = sb(0x61, "Night Mode On", "Quieter bass",
      "Lowers the bass for late-night listening. 2020+ bars switch it off again after a power cycle.",
      man("Reduces subwoofer and low-bass frequencies so sound carries less through walls at night.",
          "Center LEDs light solid white (4–6 middle LEDs lit, outer LEDs unlit).",
          "On 2020+ bars, Night Mode automatically resets to Off when the bar powers off/on."));

  static final Code SURR_ON = sb(0x23, "Surround On", "Rear speakers on",
      "Rear speakers play the surround channels: full 5.1 with Dolby and DTS content.",
      man("Turns rear surround speakers On for true 5.1/Atmos/DTS:X surround playback. With stereo content, Movie/Music EQ upmixes to the rears.",
          "4 center LEDs light solid white (4 unlit at top, 4 unlit at bottom).",
          "Note: Surround must be On before Surround Level can be adjusted."));
  static final Code SURR_OFF = sb(0x24, "Surround Off", "Rear speakers off",
      "Rear speakers off; the bar and sub play everything. Stereo in EQ Direct then comes out as plain 2.1.",
      man("Disables the rear satellite speakers so only the bar and subwoofer play. With EQ Direct and stereo content, outputs plain 2.1.",
          "4 center LEDs turn off (dark gap between the outer unlit LEDs).",
          "On 2020+ bars without EQ Direct, the bar applies DTS Virtual surround when Surround is Off."));
  static final Code SURR_DUAL = sb(0x9B, "Surround Dual", "Rears repeat front L/R",
      "Rear speakers repeat the front left and right channels: stereo all around the room.",
      man("Both rear speakers mirror the bar's front left and right channels for full-room stereo (useful for music).",
          "4 center LEDs flash/dim (4 unlit at top, 4 unlit at bottom)."));
  static final Code SURR_FRONT = sb(0xE2, "Surround Front", "Rears placed up front",
      "For rear speakers placed at the front of the room. A V-Series remote setting.",
      man("Front Surround Mode for rooms where the rear speakers are placed up front next to the sound bar (uses DTS Virtual:X).",
          "All 12 LEDs stay unlit/dim on the bar.",
          "Supported on V-Series and M-Series 2020+ 5.1 bars."));
  static final Code HEIGHT_ON = sb(0xF9, "Height On", "Up-firing speakers on",
      "The up-firing speakers play the height channels of Dolby Atmos and DTS:X. Only on bars that have them (M512a-H6, Elevate).",
      man("Enables the up-firing drivers (and rotating speakers on Elevate) for overhead height channels in Dolby Atmos and DTS:X.",
          "Center LEDs light solid white (4–6 middle LEDs lit, outer LEDs unlit).",
          "Ignored by bars without height speakers."));
  static final Code HEIGHT_OFF = sb(0xFA, "Height Off", "Up-firing speakers off",
      "The up-firing speakers go quiet and everything plays from ear level.",
      man("Turns off the up-firing height drivers so audio plays from ear level only.",
          "Center LEDs turn off (dark gap between the outer unlit LEDs)."));
  static final Code SPK_TEST = sb(0xAC, "Speaker test", "A voice per speaker",
      "A voice names each speaker in turn (front left, center, right, rears, heights), then the sub plays noise. Checks the wiring.",
      man("Plays a voice callout from each speaker in order (Left Front → Center → Right Front → Right Rear → Left Rear → Height speakers on Atmos bars) followed by subwoofer white noise.",
          "Voice prompts announce each channel; no special LED bar pattern.",
          "Requires voice prompts to be on (Power LED On on 2020+ bars)."));
  static final Code SUB_LINK = sb(0x87, "Pair subwoofer", "Wireless sub link",
      "Starts wireless pairing with the subwoofer. Use it when the sub's link light blinks.",
      man("Triggers Link mode on SB-series SmartCast bars to reconnect the wireless subwoofer or SmartCast app after a lost link.",
          "Single LED lights with a confirmation chime.",
          "If the subwoofer stays unlinked (slow blinking light on sub), hold Pairing on the back of the sub for 5 s (fast blink), then hold Power on the bar for 5 s until front LEDs flash 3 times."));

  private static final Manual MAN_BASS = man(
      "Adjusts bass tone one step down (−) or up (+). Hold OK to repeat.",
      "Two center LEDs lit = level 0 (flat). Lit LEDs move up toward the top as bass increases and down toward the bottom as it decreases.",
      "On 2.1/5.1 bars, Reset audio returns Bass to 0.");
  private static final Manual MAN_TREBLE = man(
      "Adjusts treble tone one step down (−) or up (+). Hold OK to repeat.",
      "Two center LEDs lit = level 0 (flat). Lit LEDs move up toward the top as treble increases and down toward the bottom as it decreases.");
  private static final Manual MAN_SUB = man(
      "Adjusts subwoofer level relative to the bar one step at a time. Hold OK to repeat.",
      "Two center LEDs lit = level 0. Lit LEDs move up as level rises and down as it falls.",
      "Per Vizio's manual, decreasing the subwoofer level all the way to the minimum turns/mutes the subwoofer off.");
  private static final Manual MAN_CENTER = man(
      "Adjusts center channel (dialogue) level in 5.1/Atmos mixes. Hold OK to repeat.",
      "Two center LEDs lit = level 0 (centered). Lit LEDs move up when raised and down when lowered.");
  private static final Manual MAN_DIALOGUE = man(
      "Adjusts vocal dialogue enhancement one step at a time. Hold OK to repeat.",
      "M512a-H6: bottom LED lit = 0 (off), moving upward as dialogue lift increases. V51-H6: two center LEDs = 0.");
  private static final Manual MAN_SURR_LVL = man(
      "Adjusts the volume level of the rear surround speakers. Hold OK to repeat.",
      "Two center LEDs lit = level 0. Lit LEDs move up as rear level rises and down as it falls.",
      "Surround must be set to On to hear or adjust the surround speaker level.");
  private static final Manual MAN_SURR_BAL = man(
      "Shifts balance between the left and right rear speakers for off-center seating. Hold OK to repeat.",
      "Two center LEDs lit = centered. Lit LEDs move up toward the top as balance shifts right, and down toward the bottom as balance shifts left.");
  private static final Manual MAN_HEIGHT_LVL = man(
      "Adjusts the up-firing height speaker level to match ceiling height and seating distance. Hold OK to repeat.",
      "Two center LEDs lit = level 0. Lit LEDs move up when raised and down when lowered.",
      "Applies only to bars with height channels (M512a-H6, Elevate).");
  private static final Manual MAN_AV_DELAY = man(
      "Adds or removes audio delay (lip sync) when sound arrives before the picture on screen.",
      "Bottom LED lit = 0 (no delay). Lit LEDs move upward toward the top as delay increases.");
  private static final Manual MAN_VOLUME = man(
      "Steps the sound bar's master volume down (−) or up (+). Hold OK to repeat.",
      "Front LEDs fill upward from the bottom as volume rises and drop as volume lowers, fading out a few seconds after adjusting.",
      "Your Fire TV remote's Volume buttons usually control this directly if Equipment Control is set up.");

  static final Code BASS_DN = sb(0x6A, "Bass −", "One step down", "Lowers the bass by one step.", MAN_BASS);
  static final Code BASS_UP = sb(0x6B, "Bass +", "One step up", "Raises the bass by one step.", MAN_BASS);
  static final Code TREBLE_DN = sb(0x68, "Treble −", "One step down", "Lowers the treble by one step.", MAN_TREBLE);
  static final Code TREBLE_UP = sb(0x69, "Treble +", "One step up", "Raises the treble by one step.", MAN_TREBLE);
  static final Code SUB_DN = sb(0x51, "Subwoofer −", "One step down", "Lowers the subwoofer level by one step.", MAN_SUB);
  static final Code SUB_UP = sb(0x4D, "Subwoofer +", "One step up", "Raises the subwoofer level by one step.", MAN_SUB);
  static final Code CENTER_DN = sb(0x6E, "Center −", "One step down", "Lowers the center speaker level by one step.", MAN_CENTER);
  static final Code CENTER_UP = sb(0x70, "Center +", "One step up", "Raises the center speaker level by one step.", MAN_CENTER);
  static final Code DIALOG_DN = sb(0xE0, "Dialogue −", "One step down", "Lowers dialogue enhancement by one step.", MAN_DIALOGUE);
  static final Code DIALOG_UP = sb(0xDF, "Dialogue +", "One step up", "Raises dialogue enhancement by one step.", MAN_DIALOGUE);
  static final Code SLVL_DN = sb(0x6C, "Surround level −", "One step down", "Lowers the rear speaker level by one step.", MAN_SURR_LVL);
  static final Code SLVL_UP = sb(0x6D, "Surround level +", "One step up", "Raises the rear speaker level by one step.", MAN_SURR_LVL);
  static final Code SBAL_DN = sb(0xB4, "Surround balance −", "One step", "Moves the rear speaker balance one step (Vizio's minus).", MAN_SURR_BAL);
  static final Code SBAL_UP = sb(0xB3, "Surround balance +", "One step", "Moves the rear speaker balance one step (Vizio's plus).", MAN_SURR_BAL);
  static final Code HLVL_DN = sb(0xA0, "Height level −", "One step down", "Lowers the up-firing speaker level by one step.", MAN_HEIGHT_LVL);
  static final Code HLVL_UP = sb(0xB0, "Height level +", "One step up", "Raises the up-firing speaker level by one step.", MAN_HEIGHT_LVL);
  static final Code AVD_DN = sb(0x71, "AV delay −", "Less delay", "Removes one step of audio delay (lip sync).", MAN_AV_DELAY);
  static final Code AVD_UP = sb(0xD6, "AV delay +", "More delay", "Adds one step of audio delay (lip sync).", MAN_AV_DELAY);
  public static final Code RESET_AUDIO = sb(0x80, "Reset audio", "Levels & effects to factory",
      "Resets the audio settings (EQ, effects, every level) to factory. Bluetooth pairings stay. All LEDs flash 3 times.",
      man("Resets all audio levels (bass, treble, sub, center, surround, dialogue, height, AV delay) and sound effects back to factory defaults. Paired Bluetooth devices and learned TV remotes stay.",
          "All 12 front LEDs flash 3 times to confirm.",
          "This app zeros its step counters when Reset audio is sent.")).resetting();
  static final Code RESET_ALL = sb(0x63, "Factory reset", "Erases everything",
      "Erases every setting, unpairs all Bluetooth devices and forgets learned TV remotes. All LEDs flash 3 times.",
      man("Full factory reset: erases all audio and system preferences, unpairs every Bluetooth device, and forgets any learned TV remotes.",
          "All 12 front LEDs flash 3 times and the bar resets.",
          "Manual button alternative on the bar itself: hold Bluetooth + Volume Down for 5 seconds.")).resetting();

  static final Code IN_ARC = sb(0x9A, "HDMI ARC / eARC", "Sound from the TV",
      "Plays the sound coming back from the TV over HDMI ARC or eARC: the usual input when the bar is cabled to the TV.",
      man("Switches directly to the HDMI ARC / eARC return channel from the TV without cycling.",
          "2020+ bars: bottom LED shows Magenta (and says \"HDMI eARC\"/\"ARC\" if voice prompts are on). Format LED on bottom flashes Green for Dolby Atmos, White for Dolby Audio, or Amber for DTS for 5 s.",
          "For Atmos/5.1 over ARC, set the TV's digital audio output to Passthrough / Auto rather than PCM."));
  static final Code IN_HDMI = sb(0xAB, "HDMI In", "Device plugged into the bar",
      "The bar's own HDMI input, for a player or PC plugged into the bar. Video passes through to the TV.",
      man("Switches directly to the bar's HDMI In port (for a PC, console, or player plugged straight into the sound bar, passing video to the TV).",
          "2020+ bars: bottom LED shows Yellow. Format LED flashes Green (Atmos), White (Dolby Audio/Digital+), or Amber (DTS) for 5 s when a stream starts.",
          "Supports lossless TrueHD Atmos / DTS:X / 5.1 LPCM directly without TV ARC limitations."));
  static final Code IN_OPT = sb(0xC8, "Optical", "TOSLINK",
      "The digital optical (TOSLINK) input.",
      man("Switches directly to the Digital Optical (TOSLINK) input.",
          "2020+ bars: bottom LED shows Red (format LED flashes White for Dolby Digital or Amber for DTS for 5 s). SB-series: Optical LED pair lights.",
          "If the LEDs flash rapidly with no sound, the TV is sending an unsupported digital format — change the TV's optical output to PCM or Dolby Digital."));
  static final Code IN_COAX = sb(0xC9, "Coaxial", "Digital coax",
      "The digital coaxial input (orange RCA jack).",
      man("Switches directly to the Digital Coaxial input (orange RCA jack on SB-series bars).",
          "Coaxial LED pair lights on the front LED bar; Dolby Digital indicator lights for 3–5 s when a Dolby signal is detected.",
          "If input LEDs flash rapidly with no sound, set the source's digital output to PCM."));
  static final Code IN_BT = sb(0x22, "Bluetooth", "Phone or computer",
      "Bluetooth audio from a paired phone, tablet or computer.",
      man("Switches directly to the Bluetooth input. A previously paired device within range reconnects automatically.",
          "2020+ bars: bottom LED shows Blue. SB-series: Bluetooth LED pair lights.",
          "To pair a new device, use Bluetooth pairing (0x6F) or hold the Bluetooth button on the bar for 3–5 s."));
  static final Code IN_USB = sb(0xA1, "USB", "Music files",
      "Plays audio files from a USB drive.",
      man("Switches directly to the USB port to play audio files (.WAV / .MP3, depending on model) from a flash drive.",
          "2020+ bars: bottom LED shows Orange. SB-series: top USB LED pair lights.",
          "Use Play/Pause, Previous track, and Next track in Power & volume to control playback."));
  static final Code IN_AUX = sb(0xB1, "AUX", "3.5 mm analog",
      "The 3.5 mm analog input.",
      man("Switches directly to the 3.5 mm (or stereo RCA) analog AUX input.",
          "2020+ bars: bottom LED shows Green. SB-series: bottom AUX 1 LED pair lights."));
  static final Code IN_AUXVA = sb(0xB2, "AUX VA", "Voice-assistant jack",
      "The 3.5 mm input meant for a voice-assistant speaker such as an Echo Dot.",
      man("Switches directly to the 3.5 mm AUX VA voice-assistant input on 2020+ bars.",
          "Bottom LED shows Violet.",
          "When Auto VA is active, the bar can duck playback automatically when the connected assistant speaks."));
  static final Code IN_AUX2 = sb(0xB2, "AUX 2", "Second analog input",
      "The second analog input on bars that have two.",
      man("Switches directly to the second analog input (AUX 2) on SB-series bars.",
          "LEDs 3–4 (second pair from bottom) light on the front bar."));
  static final Code IN_LAST = sb(0xAA, "Previous input", "Back to the last one",
      "Switches back to the input you were using before.",
      man("Jumps straight back to whichever input was active before the current one.",
          "The bar shows the previous input's LED color or position (and speaks its name if voice prompts are on)."));
  static final Code IN_SEARCH = sb(0xEA, "Input search", "Find the active input",
      "Scans the inputs and stops at the first one with a signal, like holding INPUT.",
      man("Runs automatic input detection (same as holding INPUT on the remote for 3–4 s): scans every input and locks onto the first active audio signal.",
          "LEDs cycle through inputs until a signal is found, then show that input's color (Green AUX, Violet AUX VA, Red Optical, Yellow HDMI In, Magenta HDMI ARC)."));
  static final Code BT_PAIR = sb(0x6F, "Bluetooth pairing", "Pair a new device",
      "Puts the bar into Bluetooth pairing mode so a new phone or computer can connect.",
      man("Makes the sound bar discoverable over Bluetooth for up to 15 minutes so a new phone, tablet, or PC can pair.",
          "All 12 LEDs sweep continuously from bottom to top and back again until a device pairs, then stop flashing.",
          "Some bars power down automatically if no device pairs within 15 minutes."));

  static final Code POWER = sb(0x40, "Power", "On / standby",
      "Turns the bar on, or back to standby.",
      man("Toggles power between On and Standby.",
          "Front LEDs briefly light on power-up; Power LED stays dimly lit when on (unless Power LED Off is set) and turns off in standby.",
          "On 2020+ bars, Night Mode resets to Off whenever the bar powers off/on."));
  static final Code VOL_DN = sb(0x45, "Volume −", "One step down", "Turns the bar's own volume down one step.", MAN_VOLUME);
  static final Code VOL_UP = sb(0x41, "Volume +", "One step up", "Turns the bar's own volume up one step.", MAN_VOLUME);
  static final Code MUTE = sb(0x48, "Mute", "On / off", "Mutes or unmutes the bar.",
      man("Toggles Mute on or off.",
          "Current volume LEDs flash slowly while muted; pressing Volume +/− or Mute again unmutes."));
  static final Code PLAY = sb(0x8E, "Play / pause", "Bluetooth & USB",
      "Play or pause for Bluetooth and USB audio. In the bar's own menu it is OK.",
      man("Plays or pauses Bluetooth / USB audio playback, and acts as OK/Enter in the sound bar's on-remote menus.",
          "No dedicated LED change during playback."));
  static final Code PREV = sb(0x8A, "Previous track", "Bluetooth & USB",
      "Previous track for Bluetooth and USB audio.",
      man("Skips to the previous track on Bluetooth or USB audio (and steps settings down when navigating the bar's menu).",
          "No dedicated LED change during playback."));
  static final Code NEXT = sb(0x8B, "Next track", "Bluetooth & USB",
      "Next track for Bluetooth and USB audio.",
      man("Skips to the next track on Bluetooth or USB audio (and steps settings up when navigating the bar's menu).",
          "No dedicated LED change during playback."));

  public static final Code INFO = sb(0x1B, "Info", "Bar says input & format",
      "The bar says its current input and the audio format playing, and shows them on its LEDs. Needs voice prompts on.",
      man("Has the bar verbally announce its active input, EQ/audio state, and incoming audio format while lighting the matching LEDs.",
          "Bottom LED shows the input color and audio format color (Green = Atmos, White = Dolby Audio, Amber = DTS for 5 s).",
          "Requires voice prompts enabled (Power LED On on 2020+ bars). Great for verifying whether Pure sound is in Direct and what format the source is sending."));
  static final Code ECO_OFF = sb(0x27, "EcoPower Off", "Stay on",
      "Auto-standby off: the bar stays on through silence.",
      man("Disables EcoPower auto-standby so the sound bar stays powered on even during long silence until you turn it off.",
          "Center LEDs turn off (dark gap between the outer 3 unlit LEDs at top and bottom).",
          "Recommended if you cast audio or wake via CEC/ARC and don't want the bar sleeping mid-pause. Default on 2020+ bars is Off."));
  static final Code ECO_ON = sb(0x26, "EcoPower On", "Auto-standby",
      "Auto-standby on: the bar goes to standby by itself after a while with no audio.",
      man("Enables EcoPower auto-standby: the bar shuts itself off automatically after a period of inactivity with no audio signal.",
          "6 center LEDs light solid white (3 unlit at top, 3 unlit at bottom).",
          "Manual button alternative: hold Power + Volume Down on the bar for 5 s."));
  static final Code LED_ON = sb(0x20, "Power LED On", "LED & voice prompts on",
      "Turns the power LED and the bar's voice prompts on.",
      man("Turns the front power indicator LED and spoken voice announcements (Info, Speaker test, input names) back On.",
          "M512a-H6: 6 center LEDs light solid white. V51-H6: bottom LED lights solid."));
  static final Code LED_OFF = sb(0x21, "Power LED Off", "LED & voice prompts off",
      "Turns the power LED and the bar's voice prompts off.",
      man("Hides the front power indicator LED when idle and also disables spoken voice notifications on 2020+ bars (including M512a-H6).",
          "M512a-H6: 6 center LEDs turn off. V51-H6: bottom LED turns off.",
          "If Info or Speaker test stops speaking, switch Power LED back On."));
  static final Code VZTV_ON = sb(0x1E, "Vizio TV remote On", "Listen to a Vizio TV remote",
      "Lets a Vizio TV remote turn the bar on (with TV Volume Up) and change its volume.",
      man("Allows a Vizio TV's IR remote to wake the sound bar (via TV Volume Up) and control its volume and mute.",
          "Center LEDs light solid white (4–6 middle LEDs lit, outer LEDs unlit).",
          "Manual button alternative: hold Power + Volume Up on the bar for 5 s."));
  static final Code VZTV_OFF = sb(0x1F, "Vizio TV remote Off", "Ignore Vizio TV remotes",
      "The bar ignores Vizio TV remotes.",
      man("Makes the sound bar ignore Vizio TV remote IR volume/power signals (useful if a Vizio TV is nearby and you control volume over HDMI ARC/CEC or another remote).",
          "Center LEDs turn off (dark gap between outer unlit LEDs)."));

  // Compact and older bars (XRS321 remote, VHT) use toggles instead of discrete on/off codes.
  static final Code L_EQ = sb(0x66, "EQ", "Movie ↔ Music toggle",
      "Toggles EQ Movie ↔ Music (Movie is default). Center LEDs lit = Movie, off = Music.",
      man("Rotating/back-and-forth toggle between Movie mode (default, cinema/dialogue curve) and Music mode.",
          "• 12-LED bars (SB3821-D6/C6, SB3220n-F6): Movie = 4 center LEDs solid · Music = 4 center LEDs dark/off.\n"
          + "• 15-LED center bars (SB362An-F6): Movie = 5 center LEDs solid · Music = 5 center LEDs dark/off.\n"
          + "• Single-LED bars (SB2020n-G6/H6): High-tone double beep = Movie · Low-tone double beep = Music.",
          "Movie mode is active by default. Note: 0x66 is discrete Music on 2015+ full-remote bars, but acts as the EQ toggle on XRS321 compact bars."));
  static final Code L_TRUVOL = sb(0x4C, "TruVolume", "Toggle On ↔ Off",
      "Toggles DTS TruVolume On ↔ Off (evens out loud ads and quiet dialogue). Center LEDs lit = On, off = Off.",
      man("Back-and-forth toggle between TruVolume On and Off. When On, DTS TruVolume smooths out loud commercials/explosions and lifts quiet dialogue. When Off, full dynamic range plays untouched.",
          "• 12-LED bars (SB3821-D6/C6, SB3220n-F6, S3821w-C0): On = 4 center LEDs solid (4 unlit each end) · Off = 4 center LEDs dark/off.\n"
          + "• 15-LED center bars (SB362An-F6): On = 5 center LEDs solid · Off = 5 center LEDs dark/off.\n"
          + "• Single-LED bars (SB2020n-G6/H6): High-tone double beep = On · Low-tone double beep = Off.\n"
          + "• VHT510: Position 3 SRS LED Blue = On · Off = Off.",
          "Because this is a blind toggle (not discrete On/Off), watch the center LEDs or listen for the beep tone after pressing OK."));
  static final Code L_SURROUND = sb(0x50, "TruSurround / Virtual:X", "Toggle On ↔ Off",
      "Toggles TruSurround / Virtual:X On ↔ Off (virtual surround vs stereo). Center LEDs lit = On, off = Off.",
      man("Back-and-forth toggle between virtual surround On and Off (DTS TruSurround on SB3821/S3821w, DTS Virtual:X on SB362An/SB2020n). When On, simulates wider surround (and height on Virtual:X models). When Off, plays plain 2.0/2.1 stereo.",
          "• 12-LED bars (SB3821-D6/C6, SB3220n-F6, S3821w-C0): On = 4 center LEDs solid · Off = 4 center LEDs dark/off.\n"
          + "• 15-LED center bars (SB362An-F6): On = 5 center LEDs solid · Off = 5 center LEDs dark/off.\n"
          + "• Single-LED bars (SB2020n-G6/H6): High-tone double beep = On · Low-tone double beep = Off.\n"
          + "• VHT510: Position 2 SRS LED cycles Blue (TruSurround HD) → Orange (WOW HD) → Off.",
          "Turn Off if dialogue or music sounds echoey or phasey."));
  static final Code L_BASS = sb(0x02, "Bass", "Opens − / + pop-up",
      "Opens Bass adjust mode and pops up − / + buttons right here before it times out. Center LEDs = 0.",
      man("Enters Bass adjustment mode (does not change bass by itself). A pop-up opens with Lower (Previous track, 0x8A) and Raise (Next track, 0x8B) buttons so you can adjust immediately while the Bass LEDs are showing (also found in Power & volume).",
          "• 12-LED bars (SB3821-D6/C6, SB3220n-F6, S3821w-C0): Two center LEDs lit = level 0. Moves up/right as bass rises, down/left as it drops.\n"
          + "• 15-LED center bars (SB362An-F6): Three center LEDs lit = level 0.\n"
          + "• Single-LED bars (SB2020n-G6/H6): Medium single beep = mid (0) · High double beep = max · Low double beep = min.",
          "On 2.1 bars like SB362An/SB2020n, adjusting Bass also adjusts the wireless subwoofer level. If the bar times out, press Re-send Bass in the pop-up."));
  static final Code L_TREBLE = sb(0x03, "Treble", "Opens − / + pop-up",
      "Opens Treble adjust mode and pops up − / + buttons right here before it times out. Center LEDs = 0.",
      man("Enters Treble adjustment mode (does not change treble by itself). A pop-up opens with Lower (Previous track, 0x8A) and Raise (Next track, 0x8B) buttons so you can adjust immediately while the Treble LEDs are showing (also found in Power & volume).",
          "• 12-LED bars (SB3821-D6/C6, SB3220n-F6, S3821w-C0): Two center LEDs lit = level 0. Moves up/right as treble rises, down/left as it drops.\n"
          + "• 15-LED center bars (SB362An-F6): Three center LEDs lit = level 0.\n"
          + "• Single-LED bars (SB2020n-G6/H6): Medium single beep = mid (0) · High double beep = max · Low double beep = min.",
          "If you wait too long before pressing Lower/Raise, the bar exits Treble mode back to normal — press Re-send Treble in the pop-up to enter it again."));
  static final Code L_INPUT = sb(0x44, "Input", "Cycle inputs",
      "Steps forward to the next input (rotating cycle). LED bar position or color shows the active input.",
      man("Rotating toggle: each press advances one input and wraps back to the first input at the end of the list. (Holding INPUT for 3–4 s on the original remote enables auto input search; instant IR sends one step.)",
          "• 12-LED bars (SB3821-D6/C6, SB3220n-F6, S3821w-C0) — pairs of 2 LEDs bottom→top (or left→right):\n"
          + "  1–2: AUX 1 (RCA) · 3–4: AUX 2 (3.5 mm) · 5–6: Coaxial · 7–8: Optical · 9–10: Bluetooth · 11–12: USB\n"
          + "• 15-LED center bars (SB362An-F6) — groups of 3 LEDs left→right:\n"
          + "  1–3: AUX (3.5 mm) · 4–6: Optical · 7–9: Bluetooth · 10–12: USB\n"
          + "• Single-LED bars (SB2020n-G6/H6): Green = AUX · Amber = Optical · Blue = Bluetooth · Magenta = USB\n"
          + "• VHT215 / VHT510: VHT215 shows input name on display (HDMI 1/2/ARC, Optical, Coax, Analog); VHT510 flashes arc bar 1 (IN), 2 (Optical), or 3 (iPod).",
          "Rapidly flashing input LEDs on Optical/Coaxial mean an unsupported digital bitstream — set the TV's audio output to PCM. On SB3821/SB3220n/SB362An, the bottom Dolby LED lights for 3 s when Dolby Digital is detected."));

  static final Code L_BT = IN_BT.withManual(man(
      "Switches straight to Bluetooth audio without stepping through the input cycle. Any paired device in range reconnects automatically.",
      "• 12-LED bars: LEDs 9–10 light.\n• 15-LED bars (SB362An-F6): LEDs 7–9 light.\n• Single-LED (SB2020n): Blue LED.",
      "To pair a brand-new phone/computer on a compact bar, hold the physical Bluetooth button on the bar for 3–5 s until the LEDs sweep bottom-to-top and back (discoverable for 15 min)."));
  static final Code L_MUTE = MUTE.withManual(man(
      "Mutes or unmutes the sound bar.",
      "Current volume LEDs flash slowly while muted (on VHT510, the indicator arc blinks for 5 s, then turns off)."));
  static final Code L_PREV = PREV.withManual(man(
      "Skips to the previous track in Bluetooth/USB playback — AND acts as Decrease (−) right after pressing Bass or Treble.",
      "During Bluetooth/USB playback, skips back a track. While Bass or Treble LEDs are active, steps that level down by one."));
  static final Code L_NEXT = NEXT.withManual(man(
      "Skips to the next track in Bluetooth/USB playback — AND acts as Increase (+) right after pressing Bass or Treble.",
      "During Bluetooth/USB playback, skips ahead a track. While Bass or Treble LEDs are active, steps that level up by one."));

  // ---------------------------------------------------------------------------------------------
  // Shared sound bar controls

  private static Choice eqChoice(boolean withGame) {
    Manual m = withGame
        ? man("Discrete EQ preset selection (unlike older bars, each button jumps straight to that preset).",
            "• Movie (default): 6 center LEDs solid white.\n• Music: 6 center LEDs off (dark gap).\n• Direct: all 12 LEDs unlit/dim.\n• Game: 6 center LEDs flash/dim.",
            "Direct is the only preset with zero EQ curve and no stereo upmixing.")
        : man("Discrete EQ preset selection (Direct, Movie, or Music).",
            "• Movie (default): 6 center LEDs solid white.\n• Music: 6 center LEDs off (dark gap).\n• Direct: 6 center LEDs flash/dim.",
            "Direct is the only preset with zero EQ curve and no stereo upmixing.");
    return withGame
        ? new Choice("eq", "EQ mode", "Sound preset",
            "Vizio's EQ presets. Direct is the only one without an EQ curve or upmixing.", m,
            opt("Direct", EQ_DIRECT), opt("Movie", EQ_MOVIE), opt("Music", EQ_MUSIC), opt("Game", EQ_GAME))
        : new Choice("eq", "EQ mode", "Sound preset",
            "Vizio's EQ presets. Direct is the only one without an EQ curve or upmixing.", m,
            opt("Direct", EQ_DIRECT), opt("Movie", EQ_MOVIE), opt("Music", EQ_MUSIC));
  }

  private static final Choice VIRTUAL_X = new Choice("vx", "Virtual:X", "DTS virtual surround & height",
      "DTS Virtual:X simulates height and surround speakers with processing.",
      man("Turns DTS Virtual:X processing Off or On across all inputs.",
          "• On: center 4–6 LEDs light solid white.\n• Off: center 4–6 LEDs turn off (dark gap between outer unlit LEDs).",
          "On 2020+ 5.1 bars, EQ Music with Surround On also applies Virtual:X to stereo."),
      opt("Off", VX_OFF), opt("On", VX_ON));
  private static final Choice TRUVOLUME = new Choice("truvol", "TruVolume", "DTS loudness leveling",
      "DTS TruVolume squeezes the dynamic range so the volume stays even.",
      man("Turns DTS TruVolume loudness leveling Off or On. On evens out loud ads/peaks and quiet speech; Off keeps full dynamics.",
          "• On: center 4–6 LEDs light solid white.\n• Off: center 4–6 LEDs turn off (dark gap between outer unlit LEDs).",
          "Vizio's factory default is Off."),
      opt("Off", TRUVOL_OFF), opt("On", TRUVOL_ON));
  private static final Choice NIGHT = new Choice("night", "Night mode", "Less bass, late at night",
      "Night Mode lowers the bass so it doesn't carry through walls.",
      man("Turns Night Mode Off or On to tame deep bass and loud transients late at night.",
          "• On: center 4–6 LEDs light solid white.\n• Off: center 4–6 LEDs turn off (dark gap between outer unlit LEDs).",
          "On 2020+ bars, Night Mode resets back to Off after a power cycle."),
      opt("Off", NIGHT_OFF), opt("On", NIGHT_ON));
  private static final Choice HEIGHT = new Choice("height", "Height speakers", "Up-firing Atmos drivers",
      "The up-firing speakers on M512a-H6 and Elevate. Other bars ignore this.",
      man("Turns the up-firing height speakers On or Off for Dolby Atmos and DTS:X content (M512a-H6, Elevate).",
          "• On: center 4–6 LEDs light solid white.\n• Off: center 4–6 LEDs turn off (dark gap between outer unlit LEDs).",
          "Ignored by bars without height drivers."),
      opt("On", HEIGHT_ON), opt("Off", HEIGHT_OFF));
  private static final Choice ECO = new Choice("eco", "EcoPower", "Auto-standby on silence",
      "Whether the bar goes to standby by itself when no audio plays for a while.",
      man("Controls auto-standby after prolonged silence. Off keeps the bar awake permanently; On powers it down after inactivity.",
          "• On: center 6 LEDs light solid white.\n• Off: center 6 LEDs turn off (dark gap).",
          "Default on 2020+ bars is Off. Keep Off if CEC/ARC wakeups or casting miss the first few seconds."),
      opt("Off", ECO_OFF), opt("On", ECO_ON));
  private static final Choice LED = new Choice("led", "Power LED & voice", "Front LED and spoken prompts",
      "On 2020+ bars this one setting covers both the power LED and the voice prompts.",
      man("Turns the front Power LED and spoken voice prompts On or Off on 2020+ bars.",
          "• M512a-H6: On = center 6 LEDs solid · Off = center 6 LEDs off.\n• V51-H6: On = bottom LED solid · Off = bottom LED off.",
          "Turning Power LED Off also silences spoken Info and Speaker test announcements."),
      opt("On", LED_ON), opt("Off", LED_OFF));
  private static final Choice VZTV = new Choice("vztv", "Vizio TV remote", "Bar follows a Vizio TV remote",
      "Whether a Vizio TV remote can wake the bar and change its volume.",
      man("Enables or disables control from a Vizio TV's own IR remote (TV Volume Up wakes the bar and Vol/Mute control it).",
          "• On: center 4–6 LEDs light solid white.\n• Off: center 4–6 LEDs turn off (dark gap)."),
      opt("On", VZTV_ON), opt("Off", VZTV_OFF));

  private static Stepper level(String id, String title, String caption, String explanation, Manual manual, Code down, Code up) {
    return new Stepper(id, title, caption, explanation, manual, down, up, true);
  }

  private static final Stepper BASS = level("bass", "Bass", "Tone",
      "Bass tone control, one step per press. The bar's LEDs show the level: the two center LEDs are 0.", MAN_BASS, BASS_DN, BASS_UP);
  private static final Stepper TREBLE = level("treble", "Treble", "Tone",
      "Treble tone control, one step per press. The bar's LEDs show the level: the two center LEDs are 0.", MAN_TREBLE, TREBLE_DN, TREBLE_UP);
  private static final Stepper SUB = level("sub", "Subwoofer", "Level",
      "Subwoofer level relative to the bar. The two center LEDs are 0.", MAN_SUB, SUB_DN, SUB_UP);
  private static final Stepper CENTER = level("center", "Center", "Level",
      "Center speaker level, mostly dialogue in 5.1 content. The two center LEDs are 0.", MAN_CENTER, CENTER_DN, CENTER_UP);
  private static final Stepper DIALOGUE = level("dialogue", "Dialogue", "Voice boost",
      "Dialogue enhancement: lifts the voice range. The bottom LED is 0 (off).", MAN_DIALOGUE, DIALOG_DN, DIALOG_UP);
  private static final Stepper SURR_LEVEL = level("surrlvl", "Surround level", "Rear speakers",
      "Rear speaker level. Surround must be on.", MAN_SURR_LVL, SLVL_DN, SLVL_UP);
  private static final Stepper SURR_BAL = level("surrbal", "Surround balance", "Rear left vs right",
      "Balance between the left and right rear speakers, for an off-center seat.", MAN_SURR_BAL, SBAL_DN, SBAL_UP);
  private static final Stepper HEIGHT_LEVEL = level("heightlvl", "Height level", "Up-firing speakers",
      "Up-firing speaker level, to suit the ceiling height and how far away you sit.", MAN_HEIGHT_LVL, HLVL_DN, HLVL_UP);
  private static final Stepper AV_DELAY = level("avdelay", "AV delay", "Lip sync",
      "Holds the sound back when it arrives before the picture. The bottom LED is no delay.", MAN_AV_DELAY, AVD_DN, AVD_UP);
  private static final Stepper VOLUME = new Stepper("volume", "Volume", "The bar's own volume",
      "The bar's own volume. Your Fire TV remote's volume buttons may already do this.", MAN_VOLUME, VOL_DN, VOL_UP, false);
  private static final Stepper SUB_PLAIN = new Stepper("sub", "Subwoofer", "Level (VHT bars)",
      "Subwoofer level, on bars that have a level button for it.",
      man("Discrete Subwoofer − / + steps for VHT and 2015+ bars.",
          "Two center LEDs = 0 on LED-bar models (minimum mutes the sub). VHT215 displays level on screen; VHT510 updates its arc.",
          "Compact XRS321-D bars (like SB3821-D6) adjust subwoofer via Bass or their own remote's SUB + Prev/Next rather than discrete codes."),
      SUB_DN, SUB_UP, false);

  private static final Note LEVELS_NOTE = new Note(
      "The number counts the steps this app sent since its last Reset audio. The bar's LEDs show the real level.");

  private static final Preset PURE_SOUND = new Preset("pure", "Pure sound", "Every Vizio effect off",
      "Turns off all of Vizio's sound processing: EQ Direct, Virtual:X off, TruVolume off, Night Mode off. Levels and Bluetooth pairings stay.",
      man("Sends 4 discrete off/flat codes in sequence: EQ Direct → Virtual:X Off → TruVolume Off → Night Mode Off. Keeps channel levels and Bluetooth pairings intact.",
          "Center LEDs turn off for each disabled effect, and EQ Direct leaves all 12 LEDs unlit/dim.",
          "Run this whenever audio sounds over-processed, compressed, or bass-shy."),
      st(EQ_DIRECT, "EQ Direct"), st(VX_OFF, "Virtual:X off"), st(TRUVOL_OFF, "TruVolume off"), st(NIGHT_OFF, "Night off"));
  private static final Preset CLEAN_SLATE = new Preset("clean", "Clean slate", "Factory audio, then Pure sound",
      "Resets the audio settings to factory (every level to 0, pairings kept), waits 2 s, applies Pure sound, then the bar announces its input.",
      man("Sends Reset audio (zeroes all levels/trims without erasing Bluetooth pairings), pauses 2 s for the bar to finish resetting, sends Pure sound (EQ Direct, Virtual:X Off, TruVolume Off, Night Off), then triggers Info.",
          "All 12 LEDs flash 3 times on Reset audio, then turn off for Pure sound, and finally Info speaks the active input and format aloud (if voice prompts are On).",
          "Also resets this app's level counters back to 0."),
      st(RESET_AUDIO, "Reset audio", 2000L), st(EQ_DIRECT, "EQ Direct"), st(VX_OFF, "Virtual:X off"),
      st(TRUVOL_OFF, "TruVolume off"), st(NIGHT_OFF, "Night off"), st(INFO, "Info"));
  private static final Preset LATE_NIGHT = new Preset("late", "Late night", "Quieter bass, even volume",
      "Night Mode on and TruVolume on: less bass and fewer sudden jumps in volume. Pure sound undoes it.",
      man("Turns Night Mode On (cuts deep bass) and DTS TruVolume On (levels loud spikes and boosts quiet speech).",
          "Center LEDs light solid white for both settings.",
          "Night Mode turns off automatically after a power cycle on 2020+ bars; Pure sound turns both off immediately."),
      st(NIGHT_ON, "Night on"), st(TRUVOL_ON, "TruVolume on"));
  private static final Preset PURE_SOUND_CLASSIC = new Preset("pure", "Pure sound", "Every Vizio effect off",
      "Turns off Vizio's sound processing: EQ Direct, TruVolume off, Night Mode off. Levels and Bluetooth pairings stay.",
      man("Sends 3 discrete codes in sequence: EQ Direct → TruVolume Off → Night Mode Off. Keeps channel levels and Bluetooth pairings intact.",
          "Center LEDs turn off for TruVolume/Night Mode, and flash/dim for EQ Direct."),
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
                  man("Selects how the rear surround speakers behave: On (discrete surround), Off (rears disabled), Dual (mirror front L/R), or Front (rears placed up front).",
                      "• On: 4 center LEDs solid white.\n• Off: 4 center LEDs off (dark gap).\n• Dual: 4 center LEDs flash/dim.\n• Front: all 12 LEDs unlit/dim.",
                      "Surround must be On before Surround Level can be adjusted."),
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
                  LATE_NIGHT.manual,
                  st(NIGHT_ON, "Night on"), st(TRUVOL_ON, "TruVolume on"))),
          new Category("sound", "Sound", "The effects Vizio only puts on its remote", Icon.SOUND,
              eqChoice(false), TRUVOLUME, NIGHT),
          new Category("speakers", "Speakers", "Rear speakers and the wireless sub", Icon.SPEAKERS,
              new Choice("surround", "Surround", "Rear speakers",
                  "Whether the rear speakers play.",
                  man("Turns the rear satellite speakers On or Off. With EQ Direct and Surround Off, plays plain 2.1.",
                      "• On: 4 center LEDs solid white.\n• Off: 4 center LEDs off (dark gap).",
                      "Surround must be On before Surround Level can be adjusted."),
                  opt("On", SURR_ON), opt("Off", SURR_OFF)),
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
              act(L_EQ), act(L_TRUVOL), act(L_SURROUND),
              act(L_BASS, new FollowUp("Bass adjust mode",
                  "Press − or + while the bar's Bass LEDs are lit (center LEDs = 0). Hold OK to repeat; if it times out, press Re-send Bass.",
                  new FollowUpButton("−  Lower", "Previous track", L_PREV, true),
                  new FollowUpButton("+  Raise", "Next track", L_NEXT, true))),
              act(L_TREBLE, new FollowUp("Treble adjust mode",
                  "Press − or + while the bar's Treble LEDs are lit (center LEDs = 0). Hold OK to repeat; if it times out, press Re-send Treble.",
                  new FollowUpButton("−  Lower", "Previous track", L_PREV, true),
                  new FollowUpButton("+  Raise", "Next track", L_NEXT, true))),
              SUB_PLAIN),
          new Category("inputs", "Inputs", "Input and Bluetooth", Icon.INPUTS,
              act(L_INPUT), act(L_BT)),
          new Category("power", "Power & volume", "Power, volume and Bluetooth/USB playback", Icon.POWER,
              act(POWER), act(L_MUTE), VOLUME, act(PLAY), act(L_PREV), act(L_NEXT))),
      Collections.<Key, Code>emptyMap());

  // ---------------------------------------------------------------------------------------------
  // TVs, NEC address 0x04 (Flipper-IRDB: V405-H19, V705-G1, M70Q6-J03, D43-C1, E70U-D3, E190VA,
  // XRT122/136 remotes, and the VIZIO "Discrete" list for power on/off and HDMI 4).

  static final Code TV_POWER = tv(0x08, "Power", "On / off toggle", "Turns the TV on or off, like the remote's power button.",
      man("Toggles TV power On ↔ Standby.", "TV power indicator light turns on/off and screen wakes or sleeps.",
          "Prefer discrete Power on (0x2A) / Power off (0x25) in automations so an already-on TV doesn't turn off."));
  static final Code TV_ON = tv(0x2A, "Power on", "Discrete on", "Turns the TV on, and does nothing if it is already on.",
      man("Discrete Power On: wakes the TV if asleep and does nothing if already powered on.", "TV wakes and displays the active input."));
  static final Code TV_OFF = tv(0x25, "Power off", "Discrete off", "Turns the TV off, and does nothing if it is already off.",
      man("Discrete Power Off: puts the TV into standby if on and does nothing if already off.", "Screen powers down; standby power LED turns off or dims."));
  static final Code TV_INPUT = tv(0x2F, "Input", "Input list", "Opens the input list and steps through it.",
      man("Opens the on-screen Input list and steps to the next input on each press.",
          "On-screen input picker highlights the next port and switches after ~1–2 s (or press OK).",
          "Use the direct HDMI 1–4 tiles to jump straight to a port without cycling."));
  static final Code TV_HDMI1 = tv(0x81, "HDMI 1", "Direct", "Switches straight to HDMI 1.",
      man("Switches directly to HDMI 1 without opening the input menu.", "On-screen input banner shows HDMI-1 and resolution."));
  static final Code TV_HDMI2 = tv(0x82, "HDMI 2", "Direct", "Switches straight to HDMI 2.",
      man("Switches directly to HDMI 2 without opening the input menu.", "On-screen input banner shows HDMI-2 and resolution."));
  static final Code TV_HDMI3 = tv(0x83, "HDMI 3", "Direct", "Switches straight to HDMI 3.",
      man("Switches directly to HDMI 3 without opening the input menu.", "On-screen input banner shows HDMI-3 and resolution."));
  static final Code TV_HDMI4 = tv(0x84, "HDMI 4", "Direct", "Switches straight to HDMI 4, on TVs that have one.",
      man("Switches directly to HDMI 4 on sets with a fourth HDMI port.", "On-screen input banner shows HDMI-4 and resolution."));
  static final Code TV_COMP = tv(0x71, "Component / AV", "Older TVs", "Switches straight to the component / AV input on TVs that have one.",
      man("Switches directly to the Component / Composite AV analog input on older Vizio TVs.", "On-screen banner shows COMP or AV."));
  static final Code TV_MEDIA = tv(0xF0, "USB / media", "Media player", "Opens the USB media player on TVs that have one.",
      man("Opens the TV's built-in USB media browser (photos, music, video).", "Displays the USB Media Player screen."));
  private static final Manual MAN_TV_VOL = man("Steps the TV's internal speaker volume down (−) or up (+).",
      "On-screen volume bar appears and moves down or up (if TV speakers are enabled).");
  static final Code TV_VOL_DN = tv(0x03, "Volume −", "One step down", "Turns the TV volume down one step.", MAN_TV_VOL);
  static final Code TV_VOL_UP = tv(0x02, "Volume +", "One step up", "Turns the TV volume up one step.", MAN_TV_VOL);
  static final Code TV_MUTE = tv(0x09, "Mute", "On / off", "Mutes or unmutes the TV.",
      man("Toggles TV audio Mute On ↔ Off.", "On-screen Mute icon appears or clears."));
  static final Code TV_PIC = tv(0x67, "Picture mode", "Next preset", "Steps through the picture modes (Calibrated, Standard, Vivid, Game and so on).",
      man("Cycles through the TV's Picture Mode presets (Standard, Calibrated, Calibrated Dark, Vivid, Game, Computer — varies by model).",
          "Shows a Picture Mode banner on screen as each press advances to the next preset."));
  static final Code TV_ASPECT = tv(0x77, "Aspect / wide", "Next zoom", "Steps through the aspect ratio modes (Normal, Stretch, Panoramic, Zoom).",
      man("Cycles picture scaling / aspect ratio modes (Normal, Wide, Panoramic, Zoom).",
          "Shows the selected Aspect Ratio banner on screen. Normal keeps 1:1 uncropped framing."));
  static final Code TV_CC = tv(0x39, "Captions", "CC on / off", "Turns closed captions on or off.",
      man("Toggles closed captions On ↔ Off (or steps CC modes on older models).", "Shows CC On / Off banner on screen."));
  static final Code TV_SLEEP = tv(0x0E, "Sleep timer", "Older TVs", "Steps through the sleep timer on TVs with a Sleep button.",
      man("Cycles the TV's auto-sleep timer intervals (e.g. Off → 30 → 60 → 90 → 120 min) on models that support it.",
          "Shows remaining sleep timer banner on screen."));
  static final Code TV_MENU = tv(0x4F, "Settings", "TV menu", "Opens the TV's settings menu: picture, audio, inputs, system. Most models from 2016 on.",
      man("Opens the main Settings menu on SmartCast and 2016+ Vizio TVs (Picture, Audio, Timers, Network, System, All Settings).",
          "Displays the TV's Settings overlay. Use Remote pass-through in this category to navigate inside it."));
  static final Code TV_MENU_OLD = tv(0x43, "Menu (older TVs)", "Options on SmartCast", "Opens the menu on older Vizio TVs; on SmartCast TVs it opens Options.",
      man("Dual-purpose code: opens the main OSD Menu on pre-2016 Vizio TVs, and opens quick Picture/Audio Options on SmartCast TVs.",
          "Opens the on-screen menu or quick options drawer."));
  static final Code TV_HOME = tv(0x2D, "Home", "SmartCast home", "Opens SmartCast Home (the V button on older remotes).",
      man("Opens SmartCast Home (or VIZIO Internet Apps dock on older V-button remotes).", "Exits to the TV's home screen."));
  static final Code TV_INFO = tv(0x1B, "Info", "Input & resolution", "Shows the info banner: input, resolution and format.",
      man("Displays the TV's top status banner.", "Shows active input name, video resolution/HDR format, audio format, and time."));
  static final Code TV_BACK = tv(0x4A, "Back", "One screen back", "Goes back one screen in the TV's menus.",
      man("Moves up/back one level in the TV's menus.", "Closes the current submenu."));
  static final Code TV_EXIT = tv(0x49, "Exit", "Close menus", "Closes the TV's menus and banners.",
      man("Exits all open TV menus and overlays immediately.", "Returns cleanly to the active video input."));
  private static final Manual MAN_TV_NAV = man("Navigates or selects inside the TV's on-screen menus.",
      "Moves the on-screen highlight or activates the selected setting.",
      "For continuous menu navigation, use the Remote pass-through card above.");
  static final Code TV_UP = tv(0x45, "Up", "Arrow", "Moves up in the TV's menus.", MAN_TV_NAV);
  static final Code TV_DOWN = tv(0x46, "Down", "Arrow", "Moves down in the TV's menus.", MAN_TV_NAV);
  static final Code TV_LEFT = tv(0x47, "Left", "Arrow", "Moves left in the TV's menus.", MAN_TV_NAV);
  static final Code TV_RIGHT = tv(0x48, "Right", "Arrow", "Moves right in the TV's menus.", MAN_TV_NAV);
  static final Code TV_OK = tv(0x44, "OK", "Select", "Selects the highlighted item in the TV's menus.", MAN_TV_NAV);
  private static final Manual MAN_TV_CH = man("Steps the TV's over-the-air tuner down (−) or up (+) by one channel.",
      "Banner shows the new channel number and program info.");
  static final Code TV_CH_DN = tv(0x01, "Channel −", "Previous channel", "Goes down one channel.", MAN_TV_CH);
  static final Code TV_CH_UP = tv(0x00, "Channel +", "Next channel", "Goes up one channel.", MAN_TV_CH);
  static final Code TV_LAST = tv(0x1A, "Last channel", "Jump back", "Jumps back to the previous channel.",
      man("Toggles back to the previously tuned TV channel.", "Switches tuner to the previous channel and shows its banner."));
  static final Code TV_DASH = tv(0xFF, "–", "Sub-channel dash", "The dash in over-the-air sub-channels such as 4-1.",
      man("Enters the separator dash for digital ATSC sub-channels (for example, 4 – 1).", "Appears in the on-screen channel entry box."));
  private static final Manual MAN_TV_MEDIA = man("Controls playback inside the TV's built-in media player or SmartCast apps.",
      "On-screen playback bar shows play/pause, rewind, or fast-forward state.");
  static final Code TV_PLAYPAUSE = tv(0x37, "Play / pause", "Media", "Play or pause in the TV's own media player and apps.", MAN_TV_MEDIA);
  static final Code TV_REW = tv(0x35, "Rewind", "Media", "Rewinds in the TV's own media player and apps.", MAN_TV_MEDIA);
  static final Code TV_FF = tv(0x36, "Fast forward", "Media", "Fast-forwards in the TV's own media player and apps.", MAN_TV_MEDIA);

  private static Code tvDigit(int d) {
    return tv(0x10 + d, String.valueOf(d), "Digit", "Types " + d + " for channel numbers and PINs.",
        man("Sends digit " + d + " for over-the-air channel numbers or parental-control PIN entry.",
            "Digit appears in the on-screen channel/PIN prompt."));
  }

  private static Code tvApp(int cmd, String name) {
    return tv(cmd, name, "SmartCast app", "Opens " + name + " on the TV, like its button on the Vizio remote.",
        man("Launches " + name + " on SmartCast TVs (2016 and newer), same as the dedicated app button on Vizio XRT remotes.",
            "TV switches from the current input to the " + name + " SmartCast app."));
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
                  "Your Fire TV remote's arrows, OK, Back and play keys go to the TV as Vizio codes. The ☰ Menu button stops it.",
                  man("Forwards your Fire TV remote's D-pad arrows, OK, Back, Play/Pause, Rewind, and Fast Forward directly as Vizio TV IR codes.",
                      "The on-screen D-pad flashes each forwarded key. Press ☰ Menu to return control to Fire TV.",
                      "Requires Instant sending mode in Settings.")),
              act(TV_MENU), act(TV_HOME), act(TV_INFO), act(TV_MENU_OLD), act(TV_BACK), act(TV_EXIT),
              act(TV_UP), act(TV_DOWN), act(TV_OK), act(TV_LEFT), act(TV_RIGHT)),
          new Category("picture", "Picture & sound", "Picture mode, aspect, captions, volume", Icon.SOUND,
              act(TV_PIC), act(TV_ASPECT), act(TV_CC), act(TV_SLEEP), act(TV_MUTE),
              new Stepper("volume", "Volume", "TV speakers", "The TV's own volume.", MAN_TV_VOL, TV_VOL_DN, TV_VOL_UP, false)),
          new Category("channels", "Channels", "Tuner channels and the number pad", Icon.CHANNELS,
              new Stepper("channel", "Channel", "Up and down", "Changes the tuner channel.", MAN_TV_CH, TV_CH_DN, TV_CH_UP, false),
              act(TV_LAST),
              new Keypad("keypad", "Numbers",
                  man("Sends digit keys 0–9 and dash (–) for over-the-air tuner channels (like 4-1) and PINs.",
                      "Digits appear in the TV's channel or PIN prompt."),
                  tvDigit(1), tvDigit(2), tvDigit(3), tvDigit(4), tvDigit(5),
                  tvDigit(6), tvDigit(7), tvDigit(8), tvDigit(9), TV_DASH, tvDigit(0), null)),
          new Category("apps", "Apps", "SmartCast TVs, 2016 on", Icon.APPS,
              act(tvApp(0xEB, "Netflix")), act(tvApp(0xEA, "Prime Video")), act(tvApp(0x1F, "Disney+")),
              act(tvApp(0xF9, "Hulu")), act(tvApp(0x51, "Peacock")), act(tvApp(0x5A, "Tubi")),
              act(tvApp(0x60, "Pluto TV")), act(tvApp(0xF7, "WatchFree+")), act(tvApp(0x6F, "Xumo Play")),
              act(tvApp(0xEC, "Vudu")))),
      keys(TV_UP, TV_DOWN, TV_LEFT, TV_RIGHT, TV_OK, TV_BACK, TV_PLAYPAUSE, TV_REW, TV_FF));

  // ---------------------------------------------------------------------------------------------
  // Blu-ray, NEC address 0x00 (Flipper-IRDB: VBR220, VBR333, VIZIO BluRay list).

  static final Code BD_POWER = sb(0x08, "Power", "On / standby", "Turns the player on, or back to standby.",
      man("Toggles the Blu-ray player On ↔ Standby.", "Front power LED and display turn on or off."));
  static final Code BD_EJECT = sb(0x3D, "Eject", "Open / close", "Opens or closes the disc tray.",
      man("Opens or closes the disc tray.", "On-screen banner shows Open / Close and the tray moves."));
  static final Code BD_PLAY = sb(0x33, "Play / pause", "Disc", "Plays or pauses the disc.",
      man("Starts or pauses disc/USB playback.", "On-screen status shows Play or Pause icon."));
  static final Code BD_STOP = sb(0x30, "Stop", "Disc", "Stops playback.",
      man("Stops disc or USB playback (press twice on some discs for full stop from resume point).", "Returns to player stop/home screen or clears playback."));
  static final Code BD_REW = sb(0x35, "Rewind", "Scan back", "Scans backwards; press again for faster.",
      man("Scans backward; repeated presses cycle faster rewind speeds (2×, 4×, 8×, etc.).", "On-screen banner shows current rewind speed."));
  static final Code BD_FF = sb(0x36, "Fast forward", "Scan ahead", "Scans forwards; press again for faster.",
      man("Scans forward; repeated presses cycle faster fast-forward speeds (2×, 4×, 8×, etc.).", "On-screen banner shows current fast-forward speed."));
  static final Code BD_PREV = sb(0x2E, "Previous chapter", "Skip back", "Skips back to the previous chapter.",
      man("Jumps to the start of the current chapter or previous chapter/track.", "On-screen overlay briefly displays the chapter/track number."));
  static final Code BD_NEXT = sb(0x32, "Next chapter", "Skip ahead", "Skips ahead to the next chapter.",
      man("Jumps forward to the next chapter or track.", "On-screen overlay briefly displays the chapter/track number."));
  static final Code BD_HOME = sb(0x2D, "Home", "Player home", "Opens the player's home screen.",
      man("Opens the Blu-ray player's Home menu (disc playback, media, apps, settings).", "Displays the player's Home screen."));
  static final Code BD_MENU = sb(0x4E, "Disc menu", "Top menu", "Opens the disc's top menu.",
      man("Opens the Blu-ray or DVD top disc menu.", "Jumps to the disc's main menu screen."));
  static final Code BD_POPUP = sb(0x56, "Pop-up menu", "Title menu", "Opens the Blu-ray pop-up menu, or a DVD's title menu.",
      man("Opens the Blu-ray Pop-up Menu over video (without stopping playback), or the Title Menu on DVDs.", "Draws the disc's pop-up/title overlay."));
  static final Code BD_SETUP = sb(0x2C, "Setup", "Player settings", "Opens the player's setup menu.",
      man("Opens the player's Setup menu (Display resolution, Digital Audio/DRC, Network, Language, Parental).", "Displays the Setup screen."));
  static final Code BD_INFO = sb(0x1B, "Info", "Disc & title info", "Shows the playback info: title, chapter, time.",
      man("Shows or hides the disc playback info banner.", "Displays title, chapter, elapsed/remaining time, audio codec, and video info on screen."));
  static final Code BD_RETURN = sb(0x4A, "Return", "One screen back", "Goes back one screen in the player's menus.",
      man("Returns to the previous menu screen.", "Steps back one level in player or disc menus."));
  private static final Manual MAN_BD_NAV = man("Navigates or selects inside the Blu-ray player's menus and disc menus.",
      "Moves the on-screen highlight or activates the focused item.",
      "For smooth menu navigation, use the Remote pass-through card above.");
  static final Code BD_UP = sb(0x59, "Up", "Arrow", "Moves up in the player's menus.", MAN_BD_NAV);
  static final Code BD_DOWN = sb(0x46, "Down", "Arrow", "Moves down in the player's menus.", MAN_BD_NAV);
  static final Code BD_LEFT = sb(0x47, "Left", "Arrow", "Moves left in the player's menus.", MAN_BD_NAV);
  static final Code BD_RIGHT = sb(0x5B, "Right", "Arrow", "Moves right in the player's menus.", MAN_BD_NAV);
  static final Code BD_OK = sb(0x4F, "OK", "Select", "Selects the highlighted item in the player's menus.", MAN_BD_NAV);
  static final Code BD_AUDIO = sb(0x0B, "Audio track", "Next track", "Steps through the disc's audio tracks and languages.",
      man("Cycles through the disc's available audio tracks, languages, and formats (e.g. English DTS-HD, Spanish Dolby).",
          "On-screen banner shows the active track number, language, and codec."));
  static final Code BD_SUBS = sb(0x5C, "Subtitles", "Next subtitle", "Steps through the disc's subtitles, and off.",
      man("Cycles through available subtitle languages and Off.", "On-screen banner shows the selected subtitle language or Off."));
  static final Code BD_REPEAT = sb(0x31, "Repeat", "Chapter / title", "Steps through the repeat modes.",
      man("Cycles disc/USB repeat modes (typically Chapter → Title → All → Off, depending on media).",
          "On-screen banner shows the active Repeat mode."));
  static final Code BD_RES = sb(0x5F, "Resolution", "Output resolution", "Steps through the player's HDMI output resolutions.",
      man("Cycles HDMI video output resolution (e.g. Auto → 480i/480p → 720p → 1080i → 1080p).",
          "Screen briefly blanks and re-syncs, showing the new resolution banner.",
          "If the screen stays blank on an unsupported resolution, wait ~10 s for the player to revert or press Resolution again."));
  static final Code BD_CANCEL = sb(0x2B, "Clear", "Cancel input", "Clears a typed number or closes a dialog.",
      man("Clears a partially entered chapter/title number or dismisses a dialog.", "Clears the on-screen number entry."));

  private static Code bdDigit(int d) {
    return sb(0x10 + d, String.valueOf(d), "Digit", "Types " + d + " for chapter and title numbers.",
        man("Sends digit " + d + " for jumping to chapter/title numbers or PIN entry.",
            "Digit appears in the player's on-screen number box."));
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
                  "Your Fire TV remote's arrows, OK, Back and play keys go to the player as Vizio codes. The ☰ Menu button stops it.",
                  man("Forwards your Fire TV remote's D-pad arrows, OK, Return, Play/Pause, Rewind, and Fast Forward directly as Vizio Blu-ray IR codes.",
                      "The on-screen D-pad flashes each forwarded key. Press ☰ Menu to return control to Fire TV.",
                      "Requires Instant sending mode in Settings.")),
              act(BD_MENU), act(BD_POPUP), act(BD_HOME), act(BD_SETUP), act(BD_INFO), act(BD_RETURN),
              act(BD_UP), act(BD_DOWN), act(BD_OK), act(BD_LEFT), act(BD_RIGHT)),
          new Category("audio", "Audio & subtitles", "Tracks, subtitles, repeat, resolution", Icon.SOUND,
              act(BD_AUDIO), act(BD_SUBS), act(BD_REPEAT), act(BD_RES), act(BD_CANCEL)),
          new Category("numbers", "Numbers", "Chapter and title numbers", Icon.NUMBERS,
              new Keypad("keypad", "Numbers",
                  man("Sends digit keys 0–9 to jump to chapter/title numbers or enter parental PINs.",
                      "Digits appear in the player's on-screen number prompt."),
                  bdDigit(1), bdDigit(2), bdDigit(3), bdDigit(4), bdDigit(5),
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
