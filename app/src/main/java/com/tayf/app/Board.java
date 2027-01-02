package com.tayf.app;
import android.graphics.*;
import android.graphics.drawable.InsetDrawable;
import android.media.AudioManager;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
class Board extends ViewGroup {
  static final String DEFAULT = "wifi:2:1,data:2:1,music:2:2,sun:1:2,vol:1:2," + Keys.ALL.replace(",", ":1:1,") + ":1:1";
  final Plus s; final List<Tile> tiles = new ArrayList<>(); boolean editing; int cell;
  Board(Plus s) {
    super(s); this.s = s; setClipChildren(false); setLayoutDirection(LAYOUT_DIRECTION_LTR);
    for (String item : s.getSharedPreferences("tayf", 0).getString("layout", DEFAULT).split(",")) {
      String[] p = item.split(":");
      if (p.length == 3) put(p[0], Integer.parseInt(p[1]), Integer.parseInt(p[2]));
    }
  }
  void put(String key, int w, int h) { Tile t = new Tile(key, w, h); tiles.add(t); addView(t); }
  boolean has(String key) { for (Tile t : tiles) if (t.key.equals(key)) return true; return false; }
  void save() {
    StringBuilder out = new StringBuilder();
    for (Tile t : tiles) out.append(t.key).append(':').append(t.w).append(':').append(t.h).append(',');
    s.getSharedPreferences("tayf", 0).edit().putString("layout", out.toString()).apply();
  }
  void edit(boolean on) {
    editing = on;
    for (Tile t : tiles) { t.invalidate(); t.animate().scaleX(on ? .93f : 1).scaleY(on ? .93f : 1).setStartDelay(0).setDuration(200); }
    if (!on) save();
  }
  @Override protected void onMeasure(int wide, int tall) {
    int width = MeasureSpec.getSize(wide), bottom = 0; cell = width / 4;
    Set<Integer> used = new HashSet<>();
    for (Tile t : tiles) {
      for (int pos = 0; ; pos++) {
        int x = pos % 4, y = pos / 4; boolean free = x + t.w <= 4;
        for (int i = 0; free && i < t.w * t.h; i++) free = !used.contains((y + i / t.w) * 4 + x + i % t.w);
        if (!free) continue;
        for (int i = 0; i < t.w * t.h; i++) used.add((y + i / t.w) * 4 + x + i % t.w);
        t.x = x; t.y = y; bottom = Math.max(bottom, y + t.h); break;
      }
      t.measure(MeasureSpec.makeMeasureSpec(t.w * cell, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(t.h * cell, MeasureSpec.EXACTLY));
    }
    setMeasuredDimension(width, bottom * cell);
  }
  @Override protected void onLayout(boolean changed, int l, int top, int right, int bottom) {
    for (Tile t : tiles) {
      int nx = t.x * cell, ny = t.y * cell; float dx = t.getLeft() - nx, dy = t.getTop() - ny;
      boolean had = t.getWidth() > 0;
      t.layout(nx, ny, nx + t.w * cell, ny + t.h * cell);
      if (had && (dx != 0 || dy != 0)) {
        t.setTranslationX(dx + t.getTranslationX()); t.setTranslationY(dy + t.getTranslationY());
        t.animate().translationX(0).translationY(0).setStartDelay(0).setDuration(300);
      }
    }
  }
  boolean flip(String key) {
    if (key.equals("wifi")) {
      android.net.wifi.WifiManager m = (android.net.wifi.WifiManager) s.getApplicationContext().getSystemService("wifi");
      boolean on = !m.isWifiEnabled();
      if (m.setWifiEnabled(on) || Sh.run("svc wifi " + (on ? "enable" : "disable"))) return on;
      s.go(Settings.ACTION_WIFI_SETTINGS); return !on;
    }
    boolean on = !s.global("mobile_data");
    if (Sh.run("svc data " + (on ? "enable" : "disable"))) return on;
    s.go(Settings.ACTION_DATA_ROAMING_SETTINGS); return !on;
  }
  View content(Tile t) {
    LinearLayout r = new LinearLayout(s); r.setLayoutDirection(LAYOUT_DIRECTION_LTR);
    AudioManager a = (AudioManager) s.getSystemService("audio");
    if (t.key.equals("wifi") || t.key.equals("data")) {
      boolean wifi = t.key.equals("wifi");
      boolean on = wifi ? ((android.net.wifi.WifiManager) s.getApplicationContext().getSystemService("wifi")).isWifiEnabled() : s.global("mobile_data");
      if (t.w == 1) s.button(r, t.key, on, () -> flip(t.key));
      else s.pill(r, wifi ? "Wi-Fi" : ((android.telephony.TelephonyManager) s.getSystemService("phone")).getNetworkOperatorName(), on, () -> flip(t.key));
      if (wifi) r.getChildAt(0).setOnLongClickListener(v -> { s.wifiList(); return true; });
    } else if (t.key.equals("sun")) {
      s.slider(r, "☀", Settings.System.getInt(s.getContentResolver(), "screen_brightness", 128) / 255f,
        v -> Settings.System.putInt(s.getContentResolver(), "screen_brightness", Math.max(1, v * 255 / 100)));
    } else if (t.key.equals("vol")) {
      int max = a.getStreamMaxVolume(3);
      s.slider(r, "🔊", a.getStreamVolume(3) / (float) max, v -> a.setStreamVolume(3, v * max / 100, 0));
    } else if (t.key.equals("music")) {
      r.setOrientation(LinearLayout.VERTICAL); r.setBackground(new InsetDrawable(s.glass(0x33FFFFFF), s.dp(7)));
      r.setPadding(s.dp(7), s.dp(7), s.dp(7), s.dp(7));
      if (t.h > 1) {
        TextView label = new TextView(s); label.setText(a.isMusicActive() ? "Playing" : "No playback"); label.setTextColor(-1); label.setGravity(17);
        r.addView(label, new LinearLayout.LayoutParams(-1, 0, 1));
      }
      LinearLayout keys = new LinearLayout(s); r.addView(keys, new LinearLayout.LayoutParams(-1, 0, 1));
      if (t.w > 1) s.button(keys, "prev", false, () -> { s.media(88); return false; });
      s.button(keys, "play", false, () -> { s.media(85); return false; });
      if (t.w > 1) s.button(keys, "next", false, () -> { s.media(87); return false; });
      for (int i = 0; i < keys.getChildCount(); i++) { keys.getChildAt(i).setTag("plain"); keys.getChildAt(i).setBackground(null); }
      r.setOnLongClickListener(v -> { s.player(); return true; });
    } else s.add(r, t.key, a);
    return r;
  }
  class Tile extends FrameLayout {
    final String key; int w, h, x, y, mode; float downX, downY;
    Tile(String key, int w, int h) { super(s); this.key = key; this.w = w; this.h = h; setWillNotDraw(false); fill(); }
    void fill() { removeAllViews(); addView(content(this), -1, -1); }
    @Override public boolean onInterceptTouchEvent(MotionEvent e) { return editing; }
    @Override public boolean onTouchEvent(MotionEvent e) {
      if (!editing) return false;
      int act = e.getActionMasked(), corner = s.dp(40);
      if (act == 0) {
        downX = e.getRawX(); downY = e.getRawY();
        mode = e.getX() < corner && e.getY() < corner ? 1 : e.getX() > getWidth() - corner && e.getY() > getHeight() - corner ? 2 : 3;
        getParent().requestDisallowInterceptTouchEvent(true);
      } else if (act == 2 && mode == 2) {
        int nw = Math.max(1, Math.min(4, Math.round(e.getX() / cell))), nh = Math.max(1, Math.min(2, Math.round(e.getY() / cell)));
        if (nw != w || nh != h) { w = nw; h = nh; fill(); Board.this.requestLayout(); }
      } else if (act == 2 && mode == 3) {
        setTranslationZ(10); setTranslationX(e.getRawX() - downX); setTranslationY(e.getRawY() - downY);
      } else if (act == 1 || act == 3) {
        if (act == 1 && mode == 1) { tiles.remove(this); Board.this.removeView(this); }
        else if (act == 1 && mode == 3) {
          float cx = getLeft() + getTranslationX() + e.getX(), cy = getTop() + getTranslationY() + e.getY();
          for (Tile other : tiles) if (other != this && cx > other.getLeft() && cx < other.getRight() && cy > other.getTop() && cy < other.getBottom()) {
            int to = tiles.indexOf(other); tiles.remove(this); tiles.add(to, this); break;
          }
          Board.this.requestLayout();
          post(() -> animate().translationX(0).translationY(0).setStartDelay(0).setDuration(300));
          setTranslationZ(0);
        }
        save();
      }
      return true;
    }
    @Override protected void dispatchDraw(Canvas c) {
      super.dispatchDraw(c);
      if (!editing) return;
      Paint p = new Paint(1); int d = s.dp(13);
      p.setColor(0xCC6A6A70); c.drawCircle(d, d, d, p);
      p.setColor(-1); p.setStrokeCap(Paint.Cap.ROUND); p.setStrokeWidth(s.dp(3)); c.drawLine(d / 2f, d, d * 1.5f, d, p);
      p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(s.dp(5));
      c.drawArc(getWidth() - s.dp(44), getHeight() - s.dp(44), getWidth() - s.dp(5), getHeight() - s.dp(5), 10, 70, false, p);
    }
  }
}
