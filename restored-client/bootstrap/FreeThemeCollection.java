package com.lumakeys.bootstrap;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.InputStream;

/** The free edition's crown opens its licensed design collection. */
public final class FreeThemeCollection implements Application.ActivityLifecycleCallbacks {
  public static void install(android.content.Context context) {
    try (InputStream ignored = context.getAssets().open("luma_free_themes.json")) {
      ((Application) context.getApplicationContext()).registerActivityLifecycleCallbacks(new FreeThemeCollection());
    } catch (java.io.IOException ignored) { /* Older catalog retains its own navigation. */ }
  }

  private static View named(Activity activity, String name) {
    return activity.findViewById(activity.getResources().getIdentifier(name, "id", activity.getPackageName()));
  }

  private static View premiumChip(View view) {
    if (!view.isShown()) return null;
    if (view instanceof TextView && "Premium".contentEquals(((TextView) view).getText())) return view;
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) {
        View found = premiumChip(group.getChildAt(i));
        if (found != null) return found;
      }
    }
    return null;
  }

  private static void select(Activity activity, long deadline) {
    if (activity.isFinishing() || activity.isDestroyed()) return;
    View chip = premiumChip(activity.getWindow().getDecorView());
    if (chip != null) {
      View target = chip;
      while (!target.isClickable() && target.getParent() instanceof View) target = (View) target.getParent();
      if (target.isClickable()) {
        target.performClick();
        chip.requestRectangleOnScreen(new android.graphics.Rect(0, 0, chip.getWidth(), chip.getHeight()), false);
      }
      return;
    }
    if (SystemClock.uptimeMillis() < deadline)
      activity.getWindow().getDecorView().postDelayed(() -> select(activity, deadline), 150);
  }

  public void onActivityResumed(Activity activity) {
    if (!activity.getClass().getName().equals("com.grow.fotoaikeyboard.activity.HomeActivity")) return;
    activity.getWindow().getDecorView().post(() -> {
      View crown = named(activity, "ivPremium");
      if (crown == null) return;
      crown.setContentDescription("Free Premium themes");
      crown.setOnClickListener(view -> {
        View themes = named(activity, "navigation_themes");
        if (themes != null && themes.performClick()) select(activity, SystemClock.uptimeMillis() + 10000);
      });
    });
  }
  public void onActivityCreated(Activity activity, Bundle state) { }
  public void onActivityStarted(Activity activity) { }
  public void onActivityPaused(Activity activity) { }
  public void onActivityStopped(Activity activity) { }
  public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
  public void onActivityDestroyed(Activity activity) { }
}
