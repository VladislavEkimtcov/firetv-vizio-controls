package io.github.vladislavekimtcov.vizioir;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import java.util.List;
import java.util.Map;

/** Sends codes through the remote: instantly, in timed sequences, or by programming its buttons. */
final class Sender {
  /** Upstream waits 6 s between full_sync and state_switch (firetv-remote-tricks). */
  private static final long FLASH_SWITCH_DELAY_MS = 6500L;

  interface Listener {
    /** A code of a sequence went out (or failed). Not called for button programming. */
    void onStep(int index, Catalog.Code code, KeyMapSender.Result result);

    void onDone(boolean ok, String message);
  }

  private final Context ctx;
  private final Handler handler = new Handler(Looper.getMainLooper());
  private String mac;
  private boolean busy;
  private boolean programming;

  Sender(Context context) {
    ctx = context.getApplicationContext();
    mac = KeyMapSender.resolveRemoteMac(ctx);
  }

  String mac() {
    return mac;
  }

  String refreshMac() {
    mac = KeyMapSender.resolveRemoteMac(ctx);
    return mac;
  }

  boolean busy() {
    return busy;
  }

  /** Between full_sync and state_switch: must not be cancelled. */
  boolean programming() {
    return programming;
  }

  /** Fires one code now (KeyMapService instant_blast). Nothing on the remote changes. */
  KeyMapSender.Result blast(Catalog.Code code) {
    if (mac == null) refreshMac();
    return KeyMapSender.send(ctx, mac, "instant_blast", NecIr.instantFireJson(code.addr, code.cmd));
  }

  /** Fires the steps one after another, each followed by its pause. Stops at the first failure. */
  void sequence(final List<Catalog.Step> steps, final Listener listener) {
    busy = true;
    long at = 0;
    for (int i = 0; i < steps.size(); i++) {
      final int index = i;
      final Catalog.Step step = steps.get(i);
      handler.postDelayed(() -> {
        KeyMapSender.Result r = blast(step.code);
        listener.onStep(index, step.code, r);
        if (!r.ok) {
          cancel();
          listener.onDone(false, r.message);
        } else if (index == steps.size() - 1) {
          busy = false;
          listener.onDone(true, null);
        }
      }, at);
      at += step.pauseAfterMs;
    }
  }

  /**
   * Fallback for remotes that ignore instant_blast: writes a button table (Power, VolumeUp,
   * VolumeDown, Mute) and makes it active. full_sync erases every table on the remote, including
   * the TV codes Fire TV's Equipment Control set up, until Fire TV writes its own back.
   */
  void program(final Map<String, Catalog.Code> buttons, final Listener listener) {
    if (mac == null) refreshMac();
    busy = true;
    programming = true;
    KeyMapSender.Result r = KeyMapSender.send(ctx, mac, "full_sync", NecIr.tableUpdateJson(buttons, false));
    if (!r.ok) {
      busy = false;
      programming = false;
      listener.onDone(false, r.message);
      return;
    }
    handler.postDelayed(() -> {
      KeyMapSender.Result r2 = KeyMapSender.send(ctx, mac, "state_switch", NecIr.stateSwitchJson());
      busy = false;
      programming = false;
      listener.onDone(r2.ok, r2.message);
    }, FLASH_SWITCH_DELAY_MS);
  }

  void cancel() {
    handler.removeCallbacksAndMessages(null);
    busy = false;
    programming = false;
  }
}
