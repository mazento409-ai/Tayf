package com.tayf.app;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.*;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.net.wifi.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class Plus extends Panel {
  Board board;
  @Override void open(boolean right) {
    board = null;
    super.open(right);
    View root = panel;
    View.OnClickListener tap = v -> { if (board != null && board.editing) board.edit(false); else close(); };
    rows.setOnClickListener(tap); root.setOnClickListener(tap);
    WindowManager.LayoutParams p = (WindowManager.LayoutParams) root.getLayoutParams();
    wm.removeViewImmediate(root);
    View scroll = ((ViewGroup) root).getChildAt(0);
    FrameLayout shell = new FrameLayout(this) {
      float y; boolean can;
      public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getAction() == 0) { y = e.getRawY(); can = !scroll.canScrollVertically(1) && !onSlider(e); }
        else if (e.getAction() == 2 && can && y - e.getRawY() > dp(70)) {
          can = false;
          MotionEvent stop = MotionEvent.obtain(e); stop.setAction(3); super.dispatchTouchEvent(stop);
          Plus.this.close(); return true;
        }
        return super.dispatchTouchEvent(e);
      }
    };
    shell.setBackground(root.getBackground()); root.setBackground(null);
    root.setAlpha(1); root.setTranslationY(0);
    shell.addView(root, -1, -1);
    shell.addView(new View(this) {
      final Paint paint = new Paint();
      protected void onDraw(Canvas c) {
        float w = getWidth(), x = (System.currentTimeMillis() % 5000) / 5000f * w * 3 - w;
        paint.setShader(new LinearGradient(x, 0, x + w / 2, getHeight() / 4f,
          new int[]{0, 0x1CFFFFFF, 0}, null, Shader.TileMode.CLAMP));
        c.drawPaint(paint); postInvalidateDelayed(32);
      }
    }, -1, -1);
    panel = shell; wm.addView(shell, p); follow(0);
  }
  boolean onSlider(MotionEvent e) {
    if (board == null) return false;
    if (board.editing) return true;
    for (Board.Tile t : board.tiles) {
      Rect box = new Rect();
      if ((t.key.equals("sun") || t.key.equals("vol")) && t.getGlobalVisibleRect(box) && box.contains((int) e.getRawX(), (int) e.getRawY())) return true;
    }
    return false;
  }
  @Override void controls(LinearLayout c) {
    TextView head = new TextView(this); head.setTextColor(-1); head.setTextSize(15); head.setPadding(dp(8), 0, dp(8), dp(8));
    head.setText(new java.text.SimpleDateFormat("EEEE d MMMM").format(new java.util.Date()) + "\n"
      + ((android.telephony.TelephonyManager) getSystemService(TELEPHONY_SERVICE)).getNetworkOperatorName());
    LinearLayout plus = row(c, dp(44));
    tile(plus, "＋", 22, this::picker);
    c.addView(head);
    c.addView(new Battery(), new LinearLayout.LayoutParams(dp(48), dp(22)));
    board = new Board(this); c.addView(board, -1, -2);
    c.setOnLongClickListener(v -> { board.edit(true); return true; });
  }
  void picker() {
    rows.removeAllViews();
    String[] extra = {"wifi", "Wi-Fi", "data", "البيانات", "music", "الموسيقى", "sun", "السطوع", "vol", "الصوت"};
    java.util.List<String> keys = new java.util.ArrayList<>(java.util.Arrays.asList(("wifi,data,music,sun,vol," + Keys.ALL).split(",")));
    for (int i = 0; i < keys.size(); i++) {
      String key = keys.get(i);
      if (board.has(key)) continue;
      String name = i < 5 ? extra[i * 2 + 1] : Keys.name(key);
      tile(row(rows, dp(60)), "＋ " + name, 15, () -> {
        board.put(key, key.equals("music") ? 2 : 1, key.equals("sun") || key.equals("vol") || key.equals("music") ? 2 : 1);
        board.save(); close();
      });
    }
    if (rows.getChildCount() == 0) tile(row(rows, dp(60)), "كل الأزرار مضافة", 15, this::close);
  }
  @Override void notes(LinearLayout c) {
    super.notes(c);
    for (int i = 0; i < c.getChildCount(); i++) {
      if (!(c.getChildAt(i) instanceof NoteCard)) continue;
      NoteCard card = (NoteCard) c.getChildAt(i);
      ((TextView) card.getChildAt(0)).setLines(4);
      card.setMinimumHeight(dp(175));
    }
  }
  void wifiList() {
    if (panel == null) return;
    WifiManager w = (WifiManager) getApplicationContext().getSystemService(WIFI_SERVICE);
    rows.removeAllViews();
    tile(row(rows, dp(60)), w.isWifiEnabled() ? "إيقاف Wi-Fi" : "تشغيل Wi-Fi", 16, () -> {
      w.setWifiEnabled(!w.isWifiEnabled()); rows.postDelayed(this::wifiList, 2500);
    });
    try {
      w.startScan();
      java.util.Set<String> seen = new java.util.HashSet<>();
      for (ScanResult s : w.getScanResults()) {
        if (s.SSID.isEmpty() || !seen.add(s.SSID)) continue;
        tile(row(rows, dp(60)), s.SSID, 15, () -> {
          for (WifiConfiguration k : w.getConfiguredNetworks())
            if (k.SSID.equals("\"" + s.SSID + "\"")) { w.enableNetwork(k.networkId, true); close(); return; }
          go(Settings.ACTION_WIFI_SETTINGS);
        });
      }
    } catch (Exception e) {}
    if (rows.getChildCount() == 1) tile(row(rows, dp(70)), "مفيش شبكات. فعّل الموقع وصلاحيته", 14, () -> {});
  }
  void player() {
    rows.removeAllViews();
    MediaController found = null;
    try {
      java.util.List<MediaController> list = ((MediaSessionManager) getSystemService(MEDIA_SESSION_SERVICE))
        .getActiveSessions(new ComponentName(this, Notes.class));
      if (!list.isEmpty()) found = list.get(0);
    } catch (Exception e) {}
    MediaController m = found;
    MediaMetadata data = m == null ? null : m.getMetadata();
    String title = data == null ? "مفيش تشغيل" : data.getString(MediaMetadata.METADATA_KEY_TITLE);
    tile(row(rows, dp(120)), String.valueOf(title), 18, () -> {});
    if (data != null) {
      SeekBar bar = new SeekBar(this);
      bar.setMax((int) data.getLong(MediaMetadata.METADATA_KEY_DURATION));
      row(rows, dp(60)).addView(bar, -1, -1);
      bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
        public void onProgressChanged(SeekBar b, int v, boolean user) { if (user) m.getTransportControls().seekTo(v); }
        public void onStartTrackingTouch(SeekBar b) {}
        public void onStopTrackingTouch(SeekBar b) {}
      });
      bar.post(new Runnable() {
        public void run() {
          if (!bar.isAttachedToWindow()) return;
          if (m.getPlaybackState() != null) bar.setProgress((int) m.getPlaybackState().getPosition());
          bar.postDelayed(this, 1000);
        }
      });
    }
    LinearLayout keys = row(rows, dp(80));
    tile(keys, "⏮", 24, () -> media(88)); tile(keys, "⏯", 24, () -> media(85)); tile(keys, "⏭", 24, () -> media(87));
    tile(row(rows, dp(60)), "اختار تطبيق الموسيقى", 15, () -> {
      close();
      startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    });
  }
  class Battery extends View {
    final Paint paint = new Paint(1);
    Battery() { super(Plus.this); }
    protected void onDraw(Canvas c) {
      Intent b = registerReceiver(null, new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED));
      int level = b.getIntExtra("level", 0);
      int color = b.getIntExtra("plugged", 0) != 0 ? 0xFF34C759 : level < 20 ? 0xFFFF3B30 : -1;
      float w = getWidth(), h = getHeight();
      paint.setColor(0x66FFFFFF); c.drawRoundRect(0, 0, w, h, h / 3, h / 3, paint);
      paint.setColor(color); c.save(); c.clipRect(0, 0, w * level / 100, h);
      c.drawRoundRect(0, 0, w, h, h / 3, h / 3, paint); c.restore();
      if (Settings.System.getInt(getContentResolver(), "status_bar_show_battery_percent", 1) == 0) return;
      paint.setColor(0xFF000000); paint.setTextSize(h * .75f); paint.setTextAlign(Paint.Align.CENTER);
      c.drawText(String.valueOf(level), w / 2, h * .76f, paint);
    }
  }
}
