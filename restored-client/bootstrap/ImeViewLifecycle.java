package com.lumakeys.bootstrap;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;

/** Keep the source drawing-preview overlay owned by exactly one input window. */
public final class ImeViewLifecycle {
  private ImeViewLifecycle() { }

  public static void attachPreview(ViewGroup owner, View preview) {
    if (owner == null || preview == null || preview.getParent() == owner) return;
    ViewParent previous = preview.getParent();
    if (previous instanceof ViewGroup) ((ViewGroup) previous).removeView(preview);
    owner.addView(preview);
  }

  public static void detachPreview(View preview) {
    if (preview == null) return;
    // Preserve the original cleanup of transient key bubbles and swipe paths.
    if (preview instanceof ViewGroup) ((ViewGroup) preview).removeAllViews();
    ViewParent owner = preview.getParent();
    if (owner instanceof ViewGroup) ((ViewGroup) owner).removeView(preview);
  }
}
