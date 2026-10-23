package com.lumakeys.android;

import android.graphics.Color;
import java.util.List;

/** Original, bundled theme definitions. No reference-app assets are used. */
public final class ThemeSpec {
  public final String id, name, category;
  public final int top, bottom, key, ink, accent, functional;

  public ThemeSpec(
      String id,
      String name,
      String category,
      String top,
      String bottom,
      String key,
      String ink,
      String accent,
      String functional) {
    this.id = id;
    this.name = name;
    this.category = category;
    this.top = Color.parseColor(top);
    this.bottom = Color.parseColor(bottom);
    this.key = Color.parseColor(key);
    this.ink = Color.parseColor(ink);
    this.accent = Color.parseColor(accent);
    this.functional = Color.parseColor(functional);
  }

  public static final List<ThemeSpec> PRESETS =
      java.util.Collections.unmodifiableList(
          java.util.Arrays.asList(
              new ThemeSpec(
                  "amethyst",
                  "Amethyst",
                  "Gradient",
                  "#29233F",
                  "#171625",
                  "#514965",
                  "#FFFFFF",
                  "#C7ACFF",
                  "#373047"),
              new ThemeSpec(
                  "ocean",
                  "Blue hour",
                  "Gradient",
                  "#164B71",
                  "#102437",
                  "#376789",
                  "#F0F9FF",
                  "#A2E2FF",
                  "#23445D"),
              new ThemeSpec(
                  "matcha", "Matcha", "Minimal", "#E4EDDE", "#CBDAC2", "#F7FAF3", "#2C422B",
                  "#526D47", "#B4C9A9"),
              new ThemeSpec(
                  "sunset",
                  "Peach glow",
                  "Gradient",
                  "#FFDBD1",
                  "#F6B1AD",
                  "#FFF0EA",
                  "#633E44",
                  "#AB4862",
                  "#E8A0A3"),
              new ThemeSpec(
                  "midnight",
                  "After dark",
                  "Minimal",
                  "#22242B",
                  "#111217",
                  "#363940",
                  "#F4F4F8",
                  "#B9BDF6",
                  "#272930"),
              new ThemeSpec(
                  "paper",
                  "Soft space",
                  "Minimal",
                  "#F0EFF8",
                  "#DDDDEA",
                  "#FFFFFF",
                  "#3A3A50",
                  "#7162BD",
                  "#CAC9DF")));

  public static ThemeSpec find(String id) {
    if ("photo".equals(id))
      return new ThemeSpec(
          "photo",
          "Your photo",
          "Photo",
          "#29243B",
          "#191625",
          "#AA393447",
          "#FFFFFF",
          "#CFBEFF",
          "#BB272033");
    for (ThemeSpec t : PRESETS) if (t.id.equals(id)) return t;
    return PRESETS.get(0);
  }
}
