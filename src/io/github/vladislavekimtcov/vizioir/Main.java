package io.github.vladislavekimtcov.vizioir;

import static io.github.vladislavekimtcov.vizioir.Ui.ACCENT;
import static io.github.vladislavekimtcov.vizioir.Ui.ACCENT_2;
import static io.github.vladislavekimtcov.vizioir.Ui.BAD;
import static io.github.vladislavekimtcov.vizioir.Ui.CLEAR;
import static io.github.vladislavekimtcov.vizioir.Ui.GOOD;
import static io.github.vladislavekimtcov.vizioir.Ui.LIGHT;
import static io.github.vladislavekimtcov.vizioir.Ui.MATCH;
import static io.github.vladislavekimtcov.vizioir.Ui.MEDIUM;
import static io.github.vladislavekimtcov.vizioir.Ui.MONO;
import static io.github.vladislavekimtcov.vizioir.Ui.PANEL;
import static io.github.vladislavekimtcov.vizioir.Ui.REGULAR;
import static io.github.vladislavekimtcov.vizioir.Ui.SCRIM;
import static io.github.vladislavekimtcov.vizioir.Ui.STROKE;
import static io.github.vladislavekimtcov.vizioir.Ui.SURFACE;
import static io.github.vladislavekimtcov.vizioir.Ui.SURFACE_2;
import static io.github.vladislavekimtcov.vizioir.Ui.SURFACE_FOCUS;
import static io.github.vladislavekimtcov.vizioir.Ui.TEXT;
import static io.github.vladislavekimtcov.vizioir.Ui.TEXT_2;
import static io.github.vladislavekimtcov.vizioir.Ui.TEXT_3;
import static io.github.vladislavekimtcov.vizioir.Ui.WRAP;
import static io.github.vladislavekimtcov.vizioir.Ui.alpha;
import static io.github.vladislavekimtcov.vizioir.Ui.bindFocus;
import static io.github.vladislavekimtcov.vizioir.Ui.col;
import static io.github.vladislavekimtcov.vizioir.Ui.dp;
import static io.github.vladislavekimtcov.vizioir.Ui.eyebrow;
import static io.github.vladislavekimtcov.vizioir.Ui.gradient;
import static io.github.vladislavekimtcov.vizioir.Ui.icon;
import static io.github.vladislavekimtcov.vizioir.Ui.lines;
import static io.github.vladislavekimtcov.vizioir.Ui.lp;
import static io.github.vladislavekimtcov.vizioir.Ui.margins;
import static io.github.vladislavekimtcov.vizioir.Ui.oneLine;
import static io.github.vladislavekimtcov.vizioir.Ui.ring;
import static io.github.vladislavekimtcov.vizioir.Ui.round;
import static io.github.vladislavekimtcov.vizioir.Ui.row;
import static io.github.vladislavekimtcov.vizioir.Ui.text;

import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * The whole app: a category rail, the selected category's controls, a footer that explains the
 * focused control, and overlays for picking the device, the code reference, settings, confirmations
 * and remote pass-through. Every code goes out through the Fire TV remote's own IR LED.
 */
public final class Main extends Activity {
  /** KeyMapService fires one code per ~450 ms (logged on an AFTHY7ABBA); faster repeats only queue up. */
  private static final long REPEAT_MS = 450L;
  private static final long PASS_REPEAT_MS = 450L;
  private static final long PASS_IDLE_MS = 120_000L;

  private enum Layer { NONE, PICKER, GUIDE, SETTINGS, CONFIRM, PASS, MANUAL, FOLLOW_UP }

  private static final class ManualTarget {
    final String title;
    final String menuHint;
    final Catalog.Code code;
    final Catalog.Manual manual;
    final Catalog.Choice choice;
    final Catalog.Preset preset;
    final boolean fromControl;

    ManualTarget(String title, String menuHint, Catalog.Code code, Catalog.Manual manual,
        Catalog.Choice choice, Catalog.Preset preset, boolean fromControl) {
      this.title = title;
      this.menuHint = menuHint;
      this.code = code;
      this.manual = manual;
      this.choice = choice;
      this.preset = preset;
      this.fromControl = fromControl;
    }
  }

  private final Handler handler = new Handler(Looper.getMainLooper());
  private Prefs prefs;
  private Sender sender;
  private Catalog.Profile profile;
  private String deviceLabel;
  private boolean firstRun;
  private int categoryIndex = -1;

  private FrameLayout root;
  private LinearLayout mainLayer;
  private Layer layer = Layer.NONE;
  private View overlay;
  private View focusBeforeOverlay;

  private LinearLayout rail;
  private final List<View> railItems = new ArrayList<>();
  private final List<Ui.Surface> railSurfaces = new ArrayList<>();
  private final List<TextView> railLabels = new ArrayList<>();
  private final List<ImageView> railIcons = new ArrayList<>();
  private View remoteDot;
  private TextView remoteLine;

  private LinearLayout contentColumn;
  private TextView contentTitle;
  private TextView contentSubtitle;
  private ScrollView contentScroll;
  private LinearLayout controlsBox;
  private View lastContentFocus;
  /** Re-reads remembered values into the visible controls (after a reset or a preset). */
  private final List<Runnable> refreshers = new ArrayList<>();

  private LinearLayout deviceChip;
  private LinearLayout codesChip;
  private LinearLayout settingsChip;

  private TextView detailTitle;
  private TextView detailMeta;
  private TextView detailMore;
  private TextView detailBody;
  private ManualTarget focusedManual;
  private ManualTarget lastCategoryManual;
  private Ui.IrWaves statusWaves;
  private TextView statusTitle;
  private TextView statusBody;

  private long lastRepeatAt;
  private int presetRun;
  private Runnable presetCancel;

  private EditText pickerSearch;
  private LinearLayout pickerGrid;
  private TextView pickerCount;
  private View pickerFocus;

  private Ui.Dpad passPad;
  private TextView passLast;
  private long passKeyAt;
  private final Runnable passIdle = () -> stopPass("Stopped after two minutes without a key press.");

  // ---------------------------------------------------------------------------------------------
  // Lifecycle

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    Ui.init(this);
    prefs = new Prefs(this);
    sender = new Sender(this);
    Catalog.Profile saved = Catalog.findProfile(prefs.profileId());
    firstRun = saved == null;
    profile = saved != null ? saved : Catalog.DEFAULT;
    deviceLabel = prefs.deviceLabel(profile);

    root = new FrameLayout(this);
    root.setBackground(new Ui.Backdrop());
    mainLayer = buildMain();
    root.addView(mainLayer, new FrameLayout.LayoutParams(MATCH, MATCH));
    setContentView(root);

    applyProfile();
    if (firstRun) {
      openPicker();
    } else {
      focusContentEntry();
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (sender.mac() == null) sender.refreshMac();
    updateRemoteStatus();
  }

  @Override
  protected void onPause() {
    if (layer == Layer.PASS) stopPass(null);
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    // A half-programmed remote (tables erased, new one not switched in) is worse than finishing.
    if (!sender.programming()) sender.cancel();
    super.onDestroy();
  }

  // ---------------------------------------------------------------------------------------------
  // Keys

  @Override
  public boolean dispatchKeyEvent(KeyEvent e) {
    if (layer == Layer.PASS && passKey(e)) return true;
    int kc = e.getKeyCode();
    boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
    boolean first = down && e.getRepeatCount() == 0;
    if (kc == KeyEvent.KEYCODE_BACK) {
      if (first) onBack();
      return true;
    }
    if (kc == KeyEvent.KEYCODE_MENU) {
      if (first) {
        if (layer == Layer.NONE) {
          openSettings();
        } else if (layer == Layer.SETTINGS || layer == Layer.MANUAL) {
          closeOverlay();
        }
      }
      return true;
    }
    if (down && layer == Layer.NONE && navigate(kc)) return true;
    return super.dispatchKeyEvent(e);
  }

  private void onBack() {
    switch (layer) {
      case PICKER:
        if (firstRun) {
          finish();
        } else {
          closeOverlay();
        }
        return;
      case GUIDE:
      case SETTINGS:
      case CONFIRM:
      case MANUAL:
      case FOLLOW_UP:
        closeOverlay();
        return;
      case PASS:
        return;
      case NONE:
      default:
        break;
    }
    if (sender.programming()) {
      status(ACCENT, "Programming the remote…", "Almost done: stopping now would leave its buttons half-written.", false);
      return;
    }
    if (sender.busy()) {
      sender.cancel();
      if (presetCancel != null) presetCancel.run();
      status(BAD, "Cancelled", "No more codes will be sent.", false);
      return;
    }
    View f = getCurrentFocus();
    if (f != null && !isInside(f, rail) && !railItems.isEmpty()) {
      railItems.get(categoryIndex).requestFocus();
    } else {
      finish();
    }
  }

  /**
   * Keeps D-pad moves predictable. Android's geometric search would happily jump from the top of
   * the content to a rail item up-left (switching category), or diagonally into another row. In the
   * content: Up past the top goes to the header, Down past the bottom stays, Left with nothing in
   * the same row goes to the rail, Right with nothing in the same row stays. Moves inside the grid
   * are left to the ScrollView, which scrolls smoothly.
   */
  private boolean navigate(int kc) {
    View f = getCurrentFocus();
    if (f == null || railItems.isEmpty()) return false;
    if (isInside(f, controlsBox)) {
      FocusFinder ff = FocusFinder.getInstance();
      switch (kc) {
        case KeyEvent.KEYCODE_DPAD_LEFT: {
          View next = ff.findNextFocus(controlsBox, f, View.FOCUS_LEFT);
          if (next != null && sameRow(f, next)) return false;
          railItems.get(categoryIndex).requestFocus();
          return true;
        }
        case KeyEvent.KEYCODE_DPAD_RIGHT: {
          View next = ff.findNextFocus(controlsBox, f, View.FOCUS_RIGHT);
          return next == null || !sameRow(f, next);
        }
        case KeyEvent.KEYCODE_DPAD_UP:
          if (ff.findNextFocus(controlsBox, f, View.FOCUS_UP) != null || contentScroll.canScrollVertically(-1)) {
            return false;
          }
          deviceChip.requestFocus();
          return true;
        case KeyEvent.KEYCODE_DPAD_DOWN:
          return ff.findNextFocus(controlsBox, f, View.FOCUS_DOWN) == null && !contentScroll.canScrollVertically(1);
        default:
          return false;
      }
    }
    if (kc == KeyEvent.KEYCODE_DPAD_RIGHT && isInside(f, rail)) {
      focusContentEntry();
      return true;
    }
    if (kc == KeyEvent.KEYCODE_DPAD_UP && f == railItems.get(0)) {
      deviceChip.requestFocus();
      return true;
    }
    if (kc == KeyEvent.KEYCODE_DPAD_DOWN && (f == deviceChip || f == codesChip || f == settingsChip)) {
      focusContentEntry();
      return true;
    }
    return false;
  }

  /** True when a and b (both in controlsBox) overlap vertically, i.e. sit in the same row. */
  private boolean sameRow(View a, View b) {
    Rect ra = new Rect();
    Rect rb = new Rect();
    a.getDrawingRect(ra);
    b.getDrawingRect(rb);
    controlsBox.offsetDescendantRectToMyCoords(a, ra);
    controlsBox.offsetDescendantRectToMyCoords(b, rb);
    return ra.top < rb.bottom && rb.top < ra.bottom;
  }

  private static boolean isSelectKey(int kc) {
    return kc == KeyEvent.KEYCODE_DPAD_CENTER || kc == KeyEvent.KEYCODE_ENTER
        || kc == KeyEvent.KEYCODE_NUMPAD_ENTER || kc == KeyEvent.KEYCODE_BUTTON_A;
  }

