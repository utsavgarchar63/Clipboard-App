package com.lumakeys.android;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

final class Ui {
  static final int BG = Color.rgb(247, 248, 252),
      INK = Color.rgb(32, 33, 49),
      MUTED = Color.rgb(119, 121, 140),
      ACCENT = Color.rgb(105, 87, 232);

  static int dp(Context c, float value) {
    return Math.round(value * c.getResources().getDisplayMetrics().density);
  }

  static GradientDrawable shape(int color, float radius, Context c) {
    GradientDrawable d = new GradientDrawable();
    d.setColor(color);
    d.setCornerRadius(dp(c, radius));
    return d;
  }

  static TextView text(Context c, String value, int size, int color, boolean bold) {
    TextView v = new TextView(c);
    v.setText(value);
    v.setTextSize(size);
    v.setTextColor(color);
    v.setFontFeatureSettings("kern");
    if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    return v;
  }

  static TextView button(Context c, String title, int fill, int ink, Runnable action) {
    TextView v = text(c, title, 14, ink, true);
    v.setGravity(Gravity.CENTER);
    v.setMinHeight(dp(c, 48));
    v.setPadding(dp(c, 15), dp(c, 10), dp(c, 15), dp(c, 10));
    v.setBackground(
        new RippleDrawable(ColorStateList.valueOf(0x225F50DF), shape(fill, 16, c), null));
    v.setOnClickListener(w -> action.run());
    v.setFocusable(true);
    v.setContentDescription(title);
    return v;
  }

  static LinearLayout column(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setOrientation(LinearLayout.VERTICAL);
    return v;
  }

  static LinearLayout row(Context c) {
    LinearLayout v = new LinearLayout(c);
    v.setOrientation(LinearLayout.HORIZONTAL);
    v.setGravity(Gravity.CENTER_VERTICAL);
    return v;
  }

  static void space(LinearLayout parent, int height) {
    View v = new View(parent.getContext());
    parent.addView(v, new LinearLayout.LayoutParams(1, dp(parent.getContext(), height)));
  }

  static LinearLayout.LayoutParams weighted() {
    return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
  }
}
