package io.github.vladislavekimtcov.vizioir;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Talks to Fire OS's com.amazon.device.bluetoothkeymaplib KeyMapService, the system app that gives
 * the remote its IR button tables. The service is exported without a permission, so a normal app
 * can ask the remote to fire an IR code (instant_blast) or rewrite its tables (full_sync).
 */
final class KeyMapSender {
  private static final String KEYMAP_PKG = "com.amazon.device.bluetoothkeymaplib";
  private static final String KEYMAP_CLS = KEYMAP_PKG + ".service.KeyMapService";
  private static final String KEYMAP_ACTION =
      "com.amazon.device.bluetoothkeymap.action.KEYMAP_SYNC";
  private static final Pattern MAC_RE =
      Pattern.compile("([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}");

  static final class Result {
    final boolean ok;
    final String message;

    Result(boolean ok, String message) {
      this.ok = ok;
      this.message = message;
    }
  }

  private KeyMapSender() {}

  /**
   * The paired Fire TV remote's Bluetooth address. Fire OS keeps it in dcs_remote_address; when
   * that is empty, the bonded devices are searched: a device named like a remote first, then any
   * Bluetooth LE device that is not audio (game controllers are LE too, so names come first).
   */
  static String resolveRemoteMac(Context ctx) {
    String secure = Settings.Secure.getString(ctx.getContentResolver(), "dcs_remote_address");
    if (isMac(secure)) return secure.trim();
    String global = Settings.Global.getString(ctx.getContentResolver(), "dcs_remote_address");
    if (isMac(global)) return global.trim();

    BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
    if (bt == null) return null;
    try {
      Set<BluetoothDevice> bonded = bt.getBondedDevices();
      if (bonded == null) return null;
      String named = null;
      String le = null;
      String any = null;
      for (BluetoothDevice dev : bonded) {
        String addr = dev.getAddress();
        if (!isMac(addr)) continue;
        BluetoothClass bc = dev.getBluetoothClass();
        if (bc != null && bc.getMajorDeviceClass() == BluetoothClass.Device.Major.AUDIO_VIDEO) continue;
        String name = dev.getName() != null ? dev.getName().toLowerCase(Locale.US) : "";
        if (named == null && (name.contains("remote") || name.startsWith("amazon"))) named = addr;
        int type = dev.getType();
        if (le == null && (type == BluetoothDevice.DEVICE_TYPE_LE || type == BluetoothDevice.DEVICE_TYPE_DUAL)) {
          le = addr;
        }
        if (any == null) any = addr;
      }
      if (named != null) return named;
      return le != null ? le : any;
    } catch (SecurityException ignored) {
      return null;
    }
  }

  static boolean isMac(String s) {
    return s != null && MAC_RE.matcher(s.trim()).matches();
  }

  static Result send(Context ctx, String remoteMac, String action, String json) {
    if (!isMac(remoteMac)) {
      return new Result(false, "No paired Fire TV remote found");
    }
    Intent i = new Intent(KEYMAP_ACTION);
    i.setComponent(new ComponentName(KEYMAP_PKG, KEYMAP_CLS));
    i.putExtra("address", remoteMac);
    i.putExtra("action", action);
    i.putExtra("json", json);
    try {
      ComponentName started = ctx.startService(i);
      if (started == null) {
        return new Result(false, "This Fire TV has no remote key map service");
      }
      return new Result(true, null);
    } catch (Throwable t) {
      return new Result(false, "Fire OS refused: " + t.getClass().getSimpleName()
          + (t.getMessage() != null ? ": " + t.getMessage() : ""));
    }
  }
}