  private static boolean isInside(View v, View ancestor) {
    if (v == null || ancestor == null) return false;
    if (v == ancestor) return true;
    ViewParent p = v.getParent();
    while (p != null) {
      if (p == ancestor) return true;
      p = p.getParent();
    }
    return false;
  }

  /** The first D-pad target in reading order (scroll containers are not targets themselves). */
  private static View firstFocusable(View v) {
    if (v.getVisibility() != View.VISIBLE) return null;
    if (v.isFocusable() && !(v instanceof ScrollView)) return v;
    if (v instanceof ViewGroup) {
      ViewGroup g = (ViewGroup) v;
      for (int i = 0; i < g.getChildCount(); i++) {
        View f = firstFocusable(g.getChildAt(i));
        if (f != null) return f;
      }
    }
    return null;
  }

  private void focusContentEntry() {
    View target = lastContentFocus;
    if (target == null || !target.isAttachedToWindow() || !isInside(target, controlsBox)) {
      target = firstFocusable(controlsBox);
    }
    if (target != null) {
      target.requestFocus();
    } else if (!railItems.isEmpty()) {
      railItems.get(Math.max(0, categoryIndex)).requestFocus();
    }
  }

  // ---------------------------------------------------------------------------------------------
  // Main screen

  private LinearLayout buildMain() {
    LinearLayout main = col(this);
    main.setPadding(dp(48), dp(26), dp(48), dp(24));
    // Focused controls grow and glow past their scroll view's edge: let them draw into the margins.
    main.setClipChildren(false);
    main.setClipToPadding(false);
    main.addView(buildHeader(), lp(MATCH, WRAP));
    LinearLayout body = new LinearLayout(this);
    body.setOrientation(LinearLayout.HORIZONTAL);
    body.setClipChildren(false);
    body.addView(buildRail(), lp(dp(200), MATCH));
    contentColumn = buildContent();
    body.addView(contentColumn, margins(lp(0, MATCH, 1f), dp(12), 0, 0, 0));
    main.addView(body, margins(lp(MATCH, 0, 1f), 0, dp(14), 0, 0));
    main.addView(buildFooter(), margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));
    return main;
  }

  private View appMark(int sizeDp, int iconDp) {
    FrameLayout mark = new FrameLayout(this);
    mark.setBackground(gradient(ACCENT, ACCENT_2, sizeDp * 0.3f));
    mark.addView(icon(this, R.drawable.ic_ir, Color.WHITE),
        new FrameLayout.LayoutParams(dp(iconDp), dp(iconDp), Gravity.CENTER));
    mark.setLayoutParams(lp(dp(sizeDp), dp(sizeDp)));
    return mark;
  }

  private View buildHeader() {
    LinearLayout h = row(this);
    h.addView(appMark(38, 22));
    LinearLayout titles = col(this);
    titles.addView(text(this, "Vizio Controls", 19, TEXT, MEDIUM));
    titles.addView(text(this, "Your Fire TV remote, now a Vizio remote", 12, TEXT_3, REGULAR),
        margins(lp(WRAP, WRAP), 0, dp(4), 0, 0));
    h.addView(titles, margins(lp(0, WRAP, 1f), dp(14), 0, 0, 0));

    deviceChip = chip(kindIcon(profile.kind), deviceLabel, true, focused -> {
      if (focused) {
        showDetail("Change device", profile.kind.label,
            "Now: " + deviceLabel + " (" + profile.name + "). Pick another Vizio sound bar, TV or Blu-ray player.");
      }
    });
    deviceChip.setOnClickListener(v -> openPicker());
    h.addView(deviceChip);

    codesChip = chip(R.drawable.ic_book, "Codes", false, focused -> {
      if (focused) {
        showDetail("Code reference", profile.codes().size() + " codes",
            "Every code for this device with what it does, in hex. Nothing is sent from there.");
      }
    });
    codesChip.setOnClickListener(v -> openGuide());
    h.addView(codesChip, margins(lp(WRAP, WRAP), dp(4), 0, 0, 0));

    settingsChip = chip(R.drawable.ic_settings, null, false, focused -> {
      if (focused) {
        showDetail("Settings & manual", "☰ Menu",
            "Full manual reference for the selected command, plus remote, sending mode and device.");
      }
    });
    settingsChip.setOnClickListener(v -> openSettings());
    h.addView(settingsChip, margins(lp(WRAP, WRAP), dp(4), 0, -dp(4), 0));
    return h;
  }

  /** A pill button for the header and dialogs. iconRes 0: text only. label null: icon only. */
  private LinearLayout chip(int iconRes, String label, boolean chevron, Ui.Hook hook) {
    LinearLayout c = row(this);
    c.setId(View.generateViewId());
    int in = 4;
    int padH = label == null ? 11 : 16;
    c.setPadding(dp(padH + in), dp(9 + in), dp(padH + in), dp(9 + in));
    if (iconRes != 0) c.addView(icon(this, iconRes, TEXT_2), lp(dp(17), dp(17)));
    if (label != null) {
      TextView t = oneLine(text(this, label, 14, TEXT, MEDIUM));
      c.addView(t, margins(lp(WRAP, WRAP), iconRes != 0 ? dp(9) : 0, 0, 0, 0));
      c.setTag(t);
    }
    if (chevron) {
      c.addView(icon(this, R.drawable.ic_chevron_down, TEXT_3), margins(lp(dp(14), dp(14)), dp(6), 0, 0, 0));
    }
    bindFocus(c, new Ui.Surface(22, in).colors(SURFACE, SURFACE_FOCUS), 1.06f, hook);
    return c;
  }

  private View buildRail() {
    LinearLayout box = col(this);
    rail = col(this);
    box.addView(rail, lp(MATCH, WRAP));
    box.addView(new View(this), lp(MATCH, 0, 1f));
    LinearLayout st = row(this);
    st.setPadding(dp(20), 0, dp(6), dp(6));
    remoteDot = new View(this);
    st.addView(remoteDot, lp(dp(8), dp(8)));
    remoteLine = lines(text(this, "", 12, TEXT_3, REGULAR), 2);
    st.addView(remoteLine, margins(lp(0, WRAP, 1f), dp(10), 0, 0, 0));
    box.addView(st, lp(MATCH, WRAP));
    return box;
  }

  private void rebuildRail() {
    rail.removeAllViews();
    railItems.clear();
    railSurfaces.clear();
    railLabels.clear();
    railIcons.clear();
    for (int i = 0; i < profile.categories.size(); i++) {
      final int index = i;
      final Catalog.Category cat = profile.categories.get(i);
      LinearLayout item = row(this);
      item.setId(View.generateViewId());
      item.setPadding(dp(20), dp(11), dp(12), dp(11));
      ImageView ic = icon(this, iconFor(cat.icon), TEXT_3);
      item.addView(ic, lp(dp(20), dp(20)));
      TextView label = oneLine(text(this, cat.title, 15, TEXT_2, MEDIUM));
      item.addView(label, margins(lp(0, WRAP, 1f), dp(14), 0, 0, 0));
      Ui.Surface s = new Ui.Surface(14, 4).colors(CLEAR, SURFACE_FOCUS).stroke(CLEAR)
          .selectedStyle(SURFACE_2, CLEAR, true);
      bindFocus(item, s, 1.03f, focused -> {
        if (focused) {
          selectCategory(index, true);
          int n = Catalog.Profile.codesOf(cat).size();
          showDetail(cat.title, n > 0 ? n + " codes" : "", cat.subtitle + ". ▶ or OK to go in.");
        }
        styleRail();
      });
      item.setOnClickListener(v -> focusContentEntry());
      rail.addView(item, margins(lp(MATCH, WRAP), 0, 0, 0, dp(1)));
      railItems.add(item);
      railSurfaces.add(s);
      railLabels.add(label);
      railIcons.add(ic);
    }
    styleRail();
  }

  private void styleRail() {
    for (int i = 0; i < railItems.size(); i++) {
      boolean sel = i == categoryIndex;
      boolean foc = railItems.get(i).isFocused();
      railSurfaces.get(i).setSelected(sel);
      railLabels.get(i).setTextColor(sel || foc ? TEXT : TEXT_2);
      railIcons.get(i).setColorFilter(sel ? ACCENT : (foc ? TEXT : TEXT_3), PorterDuff.Mode.SRC_IN);
    }
  }

  private LinearLayout buildContent() {
    LinearLayout c = col(this);
    contentTitle = text(this, "", 27, TEXT, LIGHT);
    contentSubtitle = oneLine(text(this, "", 13, TEXT_3, REGULAR));
    c.addView(contentTitle, margins(lp(WRAP, WRAP), dp(6), dp(2), 0, 0));
    c.addView(contentSubtitle, margins(lp(WRAP, WRAP), dp(7), dp(6), 0, 0));
    contentScroll = new Ui.FadeScrollView(this, 22);
    controlsBox = col(this);
    controlsBox.setClipChildren(false);
    controlsBox.setClipToPadding(false);
    controlsBox.setPadding(dp(10), dp(6), dp(10), dp(10));
    contentScroll.addView(controlsBox, new FrameLayout.LayoutParams(MATCH, WRAP));
    // Keep clipping here: this clip is the scroll view's own bounds, glow margin included.
    c.addView(contentScroll, margins(lp(MATCH, 0, 1f), -dp(10), dp(8), -dp(10), 0));
    return c;
  }

  private View buildFooter() {
    LinearLayout f = new LinearLayout(this);
    f.setOrientation(LinearLayout.HORIZONTAL);

    LinearLayout d = col(this);
    d.setPadding(dp(20), dp(13), dp(20), dp(14));
    d.setBackground(new Ui.Surface(18, 0).colors(SURFACE, SURFACE));
    LinearLayout top = row(this);
    detailTitle = oneLine(text(this, "", 15, TEXT, MEDIUM));
    top.addView(detailTitle, lp(0, WRAP, 1f));
    detailMeta = oneLine(text(this, "", 12, TEXT_3, MONO));
    top.addView(detailMeta, margins(lp(WRAP, WRAP), dp(12), 0, 0, 0));
    detailMore = oneLine(text(this, "☰ for more details", 11.5f, TEXT_2, MEDIUM));
    detailMore.setPadding(dp(9), dp(3), dp(9), dp(4));
    detailMore.setBackground(round(SURFACE_2, 10));
    detailMore.setVisibility(View.GONE);
    top.addView(detailMore, margins(lp(WRAP, WRAP), dp(10), 0, 0, 0));
    d.addView(top);
    detailBody = lines(text(this, "", 13, TEXT_2, REGULAR), 2);
    detailBody.setMinLines(2);
    d.addView(detailBody, margins(lp(MATCH, WRAP), 0, dp(7), 0, 0));
    f.addView(d, lp(0, WRAP, 1f));

    LinearLayout s = row(this);
    s.setPadding(dp(14), dp(12), dp(16), dp(12));
    s.setBackground(new Ui.Surface(18, 0).colors(SURFACE, SURFACE));
    statusWaves = new Ui.IrWaves(this);
    s.addView(statusWaves, lp(dp(40), dp(40)));
    LinearLayout sc = col(this);
    statusTitle = oneLine(text(this, "", 14, TEXT, MEDIUM));
    statusBody = lines(text(this, "", 12, TEXT_3, REGULAR), 2);
    sc.addView(statusTitle);
    sc.addView(statusBody, margins(lp(MATCH, WRAP), 0, dp(5), 0, 0));
    s.addView(sc, margins(lp(0, WRAP, 1f), dp(10), 0, 0, 0));
    f.addView(s, margins(lp(dp(268), MATCH), dp(12), 0, 0, 0));
    return f;
  }

  private void applyProfile() {
    categoryIndex = -1;
    lastContentFocus = null;
    focusedManual = null;
    lastCategoryManual = null;
    rebuildRail();
    selectCategory(0, false);
    TextView label = (TextView) deviceChip.getTag();
    label.setText(deviceLabel);
    ((ImageView) deviceChip.getChildAt(0)).setImageResource(kindIcon(profile.kind));
    updateRemoteStatus();
    idleStatus();
    showDetail(profile.name, profile.tested() ? "Tested on " + profile.testedOn : "Unconfirmed",
        profile.summary);
  }

  private void selectCategory(int index, boolean animate) {
    if (index == categoryIndex) return;
    categoryIndex = index;
    lastContentFocus = null;
    focusedManual = null;
    lastCategoryManual = null;
    Catalog.Category cat = profile.categories.get(index);
    contentTitle.setText(cat.title);
    contentSubtitle.setText(cat.subtitle);
    buildControls(cat);
    contentScroll.scrollTo(0, 0);
    styleRail();
    if (animate) {
      contentColumn.animate().cancel();
      contentColumn.setAlpha(0f);
      contentColumn.setTranslationX(dp(16));
      contentColumn.animate().alpha(1f).translationX(0f).setDuration(240).setInterpolator(Ui.EASE).start();
    }
  }

  private void showDetail(String title, String meta, String body) {
    showDetail(title, meta, body, null);
  }

  private void showDetail(String title, String meta, String body, ManualTarget target) {
    detailTitle.setText(title);
    detailMeta.setTypeface(REGULAR);
    detailMeta.setText(meta);
    detailBody.setText(body);
    focusedManual = target;
    if (target != null) lastCategoryManual = target;
    boolean hasManual = target != null && target.manual != null;
    detailMore.setVisibility(hasManual ? View.VISIBLE : View.GONE);
  }

  private void showCode(String title, Catalog.Code code, String body, ManualTarget target) {
    showDetail(title, "", body, target);
    detailMeta.setTypeface(MONO);
    detailMeta.setText((code.ledName != null ? code.ledName + " LED · " : "") + "NEC " + code.hex());
  }

  private void status(int tone, String title, String body, boolean animate) {
    statusTitle.setText(title);
    statusTitle.setTextColor(tone == BAD ? BAD : TEXT);
    statusBody.setText(body);
    if (animate) {
      statusWaves.play(tone);
    } else {
      statusWaves.setColor(tone == BAD ? BAD : TEXT_3);
    }
  }

  private String noun() {
    switch (profile.kind) {
      case TV:
        return "TV";
      case BLURAY:
        return "Blu-ray player";
      default:
        return "sound bar";
    }
  }

  private void idleStatus() {
    if (sender.mac() == null) {
      status(BAD, "No remote found", "Pair your Fire TV remote, then open this app again.", false);
    } else {
      status(TEXT_3, "Ready", "Point the remote at your " + noun() + " and press OK on any control.", false);
    }
  }

  private void updateRemoteStatus() {
    boolean ok = sender.mac() != null;
    remoteDot.setBackground(Ui.dot(ok ? GOOD : BAD, 8));
    String line = ok ? "Remote ready" : "Remote not found";
    if (ok && prefs.programMode()) line += "\nPower-button mode";
    remoteLine.setText(line);
  }

  // ---------------------------------------------------------------------------------------------
  // Controls

  private void buildControls(Catalog.Category cat) {
    controlsBox.removeAllViews();
    refreshers.clear();
    List<Catalog.Control> cs = cat.controls;
    int i = 0;
    while (i < cs.size()) {
      Catalog.Control c = cs.get(i);
      int per = c instanceof Catalog.Action ? 3 : (c instanceof Catalog.Preset || c instanceof Catalog.Stepper) ? 2 : 1;
      if (per == 1) {
        controlsBox.addView(viewFor(c), lp(MATCH, WRAP));
        i++;
        continue;
      }
      List<View> views = new ArrayList<>();
      int j = i;
      while (j < cs.size() && cs.get(j).getClass() == c.getClass()) {
        views.add(viewFor(cs.get(j)));
        j++;
      }
      for (int k = 0; k < views.size(); k += per) {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        for (int m = 0; m < per; m++) {
          View v = k + m < views.size() ? views.get(k + m) : new View(this);
          r.addView(v, lp(0, MATCH, 1f));
        }
        controlsBox.addView(r, lp(MATCH, WRAP));
      }
      i = j;
    }
  }

  private View viewFor(Catalog.Control c) {
    if (c instanceof Catalog.Action) return actionTile((Catalog.Action) c);
    if (c instanceof Catalog.Choice) return choiceRow((Catalog.Choice) c);
    if (c instanceof Catalog.Stepper) return stepper((Catalog.Stepper) c);
    if (c instanceof Catalog.Preset) return presetCard((Catalog.Preset) c);
    if (c instanceof Catalog.Keypad) return keypad((Catalog.Keypad) c);
    if (c instanceof Catalog.PassThrough) return passCard((Catalog.PassThrough) c);
    TextView note = lines(text(this, c.caption, 12.5f, TEXT_3, REGULAR), 2);
    note.setPadding(dp(8), 0, dp(8), dp(8));
    return note;
  }

  private View actionTile(final Catalog.Action a) {
    final LinearLayout t = row(this);
    t.setId(View.generateViewId());
    t.setPadding(dp(21), dp(15), dp(16), dp(15));
    t.setMinimumHeight(dp(68));
    if (a.code.led != 0) {
      t.addView(new Ui.Led(this, a.code.led), margins(lp(dp(16), dp(16)), 0, 0, dp(12), 0));
    }
    LinearLayout c = col(this);
    c.addView(oneLine(text(this, a.title, 15, a.confirm ? BAD : TEXT, MEDIUM)));
    c.addView(oneLine(text(this, a.caption, 12, TEXT_3, REGULAR)), margins(lp(WRAP, WRAP), 0, dp(5), 0, 0));
    t.addView(c, lp(0, WRAP, 1f));
    final Ui.Surface s = new Ui.Surface(16, 5).colors(SURFACE, SURFACE_FOCUS);
    if (a.confirm) s.accent(BAD);
    final ManualTarget mt = new ManualTarget(a.title, "Effect, LEDs & notes", a.code, a.code.manual, null, null, true);
    bindFocus(t, s, 1.045f, focused -> {
      if (focused) {
        lastContentFocus = t;
        showCode(a.title, a.code, a.explanation + (a.confirm ? " Asks first." : ""), mt);
      }
    });
    t.setOnClickListener(v -> {
      if (a.confirm) {
        confirm(a.title + "?", a.explanation, a.title, () -> sendAndFollowUp(a, s));
      } else {
        sendAndFollowUp(a, s);
      }
    });
    return t;
  }

  private View choiceRow(final Catalog.Choice c) {
    LinearLayout card = row(this);
    card.setPadding(dp(23), dp(9), dp(10), dp(9));
    card.setBackground(new Ui.Surface(18, 5).colors(SURFACE, SURFACE));
    LinearLayout titles = col(this);
    titles.addView(oneLine(text(this, c.title, 15, TEXT, MEDIUM)));
    titles.addView(oneLine(text(this, c.caption, 12, TEXT_3, REGULAR)), margins(lp(WRAP, WRAP), 0, dp(5), 0, 0));
    card.addView(titles, lp(0, WRAP, 1f));
    final List<TextView> pills = new ArrayList<>();
    final List<Ui.Surface> surfaces = new ArrayList<>();
    for (final Catalog.Option o : c.options) {
      final TextView pill = text(this, o.label, 14, TEXT_2, MEDIUM);
      pill.setId(View.generateViewId());
      pill.setGravity(Gravity.CENTER);
      pill.setMinWidth(dp(94));
      pill.setPadding(dp(22), dp(14), dp(22), dp(14));
      pill.setCompoundDrawablePadding(dp(7));
      final Ui.Surface s = new Ui.Surface(24, 4).colors(SURFACE, SURFACE_FOCUS)
          .selectedStyle(alpha(ACCENT, 0.16f), alpha(ACCENT, 0.6f), false);
      final Catalog.Manual manual = o.code.manual != null ? o.code.manual : c.manual;
      final ManualTarget mt = new ManualTarget(c.title + ": " + o.label,
          "LEDs, behavior & all options", o.code, manual, c, null, true);
      bindFocus(pill, s, 1.07f, focused -> {
        stylePill(pill, s);
        if (focused) {
          lastContentFocus = pill;
          String last = s.selected() ? " Last value sent from this app." : "";
          showCode(c.title + ": " + o.label, o.code, o.code.explanation + last, mt);
        }
      });
      pill.setOnClickListener(v -> {
        if (send(o.code, c.title + ": " + o.label, s)) {
          showCode(c.title + ": " + o.label, o.code, o.code.explanation + " Last value sent from this app.", mt);
        }
      });
      pills.add(pill);
      surfaces.add(s);
      card.addView(pill, lp(WRAP, WRAP));
    }
    Runnable refresh = () -> {
      String last = prefs.choice(profile, c.id);
      for (int i = 0; i < pills.size(); i++) {
        surfaces.get(i).setSelected(c.options.get(i).label.equals(last));
        stylePill(pills.get(i), surfaces.get(i));
      }
    };
    refresh.run();
    refreshers.add(refresh);
    return card;
  }

  private void stylePill(TextView pill, Ui.Surface s) {
    boolean sel = s.selected();
    pill.setTextColor(pill.isFocused() ? TEXT : sel ? ACCENT : TEXT_2);
    Drawable dot = sel ? Ui.dot(ACCENT, 7) : null;
    if (dot != null) dot.setBounds(0, 0, dp(7), dp(7));
    pill.setCompoundDrawables(dot, null, null, null);
  }

  private View stepper(final Catalog.Stepper st) {
    LinearLayout card = row(this);
    card.setPadding(dp(23), dp(7), dp(8), dp(7));
    card.setBackground(new Ui.Surface(18, 5).colors(SURFACE, SURFACE));
    LinearLayout titles = col(this);
    titles.addView(oneLine(text(this, st.title, 15, TEXT, MEDIUM)));
    titles.addView(oneLine(text(this, st.caption, 12, TEXT_3, REGULAR)), margins(lp(WRAP, WRAP), 0, dp(5), 0, 0));
    card.addView(titles, lp(0, WRAP, 1f));
    final TextView value = text(this, "", 16, TEXT, MEDIUM);
    value.setGravity(Gravity.CENTER);
    value.setMinWidth(dp(st.tally ? 46 : 4));
    card.addView(stepKey(st, false, value), lp(dp(54), dp(54)));
    card.addView(value, lp(WRAP, WRAP));
    card.addView(stepKey(st, true, value), lp(dp(54), dp(54)));
    Runnable refresh = () -> {
      if (!st.tally) return;
      int n = prefs.tally(profile, st.id);
      value.setText(n == 0 ? "0" : n > 0 ? "+" + n : "−" + (-n));
      value.setTextColor(prefs.anchored(profile) ? TEXT : TEXT_2);
    };
    refresh.run();
    refreshers.add(refresh);
    return card;
  }

  private View stepKey(final Catalog.Stepper st, final boolean up, final TextView value) {
    final TextView k = text(this, up ? "+" : "−", 23, TEXT, LIGHT);
    k.setId(View.generateViewId());
    k.setGravity(Gravity.CENTER);
    final Ui.Surface s = new Ui.Surface(27, 5).colors(SURFACE_2, SURFACE_FOCUS);
    final Catalog.Code code = up ? st.up : st.down;
    final Catalog.Manual manual = st.manual != null ? st.manual : code.manual;
    final ManualTarget mt = new ManualTarget(st.title, "LED zero marker & behavior", code, manual, null, null, true);
    bindFocus(k, s, 1.1f, focused -> {
      if (focused) {
        lastContentFocus = k;
        String count = st.tally ? (prefs.anchored(profile)
            ? " The number is the level from factory 0, as sent from this app."
            : " The number counts the steps sent from this app.") : "";
        showCode(code.label, code, st.explanation + count, mt);
      }
    });
    bindRepeatableSelect(k, () -> step(st, up, s, value));
    return k;
  }

  /** Fires action on click, and repeats at most every REPEAT_MS while OK is held down. */
  private void bindRepeatableSelect(View v, final Runnable action) {
    v.setOnClickListener(view -> action.run());
    // Holding OK repeats, at most every REPEAT_MS; the key-up is eaten so it doesn't click again.
    v.setOnKeyListener((view, keyCode, e) -> {
      if (!isSelectKey(keyCode)) return false;
      if (e.getAction() == KeyEvent.ACTION_DOWN) {
        long now = SystemClock.uptimeMillis();
        if (e.getRepeatCount() == 0 || now - lastRepeatAt >= REPEAT_MS) {
          lastRepeatAt = now;
          action.run();
        }
      }
      return true;
    });
  }

  private void step(Catalog.Stepper st, boolean up, Ui.Surface s, TextView value) {
    Catalog.Code code = up ? st.up : st.down;
    if (send(code, code.label, s) && st.tally) {
      prefs.setTally(profile, st.id, prefs.tally(profile, st.id) + (up ? 1 : -1));
      runRefreshers();
    }
  }

  private View presetCard(final Catalog.Preset p) {
    final LinearLayout card = col(this);
    card.setId(View.generateViewId());
    card.setPadding(dp(25), dp(20), dp(22), dp(19));
    LinearLayout top = row(this);
    top.addView(icon(this, R.drawable.ic_quick, ACCENT), lp(dp(18), dp(18)));
    top.addView(oneLine(text(this, p.title, 18, TEXT, MEDIUM)), margins(lp(0, WRAP, 1f), dp(10), 0, 0, 0));
    card.addView(top);
    card.addView(oneLine(text(this, p.caption, 13, TEXT_2, REGULAR)), margins(lp(MATCH, WRAP), 0, dp(7), 0, 0));
    Ui.Flow flow = new Ui.Flow(this, dp(6), dp(6));
    final List<TextView> chips = new ArrayList<>();
    for (Catalog.Step step : p.steps) {
      TextView ch = text(this, step.label, 12, TEXT_2, MEDIUM);
      ch.setPadding(dp(10), dp(5), dp(10), dp(6));
      chips.add(ch);
      flow.addView(ch);
    }
    styleChips(chips, -1, false);
    card.addView(flow, margins(lp(MATCH, WRAP), 0, dp(14), 0, 0));
    card.addView(new View(this), lp(MATCH, 0, 1f));
    final TextView run = oneLine(text(this, runText(p), 12, TEXT_3, REGULAR));
    card.addView(run, margins(lp(MATCH, WRAP), 0, dp(14), 0, 0));
    final Ui.Surface s = new Ui.Surface(20, 5).colors(SURFACE_2, SURFACE_FOCUS);
    final ManualTarget mt = new ManualTarget(p.title, "Steps, LEDs & what changes", null, p.manual, null, p, true);
    bindFocus(card, s, 1.035f, focused -> {
      run.setTextColor(focused ? ACCENT : TEXT_3);
      if (focused) {
        lastContentFocus = card;
        showDetail(p.title, p.steps.size() + " codes", p.explanation, mt);
      }
    });
    card.setOnClickListener(v -> runPreset(p, s, chips, run));
    return card;
  }

  private static String runText(Catalog.Preset p) {
    long secs = (p.durationMs() + 999) / 1000;
    return "OK sends " + p.steps.size() + " codes" + (secs > 0 ? " · about " + secs + " s" : "");
  }

  /** active: index of the step going out; steps before it are done. */
  private void styleChips(List<TextView> chips, int active, boolean failed) {
    for (int i = 0; i < chips.size(); i++) {
      TextView ch = chips.get(i);
      if (active < 0 || i > active) {
        ch.setBackground(round(SURFACE_2, 12));
        ch.setTextColor(TEXT_2);
      } else if (i < active) {
        ch.setBackground(round(alpha(ACCENT, 0.22f), 12));
        ch.setTextColor(ACCENT);
      } else if (failed) {
        ch.setBackground(round(alpha(BAD, 0.25f), 12));
        ch.setTextColor(BAD);
      } else {
        ch.setBackground(gradient(ACCENT, ACCENT_2, 12));
        ch.setTextColor(Color.WHITE);
      }
    }
  }

  private View keypad(Catalog.Keypad kp) {
    LinearLayout box = col(this);
    box.setPadding(0, dp(4), 0, 0);
    for (int r = 0; r < kp.keys.size(); r += 3) {
      LinearLayout line = new LinearLayout(this);
      line.setOrientation(LinearLayout.HORIZONTAL);
      for (int c = 0; c < 3 && r + c < kp.keys.size(); c++) {
        final Catalog.Code code = kp.keys.get(r + c);
        if (code == null) {
          line.addView(new View(this), lp(dp(104), dp(62)));
          continue;
        }
        final TextView k = text(this, code.label, 21, TEXT, LIGHT);
        k.setId(View.generateViewId());
        k.setGravity(Gravity.CENTER);
        final Ui.Surface s = new Ui.Surface(16, 5).colors(SURFACE, SURFACE_FOCUS);
        final String labelTitle = code.label.equals("–") ? "Dash" : "Digit " + code.label;
        final ManualTarget mt = new ManualTarget(labelTitle, "Usage & notes", code, code.manual, null, null, true);
        bindFocus(k, s, 1.08f, focused -> {
          if (focused) {
            lastContentFocus = k;
            showCode(labelTitle, code, code.explanation, mt);
          }
        });
        k.setOnClickListener(v -> send(code, code.label.equals("–") ? "Dash" : "Digit " + code.label, s));
        line.addView(k, lp(dp(104), dp(62)));
      }
      box.addView(line);
    }
    return box;
  }

  private View passCard(final Catalog.PassThrough pt) {
    final LinearLayout card = row(this);
    card.setId(View.generateViewId());
    card.setPadding(dp(25), dp(20), dp(26), dp(20));
    FrameLayout badge = new FrameLayout(this);
    badge.setBackground(gradient(ACCENT, ACCENT_2, 16));
    badge.addView(icon(this, R.drawable.ic_dpad, Color.WHITE), new FrameLayout.LayoutParams(dp(30), dp(30), Gravity.CENTER));
    card.addView(badge, lp(dp(54), dp(54)));
    LinearLayout c = col(this);
    c.addView(oneLine(text(this, pt.title, 18, TEXT, MEDIUM)));
    c.addView(oneLine(text(this, pt.caption, 13, TEXT_2, REGULAR)), margins(lp(MATCH, WRAP), 0, dp(6), 0, 0));
    card.addView(c, margins(lp(0, WRAP, 1f), dp(18), 0, dp(12), 0));
    final TextView go = text(this, "Start  ›", 14, TEXT_3, MEDIUM);
    card.addView(go);
    final Ui.Surface s = new Ui.Surface(20, 5).colors(SURFACE_2, SURFACE_FOCUS);
    final ManualTarget mt = new ManualTarget(pt.title, "Mapped keys & exit", null, pt.manual, null, null, true);
    bindFocus(card, s, 1.025f, focused -> {
      go.setTextColor(focused ? ACCENT : TEXT_3);
      if (focused) {
        lastContentFocus = card;
        showDetail(pt.title, "Arrows · OK · Back · Play", pt.explanation, mt);
      }
    });
    card.setOnClickListener(v -> startPass());
    LinearLayout wrap = col(this);
    wrap.addView(card, lp(MATCH, WRAP));
    wrap.setPadding(0, 0, 0, dp(6));
    return wrap;
  }

  private void runRefreshers() {
    for (Runnable r : refreshers) r.run();
  }

  // ---------------------------------------------------------------------------------------------
  // Sending

  private void sendAndFollowUp(Catalog.Action a, Ui.Surface s) {
    if (send(a.code, a.title, s) && a.followUp != null) {
      openFollowUp(a);
    }
  }

  /** Sends one code; true if it went out (instantly). */
  private boolean send(Catalog.Code code, String what, Ui.Surface s) {
    if (sender.busy()) {
      status(BAD, "Still sending", "Wait for the codes in progress, or press Back to cancel them.", false);
      return false;
    }
    if (prefs.programMode()) {
      programPower(code, what);
      return false;
    }
    KeyMapSender.Result r = sender.blast(code);
    updateRemoteStatus();
    if (!r.ok) {
      if (s != null) s.pulse(BAD);
      status(BAD, "Not sent", r.message, false);
      return false;
    }
    if (s != null) s.pulse(ACCENT);
    status(ACCENT, "Sent to the remote", what + "  ·  " + code.hex(), true);
    remember(code);
    return true;
  }

  /** Records what a code changed: a Choice's value, or a reset that zeroes everything. */
  private void remember(Catalog.Code code) {
    if (code.resets) {
      prefs.audioReset(profile);
    } else {
      Catalog.Choice c = profile.choiceFor(code);
      if (c != null) {
        for (Catalog.Option o : c.options) {
          if (o.code.pair() == code.pair()) prefs.setChoice(profile, c.id, o.label);
        }
      }
    }
    runRefreshers();
  }

  private void runPreset(final Catalog.Preset p, final Ui.Surface s, final List<TextView> chips, final TextView run) {
    if (sender.busy()) {
      status(BAD, "Still sending", "Wait for the codes in progress, or press Back to cancel them.", false);
      return;
    }
    if (prefs.programMode()) {
      programPreset(p);
      return;
    }
    final int id = ++presetRun;
    final int n = p.steps.size();
    s.pulse(ACCENT);
    styleChips(chips, 0, false);
    run.setText("Sending… Back cancels");
    presetCancel = () -> {
      styleChips(chips, -1, false);
      run.setText(runText(p));
    };
    sender.sequence(p.steps, new Sender.Listener() {
      @Override
      public void onStep(int index, Catalog.Code code, KeyMapSender.Result r) {
        styleChips(chips, r.ok ? index + 1 : index, !r.ok);
        if (r.ok) {
          remember(code);
          status(ACCENT, "Sending " + (index + 1) + " of " + n, p.steps.get(index).label + "  ·  " + code.hex(), true);
        }
      }

      @Override
      public void onDone(boolean ok, String message) {
        presetCancel = null;
        updateRemoteStatus();
        if (ok) {
          run.setText("Done · " + n + " codes sent");
          status(GOOD, "Done", p.title + ": all " + n + " codes sent.", true);
        } else {
          run.setText("Stopped");
          status(BAD, "Stopped", message, false);
        }
        handler.postDelayed(() -> {
          if (id != presetRun || sender.busy()) return;
          styleChips(chips, -1, false);
          run.setText(runText(p));
        }, 5000);
      }
    });
  }

  /** Power-button fallback for one code. */
  private void programPower(Catalog.Code code, final String what) {
    Map<String, Catalog.Code> m = new LinkedHashMap<>();
    m.put("Power", code);
    status(ACCENT, "Programming the remote…", "Writing " + what + " to its Power button. About 7 s.", true);
    sender.program(m, new Sender.Listener() {
      @Override
      public void onStep(int index, Catalog.Code c, KeyMapSender.Result r) {}

      @Override
      public void onDone(boolean ok, String message) {
        if (ok) {
          status(GOOD, "Now press Power", "Power on your remote sends " + what + " until Fire TV restores the button.", true);
        } else {
          status(BAD, "Couldn't program the remote", message, false);
        }
      }
    });
  }

  private void programPreset(final Catalog.Preset p) {
    if (!p.flashable()) {
      status(BAD, "Needs instant sending", p.title + " has " + p.steps.size()
          + " codes; the Power-button method holds 4. Change it in Settings.", false);
      return;
    }
    String[] slots = {"Power", "Mute", "VolumeUp", "VolumeDown"};
    String[] names = {"Power", "Mute", "Vol +", "Vol −"};
    Map<String, Catalog.Code> m = new LinkedHashMap<>();
    final StringBuilder order = new StringBuilder();
    for (int i = 0; i < p.steps.size(); i++) {
      m.put(slots[i], p.steps.get(i).code);
      order.append(i > 0 ? ", " : "").append(names[i]);
    }
    status(ACCENT, "Programming the remote…", "Writing " + p.title + " to " + order + ". About 7 s.", true);
    sender.program(m, new Sender.Listener() {
      @Override
      public void onStep(int index, Catalog.Code c, KeyMapSender.Result r) {}

      @Override
      public void onDone(boolean ok, String message) {
        if (ok) {
          status(GOOD, "Now press " + order, "In that order, aimed at the " + noun() + ".", true);
        } else {
          status(BAD, "Couldn't program the remote", message, false);
        }
      }
    });
  }

  // ---------------------------------------------------------------------------------------------
  // Overlays

  private void showOverlay(Layer l, View v, boolean hideMain) {
    if (layer == Layer.NONE) focusBeforeOverlay = getCurrentFocus();
    if (overlay != null) root.removeView(overlay);
    overlay = v;
    layer = l;
    root.addView(v, new FrameLayout.LayoutParams(MATCH, MATCH));
    mainLayer.setDescendantFocusability(ViewGroup.FOCUS_BLOCK_DESCENDANTS);
    mainLayer.setVisibility(hideMain ? View.INVISIBLE : View.VISIBLE);
    v.setAlpha(0f);
    v.animate().alpha(1f).setDuration(200).setInterpolator(Ui.EASE).start();
  }

  private void closeOverlay() {
    hideKeyboard();
    if (overlay != null) root.removeView(overlay);
    overlay = null;
    layer = Layer.NONE;
    mainLayer.setVisibility(View.VISIBLE);
    mainLayer.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
    View f = focusBeforeOverlay;
    focusBeforeOverlay = null;
    if (f != null && f.isAttachedToWindow() && isInside(f, mainLayer)) {
      f.requestFocus();
    } else {
      focusContentEntry();
    }
  }

  private void hideKeyboard() {
    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) imm.hideSoftInputFromWindow(root.getWindowToken(), 0);
  }

  // --- picker ------------------------------------------------------------------------------------

  private void openPicker() {
    showOverlay(Layer.PICKER, buildPicker(), true);
    if (pickerFocus != null) pickerFocus.requestFocus();
  }

  private View buildPicker() {
    FrameLayout layerView = new FrameLayout(this);
    layerView.setBackground(new Ui.Backdrop());
    LinearLayout c = col(this);
    c.setPadding(dp(48), dp(26), dp(48), dp(22));
    c.setClipToPadding(false);

    LinearLayout brand = row(this);
    brand.addView(appMark(26, 15));
    brand.addView(text(this, "Vizio Controls", 13, TEXT_3, MEDIUM), margins(lp(WRAP, WRAP), dp(10), 0, 0, 0));
    c.addView(brand);
    c.addView(text(this, "Which Vizio do you have?", 31, TEXT, LIGHT), margins(lp(WRAP, WRAP), 0, dp(16), 0, 0));
    String sub = firstRun
        ? "Pick your sound bar, TV or Blu-ray player. You can change it any time from the top bar."
        : "Now: " + deviceLabel + ". Pick another, or press Back to keep it.";
    c.addView(text(this, sub, 14, TEXT_2, REGULAR), margins(lp(WRAP, WRAP), 0, dp(8), 0, 0));

    LinearLayout sr = row(this);
    pickerSearch = new EditText(this);
    pickerSearch.setId(View.generateViewId());
    pickerSearch.setHint("Search by model number, like M512a, V21 or SB3651");
    pickerSearch.setHintTextColor(TEXT_3);
    pickerSearch.setTextColor(TEXT);
    pickerSearch.setTextSize(15);
    pickerSearch.setSingleLine(true);
    pickerSearch.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
    pickerSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    pickerSearch.setPadding(dp(22), dp(15), dp(22), dp(15));
    Drawable mag = getDrawable(R.drawable.ic_search);
    if (mag != null) {
      mag = mag.mutate();
      mag.setColorFilter(TEXT_3, PorterDuff.Mode.SRC_IN);
      mag.setBounds(0, 0, dp(18), dp(18));
      pickerSearch.setCompoundDrawables(mag, null, null, null);
      pickerSearch.setCompoundDrawablePadding(dp(14));
    }
    bindFocus(pickerSearch, new Ui.Surface(26, 4).colors(SURFACE_2, SURFACE_FOCUS), 1f, null);
    pickerSearch.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

      @Override
      public void onTextChanged(CharSequence s, int start, int before, int count) {}

      @Override
      public void afterTextChanged(Editable s) {
        fillPicker(s.toString());
      }
    });
    pickerSearch.setOnEditorActionListener((v, actionId, event) -> {
      if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE
          || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
        hideKeyboard();
        View first = firstFocusable(pickerGrid);
        if (first != null) first.requestFocus();
        return true;
      }
      return false;
    });
    sr.addView(pickerSearch, lp(0, WRAP, 1f));
    pickerCount = text(this, "", 12, TEXT_3, REGULAR);
    sr.addView(pickerCount, margins(lp(WRAP, WRAP), dp(18), 0, dp(4), 0));
    c.addView(sr, margins(lp(MATCH, WRAP), -dp(4), dp(18), 0, 0));

    ScrollView sv = new Ui.FadeScrollView(this, 22);
    pickerGrid = col(this);
    pickerGrid.setClipChildren(false);
    pickerGrid.setClipToPadding(false);
    pickerGrid.setPadding(dp(12), dp(4), dp(12), dp(8));
    sv.addView(pickerGrid, new FrameLayout.LayoutParams(MATCH, WRAP));
    c.addView(sv, margins(lp(MATCH, 0, 1f), -dp(17), dp(8), -dp(17), 0));
    c.addView(lines(text(this,
        "The model number is on a label on the back or underneath. A device ignores codes it doesn't use, so trying another family is harmless.",
        12, TEXT_3, REGULAR), 2), margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));
    layerView.addView(c, new FrameLayout.LayoutParams(MATCH, MATCH));
    fillPicker("");
    return layerView;
  }

  private void fillPicker(String q) {
    pickerGrid.removeAllViews();
    pickerFocus = null;
    List<Catalog.Profile> found = Catalog.search(q);
    int models = 0;
    List<Catalog.Profile> bars = new ArrayList<>();
    List<Catalog.Profile> others = new ArrayList<>();
    for (Catalog.Profile p : found) {
      models += p.models.size();
      (p.kind == Catalog.Kind.SOUNDBAR ? bars : others).add(p);
    }
    pickerCount.setText(found.isEmpty() ? "No match"
        : found.size() + (found.size() == 1 ? " family · " : " families · ") + models + " models");
    pickerGroup("Sound bars", bars, q);
    pickerGroup("TVs & Blu-ray players", others, q);
    if (found.isEmpty()) {
      TextView none = lines(text(this, "Nothing matches “" + q.trim()
          + "”. Try the start of the model number, like SB36, M51 or V21.", 15, TEXT_2, REGULAR), 2);
      none.setPadding(dp(9), dp(20), dp(9), 0);
      pickerGrid.addView(none);
    }
    View first = firstFocusable(pickerGrid);
    if (pickerFocus == null) pickerFocus = first;
    if (first != null) {
      pickerSearch.setNextFocusDownId(first.getId());
      first.setNextFocusUpId(pickerSearch.getId());
    }
  }

  private void pickerGroup(String title, List<Catalog.Profile> list, String q) {
    if (list.isEmpty()) return;
    TextView eb = eyebrow(this, title);
    eb.setPadding(dp(9), dp(14), 0, dp(8));
    pickerGrid.addView(eb);
    for (int i = 0; i < list.size(); i += 3) {
      LinearLayout r = new LinearLayout(this);
      r.setOrientation(LinearLayout.HORIZONTAL);
      for (int k = 0; k < 3; k++) {
        View v = i + k < list.size() ? profileCard(list.get(i + k), q) : new View(this);
        r.addView(v, lp(0, MATCH, 1f));
      }
      pickerGrid.addView(r, lp(MATCH, WRAP));
    }
  }

  private View profileCard(final Catalog.Profile p, String q) {
    final String match = q == null || q.trim().isEmpty() ? null : p.matchedModel(q);
    boolean current = !firstRun && p.id.equals(profile.id);
    LinearLayout card = col(this);
    card.setId(View.generateViewId());
    card.setPadding(dp(23), dp(19), dp(21), dp(19));
    card.setMinimumHeight(dp(164));

    LinearLayout top = row(this);
    FrameLayout glyph = new FrameLayout(this);
    glyph.setBackground(round(alpha(ACCENT, 0.14f), 12));
    glyph.addView(icon(this, kindIcon(p.kind), ACCENT), new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
    top.addView(glyph, lp(dp(44), dp(44)));
    top.addView(new View(this), lp(0, 1, 1f));
    String badge = current ? "Current" : p.tested() ? "✓  Tested" : "Unconfirmed";
    int badgeColor = current ? ACCENT : p.tested() ? GOOD : TEXT_3;
    TextView b = text(this, badge, 11.5f, badgeColor, MEDIUM);
    b.setPadding(dp(10), dp(5), dp(10), dp(6));
    b.setBackground(round(current || p.tested() ? alpha(badgeColor, 0.14f) : SURFACE_2, 11));
    top.addView(b);
    card.addView(top);

    card.addView(lines(text(this, p.name, 16, TEXT, MEDIUM), 2), margins(lp(MATCH, WRAP), 0, dp(14), 0, 0));
    StringBuilder ms = new StringBuilder();
    for (String m : p.models) ms.append(ms.length() > 0 ? " · " : "").append(m);
    card.addView(lines(text(this, ms.toString(), 12, TEXT_3, REGULAR), 2), margins(lp(MATCH, WRAP), 0, dp(7), 0, 0));
    card.addView(new View(this), lp(MATCH, 0, 1f));
    if (match != null) {
      card.addView(oneLine(text(this, "Your model: " + match, 12.5f, ACCENT, MEDIUM)), margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));
    } else if (p.tested()) {
      card.addView(oneLine(text(this, "Tested on " + p.testedOn, 12.5f, GOOD, REGULAR)), margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));
    }
    bindFocus(card, new Ui.Surface(20, 5).colors(SURFACE, SURFACE_FOCUS), 1.04f, null);
    card.setOnClickListener(v -> pickProfile(p, match));
    if (current) pickerFocus = card;
    return card;
  }

  private void pickProfile(Catalog.Profile p, String match) {
    String label = match != null ? match : p.shortName;
    prefs.setProfile(p, label);
    profile = p;
    deviceLabel = label;
    firstRun = false;
    applyProfile();
    focusBeforeOverlay = null;
    closeOverlay();
    status(TEXT_3, "Ready", "Point the remote at your " + noun() + " and press OK on any control.", false);
  }

  // --- code reference ----------------------------------------------------------------------------

  private void openGuide() {
    showOverlay(Layer.GUIDE, buildGuide(), true);
    View f = firstFocusable(overlay);
    if (f != null) f.requestFocus();
  }

  private View buildGuide() {
    FrameLayout layerView = new FrameLayout(this);
    layerView.setBackground(new Ui.Backdrop());
    LinearLayout c = col(this);
    c.setPadding(dp(48), dp(26), dp(48), dp(20));
    c.setClipToPadding(false);
    LinearLayout head = row(this);
    LinearLayout titles = col(this);
    titles.addView(text(this, "Code reference", 27, TEXT, LIGHT));
    List<Catalog.Code> all = profile.codes();
    titles.addView(oneLine(text(this, profile.name + "  ·  NEC, 38 kHz, address "
        + String.format(Locale.US, "0x%02X", profile.address) + "  ·  " + all.size() + " codes", 13, TEXT_3, REGULAR)),
        margins(lp(WRAP, WRAP), 0, dp(7), 0, 0));
    head.addView(titles, lp(0, WRAP, 1f));
    LinearLayout done = chip(R.drawable.ic_check, "Done", false, null);
    done.setOnClickListener(v -> closeOverlay());
    head.addView(done);
    c.addView(head);

    ScrollView sv = new Ui.FadeScrollView(this, 22);
    LinearLayout body = col(this);
    body.setClipChildren(false);
    body.setClipToPadding(false);
    body.setPadding(dp(10), 0, dp(10), 0);
    Set<Integer> seen = new HashSet<>();
    for (Catalog.Category cat : profile.categories) {
      List<Catalog.Code> codes = new ArrayList<>();
      for (Catalog.Code code : Catalog.Profile.codesOf(cat)) {
        if (seen.add(code.pair())) codes.add(code);
      }
      guideSection(body, cat.title, codes);
    }
    if (!profile.keys.isEmpty()) {
      List<Catalog.Code> extra = new ArrayList<>();
      for (Catalog.Code code : profile.keys.values()) {
        if (seen.add(code.pair())) extra.add(code);
      }
      guideSection(body, "Pass-through only", extra);
    }
    TextView src = lines(text(this, profile.source + " Codes are from Lucaslhm/Flipper-IRDB (CC0).", 12, TEXT_3, REGULAR), 3);
    src.setPadding(dp(9), dp(16), dp(9), dp(8));
    body.addView(src);
    sv.addView(body, new FrameLayout.LayoutParams(MATCH, WRAP));
    c.addView(sv, margins(lp(MATCH, 0, 1f), -dp(15), dp(14), -dp(15), 0));
    layerView.addView(c, new FrameLayout.LayoutParams(MATCH, MATCH));
    return layerView;
  }

  private void guideSection(LinearLayout body, String title, List<Catalog.Code> codes) {
    if (codes.isEmpty()) return;
    TextView eb = eyebrow(this, title);
    eb.setPadding(dp(9), dp(14), 0, dp(6));
    body.addView(eb);
    for (int i = 0; i < codes.size(); i += 2) {
      LinearLayout r = new LinearLayout(this);
      r.setOrientation(LinearLayout.HORIZONTAL);
      for (int k = 0; k < 2; k++) {
        r.addView(i + k < codes.size() ? guideRow(codes.get(i + k)) : new View(this), lp(0, MATCH, 1f));
      }
      body.addView(r, lp(MATCH, WRAP));
    }
  }

  private View guideRow(Catalog.Code code) {
    LinearLayout r = row(this);
    r.setGravity(Gravity.TOP);
    r.setPadding(dp(18), dp(12), dp(16), dp(12));
    LinearLayout c = col(this);
    c.addView(oneLine(text(this, code.label, 14, TEXT, MEDIUM)));
    c.addView(lines(text(this, code.explanation, 12, TEXT_2, REGULAR), 3), margins(lp(MATCH, WRAP), 0, dp(5), 0, 0));
    r.addView(c, lp(0, WRAP, 1f));
    TextView hex = text(this, String.format(Locale.US, "%02X %02X", code.addr, code.cmd), 12.5f, TEXT_3, MONO);
    hex.setPadding(dp(8), dp(3), dp(8), dp(4));
    hex.setBackground(round(SURFACE_2, 8));
    r.addView(hex, margins(lp(WRAP, WRAP), dp(12), 0, 0, 0));
    bindFocus(r, new Ui.Surface(14, 4).colors(SURFACE, SURFACE_FOCUS), 1.02f, null);
    return r;
  }

  // --- manual reference --------------------------------------------------------------------------

  private ManualTarget activeManualTarget() {
    if (focusedManual != null) return focusedManual;
    if (lastCategoryManual != null) return lastCategoryManual;
    Catalog.Category cat = profile.categories.get(Math.max(0, categoryIndex));
    return new ManualTarget(cat.title + " — Manual reference",
        profile.shortName + " · " + cat.title + " LED & command guide",
        null, null, null, null, false);
  }

  private void openManual(ManualTarget mt) {
    showOverlay(Layer.MANUAL, buildManual(mt), true);
    View f = firstFocusable(overlay);
    if (f != null) f.requestFocus();
  }

  private View buildManual(ManualTarget mt) {
    FrameLayout layerView = new FrameLayout(this);
    layerView.setBackground(new Ui.Backdrop());
    LinearLayout c = col(this);
    c.setPadding(dp(48), dp(26), dp(48), dp(20));
    c.setClipToPadding(false);

    LinearLayout head = row(this);
    head.setGravity(Gravity.TOP);
    LinearLayout titles = col(this);
    titles.addView(eyebrow(this, profile.name + "  ·  Full reference from manual"));
    titles.addView(text(this, mt.title, 27, TEXT, LIGHT), margins(lp(WRAP, WRAP), 0, dp(6), 0, 0));
    if (mt.code != null) {
      LinearLayout metaRow = row(this);
      if (mt.code.led != 0) {
        metaRow.addView(new Ui.Led(this, mt.code.led), margins(lp(dp(14), dp(14)), 0, 0, dp(7), 0));
        metaRow.addView(text(this, mt.code.ledName + " LED", 12.5f, TEXT_2, MEDIUM),
            margins(lp(WRAP, WRAP), 0, 0, dp(10), 0));
      }
      metaRow.addView(hexBadge(mt.code), margins(lp(WRAP, WRAP), 0, 0, dp(10), 0));
      if (mt.code.caption != null && !mt.code.caption.isEmpty()) {
        metaRow.addView(oneLine(text(this, mt.code.caption, 13, TEXT_3, REGULAR)), lp(WRAP, WRAP));
      }
      titles.addView(metaRow, margins(lp(WRAP, WRAP), 0, dp(8), 0, 0));
    }
    head.addView(titles, lp(0, WRAP, 1f));
    LinearLayout done = chip(R.drawable.ic_check, "Done", false, null);
    done.setOnClickListener(v -> closeOverlay());
    head.addView(done, margins(lp(WRAP, WRAP), dp(16), 0, 0, 0));
    c.addView(head);

    ScrollView sv = new Ui.FadeScrollView(this, 22);
    LinearLayout body = col(this);
    body.setClipChildren(false);
    body.setClipToPadding(false);
    body.setPadding(dp(10), dp(4), dp(10), dp(8));

    if (mt.manual != null) {
      body.addView(manualSectionCard("What it does", mt.manual.effect, ACCENT), lp(MATCH, WRAP));
      body.addView(manualSectionCard("How the device shows it", mt.manual.feedback, TEXT_2),
          margins(lp(MATCH, WRAP), 0, dp(4), 0, 0));
      if (mt.manual.notes != null) {
        body.addView(manualSectionCard("Notes & model differences", mt.manual.notes, TEXT_3),
            margins(lp(MATCH, WRAP), 0, dp(4), 0, 0));
      }
      if (mt.choice != null) {
        TextView eb = eyebrow(this, "All options in " + mt.choice.title);
        eb.setPadding(dp(9), dp(14), 0, dp(6));
        body.addView(eb);
        addTwoColumnCards(body, mt.choice.options.size(), i -> {
          Catalog.Option o = mt.choice.options.get(i);
          boolean active = mt.code != null && o.code.pair() == mt.code.pair();
          String txt = o.code.manual != null
              ? o.code.manual.effect + "\n\nLED: " + o.code.manual.feedback
              : o.code.explanation;
          return manualItemCard(o.label, o.code, txt, active);
        });
      }
      if (mt.preset != null) {
        TextView eb = eyebrow(this, "Sequence steps (" + mt.preset.steps.size() + " codes)");
        eb.setPadding(dp(9), dp(14), 0, dp(6));
        body.addView(eb);
        addTwoColumnCards(body, mt.preset.steps.size(), i -> {
          Catalog.Step st = mt.preset.steps.get(i);
          String pause = st.pauseAfterMs > 800L ? "  ·  waits " + (st.pauseAfterMs / 1000L) + " s" : "";
          String txt = st.code.manual != null
              ? st.code.manual.effect + "\n\nLED: " + st.code.manual.feedback
              : st.code.explanation;
          return manualItemCard((i + 1) + ". " + st.label + pause, st.code, txt, false);
        });
      }
    } else {
      Catalog.Category cat = profile.categories.get(Math.max(0, categoryIndex));
      TextView eb = eyebrow(this, cat.title + " · Commands & LED indicators");
      eb.setPadding(dp(9), dp(8), 0, dp(6));
      body.addView(eb);
      List<Catalog.Control> list = new ArrayList<>();
      for (Catalog.Control ctl : cat.controls) {
        if (!(ctl instanceof Catalog.Note)) list.add(ctl);
      }
      addTwoColumnCards(body, list.size(), i -> {
        Catalog.Control ctl = list.get(i);
        Catalog.Code code = ctl instanceof Catalog.Action ? ((Catalog.Action) ctl).code : null;
        StringBuilder sb = new StringBuilder();
        if (ctl.manual != null) {
          sb.append(ctl.manual.effect).append("\n\nShows: ").append(ctl.manual.feedback);
          if (ctl.manual.notes != null) sb.append("\n\n").append(ctl.manual.notes);
        } else {
          sb.append(ctl.explanation);
        }
        return manualItemCard(ctl.title, code, sb.toString(), false);
      });
    }

    sv.addView(body, new FrameLayout.LayoutParams(MATCH, WRAP));
    c.addView(sv, margins(lp(MATCH, 0, 1f), -dp(15), dp(14), -dp(15), 0));
    c.addView(oneLine(text(this, "Press Back or OK on Done to return.", 12, TEXT_3, REGULAR)),
        margins(lp(MATCH, WRAP), 0, dp(8), 0, 0));
    layerView.addView(c, new FrameLayout.LayoutParams(MATCH, MATCH));
    return layerView;
  }

  private interface CardFactory {
    View create(int index);
  }

  private void addTwoColumnCards(LinearLayout body, int count, CardFactory factory) {
    for (int i = 0; i < count; i += 2) {
      LinearLayout r = new LinearLayout(this);
      r.setOrientation(LinearLayout.HORIZONTAL);
      for (int k = 0; k < 2; k++) {
        r.addView(i + k < count ? factory.create(i + k) : new View(this), lp(0, MATCH, 1f));
      }
      body.addView(r, lp(MATCH, WRAP));
    }
  }

  private TextView hexBadge(Catalog.Code code) {
    TextView hex = text(this, String.format(Locale.US, "%02X %02X", code.addr, code.cmd), 12, TEXT_3, MONO);
    hex.setPadding(dp(8), dp(3), dp(8), dp(4));
    hex.setBackground(round(SURFACE_2, 8));
    return hex;
  }

  private View manualSectionCard(String heading, String bodyText, int headingColor) {
    LinearLayout card = col(this);
    card.setId(View.generateViewId());
    card.setPadding(dp(22), dp(15), dp(22), dp(16));
    TextView eb = text(this, heading.toUpperCase(Locale.US), 11, headingColor, MEDIUM);
    eb.setLetterSpacing(0.16f);
    card.addView(eb);
    TextView body = text(this, bodyText, 14, TEXT, REGULAR);
    body.setLineSpacing(Ui.px(4), 1f);
    card.addView(body, margins(lp(MATCH, WRAP), 0, dp(8), 0, 0));
    bindFocus(card, new Ui.Surface(16, 4).colors(SURFACE, SURFACE_FOCUS), 1.012f, null);
    return card;
  }

  private View manualItemCard(String title, Catalog.Code code, String bodyText, boolean active) {
    LinearLayout card = col(this);
    card.setId(View.generateViewId());
    card.setPadding(dp(18), dp(13), dp(18), dp(14));
    LinearLayout top = row(this);
    top.addView(oneLine(text(this, title, 14.5f, active ? ACCENT : TEXT, MEDIUM)), lp(0, WRAP, 1f));
    if (code != null) top.addView(hexBadge(code), margins(lp(WRAP, WRAP), dp(10), 0, 0, 0));
    card.addView(top);
    TextView body = text(this, bodyText, 12.5f, TEXT_2, REGULAR);
    body.setLineSpacing(Ui.px(3), 1f);
    card.addView(body, margins(lp(MATCH, WRAP), 0, dp(7), 0, 0));
    Ui.Surface s = new Ui.Surface(14, 4).colors(SURFACE, SURFACE_FOCUS)
        .selectedStyle(alpha(ACCENT, 0.10f), alpha(ACCENT, 0.45f), false);
    s.setSelected(active);
    bindFocus(card, s, 1.015f, null);
    return card;
  }

  // --- settings ----------------------------------------------------------------------------------

  private void openSettings() {
    View v = buildSettings();
    showOverlay(Layer.SETTINGS, v, false);
    View panel = ((ViewGroup) v).getChildAt(1);
    panel.setTranslationX(dp(420));
    panel.animate().translationX(0f).setDuration(280).setInterpolator(Ui.EASE).start();
    View f = firstFocusable(panel);
    if (f != null) f.requestFocus();
  }

  private View buildSettings() {
    FrameLayout layerView = new FrameLayout(this);
    View scrim = new View(this);
    scrim.setBackgroundColor(SCRIM);
    layerView.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

    LinearLayout panel = col(this);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(PANEL);
    float r = Ui.px(28);
    bg.setCornerRadii(new float[] {r, r, 0, 0, 0, 0, r, r});
    bg.setStroke(dp(1), STROKE);
    panel.setBackground(bg);
    panel.setPadding(dp(30), dp(28), dp(44), dp(24));
    panel.addView(text(this, "Settings", 27, TEXT, LIGHT), margins(lp(WRAP, WRAP), dp(6), 0, 0, 0));

    ScrollView sv = new ScrollView(this);
    sv.setVerticalScrollBarEnabled(false);
    sv.setClipToPadding(false);
    LinearLayout body = col(this);

    final ManualTarget mt = activeManualTarget();
    body.addView(settingsEyebrow(mt.fromControl ? "This command" : "Device manual"));
    String manualSub = mt.fromControl ? mt.title + " · " + mt.menuHint : mt.menuHint;
    LinearLayout manualRow = settingsRow(R.drawable.ic_book, "Full reference from manual", manualSub, null);
    manualRow.setOnClickListener(v -> openManual(mt));
    body.addView(manualRow);

    body.addView(settingsEyebrow("Remote"));
    final String mac = sender.mac();
    final LinearLayout remote = settingsRow(R.drawable.ic_remote, mac != null ? "Fire TV remote" : "No remote found",
        mac != null ? "Ready · " + mac + "\nOK looks for it again" : "Pair it in Fire TV settings, then press OK here", null);
    remote.setOnClickListener(v -> {
      sender.refreshMac();
      updateRemoteStatus();
      View again = buildSettings();
      showOverlay(Layer.SETTINGS, again, false);
      View f = firstFocusable(((ViewGroup) again).getChildAt(1));
      if (f != null) f.requestFocus();
      idleStatus();
    });
    body.addView(remote);

    body.addView(settingsEyebrow("Sending"));
    final boolean program = prefs.programMode();
    final List<View> rings = new ArrayList<>();
    LinearLayout instant = radioRow("Instant (recommended)",
        "The remote fires each code right away. Nothing on the remote changes.", !program, rings);
    LinearLayout power = radioRow("Program the Power button",
        "For remotes that ignore instant codes. Erases the remote's TV button setup until Fire TV writes it back.", program, rings);
    instant.setOnClickListener(v -> setProgramMode(false, rings));
    power.setOnClickListener(v -> setProgramMode(true, rings));
    body.addView(instant);
    body.addView(power);

    body.addView(settingsEyebrow("Device"));
    LinearLayout dev = settingsRow(kindIcon(profile.kind), "Change device", deviceLabel + " · " + profile.name, null);
    dev.setOnClickListener(v -> openPicker());
    body.addView(dev);
    LinearLayout codes = settingsRow(R.drawable.ic_book, "Code reference", "Every code for this device, in hex", null);
    codes.setOnClickListener(v -> openGuide());
    body.addView(codes);

    String version = "";
    try {
      version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
    } catch (PackageManager.NameNotFoundException ignored) {
      version = "";
    }
    TextView about = lines(text(this, "Vizio Controls " + version + " · free and open source (MIT)\n"
        + "IR codes: Flipper-IRDB (CC0). Method: firetv-remote-tricks (MIT).\n"
        + "Not affiliated with VIZIO or Amazon.", 11.5f, TEXT_3, REGULAR), 4);
    about.setPadding(dp(6), dp(22), 0, 0);
    body.addView(about);
    sv.addView(body, new FrameLayout.LayoutParams(MATCH, WRAP));
    panel.addView(sv, margins(lp(MATCH, 0, 1f), -dp(4), dp(10), -dp(4), 0));

    layerView.addView(panel, new FrameLayout.LayoutParams(dp(420), MATCH, Gravity.END));
    return layerView;
  }

  private TextView settingsEyebrow(String s) {
    TextView t = eyebrow(this, s);
    t.setPadding(dp(10), dp(18), 0, dp(6));
    return t;
  }

  private LinearLayout settingsRow(int iconRes, String title, String body, View lead) {
    LinearLayout r = row(this);
    r.setId(View.generateViewId());
    r.setPadding(dp(18), dp(13), dp(16), dp(13));
    if (lead != null) {
      r.addView(lead, lp(dp(20), dp(20)));
    } else {
      r.addView(icon(this, iconRes, ACCENT), lp(dp(20), dp(20)));
    }
    LinearLayout c = col(this);
    c.addView(oneLine(text(this, title, 15, TEXT, MEDIUM)));
    c.addView(lines(text(this, body, 12, TEXT_3, REGULAR), 3), margins(lp(MATCH, WRAP), 0, dp(5), 0, 0));
    r.addView(c, margins(lp(0, WRAP, 1f), dp(14), 0, 0, 0));
    bindFocus(r, new Ui.Surface(16, 4).colors(CLEAR, SURFACE_FOCUS).stroke(CLEAR), 1.02f, null);
    return r;
  }

  private LinearLayout radioRow(String title, String body, boolean on, List<View> rings) {
    FrameLayout ringView = new FrameLayout(this);
    View inner = new View(this);
    ringView.addView(inner, new FrameLayout.LayoutParams(dp(10), dp(10), Gravity.CENTER));
    rings.add(ringView);
    styleRing(ringView, on);
    LinearLayout r = settingsRow(0, title, body, ringView);
    r.setGravity(Gravity.TOP);
    return r;
  }

  private void styleRing(FrameLayout ringView, boolean on) {
    ringView.setBackground(ring(on ? ACCENT : TEXT_3, 2));
    ringView.getChildAt(0).setBackground(on ? Ui.dot(ACCENT, 10) : null);
  }

  private void setProgramMode(boolean on, List<View> rings) {
    prefs.setProgramMode(on);
    styleRing((FrameLayout) rings.get(0), !on);
    styleRing((FrameLayout) rings.get(1), on);
    updateRemoteStatus();
    status(on ? ACCENT : TEXT_3, on ? "Power-button mode" : "Instant mode",
        on ? "OK now programs the remote's Power button; then press Power." : "OK fires codes right away.", false);
  }

  // --- confirm -----------------------------------------------------------------------------------

  private void confirm(String title, String body, String action, final Runnable yes) {
    FrameLayout layerView = new FrameLayout(this);
    View scrim = new View(this);
    scrim.setBackgroundColor(SCRIM);
    layerView.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));
    LinearLayout card = col(this);
    GradientDrawable bg = round(PANEL, 24);
    bg.setStroke(dp(1), STROKE);
    card.setBackground(bg);
    card.setPadding(dp(30), dp(26), dp(26), dp(22));
    card.addView(text(this, title, 22, TEXT, LIGHT));
    card.addView(lines(text(this, body, 14, TEXT_2, REGULAR), 4), margins(lp(MATCH, WRAP), 0, dp(12), 0, 0));
    LinearLayout buttons = row(this);
    buttons.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    LinearLayout cancel = chip(0, "Cancel", false, null);
    cancel.setOnClickListener(v -> closeOverlay());
    LinearLayout go = chip(0, action, false, null);
    ((TextView) go.getTag()).setTextColor(BAD);
    ((Ui.Surface) go.getBackground()).accent(BAD);
    go.setOnClickListener(v -> {
      closeOverlay();
      yes.run();
    });
    buttons.addView(cancel);
    buttons.addView(go, margins(lp(WRAP, WRAP), dp(6), 0, 0, 0));
    card.addView(buttons, margins(lp(MATCH, WRAP), 0, dp(22), 0, 0));
    layerView.addView(card, new FrameLayout.LayoutParams(dp(500), WRAP, Gravity.CENTER));
    showOverlay(Layer.CONFIRM, layerView, false);
    cancel.requestFocus();
  }

  // --- follow-up pop-up --------------------------------------------------------------------------

  private void openFollowUp(final Catalog.Action a) {
    final Catalog.FollowUp fu = a.followUp;
    FrameLayout layerView = new FrameLayout(this);
    View scrim = new View(this);
    scrim.setBackgroundColor(SCRIM);
    layerView.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

    LinearLayout card = col(this);
    card.setClipChildren(false);
    card.setClipToPadding(false);
    GradientDrawable bg = round(PANEL, 24);
    bg.setStroke(dp(1), STROKE);
    card.setBackground(bg);
    card.setPadding(dp(30), dp(26), dp(26), dp(22));

    card.addView(eyebrow(this, "Follow-up controls"));
    LinearLayout titleRow = row(this);
    titleRow.addView(oneLine(text(this, fu.title, 22, TEXT, LIGHT)), lp(0, WRAP, 1f));
    titleRow.addView(hexBadge(a.code), margins(lp(WRAP, WRAP), dp(12), 0, 0, 0));
    card.addView(titleRow, margins(lp(MATCH, WRAP), 0, dp(6), 0, 0));

    card.addView(lines(text(this, fu.hint, 13.5f, TEXT_2, REGULAR), 3),
        margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));

    LinearLayout statusBar = row(this);
    statusBar.setPadding(dp(14), dp(10), dp(14), dp(10));
    statusBar.setBackground(round(SURFACE, 12));
    final View statusDot = new View(this);
    statusDot.setBackground(Ui.dot(ACCENT, 8));
    statusBar.addView(statusDot, lp(dp(8), dp(8)));
    final TextView statusLine = oneLine(text(this, "Sent " + a.title + " · " + a.code.hex(), 12.5f, TEXT_2, REGULAR));
    statusBar.addView(statusLine, margins(lp(0, WRAP, 1f), dp(10), 0, 0, 0));

    final int[] lastPair = {-1};
    final int[] streak = {0};

    LinearLayout grid = col(this);
    grid.setClipChildren(false);
    grid.setClipToPadding(false);
    View firstBtn = null;
    for (int i = 0; i < fu.buttons.size(); i += 2) {
      LinearLayout r = new LinearLayout(this);
      r.setOrientation(LinearLayout.HORIZONTAL);
      r.setClipChildren(false);
      r.setClipToPadding(false);
      for (int k = 0; k < 2; k++) {
        if (i + k < fu.buttons.size()) {
          final Catalog.FollowUpButton btn = fu.buttons.get(i + k);
          LinearLayout tile = col(this);
          tile.setId(View.generateViewId());
          tile.setPadding(dp(20), dp(14), dp(18), dp(14));
          tile.addView(oneLine(text(this, btn.label, 16, TEXT, MEDIUM)));
          tile.addView(oneLine(text(this, btn.caption + " · " + String.format(Locale.US, "0x%02X", btn.code.cmd),
              11.5f, TEXT_3, REGULAR)), margins(lp(WRAP, WRAP), 0, dp(4), 0, 0));
          final Ui.Surface bs = new Ui.Surface(16, 5).colors(SURFACE_2, SURFACE_FOCUS);
          bindFocus(tile, bs, 1.04f, null);
          Runnable trigger = () -> {
            if (send(btn.code, btn.label, bs)) {
              if (lastPair[0] == btn.code.pair()) {
                streak[0]++;
              } else {
                lastPair[0] = btn.code.pair();
                streak[0] = 1;
              }
              statusDot.setBackground(Ui.dot(GOOD, 8));
              String count = streak[0] > 1 ? "  ×" + streak[0] : "";
              statusLine.setTextColor(TEXT);
              statusLine.setText("Sent " + btn.label + count + " · " + btn.code.hex());
            } else {
              statusDot.setBackground(Ui.dot(BAD, 8));
              statusLine.setTextColor(BAD);
              statusLine.setText(statusTitle.getText() + " — " + statusBody.getText());
            }
          };
          if (btn.repeat) {
            bindRepeatableSelect(tile, trigger);
          } else {
            tile.setOnClickListener(v -> trigger.run());
          }
          if (firstBtn == null) firstBtn = tile;
          r.addView(tile, lp(0, MATCH, 1f));
        } else {
          r.addView(new View(this), lp(0, MATCH, 1f));
        }
      }
      grid.addView(r, lp(MATCH, WRAP));
    }
    card.addView(grid, margins(lp(MATCH, WRAP), -dp(5), dp(14), -dp(5), 0));
    card.addView(statusBar, margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));

    LinearLayout bottom = row(this);
    bottom.setClipChildren(false);
    bottom.setClipToPadding(false);
    LinearLayout resend = chip(0, "Re-send " + a.title, false, null);
    final Ui.Surface rs = (Ui.Surface) resend.getBackground();
    resend.setOnClickListener(v -> {
      if (send(a.code, a.title, rs)) {
        lastPair[0] = -1;
        streak[0] = 0;
        statusDot.setBackground(Ui.dot(ACCENT, 8));
        statusLine.setTextColor(TEXT);
        statusLine.setText("Re-sent " + a.title + " · " + a.code.hex());
      } else {
        statusDot.setBackground(Ui.dot(BAD, 8));
        statusLine.setTextColor(BAD);
        statusLine.setText(statusTitle.getText() + " — " + statusBody.getText());
      }
    });
    bottom.addView(resend);
    bottom.addView(new View(this), lp(0, 1, 1f));
    LinearLayout close = chip(0, "Close", false, null);
    close.setOnClickListener(v -> closeOverlay());
    bottom.addView(close);
    card.addView(bottom, margins(lp(MATCH, WRAP), -dp(4), dp(16), -dp(4), -dp(4)));

    layerView.addView(card, new FrameLayout.LayoutParams(dp(560), WRAP, Gravity.CENTER));
    showOverlay(Layer.FOLLOW_UP, layerView, false);
    if (firstBtn != null) {
      firstBtn.requestFocus();
    } else {
      close.requestFocus();
    }
  }

  // --- remote pass-through -----------------------------------------------------------------------

  private void startPass() {
    if (prefs.programMode()) {
      status(BAD, "Needs instant sending", "Pass-through sends a code per key press. Switch to Instant in Settings.", false);
      return;
    }
    if (profile.keys.isEmpty() || sender.busy()) return;
    FrameLayout layerView = new FrameLayout(this);
    View scrim = new View(this);
    scrim.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
        new int[] {0x66040609, 0xE6040609}));
    layerView.addView(scrim, new FrameLayout.LayoutParams(MATCH, MATCH));

    LinearLayout hud = col(this);
    hud.setGravity(Gravity.CENTER_HORIZONTAL);
    GradientDrawable bg = round(PANEL, 28);
    bg.setStroke(dp(1), STROKE);
    hud.setBackground(bg);
    hud.setPadding(dp(30), dp(26), dp(30), dp(24));
    hud.addView(eyebrow(this, "Remote pass-through"));
    hud.addView(text(this, "Driving your " + deviceLabel, 21, TEXT, LIGHT), margins(lp(WRAP, WRAP), 0, dp(8), 0, 0));
    passPad = new Ui.Dpad(this);
    hud.addView(passPad, margins(lp(dp(176), dp(176)), 0, dp(20), 0, 0));
    passLast = oneLine(text(this, "Press a key on your Fire TV remote", 13.5f, TEXT_2, MEDIUM));
    hud.addView(passLast, margins(lp(WRAP, WRAP), 0, dp(18), 0, 0));
    hud.addView(lines(text(this, "Arrows, OK, Back, play/pause, rewind and fast-forward go to the " + noun()
        + ". The first press after a pause takes about 2 s.", 12, TEXT_3, REGULAR), 3),
        margins(lp(MATCH, WRAP), 0, dp(10), 0, 0));
    ((TextView) hud.getChildAt(hud.getChildCount() - 1)).setGravity(Gravity.CENTER);
    TextView stop = text(this, "☰  Menu stops", 13, TEXT, MEDIUM);
    stop.setPadding(dp(16), dp(8), dp(16), dp(9));
    stop.setBackground(round(SURFACE_2, 18));
    hud.addView(stop, margins(lp(WRAP, WRAP), 0, dp(16), 0, 0));
    layerView.addView(hud, frameMargins(new FrameLayout.LayoutParams(dp(340), WRAP, Gravity.END | Gravity.CENTER_VERTICAL),
        0, 0, dp(56), 0));
    showOverlay(Layer.PASS, layerView, false);
    mainLayer.animate().alpha(0.35f).setDuration(240).start();
    status(ACCENT, "Pass-through on", "Your remote now drives the " + noun() + ". ☰ Menu stops.", false);
    handler.removeCallbacks(passIdle);
    handler.postDelayed(passIdle, PASS_IDLE_MS);
  }

  private static FrameLayout.LayoutParams frameMargins(FrameLayout.LayoutParams p, int l, int t, int r, int b) {
    p.setMargins(l, t, r, b);
    return p;
  }

  private void stopPass(String message) {
    handler.removeCallbacks(passIdle);
    mainLayer.animate().alpha(1f).setDuration(200).start();
    if (layer == Layer.PASS) closeOverlay();
    if (message != null) status(TEXT_3, "Pass-through off", message, false);
  }

  private boolean passKey(KeyEvent e) {
    int kc = e.getKeyCode();
    if (kc == KeyEvent.KEYCODE_VOLUME_UP || kc == KeyEvent.KEYCODE_VOLUME_DOWN
        || kc == KeyEvent.KEYCODE_VOLUME_MUTE || kc == KeyEvent.KEYCODE_HOME) {
      return false;
    }
    boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
    if (kc == KeyEvent.KEYCODE_MENU) {
      if (down && e.getRepeatCount() == 0) stopPass("Your remote controls the Fire TV again.");
      return true;
    }
    Catalog.Key k = keyFor(kc);
    if (k == null || !down) return true;
    long now = SystemClock.uptimeMillis();
    if (e.getRepeatCount() > 0 && now - passKeyAt < PASS_REPEAT_MS) return true;
    passKeyAt = now;
    Catalog.Code code = profile.keys.get(k);
    if (code == null) return true;
    KeyMapSender.Result r = sender.blast(code);
    passPad.flash(k, r.ok ? ACCENT : BAD);
    passLast.setTextColor(r.ok ? ACCENT : BAD);
    passLast.setText(r.ok ? code.label + "  →  " + deviceLabel : r.message);
    handler.removeCallbacks(passIdle);
    handler.postDelayed(passIdle, PASS_IDLE_MS);
    return true;
  }

  private static Catalog.Key keyFor(int kc) {
    switch (kc) {
      case KeyEvent.KEYCODE_DPAD_UP:
        return Catalog.Key.UP;
      case KeyEvent.KEYCODE_DPAD_DOWN:
        return Catalog.Key.DOWN;
      case KeyEvent.KEYCODE_DPAD_LEFT:
        return Catalog.Key.LEFT;
      case KeyEvent.KEYCODE_DPAD_RIGHT:
        return Catalog.Key.RIGHT;
      case KeyEvent.KEYCODE_DPAD_CENTER:
      case KeyEvent.KEYCODE_ENTER:
      case KeyEvent.KEYCODE_NUMPAD_ENTER:
      case KeyEvent.KEYCODE_BUTTON_A:
        return Catalog.Key.OK;
      case KeyEvent.KEYCODE_BACK:
      case KeyEvent.KEYCODE_BUTTON_B:
        return Catalog.Key.BACK;
      case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
      case KeyEvent.KEYCODE_MEDIA_PLAY:
      case KeyEvent.KEYCODE_MEDIA_PAUSE:
        return Catalog.Key.PLAY_PAUSE;
      case KeyEvent.KEYCODE_MEDIA_REWIND:
        return Catalog.Key.REWIND;
      case KeyEvent.KEYCODE_MEDIA_FAST_FORWARD:
        return Catalog.Key.FAST_FORWARD;
      default:
        return null;
    }
  }

  // ---------------------------------------------------------------------------------------------

  private static int kindIcon(Catalog.Kind k) {
    switch (k) {
      case TV:
        return R.drawable.ic_tv;
      case BLURAY:
        return R.drawable.ic_disc;
      default:
        return R.drawable.ic_soundbar;
    }
  }

  private static int iconFor(Catalog.Icon i) {
    switch (i) {
      case SOUND:
        return R.drawable.ic_sound;
      case SPEAKERS:
        return R.drawable.ic_speakers;
      case LEVELS:
        return R.drawable.ic_levels;
      case INPUTS:
        return R.drawable.ic_inputs;
      case POWER:
        return R.drawable.ic_power;
      case SYSTEM:
        return R.drawable.ic_system;
      case MENUS:
        return R.drawable.ic_dpad;
      case CHANNELS:
        return R.drawable.ic_channels;
      case APPS:
        return R.drawable.ic_apps;
      case PLAYBACK:
        return R.drawable.ic_play;
      case NUMBERS:
        return R.drawable.ic_numbers;
      case QUICK:
      default:
        return R.drawable.ic_quick;
    }
  }
}
