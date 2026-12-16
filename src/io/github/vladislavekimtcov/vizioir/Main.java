package io.github.vladislavekimtcov.vizioir;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** D-pad Fire TV UI for blasting or flashing Vizio M512a-H6 NEC IR commands. */
public final class Main extends Activity {
  private static final int BG = 0xFF0E131A;
  private static final int CARD_BG = 0xFF17202B;
  private static final int CARD_FOCUS_BG = 0xFF233245;
  private static final int PRESET_BG = 0xFF182635;
  private static final int BORDER_IDLE = 0xFF283546;
  private static final int BORDER_FOCUS = 0xFFF59E0B;
  private static final int TEXT_PRIMARY = 0xFFF1F5F9;
  private static final int TEXT_SECONDARY = 0xFF94A3B8;
  private static final int TEXT_ACCENT = 0xFF38BDF8;
  private static final int STATUS_BG = 0xFF131B25;
  private static final int EXPLAIN_BG = 0xFF101923;
  private static final int EXPLAIN_BORDER = 0xFF2B4159;

  private static final long BLAST_GAP_MS = 800L;
  private static final long RESET_WAIT_MS = 2000L;
  private static final long FLASH_SWITCH_DELAY_MS = 6500L;

  private static final String KILL_TITLE = "Kill All Processing (4-step)";
  private static final String KILL_BADGE = "0x8C · 0xA3 · 0x42 · 0x62";
  private static final String KILL_EXPLANATION =
      "Strips all Vizio sound shaping in 4 steps (EQ: Direct, Virtual:X Off, TruVolume Off, Night Mode Off) while keeping your existing channel trims and Bluetooth pairings. "
          + "Instant Blast fires all 4 codes 800 ms apart; Flash Power maps them onto Power, Mute, Vol+, and Vol-.";

  private static final String CLEAN_TITLE = "Clean Slate + Kill Processing";
  private static final String CLEAN_BADGE = "0x80 → 0x8C · 0xA3 · 0x42 · 0x62 · 0x27 · 0x1B";
  private static final String CLEAN_EXPLANATION =
      "Sends Reset Audio (0x80) and waits 2 s for the 3x front LED flash (zeroing all trims while keeping Bluetooth pairings), then fires EQ: Direct, Virtual:X Off, TruVolume Off, Night Mode Off, EcoPower Off, and Info so the bar announces its input and Direct status.";

  private final Handler handler = new Handler(Looper.getMainLooper());
  private boolean flashPowerMode;
  private boolean busy;
  private String remoteMac;

  private View mainContainer;
  private View guideOverlay;
  private TextView closeGuideBtn;
  private View lastMainFocus;

  private TextView remoteView;
  private TextView guideBtn;
  private TextView modeBtn;
  private TextView statusView;
  private TextView explainTitleView;
  private TextView explainMetaView;
  private TextView explainBodyView;
  private View firstPresetCard;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    remoteMac = KeyMapSender.resolveRemoteMac(this);

    FrameLayout shell = new FrameLayout(this);
    shell.setBackgroundColor(BG);

    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(BG);
    int padH = dp(36);
    int padV = dp(20);
    root.setPadding(padH, padV, padH, padV);

    root.addView(buildHeader());
    root.addView(buildStatusBar(), lpMatchWrap(0, dp(8), 0, dp(10)));

    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setVerticalScrollBarEnabled(true);
    LinearLayout body = new LinearLayout(this);
    body.setOrientation(LinearLayout.VERTICAL);
    body.setPadding(dp(4), dp(4), dp(4), dp(16));

    addPresets(body);
    for (VizioCodes.Section sec : VizioCodes.SECTIONS) {
      addSection(body, sec);
    }

    scroll.addView(body);
    LinearLayout.LayoutParams scrollLp =
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
    root.addView(scroll, scrollLp);
    root.addView(buildExplanationArea(), lpMatchWrap(0, dp(10), 0, 0));

    mainContainer = root;
    guideOverlay = buildGuideOverlay(padH, padV);
    guideOverlay.setVisibility(View.GONE);

