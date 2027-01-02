package com.tayf.app;
import android.accessibilityservice.AccessibilityService;
import android.app.Notification;
import android.bluetooth.BluetoothAdapter;
import android.content.Intent;
import android.graphics.*;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.wifi.WifiManager;
import android.provider.Settings;
import android.service.notification.StatusBarNotification;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.animation.OvershootInterpolator;
import android.widget.*;
import java.util.function.IntConsumer;
public class Panel extends AccessibilityService {
  WindowManager wm; View strip, panel; LinearLayout rows; boolean torch;
  public void onAccessibilityEvent(AccessibilityEvent e) {}
  public void onInterrupt() {}
  int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  WindowManager.LayoutParams lp(int h) {
    WindowManager.LayoutParams p = new WindowManager.LayoutParams(-1, h,
      WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
    p.gravity = Gravity.TOP; return p;
  }
  protected void onServiceConnected() {
    wm = (WindowManager) getSystemService(WINDOW_SERVICE);
    strip = new View(this);
    float[] d = new float[2]; boolean[] drag = {false};
    strip.setOnTouchListener((v, e) -> {
      int act = e.getAction();
      float dy = e.getRawY() - d[1], pull = Math.max(0, Math.min(1, dy / dp(260)));
      if (act == 0) { d[0] = e.getRawX(); d[1] = e.getRawY(); drag[0] = false; grab(); }
      else if (act == 2) {
        if (!drag[0] && panel == null && dy > dp(12)) { drag[0] = true; open(d[0] > getResources().getDisplayMetrics().widthPixels / 2); }
        if (drag[0] && panel != null) follow(pull);
      } else if (drag[0] && panel != null) {
        drag[0] = false;
        if (act == 1 && pull > .3f) settle(); else close();
      }
      return true;
    });
    wm.addView(strip, lp(dp(28)));
    rikka.shizuku.Shizuku.addBinderReceivedListenerSticky(bound);
  }
  final rikka.shizuku.Shizuku.OnBinderReceivedListener bound = this::hideSystem;
  void hideSystem() {
    if (getSharedPreferences("tayf", 0).getBoolean("hide", true)) Sh.run("cmd statusbar send-disable-flag statusbar-expansion");
  }
  void follow(float pull) {
    panel.setAlpha(pull); panel.setTranslationY(-(1 - pull) * dp(320));
  }
  void settle() {
    boolean rich = Sh.ok();
    panel.animate().alpha(1).translationY(0).setDuration(rich ? 420 : 250)
      .setInterpolator(new android.view.animation.DecelerateInterpolator(2));
    for (int i = 0; i < rows.getChildCount(); i++) {
      View v = rows.getChildAt(i);
      v.setScaleX(.7f); v.setScaleY(.7f); v.setTranslationY(-dp(30)); v.setRotationX(rich ? -45 : 0);
      if (v instanceof NoteCard) { v.setTranslationX(dp(320)); v.setAlpha(0); }
      v.animate().alpha(1).translationX(0).scaleX(1).scaleY(1).translationY(0).rotationX(0).setStartDelay(i * (rich ? 55 : 30))
        .setDuration(rich ? 520 : 300).setInterpolator(new OvershootInterpolator(rich ? 2.2f : 1.2f));
    }
  }
  void paint(TextView t, boolean on, boolean animate) {
    int from = on ? 0x33FFFFFF : 0xCC1677FF, to = on ? 0xCC1677FF : 0x33FFFFFF;
    if (!animate) { t.setBackground(glass(to)); return; }
    android.animation.ValueAnimator a = android.animation.ValueAnimator.ofArgb(from, to);
    a.addUpdateListener(x -> t.setBackground(glass((Integer) x.getAnimatedValue())));
    a.setDuration(350); a.start();
    t.setRotationY(-90);
    t.animate().rotationY(0).setStartDelay(0).setDuration(450).setInterpolator(new OvershootInterpolator(2));
  }
  void toggle(LinearLayout r, String text, int size, boolean start, java.util.function.BooleanSupplier flip) {
    TextView[] t = new TextView[1]; boolean[] now = {start};
    t[0] = tile(r, text, size, () -> {
      boolean next = flip.getAsBoolean();
      if (next != now[0]) { now[0] = next; paint(t[0], next, true); }
    });
    paint(t[0], start, false);
  }
  public boolean onUnbind(Intent i) {
    if (panel != null) { wm.removeView(panel); panel = null; }
    wm.removeView(strip);
    rikka.shizuku.Shizuku.removeBinderReceivedListener(bound);
    Sh.run("cmd statusbar send-disable-flag none");
    return false;
  }
  void close() {
    if (panel == null) return;
    View old = panel; panel = null;
    old.animate().alpha(0).translationY(-dp(320)).setDuration(220).withEndAction(() -> { if (old.isAttachedToWindow()) wm.removeView(old); });
  }
  LiquidGlass glass(int color) { return new LiquidGlass(color, dp(30)); }
  LinearLayout row(LinearLayout parent, int h) {
    LinearLayout r = new LinearLayout(this); r.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
    parent.addView(r, -1, h); return r;
  }
  TextView tile(LinearLayout r, String text, int size, Runnable click) {
    TextView t = new TextView(this); t.setText(text); t.setTextSize(size); t.setTextColor(-1);
    t.setGravity(17); t.setBackground(glass(0x33FFFFFF));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.setMargins(dp(7), dp(7), dp(7), dp(7));
    r.addView(t, p);
    t.setOnClickListener(v -> {
      v.animate().scaleX(.8f).scaleY(.8f).rotation(-8).setStartDelay(0).setDuration(90).withEndAction(() ->
        v.animate().scaleX(1).scaleY(1).rotation(0).setDuration(380).setInterpolator(new OvershootInterpolator(4)));
      try { click.run(); } catch (Exception e) { Toast.makeText(this, "محتاج صلاحية", 0).show(); }
    });
    return t;
  }
  void go(String action) { close(); startActivity(new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
  void slider(LinearLayout r, String icon, float start, IntConsumer set) {
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.setMargins(dp(7), dp(7), dp(7), dp(7));
    r.addView(new GlassSlider(this, icon, start, set), p);
  }
  void media(int key) {
    AudioManager a = (AudioManager) getSystemService(AUDIO_SERVICE);
    a.dispatchMediaKeyEvent(new KeyEvent(0, key));
    a.dispatchMediaKeyEvent(new KeyEvent(1, key));
  }
  boolean flag(String key) { return Settings.System.getInt(getContentResolver(), key, 0) == 1; }
  boolean global(String key) { return Settings.Global.getInt(getContentResolver(), key, 0) == 1; }
  void style(ImageView v, boolean on) {
    if ("plain".equals(v.getTag())) return;
    if (on) { android.graphics.drawable.GradientDrawable white = new android.graphics.drawable.GradientDrawable(); white.setColor(0xEEFFFFFF); white.setCornerRadius(dp(100)); v.setBackground(white); }
    else v.setBackground(new LiquidGlass(Frost.dark ? 0x55000000 : 0x33FFFFFF, dp(100)));
    v.setColorFilter(on ? 0xFF1677FF : -1);
  }
  ImageView button(LinearLayout r, String icon, boolean on, java.util.function.BooleanSupplier click) {
    ImageView v = new ImageView(this);
    v.setImageResource(getResources().getIdentifier("ic_" + icon, "drawable", getPackageName()));
    v.setScaleType(ImageView.ScaleType.CENTER); style(v, on);
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 1); p.setMargins(dp(8), dp(8), dp(8), dp(8));
    r.addView(v, p);
    v.setOnClickListener(x -> {
      v.animate().scaleX(.8f).scaleY(.8f).rotation(-10).setStartDelay(0).setDuration(90).withEndAction(() ->
        v.animate().scaleX(1).scaleY(1).rotation(0).setDuration(380).setInterpolator(new OvershootInterpolator(4)));
      try { style(v, click.getAsBoolean()); } catch (Exception e) { Toast.makeText(this, "محتاج صلاحية", 0).show(); }
    });
    return v;
  }
  void pill(LinearLayout r, String name, boolean on, java.util.function.BooleanSupplier flip) {
    TextView[] t = new TextView[1]; boolean[] now = {on};
    t[0] = tile(r, name + "\n" + (on ? "On" : "Off"), 15, () -> {
      boolean next = flip.getAsBoolean();
      if (next == now[0]) return;
      now[0] = next; t[0].setText(name + "\n" + (next ? "On" : "Off")); paint(t[0], next, true);
    });
    paint(t[0], on, false);
    t[0].setCompoundDrawablesWithIntrinsicBounds(name.equals("Wi-Fi") ? R.drawable.ic_wifi : R.drawable.ic_data, 0, 0, 0);
    t[0].setCompoundDrawablePadding(dp(10)); t[0].setPadding(dp(18), 0, dp(8), 0);
    t[0].setGravity(Gravity.CENTER_VERTICAL | Gravity.LEFT);
  }
  void controls(LinearLayout c) {
    WifiManager w = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
    AudioManager a = (AudioManager) getSystemService(AUDIO_SERVICE);
    int size = (getResources().getDisplayMetrics().widthPixels - dp(36)) / 4;
    String carrier = ((android.telephony.TelephonyManager) getSystemService(TELEPHONY_SERVICE)).getNetworkOperatorName();
    int battery = ((android.os.BatteryManager) getSystemService(BATTERY_SERVICE)).getIntProperty(4);
    TextView head = new TextView(this); head.setTextColor(-1); head.setTextSize(15); head.setPadding(dp(8), 0, dp(8), dp(10));
    head.setText(new java.text.SimpleDateFormat("EEEE d MMMM").format(new java.util.Date()) + "\n" + carrier + "   " + battery + "%");
    c.addView(head);
    LinearLayout r = row(c, dp(90));
    pill(r, "Wi-Fi", w.isWifiEnabled(), () -> {
      boolean on = !w.isWifiEnabled();
      if (w.setWifiEnabled(on) || Sh.run("svc wifi " + (on ? "enable" : "disable"))) return on;
      go(Settings.ACTION_WIFI_SETTINGS); return !on;
    });
    pill(r, carrier, global("mobile_data"), () -> {
      boolean on = !global("mobile_data");
      if (Sh.run("svc data " + (on ? "enable" : "disable"))) return on;
      go(Settings.ACTION_DATA_ROAMING_SETTINGS); return !on;
    });
    r = row(c, size * 2);
    LinearLayout music = new LinearLayout(this); music.setOrientation(1); music.setClickable(true); music.setBackground(glass(0x33FFFFFF));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -1, 2); p.setMargins(dp(7), dp(7), dp(7), dp(7));
    r.addView(music, p);
    TextView label = new TextView(this); label.setText(a.isMusicActive() ? "Playing" : "No playback"); label.setTextColor(-1); label.setGravity(17);
    music.addView(label, new LinearLayout.LayoutParams(-1, 0, 1));
    LinearLayout keys = row(music, size * 3 / 4);
    button(keys, "prev", false, () -> { media(88); return false; });
    button(keys, "play", false, () -> { media(85); return false; });
    button(keys, "next", false, () -> { media(87); return false; });
    for (int i = 0; i < 3; i++) { keys.getChildAt(i).setTag("plain"); keys.getChildAt(i).setBackground(null); }
    slider(r, "☀", Settings.System.getInt(getContentResolver(), "screen_brightness", 128) / 255f,
      v -> Settings.System.putInt(getContentResolver(), "screen_brightness", Math.max(1, v * 255 / 100)));
    int max = a.getStreamMaxVolume(3);
    slider(r, "🔊", a.getStreamVolume(3) / (float) max, v -> a.setStreamVolume(3, v * max / 100, 0));
    int n = 0;
    for (String key : Keys.read(this)) {
      if (key.startsWith("-")) continue;
      if (n++ % 4 == 0) r = row(c, size);
      add(r, key, a);
    }
    while (n++ % 4 != 0) r.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
  }
  void add(LinearLayout r, String key, AudioManager a) {
    BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
    switch (key) {
      case "flash": button(r, key, torch, () -> {
        try { CameraManager m = (CameraManager) getSystemService(CAMERA_SERVICE); m.setTorchMode(m.getCameraIdList()[0], !torch); torch = !torch; }
        catch (Exception e) { throw new RuntimeException(e); }
        return torch; }); break;
      case "bell": button(r, key, a.getRingerMode() == 2, () -> { a.setRingerMode(a.getRingerMode() == 2 ? 1 : 2); return a.getRingerMode() == 2; }); break;
      case "shot": button(r, key, false, () -> { close(); strip.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT), 400); return false; }); break;
      case "bt": button(r, key, bt != null && bt.isEnabled(), () -> bt.isEnabled() ? !bt.disable() : bt.enable()); break;
      case "auto": button(r, key, flag("screen_brightness_mode"), () -> { Settings.System.putInt(getContentResolver(), "screen_brightness_mode", flag("screen_brightness_mode") ? 0 : 1); return flag("screen_brightness_mode"); }); break;
      case "plane": button(r, key, global("airplane_mode_on"), () -> {
        boolean on = !global("airplane_mode_on");
        if (Sh.run("cmd connectivity airplane-mode " + (on ? "enable" : "disable"))) return on;
        go(Settings.ACTION_AIRPLANE_MODE_SETTINGS); return !on; }); break;
      case "lock": button(r, key, false, () -> { close(); performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN); return false; }); break;
      case "rotate": button(r, key, !flag("accelerometer_rotation"), () -> { Settings.System.putInt(getContentResolver(), "accelerometer_rotation", flag("accelerometer_rotation") ? 0 : 1); return !flag("accelerometer_rotation"); }); break;
      case "dark": button(r, key, Frost.dark, () -> {
        getSharedPreferences("tayf", 0).edit().putBoolean("dark", !Frost.dark).apply();
        close(); strip.postDelayed(() -> { open(true); settle(); }, 260);
        return !Frost.dark; }); break;
      case "location": button(r, key, false, () -> { go(Settings.ACTION_LOCATION_SOURCE_SETTINGS); return false; }); break;
      case "eye": button(r, key, false, () -> { go(Settings.ACTION_NIGHT_DISPLAY_SETTINGS); return false; }); break;
      case "dnd": button(r, key, false, () -> { go("android.settings.ZEN_MODE_SETTINGS"); return false; }); break;
      case "saver": button(r, key, false, () -> { go(Settings.ACTION_BATTERY_SAVER_SETTINGS); return false; }); break;
      case "camera": button(r, key, false, () -> { go("android.media.action.STILL_IMAGE_CAMERA"); return false; }); break;
      case "cast": button(r, key, false, () -> { go(Settings.ACTION_CAST_SETTINGS); return false; }); break;
      case "hotspot": button(r, key, false, () -> { go(Settings.ACTION_WIRELESS_SETTINGS); return false; }); break;
    }
  }
  void notes(LinearLayout c) {
    if (Notes.me == null) { tile(row(c, dp(80)), "فعّل قراءة الإشعارات من التطبيق", 16, () -> {}); return; }
    for (StatusBarNotification n : Notes.me.getActiveNotifications()) {
      CharSequence title = n.getNotification().extras.getCharSequence(Notification.EXTRA_TITLE);
      CharSequence text = n.getNotification().extras.getCharSequence(Notification.EXTRA_TEXT);
      if (title == null || (n.getNotification().flags & Notification.FLAG_GROUP_SUMMARY) != 0) continue;
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(0, dp(6), 0, dp(6));
      c.addView(new NoteCard(this, n, title + "\n" + (text == null ? "" : text)), p);
    }
    tile(row(c, dp(60)), "مسح الكل", 15, () -> { Notes.me.cancelAllNotifications(); close(); });
  }
  void typing() {
    WindowManager.LayoutParams p = (WindowManager.LayoutParams) panel.getLayoutParams();
    p.flags &= ~WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
    p.softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE;
    wm.updateViewLayout(panel, p);
  }
  Bitmap shot;
  void got(Bitmap b) {
    if (b == null) return;
    shot = b;
    if (panel != null) panel.setBackground(Frost.of(this, b, false));
  }
  void grab() {
    shot = null;
    if (panel != null || Frost.live(wm)) return;
    if (android.os.Build.VERSION.SDK_INT >= 30) takeScreenshot(0, getMainExecutor(), new TakeScreenshotCallback() {
      public void onSuccess(ScreenshotResult res) {
        Bitmap b = Bitmap.wrapHardwareBuffer(res.getHardwareBuffer(), res.getColorSpace());
        if (b != null) got(b.copy(Bitmap.Config.ARGB_8888, false));
        res.getHardwareBuffer().close();
      }
      public void onFailure(int code) {}
    });
    else if (Sh.ok()) new Thread(() -> {
      Process p = Sh.start("screencap -p");
      if (p == null) return;
      Bitmap b = BitmapFactory.decodeStream(p.getInputStream());
      strip.post(() -> got(b));
    }).start();
  }
  void open(boolean right) {
    LinearLayout root = new LinearLayout(this); root.setOrientation(1);
    root.setPadding(dp(18), dp(40), dp(18), dp(12)); root.setBackground(Frost.of(this, shot, Frost.live(wm)));
    ScrollView scroll = new ScrollView(this);
    LinearLayout c = new LinearLayout(this); c.setOrientation(1); scroll.addView(c);
    root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
    rows = c; hideSystem(); Frost.dark = getSharedPreferences("tayf", 0).getBoolean("dark", false);
    if (right) controls(c); else notes(c);
    scroll.setFillViewport(true); root.setOnClickListener(v -> close()); c.setOnClickListener(v -> close());
    WindowManager.LayoutParams p = lp(-1);
    p.flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
    if (android.os.Build.VERSION.SDK_INT >= 31) { p.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND; p.setBlurBehindRadius(dp(60)); }
    panel = root; wm.addView(root, p);
    follow(0);
  }
}
