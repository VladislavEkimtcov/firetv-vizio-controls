package io.github.vladislavekimtcov.vizioir;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Host-side unit tests for NEC IR encoding, KeyMapService payloads, and Vizio code table. */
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

    // 2. Verify InstantFire JSON shape for Vizio EQ_DIRECT (0x00 / 0x8C).
    String blast = NecIr.instantFireJson(0x00, 0x8C);
    assertTrue(blast.startsWith("{\"InstantFire\":[{\"CommandType\":\"IR\","), "InstantFire prefix");
    assertTrue(blast.contains("\"Frequency\":38028"), "Frequency");
    assertTrue(blast.contains(NecIr.necTiming(0x00, 0x8C)), "EQ_DIRECT timing");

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

    // 6. Verify Vizio catalog has unique command bytes & complete explanations for every code.
    Set<Integer> seenCmds = new HashSet<>();
    int count = 0;
    for (VizioCodes.Section sec : VizioCodes.SECTIONS) {
      for (VizioCodes.Code c : sec.codes) {
        count++;
        assertEq(0x00, c.addr, "addr for " + c.id);
        assertTrue(seenCmds.add(c.cmd), "duplicate cmd for " + c.id);
        assertTrue(c.label != null && !c.label.trim().isEmpty(), "label for " + c.id);
        assertTrue(c.detail != null && !c.detail.trim().isEmpty(), "detail for " + c.id);
        assertTrue(
            c.explanation != null
                && c.explanation.trim().length() >= 25
                && !c.explanation.trim().equals(c.label.trim()),
            "explanation for " + c.id);
      }
    }
    assertTrue(count >= 40, "expected >=40 Vizio codes, got " + count);
    System.out.println("NecIrTest: all checks passed (" + count + " Vizio codes verified)");
  }

  private static void assertEq(Object expected, Object actual, String msg) {
    if (!expected.equals(actual)) {
      throw new AssertionError(msg + ": expected=" + expected + " actual=" + actual);
    }
  }

  private static void assertTrue(boolean cond, String msg) {
    if (!cond) throw new AssertionError(msg);
  }
}
