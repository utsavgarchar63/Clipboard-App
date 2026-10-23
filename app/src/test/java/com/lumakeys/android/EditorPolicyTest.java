package com.lumakeys.android;

import static org.junit.Assert.*;

import org.junit.Test;

public class EditorPolicyTest {
  @Test
  public void allPasswordVariationsAreProtected() {
    for (int type : new int[] {0x81, 0x91, 0xE1, 0x12}) {
      assertTrue(EditorPolicy.password(type));
      assertFalse(EditorPolicy.styledTextAllowed(type));
    }
  }

  @Test
  public void emailAndUrlFieldsKeepTheirOriginalCharacters() {
    for (int type : new int[] {0x21, 0xD1, 0x11}) assertFalse(EditorPolicy.styledTextAllowed(type));
  }

  @Test
  public void numbersPhonesAndDatesUseNumericLayout() {
    for (int type : new int[] {2, 0x2002, 3, 4}) {
      assertTrue(EditorPolicy.numeric(type));
      assertFalse(EditorPolicy.styledTextAllowed(type));
    }
  }

  @Test
  public void ordinaryMultilineTextAllowsStyles() {
    assertTrue(EditorPolicy.styledTextAllowed(0x20001));
    assertFalse(EditorPolicy.password(0x20001));
  }
}
