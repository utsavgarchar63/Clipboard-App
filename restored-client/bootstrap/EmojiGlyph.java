package com.lumakeys.bootstrap;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

/** System-rendered Unicode fallback when an optional emoji image is unavailable. */
public final class EmojiGlyph extends Drawable {
  private final String text;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

  private EmojiGlyph(ImageView view, String text) {
    this.text = text;
    paint.setTypeface(Typeface.DEFAULT);
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setColor(Color.BLACK);
    try {
      Object sourcePaint = view.getClass().getField("OooOOo").get(view);
      if (sourcePaint instanceof Paint) paint.setColor(((Paint) sourcePaint).getColor());
    } catch (ReflectiveOperationException ignored) { }
  }

  public static Drawable fallback(ImageView view, Object emoji) {
    if (emoji == null) return null;
    String text = emoji.toString();
    return text.isEmpty() ? null : new EmojiGlyph(view, text);
  }

  public static void ensure(ImageView view, Object emoji) {
    Drawable drawable = view.getDrawable();
    if (drawable == null || drawable instanceof EmojiGlyph) view.setImageDrawable(fallback(view, emoji));
  }

  @Override public void draw(Canvas canvas) {
    android.graphics.Rect bounds = getBounds();
    paint.setTextSize(Math.min(bounds.width(), bounds.height()) * 0.78f);
    Paint.FontMetrics metrics = paint.getFontMetrics();
    canvas.drawText(text, bounds.exactCenterX(), bounds.exactCenterY() - (metrics.ascent + metrics.descent) / 2f, paint);
  }

  @Override public int getIntrinsicWidth() { return 96; }
  @Override public int getIntrinsicHeight() { return 96; }
  @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); invalidateSelf(); }
  @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter); invalidateSelf(); }
  @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
