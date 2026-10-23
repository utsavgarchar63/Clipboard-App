package com.lumakeys.android;

import android.app.Activity;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;

/** Explicit test field. Its contents remain in memory and are never stored. */
public final class SandboxActivity extends Activity {
  public static final int EDITOR_ID = 1001;
  private EditText editor;

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout root = Ui.column(this);
    root.setBackgroundColor(Ui.BG);
    root.setPadding(Ui.dp(this, 23), Ui.dp(this, 18), Ui.dp(this, 23), Ui.dp(this, 18));
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
      root.setOnApplyWindowInsetsListener(
          (v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars()),
                ime = insets.getInsets(WindowInsets.Type.ime());
            v.setPadding(
                Ui.dp(this, 23) + bars.left,
                Ui.dp(this, 18) + bars.top,
                Ui.dp(this, 23) + bars.right,
                Ui.dp(this, 18) + Math.max(bars.bottom, ime.bottom));
            return insets;
          });
    } else root.setFitsSystemWindows(true);
    TextView back = Ui.text(this, "‹  Back to Luma", 14, Ui.ACCENT, true);
    back.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 20));
    back.setOnClickListener(v -> finish());
    back.setContentDescription("Back to Luma");
    back.setFocusable(true);
    root.addView(back);
    root.addView(Ui.text(this, "Meet your new\nkeyboard.", 30, Ui.INK, true));
    Ui.space(root, 9);
    root.addView(Ui.text(this, "A little space to try things out.", 14, Ui.MUTED, false));
    Ui.space(root, 22);
    LinearLayout types = Ui.row(this);
    String[] names = {"Text", "Email", "Password", "Number"};
    int[] values = {
      InputType.TYPE_CLASS_TEXT
          | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
          | InputType.TYPE_TEXT_FLAG_MULTI_LINE,
      InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
      InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD,
      InputType.TYPE_CLASS_NUMBER
    };
    for (int i = 0; i < names.length; i++) {
      final int type = values[i];
      TextView chip =
          Ui.button(
              this,
              names[i],
              Color.WHITE,
              Ui.ACCENT,
              () -> {
                editor.setText("");
                editor.setInputType(type);
                editor.requestFocus();
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).restartInput(editor);
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT);
              });
      chip.setTextSize(11);
      chip.setPadding(Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(this, 42), 1);
      p.setMargins(0, 0, Ui.dp(this, 5), 0);
      types.addView(chip, p);
    }
    root.addView(types);
    Ui.space(root, 15);
    editor = new EditText(this);
    editor.setId(EDITOR_ID);
    editor.setHint("Start something lovely…");
    editor.setContentDescription("Keyboard playground text");
    editor.setTextColor(Ui.INK);
    editor.setHintTextColor(0xFFAAA8BC);
    editor.setTextSize(23);
    editor.setGravity(Gravity.TOP);
    editor.setInputType(values[0]);
    editor.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
    editor.setBackground(Ui.shape(Color.WHITE, 19, this));
    editor.setSaveEnabled(false);
    root.addView(editor, new LinearLayout.LayoutParams(-1, 0, 1));
    Ui.space(root, 12);
    TextView note = Ui.text(this, "Just a playground. Your text isn't saved.", 11, Ui.MUTED, false);
    root.addView(note);
    setContentView(root);
    editor.requestFocus();
  }

  @Override
  public void onWindowFocusChanged(boolean hasFocus) {
    super.onWindowFocusChanged(hasFocus);
    if (hasFocus && editor != null && editor.hasFocus()) {
      editor.post(
          () ->
              ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                  .showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT));
    }
  }
}
