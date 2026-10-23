package com.lumakeys.android;

/** Pure field policy; no editor text is persisted, logged, learned, or transmitted. */
public final class EditorPolicy {
  private EditorPolicy() {}

  public static boolean password(int inputType) {
    int kind = inputType & 15, variation = inputType & 0xFF0;
    return (kind == 1 && (variation == 0x80 || variation == 0x90 || variation == 0xE0))
        || (kind == 2 && variation == 0x10);
  }

  public static boolean styledTextAllowed(int inputType) {
    int variation = inputType & 0xFF0;
    return (inputType & 15) == 1
        && !password(inputType)
        && variation != 0x20
        && variation != 0xD0
        && variation != 0x10;
  }

  public static boolean numeric(int inputType) {
    return (inputType & 15) == 2 || (inputType & 15) == 3 || (inputType & 15) == 4;
  }
}
