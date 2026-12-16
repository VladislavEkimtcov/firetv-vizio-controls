package io.github.vladislavekimtcov.vizioir;

import java.util.Map;

/** Encodes 38 kHz NEC IR frames and KeyMapService JSON payloads without Android dependencies. */
public final class NecIr {
  public static final String TABLE_ID = "7a11c0de-01fe-4040-b118-0000000001fe";
  private static final int FREQUENCY_HZ = 38028;
  private static final int DUTY_CYCLE = 33;
  private static final String[] TABLE_BUTTONS = {"Power", "VolumeUp", "VolumeDown", "Mute"};

  private NecIr() {}

  /** Encodes 8-bit NEC address and command (LSB-first) in KeyMapService 10 us pulse units. */
  public static String necTiming(int addr, int cmd) {
    int a = addr & 0xFF;
    int c = cmd & 0xFF;
    int[] bytes = {a, a ^ 0xFF, c, c ^ 0xFF};
    StringBuilder sb = new StringBuilder(160);
    sb.append("896s447s");
    for (int b : bytes) {
      for (int bit = 0; bit < 8; bit++) {
        sb.append("55s").append(((b >> bit) & 1) == 1 ? "168s" : "55s");
      }
    }
    sb.append("55s4060s");
    return sb.toString();
  }

  private static String irActionJson(int addr, int cmd, String commandType) {
    return "{\"CommandType\":\"" + commandType + "\",\"DutyCycle\":" + DUTY_CYCLE
        + ",\"Frequency\":" + FREQUENCY_HZ
        + ",\"IRCode\":[\"" + necTiming(addr, cmd) + "\"]"
        + ",\"PostDelay\":0,\"Repeat\":0,\"RepeatType\":\"Basic\",\"ToggleBitMask\":0}";
  }

  public static String instantFireJson(int addr, int cmd) {
    return "{\"InstantFire\":[" + irActionJson(addr, cmd, "IR") + "]}";
  }

  /**
   * Builds a KeyMapService full_sync payload mapping up to four buttons (Power, VolumeUp,
   * VolumeDown, Mute). Power omits BT_KEYPRESS by default so firing IR does not toggle a Fire TV.
   */
  public static String tableUpdateJson(
      Map<String, VizioCodes.Code> buttons, boolean withBtPower) {
    StringBuilder sb = new StringBuilder(512);
    sb.append("{\"TableUpdate\":{\"UNKNOWN\":{\"ID\":\"").append(TABLE_ID).append('"');
    for (String button : TABLE_BUTTONS) {
      sb.append(",\"").append(button).append("\":[");
      VizioCodes.Code code = buttons.get(button);
      if (code != null) {
        sb.append(irActionJson(code.addr, code.cmd, "IROptional"));
        if ("Power".equals(button) && withBtPower) {
          sb.append(",{\"BTCommand\":\"BT_KEYPRESS\",\"CommandType\":\"BT\"}");
        }
      } else {
        sb.append("{\"BTCommand\":\"BT_KEYPRESS\",\"CommandType\":\"BT\"}");
      }
      sb.append(']');
    }
    sb.append("}}}");
    return sb.toString();
  }

  public static String stateSwitchJson() {
    return "{\"StateChanged\":{\"NewStateID\":\"" + TABLE_ID + "\",\"ToggleBitRegister\":0}}";
  }
}
