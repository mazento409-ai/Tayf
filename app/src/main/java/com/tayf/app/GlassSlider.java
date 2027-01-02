package com.tayf.app;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.function.IntConsumer;
class GlassSlider extends View {
  private float value; private final String icon; private final IntConsumer set;
  private final Paint paint = new Paint(1); private final Path clip = new Path();
  GlassSlider(Context c, String icon, float start, IntConsumer set) {
    super(c); this.icon = icon; value = start; this.set = set;
    setBackground(new LiquidGlass(0x33FFFFFF, 30 * getResources().getDisplayMetrics().density));
  }
  @Override protected void onDraw(Canvas c) {
    float w = getWidth(), h = getHeight(), r = 30 * getResources().getDisplayMetrics().density;
    clip.reset(); clip.addRoundRect(0, 0, w, h, r, r, Path.Direction.CW);
    c.save(); c.clipPath(clip);
    paint.setColor(0xDDFFFFFF); c.drawRect(0, h * (1 - value), w, h, paint);
    c.restore();
    android.graphics.drawable.Drawable d = getContext().getDrawable(icon.equals("☀") ? R.drawable.ic_sun : R.drawable.ic_volume);
    int half = (int) (r * .5f), x = (int) (w / 2), y = (int) (h - r * 1.2f);
    d.setTint(0xFF1677FF); d.setBounds(x - half, y - half, x + half, y + half); d.draw(c);
  }
  @Override public boolean onTouchEvent(MotionEvent e) {
    getParent().requestDisallowInterceptTouchEvent(true);
    float grow = e.getAction() == 1 || e.getAction() == 3 ? 1f : 1.07f;
    animate().scaleX(grow).scaleY(grow).setStartDelay(0).setDuration(150);
    value = Math.max(0, Math.min(1, 1 - e.getY() / getHeight()));
    try { set.accept((int) (value * 100)); } catch (Exception x) {}
    invalidate(); return true;
  }
}
