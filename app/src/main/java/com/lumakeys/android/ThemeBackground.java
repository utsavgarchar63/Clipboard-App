package com.lumakeys.android;

import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;

final class ThemeBackground extends Drawable {
  private final ThemeSpec theme;
  private final Bitmap photo;
  private final int shade;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

  ThemeBackground(Context c, ThemeSpec theme) {
    this.theme = theme;
    photo = "photo".equals(theme.id) ? PhotoStore.load(c) : null;
    shade = new Prefs(c).photoShade();
  }

  @Override
  public void draw(Canvas canvas) {
    Rect b = getBounds();
    paint.setShader(
        new LinearGradient(
            b.left, b.top, b.right, b.bottom, theme.top, theme.bottom, Shader.TileMode.CLAMP));
    canvas.drawRect(b, paint);
    paint.setShader(null);
    if (photo != null) {
      float scale =
          Math.max((float) b.width() / photo.getWidth(), (float) b.height() / photo.getHeight());
      float w = photo.getWidth() * scale, h = photo.getHeight() * scale;
      canvas.drawBitmap(
          photo,
          null,
          new RectF(
              b.centerX() - w / 2, b.centerY() - h / 2, b.centerX() + w / 2, b.centerY() + h / 2),
          paint);
      paint.setColor(Color.argb(Math.round(shade * 2.55f), 0, 0, 0));
      canvas.drawRect(b, paint);
    } else if ("Gradient".equals(theme.category)) {
      paint.setShader(
          new RadialGradient(
              b.left + b.width() * .8f,
              b.top,
              Math.max(1, b.width() * .9f),
              new int[] {theme.accent & 0x00FFFFFF | 0x44000000, Color.TRANSPARENT},
              null,
              Shader.TileMode.CLAMP));
      canvas.drawRect(b, paint);
      paint.setShader(null);
    }
  }

  @Override
  public void setAlpha(int alpha) {}

  @Override
  public void setColorFilter(ColorFilter filter) {}

  @Override
  public int getOpacity() {
    return PixelFormat.OPAQUE;
  }
}
