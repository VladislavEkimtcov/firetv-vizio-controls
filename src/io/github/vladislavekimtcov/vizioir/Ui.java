package io.github.vladislavekimtcov.vizioir;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.lang.reflect.Method;

/** Palette, type, layout helpers and the app's few custom-drawn pieces. */
final class Ui {
  private Ui() {}

  static final int TEXT = 0xFFF5F7FB;
  static final int TEXT_2 = 0xD1DCE3EE;
  static final int TEXT_3 = 0x9EB4BFCF;
  static final int ACCENT = 0xFFFFA04C;
  static final int ACCENT_2 = 0xFFFF6A5C;
  static final int GOOD = 0xFF5EE39A;
  static final int BAD = 0xFFFF7A7A;
  static final int SURFACE = 0x10FFFFFF;
  static final int SURFACE_2 = 0x1AFFFFFF;
  static final int SURFACE_FOCUS = 0x30FFFFFF;
  static final int STROKE = 0x1CFFFFFF;
  static final int CLEAR = 0x00FFFFFF;
  static final int PANEL = 0xFA121825;
  static final int SCRIM = 0xB0040609;

  static final Typeface LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
  static final Typeface REGULAR = Typeface.create("sans-serif", Typeface.NORMAL);
  static final Typeface MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);
  static final Typeface MONO = Typeface.create("monospace", Typeface.NORMAL);

  static final DecelerateInterpolator EASE = new DecelerateInterpolator(2f);

  static final int MATCH = ViewGroup.LayoutParams.MATCH_PARENT;
  static final int WRAP = ViewGroup.LayoutParams.WRAP_CONTENT;

  private static float density = 2f;
  private static Method setDefaultFocusHighlight;

  static void init(Context c) {
    density = c.getResources().getDisplayMetrics().density;
    if (Build.VERSION.SDK_INT >= 26 && setDefaultFocusHighlight == null) {
      try {
        setDefaultFocusHighlight = View.class.getMethod("setDefaultFocusHighlightEnabled", boolean.class);
      } catch (ReflectiveOperationException ignored) {
        setDefaultFocusHighlight = null;
      }
    }
  }

  static int dp(float v) {
    return Math.round(v * density);
  }

  static float px(float v) {
    return v * density;
  }

  // --- views -------------------------------------------------------------------------------------

  static TextView text(Context c, CharSequence s, float sp, int color, Typeface tf) {
    TextView t = new TextView(c);
    t.setText(s);
    t.setTextSize(sp);
    t.setTextColor(color);
    t.setTypeface(tf);
    t.setIncludeFontPadding(false);
    return t;
  }

  static TextView oneLine(TextView t) {
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    return t;
  }

  static TextView lines(TextView t, int n) {
    t.setMaxLines(n);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setLineSpacing(px(3), 1f);
    return t;
  }

  /** Small spaced capitals above a group. */
  static TextView eyebrow(Context c, String s) {
    TextView t = text(c, s.toUpperCase(java.util.Locale.US), 11, TEXT_3, MEDIUM);
    t.setLetterSpacing(0.16f);
    return t;
  }

  static ImageView icon(Context c, int res, int color) {
    ImageView v = new ImageView(c);
    v.setImageResource(res);
    v.setColorFilter(color, PorterDuff.Mode.SRC_IN);
    v.setScaleType(ImageView.ScaleType.FIT_CENTER);
    return v;
  }

  static LinearLayout row(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.HORIZONTAL);
    l.setGravity(android.view.Gravity.CENTER_VERTICAL);
    return l;
  }

  static LinearLayout col(Context c) {
    LinearLayout l = new LinearLayout(c);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  static LinearLayout.LayoutParams lp(int w, int h) {
    return new LinearLayout.LayoutParams(w, h);
  }

  static LinearLayout.LayoutParams lp(int w, int h, float weight) {
    return new LinearLayout.LayoutParams(w, h, weight);
  }

  static LinearLayout.LayoutParams margins(LinearLayout.LayoutParams p, int l, int t, int r, int b) {
    p.setMargins(l, t, r, b);
    return p;
  }

  static GradientDrawable round(int color, float radiusDp) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(px(radiusDp));
    return d;
  }

  static GradientDrawable gradient(int from, int to, float radiusDp) {
    GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[] {from, to});
    d.setCornerRadius(px(radiusDp));
    return d;
  }

  static GradientDrawable ring(int color, float strokeDp) {
    GradientDrawable d = new GradientDrawable();
    d.setShape(GradientDrawable.OVAL);
    d.setColor(CLEAR);
    d.setStroke(Math.max(1, dp(strokeDp)), color);
    return d;
  }

  static GradientDrawable dot(int color, float sizeDp) {
    GradientDrawable d = new GradientDrawable();
    d.setShape(GradientDrawable.OVAL);
    d.setColor(color);
    d.setSize(dp(sizeDp), dp(sizeDp));
    return d;
  }

  static int lerp(int a, int b, float t) {
    int aa = a >>> 24, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
    int ba = b >>> 24, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
    return (Math.round(aa + (ba - aa) * t) << 24) | (Math.round(ar + (br - ar) * t) << 16)
        | (Math.round(ag + (bg - ag) * t) << 8) | Math.round(ab + (bb - ab) * t);
  }

  static int alpha(int color, float a) {
    int base = color >>> 24;
    int na = Math.max(0, Math.min(255, Math.round(base * a)));
    return (na << 24) | (color & 0x00FFFFFF);
  }

  /** Android 8+ lays a grey box over focused views whose background has no focused state. */
  static void noDefaultHighlight(View v) {
    if (setDefaultFocusHighlight == null) return;
    try {
      setDefaultFocusHighlight.invoke(v, false);
    } catch (ReflectiveOperationException | RuntimeException ignored) {
      // Not fatal: the grey box only stacks on top of our own focus ring.
    }
  }

  interface Hook {
    void on(boolean focused);
  }

  /** Makes v a D-pad target drawn by s: animated focus ring, glow and scale. */
  static void bindFocus(View v, Surface s, float scale, Hook hook) {
    v.setFocusable(true);
    v.setBackground(s);
    noDefaultHighlight(v);
    v.setOnFocusChangeListener((view, focused) -> {
      s.setFocused(focused);
      view.animate().scaleX(focused ? scale : 1f).scaleY(focused ? scale : 1f)
          .setDuration(focused ? 170 : 210).setInterpolator(EASE).start();
      if (hook != null) hook.on(focused);
    });
  }

  // --- drawables ---------------------------------------------------------------------------------

  /**
   * Rounded glass card. Focus fades in a brighter fill, an accent ring and a soft glow drawn in
   * the inset margin; pulse() flashes it when a code goes out.
   */
  static final class Surface extends Drawable {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF tmp = new RectF();
    private final float radius;
    private final float inset;
    private int fill = SURFACE;
    private int fillFocus = SURFACE_FOCUS;
    private int fillSelected = SURFACE_2;
    private int stroke = STROKE;
    private int strokeSelected = STROKE;
    private int accent = ACCENT;
    private boolean selected;
    private boolean selectedBar;
    private float focus;
    private float pulse;
    private int pulseColor = ACCENT;
    private ValueAnimator focusAnim;
    private ValueAnimator pulseAnim;

    Surface(float radiusDp, float insetDp) {
      radius = px(radiusDp);
      inset = px(insetDp);
    }

    Surface colors(int idle, int focused) {
      fill = idle;
      fillFocus = focused;
      return this;
    }

    Surface stroke(int color) {
      stroke = color;
      strokeSelected = color;
      return this;
    }

    Surface accent(int color) {
      accent = color;
      return this;
    }

    Surface selectedStyle(int fillColor, int strokeColor, boolean bar) {
      fillSelected = fillColor;
      strokeSelected = strokeColor;
      selectedBar = bar;
      return this;
    }

    void setSelected(boolean s) {
      if (selected != s) {
        selected = s;
        invalidateSelf();
      }
    }

    boolean selected() {
      return selected;
    }

    void setFocused(boolean focused) {
      if (focusAnim != null) focusAnim.cancel();
      focusAnim = ValueAnimator.ofFloat(focus, focused ? 1f : 0f);
      focusAnim.setDuration(focused ? 170 : 230);
      focusAnim.setInterpolator(EASE);
      focusAnim.addUpdateListener(a -> {
        focus = (float) a.getAnimatedValue();
        invalidateSelf();
      });
      focusAnim.start();
    }

    void pulse(int color) {
      pulseColor = color;
      if (pulseAnim != null) pulseAnim.cancel();
      pulseAnim = ValueAnimator.ofFloat(1f, 0f);
      pulseAnim.setDuration(700);
      pulseAnim.setInterpolator(EASE);
      pulseAnim.addUpdateListener(a -> {
        pulse = (float) a.getAnimatedValue();
        invalidateSelf();
      });
      pulseAnim.start();
    }

    @Override
    public void draw(Canvas c) {
      Rect b = getBounds();
      rect.set(b.left + inset, b.top + inset, b.right - inset, b.bottom - inset);
      float r = Math.min(radius, rect.height() / 2f);
      if (focus > 0.01f) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(px(1.6f));
        for (int i = 3; i >= 1; i--) {
          float g = px(1.15f * i);
          paint.setColor(alpha(accent, focus * 0.34f / i));
          tmp.set(rect.left - g, rect.top - g, rect.right + g, rect.bottom + g);
          c.drawRoundRect(tmp, r + g, r + g, paint);
        }
      }
      paint.setStyle(Paint.Style.FILL);
      paint.setColor(lerp(selected ? fillSelected : fill, fillFocus, focus));
      c.drawRoundRect(rect, r, r, paint);
      if (pulse > 0.01f) {
        paint.setColor(alpha(pulseColor, pulse * 0.45f));
        c.drawRoundRect(rect, r, r, paint);
      }
      float sw = px(1f + focus);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(sw);
      paint.setColor(lerp(selected ? strokeSelected : stroke, accent, focus));
      tmp.set(rect);
      tmp.inset(sw / 2f, sw / 2f);
      c.drawRoundRect(tmp, r - sw / 2f, r - sw / 2f, paint);
      if (selected && selectedBar) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(accent);
        float h = rect.height() * 0.42f;
        tmp.set(rect.left + px(5), rect.centerY() - h / 2f, rect.left + px(8), rect.centerY() + h / 2f);
        c.drawRoundRect(tmp, px(2), px(2), paint);
      }
    }

    @Override
    public void setAlpha(int a) {
      paint.setAlpha(a);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      paint.setColorFilter(cf);
    }

    @Override
    public int getOpacity() {
      return PixelFormat.TRANSLUCENT;
    }
  }

  /** The app background: deep blue-black with a warm glow top-left and a cool one bottom-right. */
  static final class Backdrop extends Drawable {
    private final Paint base = new Paint();
    private final Paint warm = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cool = new Paint(Paint.ANTI_ALIAS_FLAG);

    Backdrop() {
      base.setDither(true);
      warm.setDither(true);
      cool.setDither(true);
    }

    @Override
    protected void onBoundsChange(Rect b) {
      base.setShader(new LinearGradient(0, b.top, 0, b.bottom, 0xFF101727, 0xFF06080D, Shader.TileMode.CLAMP));
      warm.setShader(new RadialGradient(b.left + b.width() * 0.10f, b.top - b.height() * 0.05f,
          Math.max(1f, b.width() * 0.62f), 0x2EFF9F4A, 0x00FF9F4A, Shader.TileMode.CLAMP));
      cool.setShader(new RadialGradient(b.left + b.width() * 0.98f, b.bottom + b.height() * 0.10f,
          Math.max(1f, b.width() * 0.55f), 0x223B82F6, 0x003B82F6, Shader.TileMode.CLAMP));
    }

    @Override
    public void draw(Canvas c) {
      Rect b = getBounds();
      c.drawRect(b, base);
      c.drawRect(b, warm);
      c.drawRect(b, cool);
    }

    @Override
    public void setAlpha(int a) {
      base.setAlpha(a);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
      base.setColorFilter(cf);
    }

    @Override
    public int getOpacity() {
      return PixelFormat.OPAQUE;
    }
  }

  // --- custom views ------------------------------------------------------------------------------

  /** An emitter and three arcs. play() sends a wave through them, like the remote's IR LED. */
  static final class IrWaves extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private int color = TEXT_3;
    private float t = -1f;
    private ValueAnimator anim;

    IrWaves(Context c) {
      super(c);
      p.setStrokeCap(Paint.Cap.ROUND);
    }

    void setColor(int c) {
      if (anim != null) anim.cancel();
      t = -1f;
      color = c;
      invalidate();
    }

    void play(int c) {
      color = c;
      if (anim != null) anim.cancel();
      anim = ValueAnimator.ofFloat(0f, 1f);
      anim.setDuration(950);
      anim.addUpdateListener(a -> {
        t = (float) a.getAnimatedValue();
        invalidate();
      });
      anim.addListener(new AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd(Animator a) {
          t = -1f;
          invalidate();
        }
      });
      anim.start();
    }

    @Override
    protected void onDraw(Canvas c) {
      float w = getWidth();
      float h = getHeight();
      float unit = Math.min(w, h);
      float cx = w * 0.22f;
      float cy = h / 2f;
      p.setStyle(Paint.Style.FILL);
      p.setColor(color);
      c.drawCircle(cx, cy, unit * 0.09f, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(unit * 0.07f);
      for (int i = 0; i < 3; i++) {
        float r = unit * (0.22f + 0.17f * i);
        float a;
        if (t < 0f) {
          a = 0.4f;
        } else {
          float f = t * 1.6f - i * 0.28f;
          a = 0.22f + 0.78f * Math.max(0f, 1f - Math.abs(f - 0.5f) * 2.4f);
        }
        p.setColor(alpha(color, a));
        oval.set(cx - r, cy - r, cx + r, cy + r);
        c.drawArc(oval, -42f, 84f, false, p);
      }
    }
  }

  /** The pass-through D-pad: lights the direction or the center as each key is forwarded. */
  static final class Dpad extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final Path tri = new Path();
    private Catalog.Key lit;
    private int litColor = ACCENT;
    private float glow;
    private ValueAnimator anim;

    Dpad(Context c) {
      super(c);
      p.setTextAlign(Paint.Align.CENTER);
      p.setTypeface(MEDIUM);
    }

    void flash(Catalog.Key key, int color) {
      lit = key;
      litColor = color;
      if (anim != null) anim.cancel();
      anim = ValueAnimator.ofFloat(1f, 0f);
      anim.setDuration(520);
      anim.setInterpolator(EASE);
      anim.addUpdateListener(a -> {
        glow = (float) a.getAnimatedValue();
        invalidate();
      });
      anim.start();
    }

    private static float angle(Catalog.Key k) {
      switch (k) {
        case RIGHT:
          return 0f;
        case DOWN:
          return 90f;
        case LEFT:
          return 180f;
        default:
          return 270f;
      }
    }

    @Override
    protected void onDraw(Canvas c) {
      float cx = getWidth() / 2f;
      float cy = getHeight() / 2f;
      float r = Math.min(getWidth(), getHeight()) * 0.48f;
      p.setStyle(Paint.Style.FILL);
      p.setColor(SURFACE_2);
      c.drawCircle(cx, cy, r, p);
      p.setStyle(Paint.Style.STROKE);
      p.setStrokeWidth(px(1.2f));
      p.setColor(STROKE);
      c.drawCircle(cx, cy, r, p);

      boolean direction = lit == Catalog.Key.UP || lit == Catalog.Key.DOWN
          || lit == Catalog.Key.LEFT || lit == Catalog.Key.RIGHT;
      if (direction && glow > 0.01f) {
        p.setStrokeWidth(r * 0.56f);
        p.setColor(alpha(litColor, 0.9f * glow));
        float rm = r * 0.70f;
        oval.set(cx - rm, cy - rm, cx + rm, cy + rm);
        c.drawArc(oval, angle(lit) - 44f, 88f, false, p);
      }

      p.setStyle(Paint.Style.FILL);
      boolean okLit = lit == Catalog.Key.OK && glow > 0.01f;
      p.setColor(okLit ? lerp(SURFACE_FOCUS, litColor, glow) : SURFACE_FOCUS);
      c.drawCircle(cx, cy, r * 0.38f, p);

      p.setColor(TEXT_2);
      Catalog.Key[] dirs = {Catalog.Key.UP, Catalog.Key.RIGHT, Catalog.Key.DOWN, Catalog.Key.LEFT};
      for (Catalog.Key k : dirs) {
        double a = Math.toRadians(angle(k));
        double n = a + Math.PI / 2;
        float tipR = r * 0.86f;
        float baseR = r * 0.68f;
        float half = r * 0.10f;
        tri.reset();
        tri.moveTo(cx + (float) Math.cos(a) * tipR, cy + (float) Math.sin(a) * tipR);
        tri.lineTo(cx + (float) (Math.cos(a) * baseR + Math.cos(n) * half),
            cy + (float) (Math.sin(a) * baseR + Math.sin(n) * half));
        tri.lineTo(cx + (float) (Math.cos(a) * baseR - Math.cos(n) * half),
            cy + (float) (Math.sin(a) * baseR - Math.sin(n) * half));
        tri.close();
        c.drawPath(tri, p);
      }
      p.setColor(TEXT);
      p.setTextSize(r * 0.20f);
      c.drawText("OK", cx, cy + r * 0.07f, p);
    }
  }

  /** An input LED: a coloured dot with a halo. */
  static final class Led extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;

    Led(Context c, int color) {
      super(c);
      this.color = color;
    }

    @Override
    protected void onDraw(Canvas c) {
      float cx = getWidth() / 2f;
      float cy = getHeight() / 2f;
      float r = Math.min(getWidth(), getHeight()) / 2f;
      p.setColor(alpha(color, 0.22f));
      c.drawCircle(cx, cy, r, p);
      p.setColor(alpha(color, 0.45f));
      c.drawCircle(cx, cy, r * 0.62f, p);
      p.setColor(color);
      c.drawCircle(cx, cy, r * 0.36f, p);
    }
  }

  /** Lays children left to right, wrapping to new lines. */
  static final class Flow extends ViewGroup {
    private final int hGap;
    private final int vGap;

    Flow(Context c, int hGap, int vGap) {
      super(c);
      this.hGap = hGap;
      this.vGap = vGap;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
      int max = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
          ? Integer.MAX_VALUE
          : MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
      int x = 0;
      int y = 0;
      int line = 0;
      int used = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View ch = getChildAt(i);
        if (ch.getVisibility() == GONE) continue;
        ch.measure(MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
        int w = ch.getMeasuredWidth();
        if (x > 0 && x + w > max) {
          y += line + vGap;
          x = 0;
          line = 0;
        }
        x += w + hGap;
        line = Math.max(line, ch.getMeasuredHeight());
        used = Math.max(used, x - hGap);
      }
      int h = y + line + getPaddingTop() + getPaddingBottom();
      int w = MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY
          ? MeasureSpec.getSize(widthSpec)
          : used + getPaddingLeft() + getPaddingRight();
      setMeasuredDimension(w, resolveSize(h, heightSpec));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
      int max = r - l - getPaddingLeft() - getPaddingRight();
      int x = 0;
      int y = 0;
      int line = 0;
      for (int i = 0; i < getChildCount(); i++) {
        View ch = getChildAt(i);
        if (ch.getVisibility() == GONE) continue;
        int w = ch.getMeasuredWidth();
        int h = ch.getMeasuredHeight();
        if (x > 0 && x + w > max) {
          y += line + vGap;
          x = 0;
          line = 0;
        }
        ch.layout(getPaddingLeft() + x, getPaddingTop() + y, getPaddingLeft() + x + w, getPaddingTop() + y + h);
        x += w + hGap;
        line = Math.max(line, h);
      }
    }
  }

  /**
   * ScrollView whose vertical edge fade sits flush on the viewport bounds and composites via an
   * offscreen layer so cards fade cleanly into the Backdrop without darkening or padding insets.
   */
  static final class FadeScrollView extends ScrollView {
    private final Paint fadePaint = new Paint();
    private final int fadePx;
    private int shaderLen;
    private LinearGradient topGrad;
    private LinearGradient botGrad;

    FadeScrollView(Context c, int fadeDp) {
      super(c);
      fadePx = dp(fadeDp);
      setVerticalScrollBarEnabled(false);
      fadePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
      if (getChildCount() > 0) {
        View child = getChildAt(0);
        Rect r = new Rect(rect);
        r.top = Math.max(0, r.top - child.getPaddingTop());
        r.bottom = Math.min(child.getHeight(), r.bottom + child.getPaddingBottom());
        return super.computeScrollDeltaToGetChildRectOnScreen(r);
      }
      return super.computeScrollDeltaToGetChildRectOnScreen(rect);
    }

    @Override
    protected void dispatchDraw(Canvas c) {
      if (getChildCount() == 0 || fadePx <= 0) {
        super.dispatchDraw(c);
        return;
      }
      int h = getHeight();
      int w = getWidth();
      int len = Math.min(fadePx, h / 2);
      if (w <= 0 || len <= 0) {
        super.dispatchDraw(c);
        return;
      }
      View child = getChildAt(0);
      int sx = getScrollX();
      int sy = getScrollY();
      int maxScroll = Math.max(0, child.getHeight() - h);
      float topAlpha = sy <= 0 ? 0f : Math.min(1f, sy / (float) len);
      float botAlpha = sy >= maxScroll ? 0f : Math.min(1f, (maxScroll - sy) / (float) len);
      if (topAlpha <= 0f && botAlpha <= 0f) {
        super.dispatchDraw(c);
        return;
      }
      if (shaderLen != len) {
        shaderLen = len;
        topGrad = new LinearGradient(0, 0, 0, len, 0xFF000000, 0, Shader.TileMode.CLAMP);
        botGrad = new LinearGradient(0, 0, 0, len, 0, 0xFF000000, Shader.TileMode.CLAMP);
      }
      int save = c.saveLayer(sx, sy, sx + w, sy + h, null);
      super.dispatchDraw(c);
      if (topAlpha > 0f) {
        c.save();
        c.translate(sx, sy);
        fadePaint.setShader(topGrad);
        fadePaint.setAlpha(Math.round(255 * topAlpha));
        c.drawRect(0, 0, w, len, fadePaint);
        c.restore();
      }
      if (botAlpha > 0f) {
        c.save();
        c.translate(sx, sy + h - len);
        fadePaint.setShader(botGrad);
        fadePaint.setAlpha(Math.round(255 * botAlpha));
        c.drawRect(0, 0, w, len, fadePaint);
        c.restore();
      }
      c.restoreToCount(save);
    }
  }
}
