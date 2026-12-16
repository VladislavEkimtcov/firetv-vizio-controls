package io.github.vladislavekimtcov.vizioir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Host tests: NEC encoding and KeyMapService payloads, the catalog's structure and search, and every
 * catalog code checked against the Flipper-IRDB captures in tests/irdb.
 */
public final class NecIrTest {
  private static int checks;

  public static void main(String[] args) throws IOException {
    necEncoding();
    payloads();
    Map<String, Map<String, Set<Integer>>> irdb = loadIrdb(Paths.get(args.length > 0 ? args[0] : "tests/irdb"));
    int codes = catalog(irdb);
    search();
    System.out.println("NecIrTest: all " + checks + " checks passed ("
        + Catalog.PROFILES.size() + " device families, " + modelCount() + " models, "
        + codes + " codes, each found in the Flipper-IRDB captures)");
  }

  // --- encoding --------------------------------------------------------------------------------

  private static void necEncoding() {
    // Byte-exact against jsltodo-jpg/firetv-remote-tricks build_payload.py nec(0x01, 0x40).
    String expected =
        "896s447s"
            + "55s168s55s55s55s55s55s55s55s55s55s55s55s55s55s55s"
            + "55s55s55s168s55s168s55s168s55s168s55s168s55s168s55s168s"
            + "55s55s55s55s55s55s55s55s55s55s55s55s55s168s55s55s"
            + "55s168s55s168s55s168s55s168s55s168s55s168s55s55s55s168s"
            + "55s4060s";
    eq(expected, NecIr.necTiming(0x01, 0x40), "necTiming(0x01, 0x40)");
    check(!NecIr.necTiming(0x04, 0x08).equals(NecIr.necTiming(0x00, 0x08)), "address byte is encoded");
  }

  private static void payloads() {
    String blast = NecIr.instantFireJson(0x00, 0x8C);
    check(blast.startsWith("{\"InstantFire\":[{\"CommandType\":\"IR\","), "InstantFire prefix");
    check(blast.contains("\"Frequency\":38028"), "38 kHz");
    check(blast.contains(NecIr.necTiming(0x00, 0x8C)), "InstantFire carries the timing");

    Map<String, Catalog.Code> map = new LinkedHashMap<>();
    map.put("Power", Catalog.EQ_DIRECT);
    map.put("Mute", Catalog.TRUVOL_OFF);
    String noBt = NecIr.tableUpdateJson(map, false);
    check(noBt.contains("\"Power\":[{\"CommandType\":\"IROptional\""), "Power is IR");
    check(!noBt.split("\"VolumeUp\"")[0].contains("BT_KEYPRESS"), "Power has no BT_KEYPRESS");
    check(noBt.contains("\"VolumeUp\":[{\"BTCommand\":\"BT_KEYPRESS\""), "unmapped buttons keep BT");
    check(NecIr.tableUpdateJson(map, true).split("\"VolumeUp\"")[0].contains("BT_KEYPRESS"),
        "BT_KEYPRESS on Power when asked");
    eq("{\"StateChanged\":{\"NewStateID\":\"" + NecIr.TABLE_ID + "\",\"ToggleBitRegister\":0}}",
        NecIr.stateSwitchJson(), "stateSwitchJson");
  }

  // --- catalog ---------------------------------------------------------------------------------

