package io.github.vladislavekimtcov.vizioir;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** D-pad Fire TV UI for blasting or flashing Vizio NEC IR commands across equipment profiles. */
public final class Main extends Activity {
  private static final String PREFS_NAME = "vizio_ir_prefs";
  private static final String PREF_PROFILE_ID = "selected_profile_id";

  private static final int BG = 0xFF0E131A;
  private static final int CARD_BG = 0xFF17202B;
  private static final int CARD_FOCUS_BG = 0xFF233245;
  private static final int PRESET_BG = 0xFF182635;
  private static final int BORDER_IDLE = 0xFF283546;
  private static final int BORDER_FOCUS = 0xFFF59E0B;
  private static final int TEXT_PRIMARY = 0xFFF1F5F9;
  private static final int TEXT_SECONDARY = 0xFF94A3B8;
  private static final int TEXT_ACCENT = 0xFF38BDF8;
  private static final int TEXT_TESTED = 0xFF34D399;
  private static final int STATUS_BG = 0xFF131B25;
  private static final int EXPLAIN_BG = 0xFF101923;
  private static final int EXPLAIN_BORDER = 0xFF2B4159;

  private static final long BLAST_GAP_MS = 800L;
  private static final long FLASH_SWITCH_DELAY_MS = 6500L;

  private final Handler handler = new Handler(Looper.getMainLooper());
  private boolean flashPowerMode;
  private boolean busy;
  private boolean firstLoadPicker;
  private String remoteMac;
  private VizioCodes.Profile activeProfile;

  private View mainContainer;
  private View guideOverlay;
  private View pickerOverlay;
  private View lastMainFocus;

  private TextView deviceSubtitleView;
  private TextView remoteView;
  private TextView deviceBtn;
  private TextView guideBtn;
  private TextView modeBtn;
  private TextView statusView;
  private ScrollView mainScroll;
  private LinearLayout mainBody;
  private TextView explainTitleView;
  private TextView explainMetaView;
  private TextView explainBodyView;
  private View firstControlCard;

  private TextView guideSubtitleView;
  private TextView closeGuideBtn;
  private ScrollView guideScroll;
  private LinearLayout guideBody;

  private TextView pickerCancelBtn;
  private TextView pickerSubtitleView;
  private EditText pickerSearchInput;
  private TextView pickerSearchClearBtn;
  private LinearLayout pickerList;
  private View firstPickerRow;
  private View activePickerRow;

