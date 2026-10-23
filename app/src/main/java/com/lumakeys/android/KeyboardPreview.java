package com.lumakeys.android;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Decorative preview rendered from the same palette used by the real IME. */
public final class KeyboardPreview extends View {
  public KeyboardPreview(Context context) {
    this(context, ThemeSpec.PRESETS.get(0), false);
  }

  private ThemeSpec theme;
  private final boolean large;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Path clip = new Path();
  private final RectF area = new RectF();
  private static final String[] ROWS = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
  private ThemeBackground background;

  public KeyboardPreview(Context c, ThemeSpec t, boolean large) {
    super(c);
    theme = t;
    this.large = large;
    background = new ThemeBackground(c, t);
    setContentDescription(t.name + " keyboard preview");
    setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
  }

  public void theme(ThemeSpec t) {
    theme = t;
    background = new ThemeBackground(getContext(), t);
    background.setBounds(0, 0, getWidth(), getHeight());
    invalidate();
  }

  @Override
  protected void onSizeChanged(int w, int h, int oldw, int oldh) {
    super.onSizeChanged(w, h, oldw, oldh);
    area.set(0, 0, w, h);
    clip.reset();
    clip.addRoundRect(area, Ui.dp(getContext(), 18), Ui.dp(getContext(), 18), Path.Direction.CW);
    background.setBounds(0, 0, w, h);
  }

  @Override
  protected void onDraw(Canvas canvas) {
    super.onDraw(canvas);
    float width = getWidth(), height = getHeight();
    canvas.save();
    canvas.clipPath(clip);
    background.draw(canvas);
    float margin = width * .035f, gap = width * .011f, rowH = height * .145f, y = height * .28f;
    paint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    paint.setColor(theme.accent);
    paint.setTextSize(height * .07f);
    paint.setTextAlign(Paint.Align.LEFT);
    canvas.drawText(large ? "✦  Luma Keys" : "✦  Luma", margin, height * .16f, paint);
    paint.setTextAlign(Paint.Align.RIGHT);
    paint.setTextSize(height * .055f);
    paint.setColor(theme.ink);
    canvas.drawText("☺     Aa", width - margin, height * .16f, paint);
    for (int row = 0; row < 3; row++) {
      float indent = row == 1 ? width * .035f : row == 2 ? width * .13f : 0;
      float keyW = (width - 2 * margin - 9 * gap) / 10;
      for (int col = 0; col < ROWS[row].length(); col++) {
        float x = margin + indent + col * (keyW + gap);
        paint.setColor(theme.key);
        canvas.drawRoundRect(x, y, x + keyW, y + rowH, keyW * .22f, keyW * .22f, paint);
        paint.setColor(theme.ink);
        paint.setTextSize(rowH * .48f);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(ROWS[row], col, col + 1, x + keyW / 2, y + rowH * .67f, paint);
      }
      if (row == 2) {
        paint.setColor(theme.functional);
        canvas.drawRoundRect(margin, y, margin + width * .105f, y + rowH, 5, 5, paint);
        canvas.drawRoundRect(
            width - margin - width * .105f, y, width - margin, y + rowH, 5, 5, paint);
        paint.setColor(theme.ink);
        paint.setTextSize(rowH * .5f);
        canvas.drawText("↑", margin + width * .052f, y + rowH * .7f, paint);
        canvas.drawText("⌫", width - margin - width * .052f, y + rowH * .7f, paint);
      }
      y += rowH + height * .035f;
    }
    paint.setColor(theme.functional);
    canvas.drawRoundRect(margin, y, width * .2f, y + rowH, 5, 5, paint);
    paint.setColor(theme.key);
    canvas.drawRoundRect(width * .22f, y, width * .77f, y + rowH, 5, 5, paint);
    paint.setColor(theme.accent);
    canvas.drawRoundRect(width * .79f, y, width - margin, y + rowH, 5, 5, paint);
    paint.setColor(theme.ink);
    paint.setTextSize(rowH * .35f);
    paint.setTextAlign(Paint.Align.CENTER);
    canvas.drawText("123", width * .115f, y + rowH * .65f, paint);
    canvas.drawText("space", width * .495f, y + rowH * .65f, paint);
    paint.setColor(theme.bottom);
    canvas.drawText("↵", width * .875f, y + rowH * .65f, paint);
    canvas.restore();
  }
}
