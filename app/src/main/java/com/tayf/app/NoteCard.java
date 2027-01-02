package com.tayf.app;
import android.app.Notification;
import android.app.RemoteInput;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.StatusBarNotification;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
class NoteCard extends LinearLayout {
  NoteCard(Panel s, StatusBarNotification n, String body) {
    super(s); setOrientation(VERTICAL); setClickable(true); setBackground(s.glass(0x44FFFFFF));
    setPadding(s.dp(16), s.dp(12), s.dp(16), s.dp(12));
    TextView text = new TextView(s); String app = "";
    try { app = s.getPackageManager().getApplicationLabel(s.getPackageManager().getApplicationInfo(n.getPackageName(), 0)).toString(); } catch (Exception e) {}
    android.text.SpannableStringBuilder rich = new android.text.SpannableStringBuilder(app + "\n" + body);
    int start = app.length() + 1, end = rich.toString().indexOf('\n', start);
    rich.setSpan(new android.text.style.RelativeSizeSpan(.8f), 0, app.length(), 0);
    rich.setSpan(new android.text.style.ForegroundColorSpan(0xB3FFFFFF), 0, app.length(), 0);
    rich.setSpan(new android.text.style.StyleSpan(1), start, end < 0 ? rich.length() : end, 0);
    text.setText(rich); text.setEllipsize(android.text.TextUtils.TruncateAt.END); text.setTextColor(-1); text.setTextSize(15); text.setMaxLines(5);
    addView(text, -1, -2);
    float[] x = new float[1];
    text.setOnTouchListener((v, e) -> {
      float dx = e.getRawX() - x[0];
      if (e.getAction() == 0) x[0] = e.getRawX();
      else if (e.getAction() == 2 && Math.abs(dx) > s.dp(10)) {
        getParent().requestDisallowInterceptTouchEvent(true);
        setTranslationX(dx); setRotation(dx / 90); setAlpha(1 - Math.min(.8f, Math.abs(dx) / getWidth()));
      } else if (e.getAction() == 1 && Math.abs(dx) < s.dp(10)) {
        try { if (n.getNotification().contentIntent != null) n.getNotification().contentIntent.send(); } catch (Exception ex) {}
        s.close();
      } else if (e.getAction() == 1 || e.getAction() == 3) {
        if (e.getAction() == 1 && n.isClearable() && Math.abs(dx) > getWidth() / 3)
          animate().translationX(Math.signum(dx) * getWidth() * 1.5f).alpha(0).withEndAction(() -> {
            if (Notes.me != null) Notes.me.cancelNotification(n.getKey());
            setVisibility(GONE);
          });
        else animate().translationX(0).rotation(0).alpha(1).setStartDelay(0);
      }
      return true;
    });
    if (n.getNotification().actions == null) return;
    for (Notification.Action action : n.getNotification().actions) {
      if (action.getRemoteInputs() == null) continue;
      RemoteInput input = action.getRemoteInputs()[0];
      Button reply = new Button(s); reply.setText("رد"); reply.setTextColor(-1); reply.setBackground(s.glass(0x551677FF));
      LinearLayout bar = new LinearLayout(s); bar.setVisibility(GONE);
      EditText field = new EditText(s); field.setHint("اكتب ردك"); field.setTextColor(-1); field.setHintTextColor(0xCCFFFFFF);
      Button send = new Button(s); send.setText("إرسال");
      bar.addView(field, new LayoutParams(0, -2, 1)); bar.addView(send, -2, -2);
      addView(reply, -2, s.dp(40)); addView(bar, -1, -2);
      reply.setOnClickListener(v -> {
        s.typing(); reply.setVisibility(GONE); bar.setVisibility(VISIBLE);
        bar.setAlpha(0); bar.setScaleX(.6f); bar.animate().alpha(1).scaleX(1);
        field.requestFocus();
        field.postDelayed(() -> ((InputMethodManager) s.getSystemService("input_method")).showSoftInput(field, 0), 200);
      });
      send.setOnClickListener(v -> {
        if (field.length() == 0) return;
        Intent fill = new Intent(); Bundle data = new Bundle();
        data.putCharSequence(input.getResultKey(), field.getText());
        RemoteInput.addResultsToIntent(new RemoteInput[]{input}, fill, data);
        try {
          action.actionIntent.send(s, 0, fill);
          animate().translationY(-s.dp(40)).alpha(0).setStartDelay(0).withEndAction(() -> setVisibility(GONE));
        } catch (Exception ex) { Toast.makeText(s, "الرد ما اتبعتش", 0).show(); }
      });
      break;
    }
  }
}