  @Override
  protected void onCreate(Bundle savedInstanceState) {
    super.onCreate(savedInstanceState);
    remoteMac = KeyMapSender.resolveRemoteMac(this);

    SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
    VizioCodes.Profile savedProfile =
        VizioCodes.findProfile(prefs.getString(PREF_PROFILE_ID, null));
    activeProfile = savedProfile != null ? savedProfile : VizioCodes.DEFAULT_PROFILE;

    FrameLayout shell = new FrameLayout(this);
    shell.setBackgroundColor(BG);
    int padH = dp(36);
    int padV = dp(20);

    mainContainer = buildMainContainer(padH, padV);
    guideOverlay = buildGuideOverlay(padH, padV);
    guideOverlay.setVisibility(View.GONE);
    pickerOverlay = buildPickerOverlay(padH, padV);
    pickerOverlay.setVisibility(View.GONE);

    shell.addView(mainContainer, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    shell.addView(guideOverlay, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    shell.addView(pickerOverlay, new FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    setContentView(shell);

    applyProfileToUi(activeProfile, false);
    if (savedProfile == null) {
      openPicker(true);
    } else if (firstControlCard != null) {
      firstControlCard.requestFocus();
    }
  }

  @Override
  protected void onDestroy() {
    handler.removeCallbacksAndMessages(null);
    super.onDestroy();
  }

  @Override
  public boolean onKeyDown(int keyCode, KeyEvent event) {
    if (pickerOverlay != null && pickerOverlay.getVisibility() == View.VISIBLE) {
      if (keyCode == KeyEvent.KEYCODE_BACK) {
        if (firstLoadPicker) {
          finish();
        } else {
          closePicker();
        }
        return true;
      }
      return super.onKeyDown(keyCode, event);
    }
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

  private View buildMainContainer(int padH, int padV) {
    LinearLayout root = new LinearLayout(this);
    root.setOrientation(LinearLayout.VERTICAL);
    root.setBackgroundColor(BG);
    root.setPadding(padH, padV, padH, padV);

    root.addView(buildHeader());
    root.addView(buildStatusBar(), lpMatchWrap(0, dp(8), 0, dp(10)));

    mainScroll = new ScrollView(this);
    mainScroll.setFillViewport(true);
    mainScroll.setVerticalScrollBarEnabled(true);
    mainBody = new LinearLayout(this);
    mainBody.setOrientation(LinearLayout.VERTICAL);
    mainBody.setPadding(dp(4), dp(4), dp(4), dp(16));
    mainScroll.addView(mainBody);

    root.addView(mainScroll, new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    root.addView(buildExplanationArea(), lpMatchWrap(0, dp(10), 0, 0));
    return root;
  }

  private View buildHeader() {
    LinearLayout bar = new LinearLayout(this);
    bar.setOrientation(LinearLayout.HORIZONTAL);
    bar.setGravity(Gravity.CENTER_VERTICAL);

    LinearLayout left = new LinearLayout(this);
    left.setOrientation(LinearLayout.VERTICAL);
    TextView title = new TextView(this);
    title.setText("FireTV Vizio Controls");
    title.setTextColor(TEXT_PRIMARY);
    title.setTextSize(22f);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    left.addView(title);

    deviceSubtitleView = new TextView(this);
    deviceSubtitleView.setTextSize(13f);
    deviceSubtitleView.setTypeface(Typeface.DEFAULT_BOLD);
    left.addView(deviceSubtitleView);

    remoteView = new TextView(this);
    remoteView.setTextColor(TEXT_SECONDARY);
    remoteView.setTextSize(12f);
    updateRemoteLabel();
    left.addView(remoteView);
    bar.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    deviceBtn = makeHeaderButton("Device");
    deviceBtn.setOnFocusChangeListener((v, focused) -> {
      applyCardStyle(v, focused, false);
      if (focused) {
        setExplanation(
            "Change Vizio Equipment",
            activeProfile.name + " · " + activeProfile.testedStatus,
            "Opens the Vizio equipment selector to switch between soundbar models, Vizio TVs, and Blu-Ray players. Also available on first launch.");
      }
    });
    deviceBtn.setOnClickListener(v -> openPicker(false));
    LinearLayout.LayoutParams devLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    devLp.setMargins(0, 0, dp(8), 0);
    bar.addView(deviceBtn, devLp);

    guideBtn = makeHeaderButton("IR Guide");
    guideBtn.setOnFocusChangeListener((v, focused) -> {
      applyCardStyle(v, focused, false);
      if (focused) {
        int codeCount = countCodes(activeProfile);
        setExplanation(
            "All IR Emissions Guide",
            activeProfile.shortName + " · " + activeProfile.presets.size() + " presets + " + codeCount + " NEC commands",
            "Opens a full scrollable read-only guide explaining every preset and all " + codeCount + " 38 kHz NEC IR emissions for " + activeProfile.name + " without sending any IR signals.");
      }
    });
    guideBtn.setOnClickListener(v -> openGuide());
    LinearLayout.LayoutParams guideLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    guideLp.setMargins(0, 0, dp(8), 0);
    bar.addView(guideBtn, guideLp);

    modeBtn = makeHeaderButton("");
    modeBtn.setOnFocusChangeListener((v, focused) -> {
      applyCardStyle(v, focused, false);
      if (focused) {
        showModeExplanation();
      }
    });
    modeBtn.setOnClickListener(v -> toggleMode());
    updateModeLabel();
    bar.addView(modeBtn);

    deviceBtn.setNextFocusRightId(guideBtn.getId());
    guideBtn.setNextFocusLeftId(deviceBtn.getId());
    guideBtn.setNextFocusRightId(modeBtn.getId());
    modeBtn.setNextFocusLeftId(guideBtn.getId());
    return bar;
  }

  private TextView makeHeaderButton(String label) {
    TextView btn = new TextView(this);
    btn.setId(View.generateViewId());
    btn.setText(label);
    btn.setFocusable(true);
    btn.setFocusableInTouchMode(true);
    btn.setPadding(dp(14), dp(10), dp(14), dp(10));
    btn.setTextSize(13f);
    btn.setTypeface(Typeface.DEFAULT_BOLD);
    btn.setTextColor(TEXT_PRIMARY);
    applyCardStyle(btn, false, false);
    return btn;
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

  private View buildPickerOverlay(int padH, int padV) {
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
    title.setText("Choose Vizio Equipment");
    title.setTextColor(TEXT_PRIMARY);
    title.setTextSize(22f);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    left.addView(title);

    pickerSubtitleView = new TextView(this);
    pickerSubtitleView.setTextColor(TEXT_SECONDARY);
    pickerSubtitleView.setTextSize(13f);
    left.addView(pickerSubtitleView);
    topBar.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    pickerCancelBtn = makeHeaderButton("Back to Controls");
    pickerCancelBtn.setOnFocusChangeListener((v, focused) -> applyCardStyle(v, focused, false));
    pickerCancelBtn.setOnClickListener(v -> closePicker());
    topBar.addView(pickerCancelBtn);
    overlay.addView(topBar, lpMatchWrap(0, 0, 0, dp(10)));

    LinearLayout searchRow = new LinearLayout(this);
    searchRow.setOrientation(LinearLayout.HORIZONTAL);
    searchRow.setGravity(Gravity.CENTER_VERTICAL);

    pickerSearchInput = new EditText(this);
    pickerSearchInput.setId(View.generateViewId());
    pickerSearchInput.setHint("Search model, layout, or NEC address (e.g. M512a, 5.1, TV, 0x04)...");
    pickerSearchInput.setHintTextColor(TEXT_SECONDARY);
    pickerSearchInput.setTextColor(TEXT_PRIMARY);
    pickerSearchInput.setTextSize(14f);
    pickerSearchInput.setSingleLine(true);
    pickerSearchInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
    pickerSearchInput.setPadding(dp(16), dp(10), dp(16), dp(10));
    applyCardStyle(pickerSearchInput, false, false);
    pickerSearchInput.setOnFocusChangeListener(
        (v, focused) -> applyCardStyle(v, focused, false));
    pickerSearchInput.addTextChangedListener(new TextWatcher() {
      @Override
      public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

      @Override
      public void onTextChanged(CharSequence s, int start, int before, int count) {}

      @Override
      public void afterTextChanged(Editable s) {
        String q = s != null ? s.toString() : "";
        pickerSearchClearBtn.setVisibility(q.trim().isEmpty() ? View.GONE : View.VISIBLE);
        populatePickerList(q);
      }
    });
    pickerSearchInput.setOnEditorActionListener((v, actionId, event) -> {
      if (actionId == EditorInfo.IME_ACTION_SEARCH
          || actionId == EditorInfo.IME_ACTION_DONE
          || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
        hideKeyboard(pickerSearchInput);
        if (firstPickerRow != null) {
          firstPickerRow.requestFocus();
        }
        return true;
      }
      return false;
    });
    searchRow.addView(
        pickerSearchInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    pickerSearchClearBtn = makeHeaderButton("Clear");
    pickerSearchClearBtn.setVisibility(View.GONE);
    pickerSearchClearBtn.setOnFocusChangeListener(
        (v, focused) -> applyCardStyle(v, focused, false));
    pickerSearchClearBtn.setOnClickListener(v -> {
      pickerSearchInput.setText("");
      pickerSearchInput.requestFocus();
    });
    LinearLayout.LayoutParams clearLp = new LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    clearLp.setMargins(dp(8), 0, 0, 0);
    searchRow.addView(pickerSearchClearBtn, clearLp);

    pickerSearchInput.setNextFocusRightId(pickerSearchClearBtn.getId());
    pickerSearchClearBtn.setNextFocusLeftId(pickerSearchInput.getId());
    pickerSearchInput.setNextFocusUpId(pickerCancelBtn.getId());
    pickerCancelBtn.setNextFocusDownId(pickerSearchInput.getId());

    overlay.addView(searchRow, lpMatchWrap(0, 0, 0, dp(10)));

    ScrollView pickerScroll = new ScrollView(this);
    pickerScroll.setFillViewport(true);
    pickerScroll.setVerticalScrollBarEnabled(true);
    pickerList = new LinearLayout(this);
    pickerList.setOrientation(LinearLayout.VERTICAL);
    pickerList.setPadding(dp(4), dp(4), dp(4), dp(24));
    pickerScroll.addView(pickerList);
    overlay.addView(pickerScroll,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    return overlay;
  }

  private void populatePickerList(String query) {
    pickerList.removeAllViews();
    firstPickerRow = null;
    activePickerRow = null;

    List<VizioCodes.Profile> matches = VizioCodes.filterProfiles(query);
    if (matches.isEmpty()) {
      TextView empty = new TextView(this);
      empty.setText("No Vizio models match \"" + query.trim() + "\". Clear search to see all models.");
      empty.setTextColor(TEXT_SECONDARY);
      empty.setTextSize(14f);
      empty.setPadding(dp(18), dp(18), dp(18), dp(18));
      applyCardStyle(empty, false, false);
      pickerList.addView(empty, lpMatchWrap(0, dp(4), 0, dp(8)));
      return;
    }

    for (VizioCodes.Profile profile : matches) {
      boolean isCurrent = !firstLoadPicker && profile.id.equals(activeProfile.id);
      View row = makePickerRow(profile, isCurrent);
      if (firstPickerRow == null) {
        firstPickerRow = row;
      }
      if (isCurrent) {
        activePickerRow = row;
      }
      pickerList.addView(row, lpMatchWrap(0, 0, 0, dp(8)));
    }

    if (firstPickerRow != null) {
      firstPickerRow.setNextFocusUpId(pickerSearchInput.getId());
      pickerSearchInput.setNextFocusDownId(firstPickerRow.getId());
      pickerSearchClearBtn.setNextFocusDownId(firstPickerRow.getId());
    }
  }

  private View makePickerRow(VizioCodes.Profile profile, boolean isCurrent) {
    LinearLayout row = new LinearLayout(this);
    row.setOrientation(LinearLayout.VERTICAL);
    row.setPadding(dp(18), dp(12), dp(18), dp(12));
    row.setFocusable(true);
    row.setFocusableInTouchMode(true);
    applyCardStyle(row, false, profile.tested);

    LinearLayout top = new LinearLayout(this);
    top.setOrientation(LinearLayout.HORIZONTAL);
    top.setGravity(Gravity.CENTER_VERTICAL);

    TextView nameTv = new TextView(this);
    nameTv.setText(profile.name + (isCurrent ? "  [Current]" : ""));
    nameTv.setTextColor(TEXT_PRIMARY);
    nameTv.setTextSize(16f);
    nameTv.setTypeface(Typeface.DEFAULT_BOLD);
    top.addView(nameTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    TextView badgeTv = new TextView(this);
    badgeTv.setText(profile.testedStatus);
    badgeTv.setTextColor(profile.tested ? TEXT_TESTED : TEXT_SECONDARY);
    badgeTv.setTextSize(12f);
    badgeTv.setTypeface(Typeface.MONOSPACE);
    badgeTv.setPadding(dp(12), 0, 0, 0);
    top.addView(badgeTv);

    row.addView(top);

    TextView metaTv = new TextView(this);
    metaTv.setText(profile.category + " · " + countCodes(profile) + " NEC commands — " + profile.summary);
    metaTv.setTextColor(0xFFE2E8F0);
    metaTv.setTextSize(13f);
    metaTv.setLineSpacing(dp(2), 1.0f);
    row.addView(metaTv, lpMatchWrap(0, dp(4), 0, 0));

    row.setOnFocusChangeListener((v, focused) -> applyCardStyle(v, focused, profile.tested));
    row.setOnClickListener(v -> onProfileSelected(profile));
    return row;
  }

  private void openPicker(boolean firstLoad) {
    if (busy) {
      cancelPending("Cancelled pending IR sequence.");
    }
    firstLoadPicker = firstLoad;
    lastMainFocus = getCurrentFocus();
    pickerSubtitleView.setText(firstLoad
        ? "Select your Vizio soundbar or equipment to load its NEC IR commands (changeable anytime from Device in the top bar)"
        : "Select a Vizio soundbar, TV, or Blu-Ray profile (Press Back to keep " + activeProfile.shortName + ")");
    pickerCancelBtn.setVisibility(firstLoad ? View.GONE : View.VISIBLE);
    pickerSearchInput.setText("");
    populatePickerList("");

    mainContainer.setVisibility(View.GONE);
    guideOverlay.setVisibility(View.GONE);
    pickerOverlay.setVisibility(View.VISIBLE);

    View focusTarget = activePickerRow != null ? activePickerRow : firstPickerRow;
    if (focusTarget != null) {
      focusTarget.requestFocus();
    }
  }

  private void closePicker() {
    hideKeyboard(pickerSearchInput);
    pickerOverlay.setVisibility(View.GONE);
    mainContainer.setVisibility(View.VISIBLE);
    View target = lastMainFocus != null ? lastMainFocus : deviceBtn;
    if (target != null) {
      target.requestFocus();
    }
  }

  private void onProfileSelected(VizioCodes.Profile profile) {
    hideKeyboard(pickerSearchInput);
    getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        .edit()
        .putString(PREF_PROFILE_ID, profile.id)
        .apply();
    applyProfileToUi(profile, true);
    pickerOverlay.setVisibility(View.GONE);
    mainContainer.setVisibility(View.VISIBLE);
    if (firstControlCard != null) {
      firstControlCard.requestFocus();
    }
  }

  private void hideKeyboard(View v) {
    if (v == null) return;
    InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
    if (imm != null) {
      imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }
  }

  private void applyProfileToUi(VizioCodes.Profile profile, boolean announceSelection) {
    activeProfile = profile;
    deviceBtn.setText("Device: " + profile.shortName);
    deviceSubtitleView.setText(profile.name + "  ·  " + profile.testedStatus);
    deviceSubtitleView.setTextColor(profile.tested ? TEXT_TESTED : TEXT_ACCENT);

    populateMainBody(profile);
    populateGuideBody(profile);
    mainScroll.scrollTo(0, 0);

    if (remoteMac == null) {
      setStatus("Warning: remote MAC not found. Pair Alexa Voice Remote first.", true);
    } else if (announceSelection) {
      setStatus("Selected " + profile.name + " (" + profile.testedStatus + ") — aim remote and press OK.", false);
    } else {
      setStatus("Ready — aim remote at " + profile.shortName + " and press OK on a command.", false);
    }

    if (!profile.presets.isEmpty()) {
      VizioCodes.Preset p0 = profile.presets.get(0);
      setExplanation(p0.title, "One-Click Preset · " + p0.hexSummary, p0.explanation);
    } else if (!profile.sections.isEmpty() && !profile.sections.get(0).codes.isEmpty()) {
      VizioCodes.Section sec0 = profile.sections.get(0);
      VizioCodes.Code c0 = sec0.codes.get(0);
      setExplanation(c0.label, sec0.title + " · NEC " + c0.hex(), c0.explanation);
    }
  }

  private void populateMainBody(VizioCodes.Profile profile) {
    mainBody.removeAllViews();
    firstControlCard = null;
    View secondTopCard = null;

    if (!profile.presets.isEmpty()) {
      addHeaderLabel(mainBody, "One-Click Fidelity Presets");
      List<VizioCodes.Preset> presets = profile.presets;
      for (int i = 0; i < presets.size(); i += 2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        VizioCodes.Preset left = presets.get(i);
        View leftCard = makePresetCard(left);
        row.addView(leftCard, cellLp(true));
        if (firstControlCard == null) firstControlCard = leftCard;
        if (i + 1 < presets.size()) {
          VizioCodes.Preset right = presets.get(i + 1);
          View rightCard = makePresetCard(right);
          row.addView(rightCard, cellLp(false));
          if (i == 0) secondTopCard = rightCard;
        } else {
          row.addView(new View(this), cellLp(false));
        }
        mainBody.addView(row, lpMatchWrap(0, 0, 0, dp(8)));
      }
    }

    for (VizioCodes.Section sec : profile.sections) {
      addHeaderLabel(mainBody, sec.title);
      List<VizioCodes.Code> codes = sec.codes;
      for (int i = 0; i < codes.size(); i += 2) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        VizioCodes.Code left = codes.get(i);
        View leftCard = makeCodeCard(sec.title, left);
        row.addView(leftCard, cellLp(true));
        if (firstControlCard == null) firstControlCard = leftCard;
        if (i + 1 < codes.size()) {
          VizioCodes.Code right = codes.get(i + 1);
          View rightCard = makeCodeCard(sec.title, right);
          row.addView(rightCard, cellLp(false));
          if (secondTopCard == null && firstControlCard == leftCard) secondTopCard = rightCard;
        } else {
          row.addView(new View(this), cellLp(false));
        }
        mainBody.addView(row, lpMatchWrap(0, 0, 0, dp(6)));
      }
    }

    if (firstControlCard != null) {
      firstControlCard.setNextFocusUpId(deviceBtn.getId());
      deviceBtn.setNextFocusDownId(firstControlCard.getId());
      guideBtn.setNextFocusDownId(
          secondTopCard != null ? secondTopCard.getId() : firstControlCard.getId());
      modeBtn.setNextFocusDownId(
          secondTopCard != null ? secondTopCard.getId() : firstControlCard.getId());
    }
    if (secondTopCard != null) {
      secondTopCard.setNextFocusUpId(modeBtn.getId());
    }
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
    title.setText("All Vizio IR Emissions");
    title.setTextColor(TEXT_PRIMARY);
    title.setTextSize(22f);
    title.setTypeface(Typeface.DEFAULT_BOLD);
    left.addView(title);

    guideSubtitleView = new TextView(this);
    guideSubtitleView.setTextColor(TEXT_SECONDARY);
    guideSubtitleView.setTextSize(13f);
    left.addView(guideSubtitleView);
    topBar.addView(left, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

    closeGuideBtn = makeHeaderButton("Back to Controls");
    closeGuideBtn.setOnFocusChangeListener((v, focused) -> applyCardStyle(v, focused, false));
    closeGuideBtn.setOnClickListener(v -> closeGuide());
    topBar.addView(closeGuideBtn);
    overlay.addView(topBar, lpMatchWrap(0, 0, 0, dp(12)));

    guideScroll = new ScrollView(this);
    guideScroll.setFillViewport(true);
    guideScroll.setVerticalScrollBarEnabled(true);
    guideBody = new LinearLayout(this);
    guideBody.setOrientation(LinearLayout.VERTICAL);
    guideBody.setPadding(dp(4), dp(4), dp(4), dp(24));
    guideScroll.addView(guideBody);
    overlay.addView(guideScroll,
        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
    return overlay;
  }

  private void populateGuideBody(VizioCodes.Profile profile) {
    guideBody.removeAllViews();
    guideSubtitleView.setText(
        profile.name + " · " + profile.testedStatus + " (Read-only — press Back to return)");

    if (!profile.presets.isEmpty()) {
      addHeaderLabel(guideBody, "One-Click Fidelity Presets");
      for (VizioCodes.Preset preset : profile.presets) {
        guideBody.addView(
            makeGuideRow(preset.title, preset.hexSummary, preset.explanation, true),
            lpMatchWrap(0, 0, 0, dp(6)));
      }
    }

    for (VizioCodes.Section sec : profile.sections) {
      addHeaderLabel(guideBody, sec.title);
      for (VizioCodes.Code code : sec.codes) {
        guideBody.addView(
            makeGuideRow(code.label, "NEC " + code.hex() + " (" + code.id + ")", code.explanation, false),
            lpMatchWrap(0, 0, 0, dp(6)));
      }
    }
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
    guideScroll.scrollTo(0, 0);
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

  private View makePresetCard(VizioCodes.Preset preset) {
    return makeCard(
        preset.title,
        preset.detail,
        preset.badge,
        "One-Click Preset · " + preset.hexSummary,
        preset.explanation,
        true,
        () -> runPreset(preset));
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

  private void addHeaderLabel(LinearLayout body, String text) {
    TextView tv = new TextView(this);
    tv.setText(text);
    tv.setTextColor(TEXT_ACCENT);
    tv.setTextSize(14f);
    tv.setTypeface(Typeface.DEFAULT_BOLD);
    body.addView(tv, lpMatchWrap(dp(4), dp(10), 0, dp(6)));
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

  private void updateRemoteLabel() {
    remoteView.setText("Remote: " + (remoteMac != null ? remoteMac : "not found")
        + "  ·  Menu key toggles mode  ·  Device button changes equipment");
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
        "Flashed " + code.label + " (" + code.hex() + ") onto Power! Aim at device and press Power.");
  }

  private void runPreset(VizioCodes.Preset preset) {
    if (!ensureReady()) return;
    if (preset.steps.isEmpty()) return;

    if (flashPowerMode) {
      if (!preset.supportsFlash4Button || preset.steps.size() > 4) {
        setStatus(
            preset.title + " blasts " + preset.steps.size()
                + " commands sequentially; switch to Instant Blast mode or flash individually.",
            true);
        return;
      }
      String[] slots = {"Power", "Mute", "VolumeUp", "VolumeDown"};
      Map<String, VizioCodes.Code> map = new LinkedHashMap<>();
      StringBuilder hint = new StringBuilder("Flashed ").append(preset.steps.size())
          .append("-button ").append(preset.title).append("! Press:");
      for (int i = 0; i < preset.steps.size(); i++) {
        VizioCodes.Code c = preset.steps.get(i);
        map.put(slots[i], c);
        hint.append(i > 0 ? ", " : " ").append(slots[i]).append("=").append(c.label);
      }
      flashTable(map, hint.toString());
      return;
    }

    if (preset.delayAfterFirstMs > 0L && preset.steps.size() > 1) {
      VizioCodes.Code first = preset.steps.get(0);
      busy = true;
      setStatus(
          "Step 1/" + preset.steps.size() + ": " + first.label + " (" + first.hex()
              + ") — waiting " + (preset.delayAfterFirstMs / 1000L) + "s...",
          false);
      KeyMapSender.Result res = KeyMapSender.send(
          this, remoteMac, "instant_blast", NecIr.instantFireJson(first.addr, first.cmd));
      if (!res.ok) {
        busy = false;
        setStatus(res.message, true);
        return;
      }
      runBlastSequence(
          preset.steps.subList(1, preset.steps.size()),
          preset.delayAfterFirstMs,
          preset.doneMessage,
          1,
          preset.steps.size());
      return;
    }

    runBlastSequence(preset.steps, 0L, preset.doneMessage, 0, preset.steps.size());
  }

  private void runBlastSequence(
      List<VizioCodes.Code> codes, long initialDelayMs, String doneMsg, int offset, int total) {
    busy = true;
    for (int idx = 0; idx < codes.size(); idx++) {
      final int step = idx;
      final VizioCodes.Code code = codes.get(idx);
      handler.postDelayed(() -> {
        setStatus(
            "Blasting " + (offset + step + 1) + "/" + total + ": " + code.label
                + " (" + code.hex() + ")...",
            false);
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
      updateRemoteLabel();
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

  private static int countCodes(VizioCodes.Profile profile) {
    int total = 0;
    for (VizioCodes.Section sec : profile.sections) {
      total += sec.codes.size();
    }
    return total;
  }

  private void applyCardStyle(View v, boolean focused, boolean highlight) {
    GradientDrawable d = new GradientDrawable();
    d.setCornerRadius(dp(8));
    d.setColor(focused ? CARD_FOCUS_BG : (highlight ? PRESET_BG : CARD_BG));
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
