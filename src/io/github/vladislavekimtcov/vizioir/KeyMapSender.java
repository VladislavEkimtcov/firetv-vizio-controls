package io.github.vladislavekimtcov.vizioir;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;
import java.util.Set;
import java.util.regex.Pattern;

/** Sends KeyMapService intents to Fire OS's com.amazon.device.bluetoothkeymaplib. */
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

  static String resolveRemoteMac(Context ctx) {
    String secure = Settings.Secure.getString(ctx.getContentResolver(), "dcs_remote_address");
    if (isMac(secure)) return secure;
    String global = Settings.Global.getString(ctx.getContentResolver(), "dcs_remote_address");
    if (isMac(global)) return global;

    BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
    if (bt == null) return null;
    try {
      Set<BluetoothDevice> bonded = bt.getBondedDevices();
      if (bonded == null) return null;
      String fallback = null;
      for (BluetoothDevice dev : bonded) {
        String addr = dev.getAddress();
        if (!isMac(addr)) continue;
        BluetoothClass bc = dev.getBluetoothClass();
        if (bc != null && bc.getMajorDeviceClass() == BluetoothClass.Device.Major.AUDIO_VIDEO) {
          continue;
        }
        int type = dev.getType();
        if (type == BluetoothDevice.DEVICE_TYPE_LE || type == BluetoothDevice.DEVICE_TYPE_DUAL) {
          return addr;
        }
        if (fallback == null) fallback = addr;
      }
      return fallback;
    } catch (SecurityException ignored) {
      return null;
    }
  }

  private static boolean isMac(String s) {
    return s != null && MAC_RE.matcher(s.trim()).matches();
  }

  static Result send(Context ctx, String remoteMac, String action, String json) {
    if (!isMac(remoteMac)) {
      return new Result(false, "Remote Bluetooth MAC not found");
    }
    Intent i = new Intent(KEYMAP_ACTION);
    i.setComponent(new ComponentName(KEYMAP_PKG, KEYMAP_CLS));
    i.putExtra("address", remoteMac);
    i.putExtra("action", action);
    i.putExtra("json", json);
    try {
      ComponentName started = ctx.startService(i);
      if (started == null) {
        return new Result(false, "KeyMapService missing or disabled (" + KEYMAP_PKG + ")");
      }
      return new Result(true, "Sent " + action + " to " + remoteMac);
    } catch (Throwable t) {
      return new Result(false, action + " failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
    }
  }
}