    shell.addView(mainContainer, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    shell.addView(guideOverlay, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    setContentView(shell);

    if (remoteMac == null) {
      setStatus("Warning: remote MAC not found. Pair Alexa Voice Remote first.", true);
    } else {
      setStatus("Ready — aim remote at M512a-H6 and press OK on a command.", false);
    }
    setExplanation(KILL_TITLE, "One-Click Preset · " + KILL_BADGE, KILL_EXPLANATION);
    if (firstPresetCard != null) {
      firstPresetCard.requestFocus();
    }
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (guideOverlay != null && guideOverlay.getVisibility() == View.VISIBLE) {
      if (keyCode == KeyEvent.KEYCODE_BACK) {
        closeGuide();
        return true;
      }
      return super.onKeyDown(keyCode, event);
    }
    if (keyCode == KeyEvent.KEYCODE_MENU) {
      toggleMode();
      return true;
    }
    if (keyCode == KeyEvent.KEYCODE_BACK && busy) {
      cancelPending("Cancelled pending IR sequence.");
      return true;
    }
    return super.onKeyDown(keyCode, event);
  }

  private View buildHeader() {
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setGravity(Gravity.CENTER_VERTICAL);

    LinearLayout left = new LinearLayout(this);
    left.setOrientation(LinearLayout.VERTICAL);
    TextView title = new TextView(this);
    title.setText("Vizio M512a-H6 IR");
    title.setTextColor(TEXT_PRIMARY);
    title.setTextSize(22f);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    left.addView(title);

    remoteView = new TextView(this);
    remoteView.setText("Remote: " + (remoteMac != null ? remoteMac : "not found")
        + "  ·  Menu key toggles mode");
    remoteView.setTextColor(TEXT_SECONDARY);
    remoteView.setTextSize(13f);
    left.addView(remoteView);
    bar.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    guideBtn = new TextView(this);
    guideBtn.setId(View.generateViewId());
    guideBtn.setText("IR Guide");
    guideBtn.setFocusable(true);
    guideBtn.setFocusableInTouchMode(true);
    guideBtn.setPadding(dp(16), dp(10), dp(16), dp(10));
    guideBtn.setTextSize(14f);
    guideBtn.setTypeface(Typeface.DEFAULT_BOLD);
    guideBtn.setTextColor(TEXT_PRIMARY);
    applyCardStyle(guideBtn, false, false);
    guideBtn.setOnFocusChangeListener((v, focused) -> {
      applyCardStyle(v, focused, false);
      if (focused) {
        setExplanation(
            "All IR Emissions Guide",
            "Reference · 2 presets + 47 NEC commands",
            "Opens a full scrollable read-only guide explaining every preset and all 47 38 kHz NEC IR emissions for the Vizio M512a-H6 without sending any IR signals.");
      }
    });
    guideBtn.setOnClickListener(v -> openGuide());
    LinearLayout.LayoutParams guideLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    guideLp.setMargins(0, 0, dp(10), 0);
    bar.addView(guideBtn, guideLp);

    modeBtn = new TextView(this);
    modeBtn.setId(View.generateViewId());
    modeBtn.setFocusable(true);
    modeBtn.setFocusableInTouchMode(true);
    modeBtn.setPadding(dp(18), dp(10), dp(18), dp(10));
    modeBtn.setTextSize(14f);
    modeBtn.setTypeface(Typeface.DEFAULT_BOLD);
    modeBtn.setTextColor(TEXT_PRIMARY);
    applyCardStyle(modeBtn, false, false);
    modeBtn.setOnFocusChangeListener((v, focused) -> {
      applyCardStyle(v, focused, false);
      if (focused) {
        showModeExplanation();
      }
    });
    modeBtn.setOnClickListener(v -> toggleMode());
    guideBtn.setNextFocusRightId(modeBtn.getId());
    modeBtn.setNextFocusLeftId(guideBtn.getId());
    updateModeLabel();
    bar.addView(modeBtn);
    return bar;
  }

  private View buildStatusBar() {
    statusView = new TextView(this);
    statusView.setPadding(dp(16), dp(8), dp(16), dp(8));
    statusView.setTextSize(13f);
    statusView.setTextColor(TEXT_PRIMARY);
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(STATUS_BG);
    bg.setCornerRadius(dp(8));
    bg.setStroke(dp(1), BORDER_IDLE);
    statusView.setBackground(bg);
    return statusView;
  }

  private View buildExplanationArea() {
    LinearLayout box = new LinearLayout(this);
    box.setOrientation(LinearLayout.VERTICAL);
    box.setPadding(dp(16), dp(10), dp(16), dp(10));
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(EXPLAIN_BG);
    bg.setCornerRadius(dp(8));
    bg.setStroke(dp(1), EXPLAIN_BORDER);
    box.setBackground(bg);

    LinearLayout top = new LinearLayout(this);
    top.setOrientation(LinearLayout.HORIZONTAL);
    top.setGravity(Gravity.CENTER_VERTICAL);

    TextView tag = new TextView(this);
    tag.setText("WHAT THIS IR EMISSION DOES");
    tag.setTextColor(TEXT_ACCENT);
    tag.setTextSize(11f);
    tag.setTypeface(Typeface.DEFAULT_BOLD);
    tag.setPadding(0, 0, dp(10), 0);
    top.addView(tag);

    explainTitleView = new TextView(this);
    explainTitleView.setTextColor(TEXT_PRIMARY);
    explainTitleView.setTextSize(14f);
    explainTitleView.setTypeface(Typeface.DEFAULT_BOLD);
    explainTitleView.setSingleLine(true);
    explainTitleView.setEllipsize(TextUtils.TruncateAt.END);
    top.addView(explainTitleView,
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    explainMetaView = new TextView(this);
    explainMetaView.setTextColor(TEXT_ACCENT);
    explainMetaView.setTextSize(12f);
    explainMetaView.setTypeface(Typeface.MONOSPACE);
    explainMetaView.setSingleLine(true);
    explainMetaView.setPadding(dp(12), 0, 0, 0);
    top.addView(explainMetaView);

    box.addView(top);

    explainBodyView = new TextView(this);
    explainBodyView.setTextColor(0xFFE2E8F0);
    explainBodyView.setTextSize(13f);
    explainBodyView.setMinLines(3);
    explainBodyView.setMaxLines(4);
    explainBodyView.setEllipsize(TextUtils.TruncateAt.END);
    explainBodyView.setLineSpacing(dp(2), 1.0f);
    box.addView(explainBodyView, lpMatchWrap(0, dp(4), 0, 0));
    return box;
  }

  private View buildGuideOverlay(int padH, int padV) {
    LinearLayout overlay = new LinearLayout(this);
    overlay.setOrientation(LinearLayout.VERTICAL);
    overlay.setBackgroundColor(BG);
    overlay.setPadding(padH, padV, padH, padV);

    LinearLayout topBar = new LinearLayout(this);
    topBar.setOrientation(LinearLayout.HORIZONTAL);
    topBar.setGravity(Gravity.CENTER_VERTICAL);

    LinearLayout left = new LinearLayout(this);
    left.setOrientation(LinearLayout.VERTICAL);
    TextView title = new TextView(this);
    title.setText("All Vizio M512a-H6 IR Emissions");
    title.setTextColor(TEXT_PRIMARY);
    title.setTextSize(22f);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    left.addView(title);

    TextView sub = new TextView(this);
    sub.setText("Read-only reference of every preset and 38 kHz NEC command (Press Back to return)");
    sub.setTextColor(TEXT_SECONDARY);
    sub.setTextSize(13f);
    left.addView(sub);
    topBar.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    closeGuideBtn = new TextView(this);
    closeGuideBtn.setText("Back to Controls");
    closeGuideBtn.setFocusable(true);
    closeGuideBtn.setFocusableInTouchMode(true);
    closeGuideBtn.setPadding(dp(18), dp(10), dp(18), dp(10));
    closeGuideBtn.setTextSize(14f);
    closeGuideBtn.setTypeface(Typeface.DEFAULT_BOLD);
    closeGuideBtn.setTextColor(TEXT_PRIMARY);
    applyCardStyle(closeGuideBtn, false, false);
    closeGuideBtn.setOnFocusChangeListener((v, focused) -> applyCardStyle(v, focused, false));
    closeGuideBtn.setOnClickListener(v -> closeGuide());
    topBar.addView(closeGuideBtn);
    overlay.addView(topBar, lpMatchWrap(0, 0, 0, dp(12)));

    ScrollView guideScroll = new ScrollView(this);
    guideScroll.setFillViewport(true);
    guideScroll.setVerticalScrollBarEnabled(true);
    LinearLayout guideBody = new LinearLayout(this);
    guideBody.setOrientation(LinearLayout.VERTICAL);
    guideBody.setPadding(dp(4), dp(4), dp(4), dp(24));

    addHeaderLabel(guideBody, "One-Click Fidelity Presets");
    guideBody.addView(makeGuideRow(KILL_TITLE, KILL_BADGE, KILL_EXPLANATION, true),
        lpMatchWrap(0, 0, 0, dp(6)));
    guideBody.addView(makeGuideRow(CLEAN_TITLE, CLEAN_BADGE, CLEAN_EXPLANATION, true),
        lpMatchWrap(0, 0, 0, dp(6)));

    for (VizioCodes.Section sec : VizioCodes.SECTIONS) {
      addHeaderLabel(guideBody, sec.title);
      for (VizioCodes.Code code : sec.codes) {
        guideBody.addView(
            makeGuideRow(code.label, "NEC " + code.hex() + " (" + code.id + ")", code.explanation, false),
            lpMatchWrap(0, 0, 0, dp(6)));
      }
    }

    guideScroll.addView(guideBody);
    overlay.addView(guideScroll,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    return overlay;
  }

  private View makeGuideRow(String title, String badge, String explanation, boolean preset) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.VERTICAL);
    row.setPadding(dp(16), dp(10), dp(16), dp(10));
    row.setFocusable(true);
    row.setFocusableInTouchMode(true);
    applyCardStyle(row, false, preset);

    LinearLayout top = new LinearLayout(this);
    top.setOrientation(LinearLayout.HORIZONTAL);
    top.setGravity(Gravity.CENTER_VERTICAL);

    TextView titleTv = new TextView(this);
    titleTv.setText(title);
    titleTv.setTextColor(TEXT_PRIMARY);
    titleTv.setTextSize(15f);
    titleTv.setTypeface(Typeface.DEFAULT_BOLD);
    top.addView(titleTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    TextView badgeTv = new TextView(this);
    badgeTv.setText(badge);
    badgeTv.setTextColor(TEXT_ACCENT);
    badgeTv.setTextSize(12f);
    badgeTv.setTypeface(Typeface.MONOSPACE);
    badgeTv.setPadding(dp(12), 0, 0, 0);
    top.addView(badgeTv);

    row.addView(top);

    TextView bodyTv = new TextView(this);
    bodyTv.setText(explanation);
    bodyTv.setTextColor(0xFFE2E8F0);
    bodyTv.setTextSize(13f);
    bodyTv.setLineSpacing(dp(2), 1.0f);
    row.addView(bodyTv, lpMatchWrap(0, dp(4), 0, 0));

    row.setOnFocusChangeListener((v, focused) -> applyCardStyle(v, focused, preset));
    return row;
  }

  private void openGuide() {
    lastMainFocus = getCurrentFocus();
    mainContainer.setVisibility(View.GONE);
    guideOverlay.setVisibility(View.VISIBLE);
    closeGuideBtn.requestFocus();
  }

  private void closeGuide() {
    guideOverlay.setVisibility(View.GONE);
    mainContainer.setVisibility(View.VISIBLE);
    View target = lastMainFocus != null ? lastMainFocus : guideBtn;
    if (target != null) {
      target.requestFocus();
    }
  }

  private void addPresets(LinearLayout body) {
    addHeaderLabel(body, "One-Click Fidelity Presets");
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.HORIZONTAL);

    View killCard = makeCard(
        KILL_TITLE,
        "Direct EQ + Virtual:X Off + TruVolume Off + Night Off",
        KILL_BADGE,
        "One-Click Preset · " + KILL_BADGE,
        KILL_EXPLANATION,
        true,
        this::runKillProcessing);
    killCard.setNextFocusUpId(guideBtn.getId());
    firstPresetCard = killCard;

    View cleanCard = makeCard(
        CLEAN_TITLE,
        "Reset Audio (zeros trims) → Kill Processing → EcoPwr Off → Info",
        CLEAN_BADGE,
        "One-Click Preset · " + CLEAN_BADGE,
        CLEAN_EXPLANATION,
        true,
        this::runCleanSlateAndKill);
    cleanCard.setNextFocusUpId(modeBtn.getId());
    guideBtn.setNextFocusDownId(killCard.getId());
    modeBtn.setNextFocusDownId(cleanCard.getId());

    row.addView(killCard, cellLp(true));
    row.addView(cleanCard, cellLp(false));
    body.addView(row, lpMatchWrap(0, 0, 0, dp(8)));
  }

  private void addSection(LinearLayout body, VizioCodes.Section sec) {
    addHeaderLabel(body, sec.title);
    List<VizioCodes.Code> codes = sec.codes;
    for (int i = 0; i < codes.size(); i += 2) {
      LinearLayout row = new LinearLayout(this);
      row.setOrientation(LinearLayout.HORIZONTAL);
      VizioCodes.Code left = codes.get(i);
      row.addView(makeCodeCard(sec.title, left), cellLp(true));
      if (i + 1 < codes.size()) {
        VizioCodes.Code right = codes.get(i + 1);
        row.addView(makeCodeCard(sec.title, right), cellLp(false));
      } else {
        View spacer = new View(this);
        row.addView(spacer, cellLp(false));
      }
      body.addView(row, lpMatchWrap(0, 0, 0, dp(6)));
    }
  }

  private void addHeaderLabel(LinearLayout body, String text) {
    TextView tv = new TextView(this);
    tv.setText(text);
    tv.setTextColor(TEXT_ACCENT);
    tv.setTextSize(14f);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    body.addView(tv, lpMatchWrap(dp(4), dp(10), 0, dp(6)));
  }

  private View makeCodeCard(String sectionTitle, VizioCodes.Code code) {
    String meta = sectionTitle + " · NEC " + code.hex();
    return makeCard(
        code.label,
        code.detail,
        code.hex(),
        meta,
        code.explanation,
        false,
        () -> dispatchSingle(code));
  }

  private View makeCard(
      String title,
      String detail,
      String badge,
      String explainMeta,
      String explanation,
      boolean preset,
      Runnable onClick) {
    LinearLayout card = new LinearLayout(this);
    card.setOrientation(LinearLayout.HORIZONTAL);
    card.setGravity(Gravity.CENTER_VERTICAL);
    card.setPadding(dp(16), dp(12), dp(16), dp(12));
    card.setFocusable(true);
    card.setFocusableInTouchMode(true);
    applyCardStyle(card, false, preset);

    LinearLayout textCol = new LinearLayout(this);
    textCol.setOrientation(LinearLayout.VERTICAL);

    TextView titleTv = new TextView(this);
    titleTv.setText(title);
    titleTv.setTextColor(TEXT_PRIMARY);
    titleTv.setTextSize(15f);
    titleTv.setTypeface(Typeface.DEFAULT_BOLD);
    titleTv.setSingleLine(true);
    titleTv.setEllipsize(TextUtils.TruncateAt.END);
    textCol.addView(titleTv);

    TextView detailTv = new TextView(this);
    detailTv.setText(detail);
    detailTv.setTextColor(TEXT_SECONDARY);
    detailTv.setTextSize(12f);
    detailTv.setSingleLine(true);
    detailTv.setEllipsize(TextUtils.TruncateAt.END);
    textCol.addView(detailTv);

    card.addView(textCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    TextView badgeTv = new TextView(this);
    badgeTv.setText(badge);
    badgeTv.setTextColor(TEXT_ACCENT);
    badgeTv.setTextSize(12f);
    badgeTv.setTypeface(Typeface.MONOSPACE);
    badgeTv.setPadding(dp(12), 0, 0, 0);
    card.addView(badgeTv);

    card.setOnFocusChangeListener((v, focused) -> {
      applyCardStyle(v, focused, preset);
      v.setScaleX(focused ? 1.015f : 1f);
      v.setScaleY(focused ? 1.015f : 1f);
      if (focused) {
        setExplanation(title, explainMeta, explanation);
      }
    });
    card.setOnClickListener(v -> onClick.run());
    return card;
  }

  private void toggleMode() {
    if (busy) {
      cancelPending("Cancelled pending IR sequence.");
    }
    flashPowerMode = !flashPowerMode;
    updateModeLabel();
    if (modeBtn != null && modeBtn.hasFocus()) {
      showModeExplanation();
    }
    setStatus(
        flashPowerMode
            ? "Mode: Flash Power — OK writes IR code to Power slot (no TV BT toggle), then press Power."
            : "Mode: Instant Blast — OK fires IR immediately without editing remote button table.",
        false);
  }

  private void showModeExplanation() {
    if (flashPowerMode) {
      setExplanation(
          "Mode: Flash Power (Fallback)",
          "KeyMapService · full_sync + state_switch",
          "Instead of firing IR immediately, pressing OK programs the selected Vizio NEC code onto the remote's Power button (without BT_KEYPRESS so Power will not toggle the TV), then you aim and press Power.");
    } else {
      setExplanation(
          "Mode: Instant Blast (Default)",
          "KeyMapService · instant_blast",
          "Pressing OK immediately emits the 38 kHz NEC IR command from the Alexa Voice Remote using InstantFire without altering the remote's Power, Mute, or Volume button mappings.");
    }
  }

  private void setExplanation(String title, String meta, String body) {
    if (explainTitleView != null) explainTitleView.setText(title);
    if (explainMetaView != null) explainMetaView.setText(meta);
    if (explainBodyView != null) explainBodyView.setText(body);
  }

  private void updateModeLabel() {
    modeBtn.setText(flashPowerMode ? "Mode: Flash Power" : "Mode: Instant Blast");
  }

  private void dispatchSingle(VizioCodes.Code code) {
    if (!ensureReady()) return;
    if (!flashPowerMode) {
      KeyMapSender.Result res =
          KeyMapSender.send(this, remoteMac, "instant_blast", NecIr.instantFireJson(code.addr, code.cmd));
      setStatus(
          res.ok
              ? "Blasted " + code.label + " (" + code.hex() + ") -> " + remoteMac
              : res.message,
          !res.ok);
      return;
    }

    Map<String, VizioCodes.Code> map = new LinkedHashMap<>();
    map.put("Power", code);
    flashTable(
        map,
        "Flashed " + code.label + " (" + code.hex() + ") onto Power! Aim at soundbar and press Power.");
  }

  private void runKillProcessing() {
    if (!ensureReady()) return;
    if (!flashPowerMode) {
      runBlastSequence(
          Arrays.asList(
              VizioCodes.EQ_DIRECT,
              VizioCodes.VRTX_OFF,
              VizioCodes.TRUVOL_OFF,
              VizioCodes.NIGHT_OFF),
          0L,
          "Killed processing (Direct EQ, Virtual:X Off, TruVolume Off, Night Off).");
      return;
    }

    Map<String, VizioCodes.Code> map = new LinkedHashMap<>();
    map.put("Power", VizioCodes.EQ_DIRECT);
    map.put("Mute", VizioCodes.TRUVOL_OFF);
    map.put("VolumeUp", VizioCodes.VRTX_OFF);
    map.put("VolumeDown", VizioCodes.NIGHT_OFF);
    flashTable(
        map,
        "Flashed 4-button Kill Processing! Aim at soundbar & press: Power=Direct, Mute=TruVol Off, Vol+=VirtX Off, Vol-=Night Off.");
  }

  private void runCleanSlateAndKill() {
    if (!ensureReady()) return;
    if (flashPowerMode) {
      setStatus("Clean Slate + Kill blasts 7 commands sequentially; switch to Instant Blast mode or flash individually.", true);
      return;
    }
    busy = true;
    setStatus("Step 1/7: Reset Audio (0x80) — waiting 2s for 3x LED flash...", false);
    KeyMapSender.Result first = KeyMapSender.send(
        this,
        remoteMac,
        "instant_blast",
        NecIr.instantFireJson(VizioCodes.RST_AUDIO.addr, VizioCodes.RST_AUDIO.cmd));
    if (!first.ok) {
      busy = false;
      setStatus(first.message, true);
      return;
    }
    runBlastSequence(
        Arrays.asList(
            VizioCodes.EQ_DIRECT,
            VizioCodes.VRTX_OFF,
            VizioCodes.TRUVOL_OFF,
            VizioCodes.NIGHT_OFF,
            VizioCodes.ECOPWR_OFF,
            VizioCodes.INFO),
        RESET_WAIT_MS,
        "Clean Slate + Kill complete (Reset Audio -> Direct EQ -> Offs -> EcoPwr Off -> Info).");
  }

  private void runBlastSequence(List<VizioCodes.Code> codes, long initialDelayMs, String doneMsg) {
    busy = true;
    for (int idx = 0; idx < codes.size(); idx++) {
      final int step = idx;
      final VizioCodes.Code code = codes.get(idx);
      handler.postDelayed(() -> {
        setStatus("Blasting " + (step + 1) + "/" + codes.size() + ": " + code.label + " (" + code.hex() + ")...", false);
        KeyMapSender.Result res = KeyMapSender.send(
            this, remoteMac, "instant_blast", NecIr.instantFireJson(code.addr, code.cmd));
        if (!res.ok) {
          cancelPending(res.message);
          return;
        }
        if (step == codes.size() - 1) {
          busy = false;
          setStatus(doneMsg, false);
        }
      }, initialDelayMs + idx * BLAST_GAP_MS);
    }
  }

  private void flashTable(Map<String, VizioCodes.Code> map, String doneMsg) {
    busy = true;
    setStatus("Flashing table (step 1/2: full_sync)...", false);
    KeyMapSender.Result syncRes =
        KeyMapSender.send(this, remoteMac, "full_sync", NecIr.tableUpdateJson(map, false));
    if (!syncRes.ok) {
      busy = false;
      setStatus(syncRes.message, true);
      return;
    }
    handler.postDelayed(() -> {
      setStatus("Flashing table (step 2/2: state_switch)...", false);
      KeyMapSender.Result swRes =
          KeyMapSender.send(this, remoteMac, "state_switch", NecIr.stateSwitchJson());
      busy = false;
      setStatus(swRes.ok ? doneMsg : swRes.message, !swRes.ok);
    }, FLASH_SWITCH_DELAY_MS);
  }

  private boolean ensureReady() {
    if (busy) {
      setStatus("Sequence in progress — wait or press Back to cancel.", true);
      return false;
    }
    if (remoteMac == null) {
      remoteMac = KeyMapSender.resolveRemoteMac(this);
      remoteView.setText("Remote: " + (remoteMac != null ? remoteMac : "not found")
          + "  ·  Menu key toggles mode");
    }
    if (remoteMac == null) {
      setStatus("Remote MAC still not found; check Bluetooth pairing.", true);
      return false;
    }
    return true;
  }

  private void cancelPending(String msg) {
    handler.removeCallbacksAndMessages(null);
    busy = false;
    setStatus(msg, true);
  }

  private void setStatus(String text, boolean error) {
    statusView.setText(text);
    statusView.setTextColor(error ? 0xFFFCA5A5 : TEXT_PRIMARY);
  }

  private void applyCardStyle(View v, boolean focused, boolean preset) {
    GradientDrawable d = new GradientDrawable();
    d.setCornerRadius(dp(8));
    d.setColor(focused ? CARD_FOCUS_BG : (preset ? PRESET_BG : CARD_BG));
    d.setStroke(dp(focused ? 3 : 1), focused ? BORDER_FOCUS : BORDER_IDLE);
    v.setBackground(d);
  }

  private LinearLayout.LayoutParams cellLp(boolean leftCell) {
    LinearLayout.LayoutParams lp =
        new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
    lp.setMargins(leftCell ? 0 : dp(5), 0, leftCell ? dp(5) : 0, 0);
    return lp;
  }

  private LinearLayout.LayoutParams lpMatchWrap(int l, int t, int r, int b) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    lp.setMargins(l, t, r, b);
    return lp;
  }

  private int dp(int v) {
    return Math.round(v * getResources().getDisplayMetrics().density);
  }
}
