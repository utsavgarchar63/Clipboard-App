package com.lumakeys.android;

import android.content.Intent;
import android.icu.text.BreakIterator;
import android.inputmethodservice.InputMethodService;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.*;
import java.util.Locale;

public final class LumaInputMethodService extends InputMethodService
    implements KeyboardPanel.Listener {
  @Override
  public View onCreateInputView() {
    return new KeyboardPanel(this, getCurrentInputEditorInfo(), this);
  }

  @Override
  public void onStartInputView(EditorInfo info, boolean restarting) {
    super.onStartInputView(info, restarting);
    setInputView(new KeyboardPanel(this, info, this));
  }

  @Override
  public boolean onEvaluateFullscreenMode() {
    return false;
  }

  @Override
  public void text(String value) {
    InputConnection ic = getCurrentInputConnection();
    if (ic != null) ic.commitText(value, 1);
  }

  @Override
  public void delete() {
    InputConnection ic = getCurrentInputConnection();
    if (ic == null) return;
    CharSequence selected = ic.getSelectedText(0);
    if (!TextUtils.isEmpty(selected)) {
      ic.commitText("", 1);
      return;
    }
    CharSequence preceding = ic.getTextBeforeCursor(256, 0);
    if (TextUtils.isEmpty(preceding)) {
      ic.deleteSurroundingTextInCodePoints(1, 0);
      return;
    }
    BreakIterator iterator = BreakIterator.getCharacterInstance(Locale.ROOT);
    iterator.setText(preceding.toString());
    int end = iterator.last(), start = iterator.previous();
    if (start == BreakIterator.DONE) ic.deleteSurroundingTextInCodePoints(1, 0);
    else ic.deleteSurroundingText(end - start, 0);
  }

  @Override
  public void enter() {
    InputConnection ic = getCurrentInputConnection();
    EditorInfo info = getCurrentInputEditorInfo();
    if (ic == null) return;
    int action =
        info == null ? EditorInfo.IME_ACTION_NONE : info.imeOptions & EditorInfo.IME_MASK_ACTION;
    if (info != null
        && (info.imeOptions & EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
        && action != EditorInfo.IME_ACTION_NONE
        && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
      if (ic.performEditorAction(action)) return;
    }
    ic.commitText("\n", 1);
  }

  @Override
  public void hide() {
    requestHideSelf(0);
  }

  @Override
  public void nextKeyboard() {
    ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showInputMethodPicker();
  }

  @Override
  public void app() {
    startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  }
}
