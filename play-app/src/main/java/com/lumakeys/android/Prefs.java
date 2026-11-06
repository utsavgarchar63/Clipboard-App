package com.lumakeys.android;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
  private final SharedPreferences prefs;

  public Prefs(Context context) {
    prefs = context.getSharedPreferences("luma_settings", Context.MODE_PRIVATE);
  }

  public String themeId() {
    return prefs.getString("theme", "amethyst");
  }

  public ThemeSpec theme() {
    return ThemeSpec.find(themeId());
  }

  public void theme(String id) {
    prefs.edit().putString("theme", id).apply();
  }

  public String style() {
    return prefs.getString("style", "Original");
  }

  public void style(String value) {
    prefs.edit().putString("style", value).apply();
  }

  public boolean haptics() {
    return prefs.getBoolean("haptics", true);
  }

  public void haptics(boolean value) {
    prefs.edit().putBoolean("haptics", value).apply();
  }

  public boolean sound() {
    return prefs.getBoolean("sound", false);
  }

  public void sound(boolean value) {
    prefs.edit().putBoolean("sound", value).apply();
  }

  public int photoShade() {
    return prefs.getInt("photoShade", 40);
  }

  public void photoShade(int value) {
    prefs.edit().putInt("photoShade", value).apply();
  }
}
