package com.tayf.app;
import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.*;
import java.util.*;
public class Editor extends Activity {
  SharedPreferences prefs; List<String> items; LinearLayout box;
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getSharedPreferences("tayf", 0); items = new ArrayList<>(Arrays.asList(Keys.read(this)));
    box = new LinearLayout(this); box.setOrientation(1); box.setPadding(40, 100, 40, 40);
    ScrollView scroll = new ScrollView(this); scroll.setBackgroundColor(0xFF000000); scroll.addView(box);
    setContentView(scroll); draw();
  }
  void save() { prefs.edit().putString("order", String.join(",", items)).apply(); }
  void draw() {
    box.removeAllViews();
    Switch dark = new Switch(this); dark.setText("الدارك مود"); dark.setChecked(prefs.getBoolean("dark", false));
    dark.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean("dark", on).apply());
    box.addView(dark, -1, 150);
    for (int i = 0; i < items.size(); i++) {
      int at = i; String key = items.get(i).replace("-", "");
      LinearLayout row = new LinearLayout(this);
      CheckBox show = new CheckBox(this); show.setText(Keys.name(key)); show.setChecked(!items.get(i).startsWith("-"));
      show.setOnCheckedChangeListener((v, on) -> { items.set(at, on ? key : "-" + key); save(); });
      Button up = new Button(this); up.setText("▲");
      up.setOnClickListener(v -> { if (at > 0) { Collections.swap(items, at, at - 1); save(); draw(); } });
      row.addView(show, new LinearLayout.LayoutParams(0, -2, 1)); row.addView(up, 160, -2);
      box.addView(row);
    }
  }
}
