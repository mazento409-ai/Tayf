package com.tayf.app;
import android.app.Activity;
import android.os.Bundle;
import android.widget.*;
public class Editor extends Activity {
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    LinearLayout box = new LinearLayout(this); box.setOrientation(1); box.setPadding(40, 120, 40, 40);
    box.setBackgroundColor(0xFF000000); setContentView(box);
    Switch dark = new Switch(this); dark.setText("الدارك مود");
    dark.setChecked(getSharedPreferences("tayf", 0).getBoolean("dark", false));
    dark.setOnCheckedChangeListener((v, on) -> getSharedPreferences("tayf", 0).edit().putBoolean("dark", on).apply());
    box.addView(dark, -1, 150);
    Button reset = new Button(this); reset.setText("رجّع الترتيب الأصلي");
    reset.setOnClickListener(v -> { getSharedPreferences("tayf", 0).edit().remove("layout").apply(); Toast.makeText(this, "تم", 0).show(); });
    box.addView(reset);
  }
}
