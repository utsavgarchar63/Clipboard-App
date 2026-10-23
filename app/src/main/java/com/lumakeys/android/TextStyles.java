package com.lumakeys.android;

import java.util.List;

/**
 * Applies Unicode substitutions, rather than pretending an app Typeface transfers to other apps.
 */
public final class TextStyles {
  public static final List<String> NAMES =
      java.util.Collections.unmodifiableList(
          java.util.Arrays.asList("Original", "Bold", "Italic", "Monospace", "Fullwidth"));

  private TextStyles() {}

  public static String apply(String text, String style) {
    StringBuilder result = new StringBuilder();
    text.codePoints().forEach(cp -> result.appendCodePoint(map(cp, style)));
    return result.toString();
  }

  private static int map(int cp, String style) {
    int upper, lower, digit;
    switch (style) {
      case "Bold":
        upper = 0x1D400;
        lower = 0x1D41A;
        digit = 0x1D7CE;
        break;
      case "Italic":
        upper = 0x1D434;
        lower = 0x1D44E;
        digit = '0';
        break;
      case "Monospace":
        upper = 0x1D670;
        lower = 0x1D68A;
        digit = 0x1D7F6;
        break;
      case "Fullwidth":
        upper = 0xFF21;
        lower = 0xFF41;
        digit = 0xFF10;
        break;
      default:
        return cp;
    }
    if (cp >= 'A' && cp <= 'Z') {
      return upper + cp - 'A';
    }
    if (cp >= 'a' && cp <= 'z') {
      if ("Italic".equals(style) && cp == 'h') {
        return 0x210E;
      }
      return lower + cp - 'a';
    }
    if (cp >= '0' && cp <= '9') {
      return digit + cp - '0';
    }
    return cp;
  }
}
