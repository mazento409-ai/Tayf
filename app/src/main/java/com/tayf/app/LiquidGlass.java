package com.tayf.app;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
class LiquidGlass extends GradientDrawable {
  private final Paint edge = new Paint(1);
  private final float radius;
  LiquidGlass(int color, float radius) {
    this.radius = radius; setCornerRadius(radius);
    setOrientation(Orientation.TL_BR);
    setColors(new int[]{color + 0x22000000, color, color - 0x11000000, color + 0x11000000});
    edge.setStyle(Paint.Style.STROKE); edge.setStrokeWidth(3);
  }
  @Override public void draw(Canvas c) {
    super.draw(c);
    RectF b = new RectF(getBounds()); b.inset(2, 2);
    edge.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
      new int[]{0xCCFFFFFF, 0x11FFFFFF, 0x11FFFFFF, 0x88BFE8FF}, null, Shader.TileMode.CLAMP));
    c.drawRoundRect(b, radius, radius, edge);
  }
}
