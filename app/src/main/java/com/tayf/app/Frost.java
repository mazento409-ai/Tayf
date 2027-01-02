package com.tayf.app;
import android.content.res.Resources;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.WindowManager;
class Frost {
  static boolean dark;
  static boolean live(WindowManager wm) { return android.os.Build.VERSION.SDK_INT >= 31 && wm.isCrossWindowBlurEnabled(); }
  static Drawable of(android.content.Context c, Bitmap shot, boolean live) {
    Resources res = c.getResources();
    if (!live && shot == null) try {
      Drawable wall = android.app.WallpaperManager.getInstance(c).getDrawable();
      if (wall instanceof BitmapDrawable) shot = ((BitmapDrawable) wall).getBitmap();
    } catch (Exception e) {}
    int[] px = new int[96 * 96]; java.util.Random random = new java.util.Random(7);
    for (int i = 0; i < px.length; i++) px[i] = (random.nextInt(10) << 24) | 0xFFFFFF;
    BitmapDrawable grain = new BitmapDrawable(res, Bitmap.createBitmap(px, 96, 96, Bitmap.Config.ARGB_8888));
    grain.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
    Drawable grey = new ColorDrawable(dark ? 0x99050507 : 0x66808890);
    if (shot == null && live) return new LayerDrawable(new Drawable[]{grey, grain});
    if (shot == null) return new LayerDrawable(new Drawable[]{new GradientDrawable(GradientDrawable.Orientation.TL_BR,
      new int[]{0xFF2E5A6B, 0xFF5B4A75, 0xFF7A6540}), grey, grain});
    Bitmap small = Bitmap.createScaledBitmap(shot, 24, 24 * shot.getHeight() / shot.getWidth(), true);
    Bitmap soft = Bitmap.createScaledBitmap(small, 192, 192 * small.getHeight() / small.getWidth(), true);
    return new LayerDrawable(new Drawable[]{new BitmapDrawable(res, soft), grey, grain});
  }
}
