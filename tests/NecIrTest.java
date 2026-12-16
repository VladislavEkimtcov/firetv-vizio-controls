package io.github.vladislavekimtcov.vizioir;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Host-side unit tests for NEC IR encoding, KeyMapService payloads, and Vizio equipment catalog. */
public final class NecIrTest {
  public static void main(String[] args) {
    // 1. Verify NEC encoding matches upstream firetv-remote-tricks (addr=0x01, cmd=0x40).
    String expectedPutrims =
        "896s447s"
            + "55s168s55s55s55s55s55s55s55s55s55s55s55s55s55s55s"
            + "55s55s55s168s55s168s55s168s55s168s55s168s55s168s55s168s"
            + "55s55s55s55s55s55s55s55s55s55s55s55s55s168s55s55s"
            + "55s168s55s168s55s168s55s168s55s168s55s168s55s55s55s168s"
            + "55s4060s";
    assertEq(expectedPutrims, NecIr.necTiming(0x01, 0x40), "necTiming(0x01, 0x40)");

    // 2. Verify InstantFire JSON shape for Vizio soundbar (0x00 / 0x8C) and Vizio TV (0x04 / 0x08).
    String blast = NecIr.instantFireJson(0x00, 0x8C);
    assertTrue(blast.startsWith("{\"InstantFire\":[{\"CommandType\":\"IR\","), "InstantFire prefix");
    assertTrue(blast.contains("\"Frequency\":38028"), "Frequency");
    assertTrue(blast.contains(NecIr.necTiming(0x00, 0x8C)), "EQ_DIRECT timing");

    String tvBlast = NecIr.instantFireJson(0x04, 0x08);
    assertTrue(tvBlast.contains(NecIr.necTiming(0x04, 0x08)), "Vizio TV Power timing");
    assertTrue(!NecIr.necTiming(0x04, 0x08).equals(NecIr.necTiming(0x00, 0x08)),
        "TV addr 0x04 differs from 0x00");

    // 3. Verify TableUpdate omits BT_KEYPRESS on Power by default so Fire TV stays on.
    Map<String, VizioCodes.Code> map = new LinkedHashMap<>();
    map.put("Power", VizioCodes.EQ_DIRECT);
    map.put("Mute", VizioCodes.TRUVOL_OFF);
    String noBt = NecIr.tableUpdateJson(map, false);
    assertTrue(noBt.contains("\"Power\":[{\"CommandType\":\"IROptional\""), "Power IR");
    assertTrue(!noBt.split("\"VolumeUp\"")[0].contains("BT_KEYPRESS"),
        "Power has no BT_KEYPRESS when withBtPower=false");
    assertTrue(noBt.contains("\"VolumeUp\":[{\"BTCommand\":\"BT_KEYPRESS\""), "Unmapped VolumeUp keeps BT");

    // 4. Verify TableUpdate includes BT_KEYPRESS when explicitly requested.
    String withBt = NecIr.tableUpdateJson(map, true);
    assertTrue(withBt.split("\"VolumeUp\"")[0].contains("BT_KEYPRESS"), "Power includes BT when requested");

    // 5. Verify StateChanged JSON.
    assertEq(
        "{\"StateChanged\":{\"NewStateID\":\"" + NecIr.TABLE_ID + "\",\"ToggleBitRegister\":0}}",
        NecIr.stateSwitchJson(),
        "stateSwitchJson");

    // 6. Verify all Vizio equipment profiles, unique (addr, cmd) per profile, tested flags & explanations.
    assertTrue(VizioCodes.PROFILES.size() >= 6, "expected >=6 Vizio equipment profiles");
    assertTrue(VizioCodes.M512A_H6.tested, "M512A_H6 marked tested");
    assertTrue(VizioCodes.M512A_H6.testedStatus.contains("M512a-H6"), "testedStatus names M512a-H6");
    assertEq(VizioCodes.M512A_H6, VizioCodes.findProfile("m512a_h6"), "findProfile(m512a_h6)");
    assertEq(null, VizioCodes.findProfile("missing"), "findProfile(missing)");

    // Verify profile search filtering.
    assertEq(VizioCodes.PROFILES.size(), VizioCodes.filterProfiles("").size(), "empty filter");
    assertEq(VizioCodes.PROFILES.size(), VizioCodes.filterProfiles("   ").size(), "blank filter");
    assertEq(1, VizioCodes.filterProfiles("m512a").size(), "search m512a");
    assertEq(VizioCodes.M512A_H6, VizioCodes.filterProfiles("m512a").get(0), "search m512a match");
    assertEq(2, VizioCodes.filterProfiles("v51").size(), "search v51 matches M512a/V51x and V51");
    assertEq(1, VizioCodes.filterProfiles("0x04").size(), "search 0x04 matches Vizio TV");
    assertEq(VizioCodes.VIZIO_TV, VizioCodes.filterProfiles("0x04").get(0), "search 0x04 match");
    assertEq(0, VizioCodes.filterProfiles("nonexistent-xyz").size(), "search miss");

    Set<String> profileIds = new HashSet<>();
    int totalCodes = 0;
    for (VizioCodes.Profile profile : VizioCodes.PROFILES) {
      assertTrue(profileIds.add(profile.id), "duplicate profile id: " + profile.id);
      assertTrue(profile.name != null && !profile.name.trim().isEmpty(), "profile name");
      assertTrue(profile.testedStatus != null && !profile.testedStatus.trim().isEmpty(), "testedStatus");
      if (!profile.id.equals("m512a_h6")) {
        assertTrue(!profile.tested, "only M512a-H6 should be marked tested: " + profile.id);
      }

      Set<Integer> seenPairs = new HashSet<>();
      int profileCodes = 0;
      for (VizioCodes.Section sec : profile.sections) {
        for (VizioCodes.Code c : sec.codes) {
          profileCodes++;
          totalCodes++;
          assertTrue(c.addr >= 0 && c.addr <= 0xFF, "addr range for " + c.id);
          assertTrue(c.cmd >= 0 && c.cmd <= 0xFF, "cmd range for " + c.id);
          int pair = ((c.addr & 0xFF) << 8) | (c.cmd & 0xFF);
          assertTrue(seenPairs.add(pair), "duplicate (addr, cmd) in " + profile.id + " for " + c.id);
          assertTrue(c.label != null && !c.label.trim().isEmpty(), "label for " + c.id);
          assertTrue(c.detail != null && !c.detail.trim().isEmpty(), "detail for " + c.id);
          assertTrue(
              c.explanation != null
                  && c.explanation.trim().length() >= 25
                  && !c.explanation.trim().equals(c.label.trim()),
              "explanation for " + profile.id + "/" + c.id);
        }
      }
      assertTrue(profileCodes >= 10, "expected >=10 codes in " + profile.id);

      for (VizioCodes.Preset p : profile.presets) {
        assertTrue(!p.steps.isEmpty(), "preset steps non-empty: " + p.title);
        assertTrue(p.explanation != null && p.explanation.trim().length() >= 25,
            "preset explanation: " + p.title);
        if (p.supportsFlash4Button) {
          assertTrue(p.steps.size() <= 4, "4-button flash preset <=4 steps: " + p.title);
        }
      }
    }

    System.out.println(
        "NecIrTest: all checks passed (" + VizioCodes.PROFILES.size()
            + " profiles, " + totalCodes + " profile code entries verified)");
  }

  private static void assertEq(Object expected, Object actual, String msg) {
    if (expected == null ? actual != null : !expected.equals(actual)) {
      throw new AssertionError(msg + ": expected=" + expected + " actual=" + actual);
    }
  }

  private static void assertTrue(boolean cond, String msg) {
    if (!cond) throw new AssertionError(msg);
  }
}
