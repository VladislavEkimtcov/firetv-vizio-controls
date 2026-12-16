package io.github.vladislavekimtcov.vizioir;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * What the app remembers: the chosen device, the sending method, and per device the last value
 * sent for each setting and the steps sent for each level. IR is one-way, so these record what
 * this app sent, not what the device is doing.
 */
final class Prefs {
  private static final String PROFILE = "selected_profile_id";
  private static final String DEVICE = "device_label";
  private static final String PROGRAM_MODE = "program_power_button";

  private final SharedPreferences sp;

  Prefs(Context c) {
    sp = c.getSharedPreferences("vizio_ir_prefs", Context.MODE_PRIVATE);
  }

  String profileId() {
    return sp.getString(PROFILE, null);
  }

  /** The device name to show: the model picked in search, else the family's short name. */
  String deviceLabel(Catalog.Profile p) {
    String d = sp.getString(DEVICE, null);
    return d != null && p.id.equals(profileId()) ? d : p.shortName;
  }

  void setProfile(Catalog.Profile p, String deviceLabel) {
    sp.edit().putString(PROFILE, p.id).putString(DEVICE, deviceLabel).apply();
  }

  boolean programMode() {
    return sp.getBoolean(PROGRAM_MODE, false);
  }

  void setProgramMode(boolean on) {
    sp.edit().putBoolean(PROGRAM_MODE, on).apply();
  }

  String choice(Catalog.Profile p, String id) {
    return sp.getString("choice." + p.id + "." + id, null);
  }

  void setChoice(Catalog.Profile p, String id, String option) {
    sp.edit().putString("choice." + p.id + "." + id, option).apply();
  }

  int tally(Catalog.Profile p, String id) {
    return sp.getInt("tally." + p.id + "." + id, 0);
  }

  void setTally(Catalog.Profile p, String id, int steps) {
    sp.edit().putInt("tally." + p.id + "." + id, steps).apply();
  }

  /** True once this app has sent a reset, so the tallies count from factory 0. */
  boolean anchored(Catalog.Profile p) {
    return sp.getBoolean("anchored." + p.id, false);
  }

  /** After a reset: forget the remembered settings, zero the tallies, count from factory. */
  void audioReset(Catalog.Profile p) {
    SharedPreferences.Editor e = sp.edit();
    String choice = "choice." + p.id + ".";
    String tally = "tally." + p.id + ".";
    for (String key : sp.getAll().keySet()) {
      if (key.startsWith(choice) || key.startsWith(tally)) e.remove(key);
    }
    e.putBoolean("anchored." + p.id, true).apply();
  }
}