  private static int catalog(Map<String, Map<String, Set<Integer>>> irdb) {
    check(Catalog.PROFILES.size() >= 6, "at least 6 families");
    Set<String> ids = new HashSet<>();
    int total = 0;
    int tested = 0;
    for (Catalog.Profile p : Catalog.PROFILES) {
      check(ids.add(p.id), "duplicate profile id " + p.id);
      check(eq(Catalog.findProfile(p.id), p), "findProfile(" + p.id + ")");
      check(!p.models.isEmpty(), p.id + " lists models");
      check(!p.categories.isEmpty(), p.id + " has categories");
      if (p.tested()) {
        tested++;
        check(p.models.contains(p.testedOn), p.id + " lists its tested model " + p.testedOn);
        check(p.source.contains(p.testedOn), p.id + " source names its tested model");
      } else {
        check(!p.source.contains("Tested"), p.id + " source must not claim a test");
      }
      text(p.summary, 20, 120, p.id + " summary");
      text(p.source, 20, 160, p.id + " source");

      String folder = p.kind == Catalog.Kind.SOUNDBAR ? "SoundBars" : p.kind == Catalog.Kind.TV ? "TVs" : "Blu-Ray";
      Set<Integer> known = new HashSet<>();
      for (Set<Integer> s : irdb.get(folder).values()) known.addAll(s);
      check(!known.isEmpty(), "captures for " + folder);

      Set<Integer> pairs = new HashSet<>();
      Set<String> controlIds = new HashSet<>();
      for (Catalog.Category cat : p.categories) {
        check(!cat.controls.isEmpty(), p.id + "/" + cat.id + " has controls");
        for (Catalog.Control c : cat.controls) {
          if (c instanceof Catalog.Note) continue;
          check(c instanceof Catalog.Action || controlIds.add(c.id), "duplicate control id " + p.id + "/" + c.id);
          if (!(c instanceof Catalog.Keypad)) text(c.explanation, 12, 165, p.id + "/" + c.id + " explanation");
          checkManual(c.manual, p.id + "/" + c.id + " manual");
          if (c instanceof Catalog.Preset) {
            Catalog.Preset pr = (Catalog.Preset) c;
            check(pr.steps.size() >= 2, pr.id + " has steps");
            for (Catalog.Step s : pr.steps) {
              check(known.contains(s.code.pair()), p.id + " preset code " + s.label + " in captures");
              check(s.code.addr == p.address, p.id + " preset code address");
            }
          }
          if (c instanceof Catalog.Action && ((Catalog.Action) c).followUp != null) {
            Catalog.FollowUp fu = ((Catalog.Action) c).followUp;
            text(fu.title, 2, 60, p.id + "/" + c.id + " follow-up title");
            text(fu.hint, 12, 220, p.id + "/" + c.id + " follow-up hint");
            check(!fu.buttons.isEmpty(), p.id + "/" + c.id + " follow-up has buttons");
            for (Catalog.FollowUpButton b : fu.buttons) {
              text(b.label, 1, 28, p.id + "/" + c.id + " follow-up button label");
              text(b.caption, 1, 40, p.id + "/" + c.id + " follow-up button caption");
              check(b.code != null, p.id + "/" + c.id + " follow-up code non-null");
              check(known.contains(b.code.pair()), p.id + " follow-up code " + b.label + " in captures");
              check(b.code.addr == p.address, p.id + " follow-up code address");
            }
          }
        }
        for (Catalog.Code code : Catalog.Profile.codesOf(cat)) {
          total++;
          check(pairs.add(code.pair()), "duplicate code " + code.label + " " + code.hex() + " in " + p.id);
          check(code.addr == p.address, p.id + "/" + code.label + " address");
          check(known.contains(code.pair()), p.id + "/" + code.label + " " + code.hex() + " not in any " + folder + " capture");
          text(code.label, 1, 28, p.id + " label");
          text(code.explanation, 12, 165, p.id + "/" + code.label + " explanation");
          checkManual(code.manual, p.id + "/" + code.label + " manual");
          check(!code.explanation.trim().equalsIgnoreCase(code.label.trim()), "explanation is not the label");
        }
      }
      for (Map.Entry<Catalog.Key, Catalog.Code> e : p.keys.entrySet()) {
        check(known.contains(e.getValue().pair()), p.id + " pass-through " + e.getKey() + " in captures");
        check(e.getValue().addr == p.address, p.id + " pass-through address");
      }
      boolean hasPass = false;
      for (Catalog.Category cat : p.categories) {
        for (Catalog.Control c : cat.controls) hasPass |= c instanceof Catalog.PassThrough;
      }
      check(hasPass == !p.keys.isEmpty(), p.id + ": pass-through card iff keys");
    }
    eq(2, tested, "families marked tested");
    eq("M512a-H6", Catalog.BAR_51.testedOn, "5.1 family tested on");
    eq("SB3821-D6", Catalog.BAR_COMPACT.testedOn, "compact family tested on");

    // The codes the app is for, by name in the source files.
    Map<String, Set<Integer>> bars = irdb.get("SoundBars");
    named(bars, "Vizio_V51-H6.ir", "EQ_DIRECT", Catalog.EQ_DIRECT);
    named(bars, "Vizio_V51-H6.ir", "VRTX_OFF", Catalog.VX_OFF);
    named(bars, "Vizio_V51-H6.ir", "TRUVOL_OFF", Catalog.TRUVOL_OFF);
    named(bars, "Vizio_V51-H6.ir", "NIGHT_OFF", Catalog.NIGHT_OFF);
    named(bars, "Vizio_V51-H6.ir", "RST_AUDIO", Catalog.RESET_AUDIO);
    named(bars, "Vizio_V51-H6.ir", "INFO", Catalog.INFO);
    named(bars, "Vizio_V51x-J6.ir", "Height Off", Catalog.HEIGHT_OFF);
    named(bars, "Vizio_V51-H6.ir", "CENTER-", Catalog.CENTER_DN);
    named(bars, "Vizio_V51-H6.ir", "ECOPWR_ON", Catalog.ECO_ON);
    Map<String, Set<Integer>> tvs = irdb.get("TVs");
    named(tvs, "VIZIO_Discrete.ir", "PWR+", Catalog.TV_ON);
    named(tvs, "VIZIO_Discrete.ir", "PWR-", Catalog.TV_OFF);
    named(tvs, "VIZIO_Discrete.ir", "HDMI4", Catalog.TV_HDMI4);
    named(tvs, "Vizio_V405-H19.ir", "HDMI 1", Catalog.TV_HDMI1);
    named(tvs, "Vizio_XRT136.ir", "Menu", Catalog.TV_MENU);

    // Safety: the destructive code only behind a confirmation, never in a preset.
    for (Catalog.Profile p : Catalog.PROFILES) {
      for (Catalog.Category cat : p.categories) {
        for (Catalog.Control c : cat.controls) {
          if (c instanceof Catalog.Action && ((Catalog.Action) c).code.pair() == Catalog.RESET_ALL.pair()
              && p.kind == Catalog.Kind.SOUNDBAR) {
            check(((Catalog.Action) c).confirm, p.id + " factory reset asks first");
          }
          if (c instanceof Catalog.Preset) {
            for (Catalog.Step s : ((Catalog.Preset) c).steps) {
              check(s.code.pair() != Catalog.RESET_ALL.pair() || p.kind != Catalog.Kind.SOUNDBAR,
                  p.id + " preset " + c.id + " must not factory-reset");
            }
          }
        }
      }
    }
    check(Catalog.RESET_AUDIO.resets && Catalog.RESET_ALL.resets, "resets are flagged");
    eq(Catalog.BAR_51, Catalog.findProfile("v51_h6"), "0.2.x id v51_h6");
    eq(Catalog.BAR_CLASSIC, Catalog.findProfile("sb3651_e6"), "0.2.x id sb3651_e6");
    eq(Catalog.BAR_COMPACT, Catalog.findProfile("sb362an_f6"), "0.2.x id sb362an_f6");
    eq(null, Catalog.findProfile("missing"), "unknown id");
    eq(Catalog.VX_OFF.pair(), Catalog.BAR_51.choiceFor(Catalog.VX_OFF).options.get(0).code.pair(), "choiceFor");
    return total;
  }

