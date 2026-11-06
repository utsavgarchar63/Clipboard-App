package com.lumakeys.android;

import android.content.Context;
import android.graphics.Color;
import android.media.AudioManager;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.ArrayList;
import java.util.List;

// Created programmatically with an editor and callbacks; never inflated from XML.
@android.annotation.SuppressLint("ViewConstructor")
public final class KeyboardPanel extends LinearLayout {
  public interface Listener {
    void text(String value);

    void delete();

    void enter();

    void hide();

    void nextKeyboard();

    void app();
  }

  private final Listener listener;
  private final Prefs prefs;
  private final ThemeSpec theme;
  private final EditorInfo editor;
  private final boolean numeric, styled;
  private boolean shift, caps, symbols, emoji;
  private long lastShift;
  private final List<TextView> letters = new ArrayList<>();
  private final Handler handler = new Handler(Looper.getMainLooper());
  private TextView shiftKey;
  private boolean deleting;
  private final Runnable deleteRepeat =
      new Runnable() {
        public void run() {
          if (deleting) {
            listener.delete();
            handler.postDelayed(this, 65);
          }
        }
      };
  private static final String[] EMOJI = {
    "😀", "😂", "🥰", "😍", "😊", "😎", "🥹", "🤔", "😭", "🙌", "👍", "👏", "🙏", "❤️", "💕", "✨",
    "🔥", "🎉", "🌸", "🌈", "☀️", "🌙", "🍀", "💜", "🫶", "🤍", "😅", "😉", "🎈", "🌻", "💫", "✅"
  };

