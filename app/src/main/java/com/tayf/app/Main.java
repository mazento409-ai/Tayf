package com.tayf.app;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import rikka.shizuku.Shizuku;
public class Main extends Activity {
  LinearLayout box;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    requestPermissions(new String[]{"android.permission.READ_EXTERNAL_STORAGE", "android.permission.ACCESS_FINE_LOCATION"}, 2);
    box = new LinearLayout(this); box.setOrientation(1); box.setPadding(60, 160, 60, 60);
    box.setBackgroundColor(0xFF000000); setContentView(box);
    ImageView logo = new ImageView(this); logo.setImageResource(R.mipmap.icon);
    box.addView(logo, -1, 320);
    logo.setScaleX(0); logo.setScaleY(0); logo.setRotation(-180);
    logo.animate().scaleX(1).scaleY(1).rotation(0).setDuration(900)
      .setInterpolator(new android.view.animation.OvershootInterpolator()).withEndAction(() -> {
        android.animation.ObjectAnimator fly = android.animation.ObjectAnimator.ofFloat(logo, "translationY", 0, -35);
        fly.setDuration(1100); fly.setRepeatCount(-1); fly.setRepeatMode(2); fly.start();
        android.animation.ObjectAnimator wave = android.animation.ObjectAnimator.ofFloat(logo, "rotation", 0, 16, -12, 16, 0, 0, 0, 0, 0);
        wave.setDuration(2800); wave.setRepeatCount(-1); wave.start();
      });
    add("🎛 تعديل الكنترول سنتر والدارك مود", () -> startActivity(new Intent(this, Editor.class)));
    add("١. تعديل إعدادات النظام", () -> startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()))));
    add("٢. خدمة إمكانية الوصول", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    add("٣. قراءة الإشعارات", () -> startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
    add("Shizuku (اختياري): شيل ستارة النظام", () -> {
      getSharedPreferences("tayf", 0).edit().putBoolean("hide", true).apply();
      if (Sh.run("cmd statusbar send-disable-flag statusbar-expansion")) say("تم");
      else if (Shizuku.pingBinder()) Shizuku.requestPermission(1);
      else say("شغّل Shizuku الأول");
    });
    add("رجّع ستارة النظام", () -> {
      getSharedPreferences("tayf", 0).edit().putBoolean("hide", false).apply();
      say(Sh.run("cmd statusbar send-disable-flag none") ? "رجعت" : "شغّل Shizuku");
    });
    Shizuku.addRequestPermissionResultListener(granted);
  }
  final Shizuku.OnRequestPermissionResultListener granted = (code, result) -> {
    if (Sh.run("cmd statusbar send-disable-flag statusbar-expansion")) say("تم تفعيل Shizuku");
  };
  protected void onDestroy() {
    Shizuku.removeRequestPermissionResultListener(granted);
    super.onDestroy();
  }
  void say(String s) { Toast.makeText(this, s, 0).show(); }
  void add(String text, Runnable r) {
    Button v = new Button(this); v.setText(text); v.setOnClickListener(x -> r.run()); box.addView(v);
    v.setAlpha(0); v.setTranslationY(80);
    v.animate().alpha(1).translationY(0).setStartDelay(box.getChildCount() * 90);
  }
}