  private static void search() {
    eq(Catalog.PROFILES.size(), Catalog.search("").size(), "empty search");
    eq(Catalog.PROFILES.size(), Catalog.search("   ").size(), "blank search");
    only("m512a", Catalog.BAR_51);
    only("M512A-H6", Catalog.BAR_51);
    only("m512a h6", Catalog.BAR_51);
    only("v51", Catalog.BAR_51);
    only("elevate", Catalog.BAR_51);
    only("v21", Catalog.BAR_21);
    only("sb3651-e6", Catalog.BAR_CLASSIC);
    check(Catalog.search("sb3651").contains(Catalog.BAR_CLASSIC), "prefix sb3651 includes SB-series");
    only("xrs321", Catalog.BAR_COMPACT);
    only("0x04", Catalog.TV);
    only("smartcast", Catalog.TV);
    only("vbr333", Catalog.BLURAY);
    eq(0, Catalog.search("nonexistent-xyz").size(), "search miss");
    eq("M512a-H6", Catalog.BAR_51.matchedModel("m512a"), "matched model");
    eq("SB3651-E6", Catalog.BAR_CLASSIC.matchedModel("sb 3651"), "matched model, spaced");
    eq(null, Catalog.BAR_51.matchedModel(""), "no matched model for blank");
  }

  private static void only(String q, Catalog.Profile p) {
    List<Catalog.Profile> r = Catalog.search(q);
    eq(1, r.size(), "search '" + q + "' count");
    eq(p, r.get(0), "search '" + q + "'");
  }