  public KeyboardPanel(Context context, EditorInfo editor, Listener listener) {
    super(context);
    this.listener = listener;
    this.editor = editor;
    this.prefs = new Prefs(context);
    theme = prefs.theme();
    int type = editor == null ? 1 : editor.inputType;
    numeric = EditorPolicy.numeric(type);
    styled = EditorPolicy.styledTextAllowed(type);
    shift = !numeric && !EditorPolicy.password(type) && (type & 0x7000) != 0;
    setOrientation(VERTICAL);
    setPadding(Ui.dp(context, 5), Ui.dp(context, 5), Ui.dp(context, 5), Ui.dp(context, 8));
    if (android.os.Build.VERSION.SDK_INT >= 30) {
      setOnApplyWindowInsetsListener(
          (v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.navigationBars());
            v.setPadding(
                Ui.dp(context, 5) + bars.left,
                Ui.dp(context, 5),
                Ui.dp(context, 5) + bars.right,
                Ui.dp(context, 8) + bars.bottom);
            return insets;
          });
    }
    setBackground(new ThemeBackground(context, theme));
    render();
  }

  private void feedback(View v) {
    if (prefs.haptics()) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
    if (prefs.sound()) {
      AudioManager audio = (AudioManager) getContext().getSystemService(Context.AUDIO_SERVICE);
      if (audio != null) audio.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD);
    }
  }

  private TextView key(String label, float weight, Runnable action, boolean function) {
    TextView v = new KeyTextView(getContext());
    v.setText(label);
    v.setTextSize(label.codePointCount(0, label.length()) > 2 ? 12 : 21);
    v.setTextColor(theme.ink);
    v.setGravity(Gravity.CENTER);
    v.setIncludeFontPadding(false);
    v.setFocusable(true);
    v.setContentDescription(description(label));
    v.setBackground(
        new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x447F75B5),
            Ui.shape(function ? theme.functional : theme.key, 8, getContext()),
            null));
    LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 43), weight);
    p.setMargins(
        Ui.dp(getContext(), 2),
        Ui.dp(getContext(), 3),
        Ui.dp(getContext(), 2),
        Ui.dp(getContext(), 3));
    v.setLayoutParams(p);
    v.setOnClickListener(
        w -> {
          feedback(w);
          action.run();
        });
    return v;
  }

  private String description(String s) {
    switch (s) {
      case "⌫":
        return "Delete";
      case "↑":
      case "⇪":
        return "Shift";
      case "↵":
        return "Enter";
      case "☺":
        return "Emoji";
      case "⌄":
        return "Hide keyboard";
      case "English":
        return "Space, hold to switch keyboard";
      default:
        return s;
    }
  }

  private void render() {
    deleting = false;
    handler.removeCallbacks(deleteRepeat);
    removeAllViews();
    letters.clear();
    LinearLayout toolbar = Ui.row(getContext());
    TextView brand = Ui.text(getContext(), "✦  Luma", 13, theme.accent, true);
    brand.setPadding(Ui.dp(getContext(), 10), 0, 0, 0);
    brand.setOnClickListener(v -> listener.app());
    brand.setContentDescription("Open Luma Keys settings");
    brand.setFocusable(true);
    toolbar.addView(brand, new LinearLayout.LayoutParams(0, Ui.dp(getContext(), 36), 1));
    brand.setGravity(Gravity.CENTER_VERTICAL);
    TextView style =
        Ui.button(
            getContext(),
            styled
                ? prefs.style()
                : EditorPolicy.password(editor == null ? 1 : editor.inputType)
                    ? "Private"
                    : "Plain",
            Color.TRANSPARENT,
            theme.ink,
            () -> {
              if (styled) {
                int index = TextStyles.NAMES.indexOf(prefs.style());
                prefs.style(TextStyles.NAMES.get((index + 1) % TextStyles.NAMES.size()));
                render();
              }
            });
    style.setTextSize(12);
    style.setMinHeight(0);
    style.setEnabled(styled);
    style.setContentDescription(
        styled ? "Change text style, current " + prefs.style() : "Plain text for this field");
    toolbar.addView(
        style, new LinearLayout.LayoutParams(Ui.dp(getContext(), 95), Ui.dp(getContext(), 36)));
    TextView hide = Ui.button(getContext(), "⌄", Color.TRANSPARENT, theme.ink, listener::hide);
    hide.setMinHeight(0);
    hide.setContentDescription("Hide keyboard");
    toolbar.addView(
        hide, new LinearLayout.LayoutParams(Ui.dp(getContext(), 46), Ui.dp(getContext(), 36)));
    addView(toolbar);
    if (emoji) {
      renderEmoji();
      return;
    }
    if (numeric) {
      renderNumeric();
      return;
    }
    String[] rows =
        symbols
            ? new String[] {"1234567890", "@#$%&-+()", "!\"':;/?"}
            : new String[] {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    for (int rowIndex = 0; rowIndex < 3; rowIndex++) {
      LinearLayout row = Ui.row(getContext());
      if (rowIndex == 1) row.setPadding(Ui.dp(getContext(), 14), 0, Ui.dp(getContext(), 14), 0);
      if (rowIndex == 2) {
        shiftKey =
            key(
                symbols ? "=\\<" : shift ? (caps ? "⇪" : "↑") : "↑",
                1.45f,
                () -> {
                  if (symbols) {
                    symbols = false;
                    render();
                    return;
                  }
                  long now = System.currentTimeMillis();
                  caps = shift && now - lastShift < 350;
                  shift = caps || !shift;
                  lastShift = now;
                  updateLetters();
                },
                true);
        row.addView(shiftKey);
      }
      String chars = rows[rowIndex];
      for (int i = 0; i < chars.length(); i++) {
        String value = String.valueOf(chars.charAt(i));
        TextView v = key(value, 1, () -> commit(value), false);
        if (!symbols) {
          v.setTag(value);
          letters.add(v);
        }
        row.addView(v);
      }
      if (rowIndex == 2) row.addView(deleteKey(1.45f));
      addView(row);
    }
    LinearLayout bottom = Ui.row(getContext());
    bottom.addView(
        key(
            symbols ? "ABC" : "?123",
            1.35f,
            () -> {
              symbols = !symbols;
              render();
            },
            true));
    bottom.addView(
        key(
            "☺",
            1,
            () -> {
              emoji = true;
              render();
            },
            true));
    bottom.addView(key(",", .75f, () -> commit(","), false));
    TextView space = key("English", 3.7f, () -> commit(" "), false);
    space.setOnLongClickListener(
        v -> {
          listener.nextKeyboard();
          return true;
        });
    bottom.addView(space);
    bottom.addView(key(".", .75f, () -> commit("."), false));
    TextView enter = key(actionLabel(), 1.45f, listener::enter, true);
    enter.setTextColor(theme.bottom);
    enter.setBackground(Ui.shape(theme.accent, 8, getContext()));
    enter.setContentDescription("Editor action: " + actionLabel());
    bottom.addView(enter);
    addView(bottom);
    updateLetters();
  }

  private TextView deleteKey(float weight) {
    TextView delete = key("⌫", weight, listener::delete, true);
    delete.setOnLongClickListener(
        v -> {
          deleting = true;
          listener.delete();
          handler.postDelayed(deleteRepeat, 65);
          return true;
        });
    ((KeyTextView) delete).onRelease =
        () -> {
          deleting = false;
          handler.removeCallbacks(deleteRepeat);
        };
    return delete;
  }

  private static final class KeyTextView extends TextView {
    Runnable onRelease;

    KeyTextView(Context context) {
      super(context);
    }

    @Override
    @android.annotation.SuppressLint(
        "ClickableViewAccessibility") // TextView's native handler dispatches performClick; invoking
    // it again would type twice.
    public boolean onTouchEvent(MotionEvent event) {
      if ((event.getActionMasked() == MotionEvent.ACTION_UP
              || event.getActionMasked() == MotionEvent.ACTION_CANCEL)
          && onRelease != null) {
        onRelease.run();
      }
      // TextView dispatches clicks and accessibility actions through performClick.
      return super.onTouchEvent(event);
    }

    @Override
    public boolean performClick() {
      return super.performClick();
    }
  }

  private void commit(String value) {
    String actual = shift && !symbols ? value.toUpperCase(java.util.Locale.ROOT) : value;
    listener.text(styled ? TextStyles.apply(actual, prefs.style()) : actual);
    if (shift && !caps) {
      shift = false;
      updateLetters();
    }
  }

  private void updateLetters() {
    for (TextView v : letters) {
      String s = (String) v.getTag();
      v.setText(shift ? s.toUpperCase(java.util.Locale.ROOT) : s);
      v.setContentDescription(v.getText());
    }
    if (shiftKey != null && !symbols) {
      shiftKey.setText(caps ? "⇪" : "↑");
      shiftKey.setTextColor(shift ? theme.accent : theme.ink);
    }
  }

  private String actionLabel() {
    if (editor == null) return "↵";
    switch (editor.imeOptions & EditorInfo.IME_MASK_ACTION) {
      case EditorInfo.IME_ACTION_DONE:
        return "Done";
      case EditorInfo.IME_ACTION_GO:
        return "Go";
      case EditorInfo.IME_ACTION_NEXT:
        return "Next";
      case EditorInfo.IME_ACTION_SEARCH:
        return "Search";
      case EditorInfo.IME_ACTION_SEND:
        return "Send";
      default:
        return "↵";
    }
  }

  private void renderNumeric() {
    for (String digits : new String[] {"123", "456", "789"}) {
      LinearLayout row = Ui.row(getContext());
      for (char ch : digits.toCharArray()) {
        String value = String.valueOf(ch);
        row.addView(key(value, 1, () -> listener.text(value), false));
      }
      addView(row);
    }
    int kind = editor == null ? 2 : editor.inputType & 15;
    String decimal = kind == 3 ? "+" : kind == 4 ? ":" : ".";
    boolean allowDecimal = kind != 2 || editor != null && (editor.inputType & 0x2000) != 0;
    boolean allowSign = kind != 2 || editor != null && (editor.inputType & 0x1000) != 0;
    LinearLayout row = Ui.row(getContext());
    if (allowDecimal) row.addView(key(decimal, 1, () -> listener.text(decimal), true));
    row.addView(key("0", allowDecimal ? 1 : 2, () -> listener.text("0"), false));
    row.addView(deleteKey(1));
    addView(row);
    LinearLayout actions = Ui.row(getContext());
    String extra = kind == 3 ? "*" : kind == 4 ? "/" : "-";
    if (allowSign) actions.addView(key(extra, 1, () -> listener.text(extra), true));
    if (kind == 3) actions.addView(key("#", 1, () -> listener.text("#"), true));
    actions.addView(key(actionLabel(), 2, listener::enter, true));
    addView(actions);
  }

  private void renderEmoji() {
    for (int rowIndex = 0; rowIndex < 4; rowIndex++) {
      LinearLayout row = Ui.row(getContext());
      for (int col = 0; col < 8; col++) {
        String value = EMOJI[rowIndex * 8 + col];
        row.addView(key(value, 1, () -> listener.text(value), false));
      }
      addView(row);
    }
    LinearLayout bottom = Ui.row(getContext());
    bottom.addView(
        key(
            "ABC",
            1,
            () -> {
              emoji = false;
              render();
            },
            true));
    bottom.addView(key("English", 4, () -> listener.text(" "), false));
    bottom.addView(deleteKey(1));
    addView(bottom);
  }

  @Override
  protected void onDetachedFromWindow() {
    deleting = false;
    handler.removeCallbacksAndMessages(null);
    super.onDetachedFromWindow();
  }
}
