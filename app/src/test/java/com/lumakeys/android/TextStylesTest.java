package com.lumakeys.android;

import static org.junit.Assert.*;

import org.junit.Test;

public class TextStylesTest {
  @Test
  public void boldUsesSupplementaryLettersAndDigits() {
    assertEquals("𝐀𝐳 𝟎𝟗!", TextStyles.apply("Az 09!", "Bold"));
  }

  @Test
  public void italicUsesUnicodeExceptionForH() {
    assertEquals("ℎ𝑖 42", TextStyles.apply("hi 42", "Italic"));
  }

  @Test
  public void originalAndUnsupportedCharactersRemainIntact() {
    String input = "Hi 👩‍💻 नमस्ते é";
    assertEquals(input, TextStyles.apply(input, "Original"));
    assertTrue(TextStyles.apply(input, "Monospace").endsWith("👩‍💻 नमस्ते é"));
  }

  @Test
  public void fullwidthDoesNotChangeSpacingOrPunctuation() {
    assertEquals("Ａｂ ０９!", TextStyles.apply("Ab 09!", "Fullwidth"));
  }

  @Test
  public void unknownStyleFallsBackToOriginal() {
    assertEquals("Hello", TextStyles.apply("Hello", "Unknown"));
  }
}