  private static int modelCount() {
    int n = 0;
    for (Catalog.Profile p : Catalog.PROFILES) n += p.models.size();
    return n;
  }

  // --- Flipper-IRDB ----------------------------------------------------------------------------

  /** folder -> file -> NEC (addr << 8 | cmd) pairs; and name lookups via NAMES. */
  private static final Map<String, Map<String, Integer>> NAMES = new HashMap<>();

  private static Map<String, Map<String, Set<Integer>>> loadIrdb(Path dir) throws IOException {
    Map<String, Map<String, Set<Integer>>> out = new HashMap<>();
    try (DirectoryStream<Path> ds = Files.newDirectoryStream(dir, "*.ir")) {
      for (Path f : ds) {
        String fn = f.getFileName().toString();
        String folder = fn.substring(0, fn.indexOf("--"));
        String file = fn.substring(fn.indexOf("--") + 2);
        Set<Integer> pairs = new HashSet<>();
        Map<String, Integer> names = new HashMap<>();
        String name = null;
        String addr = null;
        for (String line : Files.readAllLines(f, StandardCharsets.UTF_8)) {
          line = line.trim();
          if (line.startsWith("name:")) {
            name = line.substring(5).trim();
            addr = null;
          } else if (line.startsWith("address:")) {
            addr = line.substring(8).trim();
          } else if (line.startsWith("command:") && addr != null && name != null) {
            int a = Integer.parseInt(addr.split("\\s+")[0], 16);
            int c = Integer.parseInt(line.substring(8).trim().split("\\s+")[0], 16);
            pairs.add((a << 8) | c);
            names.put(name, (a << 8) | c);
          } else if (line.startsWith("data:") && name != null) {
            Integer pair = rawNec(line.substring(5).trim());
            if (pair != null) {
              pairs.add(pair);
              names.put(name, pair);
            }
          }
        }
        out.computeIfAbsent(folder, k -> new HashMap<>()).put(file, pairs);
        NAMES.put(file, names);
      }
    }
    for (String folder : new String[] {"SoundBars", "TVs", "Blu-Ray"}) {
      check(out.containsKey(folder), "tests/irdb has " + folder + " captures");
    }
    return out;
  }

  /** Decodes a raw 38 kHz NEC frame (9 ms mark, 4.5 ms space, 32 bits LSB first). */
  private static Integer rawNec(String data) {
    String[] parts = data.split("\\s+");
    if (parts.length < 67) return null;
    int[] d = new int[parts.length];
    for (int i = 0; i < parts.length; i++) d[i] = Integer.parseInt(parts[i]);
    if (d[0] < 7000 || d[0] > 10000 || d[1] < 3500 || d[1] > 5000) return null;
    int[] bytes = new int[4];
    for (int bit = 0; bit < 32; bit++) {
      if (d[3 + 2 * bit] > 1100) bytes[bit / 8] |= 1 << (bit % 8);
    }
    if ((bytes[2] ^ bytes[3]) != 0xFF) return null;
    return (bytes[0] << 8) | bytes[2];
  }

  private static void named(Map<String, Set<Integer>> folder, String file, String name, Catalog.Code code) {
    check(folder.containsKey(file), "capture " + file);
    Integer pair = NAMES.get(file).get(name);
    check(pair != null, file + " has '" + name + "'");
    eq(String.format(Locale.US, "%04X", pair), String.format(Locale.US, "%04X", code.pair()),
        file + " '" + name + "' = " + code.label);
  }

  // --- asserts ---------------------------------------------------------------------------------

  private static void checkManual(Catalog.Manual m, String what) {
    check(m != null, what + " missing");
    text(m.effect, 12, 800, what + " effect");
    text(m.feedback, 12, 1200, what + " feedback");
    if (m.notes != null) text(m.notes, 10, 600, what + " notes");
  }

  private static void text(String s, int min, int max, String what) {
    check(s != null && s.trim().length() >= min, what + " too short: " + s);
    check(s.length() <= max, what + " longer than " + max + " (" + s.length() + "): " + s);
  }

  private static boolean eq(Object a, Object b) {
    return a == null ? b == null : a.equals(b);
  }

  private static void eq(Object expected, Object actual, String msg) {
    check(eq(expected, actual), msg + ": expected=" + expected + " actual=" + actual);
  }

  private static void check(boolean cond, String msg) {
    checks++;
    if (!cond) throw new AssertionError(msg);
  }
}
