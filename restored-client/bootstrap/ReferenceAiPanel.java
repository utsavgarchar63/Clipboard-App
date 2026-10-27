package com.lumakeys.bootstrap;

import android.content.Context;
import android.content.ContextWrapper;
import android.inputmethodservice.InputMethodService;
import android.util.Log;
import android.view.View;
import android.view.ViewStub;
import android.view.inputmethod.InputConnection;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.PopupMenu;
import android.widget.LinearLayout;
import android.view.ViewGroup;
import android.animation.ValueAnimator;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;

/** Connects the supplied Composer layout to its otherwise hidden toolbar slot. */
public final class ReferenceAiPanel {
  private final View root;
  private final InputMethodService ime;
  private View composer;
  private View composerContainer;
  private int previousContainerMinimumHeight;
  private boolean typing;
  private Object sourceInputHelper;
  private Object previousInternalConnection;
  private Object previousInternalEditor;
  private boolean previousInternalMode;
  private boolean previousFontMode;
  private ParentSlot keyboardLayout;
  private ParentSlot composerLayout;
  private LinearLayout typingHost;
  private EditorInfo openedEditor;

  private ReferenceAiPanel(View root, InputMethodService ime) {
    this.root = root;
    this.ime = ime;
  }

  public static void attach(View root) {
    if (root == null) return;
    try {
      Context context = root.getContext();
      InputMethodService service = null;
      for (int depth = 0; context != null && depth < 12; depth++) {
        if (context instanceof InputMethodService) { service = (InputMethodService) context; break; }
        if (!(context instanceof ContextWrapper)) break;
        Context next = ((ContextWrapper) context).getBaseContext();
        if (next == context) break;
        context = next;
      }
      if (service == null) {
        Class<?> controller = Class.forName("com.grow.fotoaikeyboard.o0oo0Ooo.oO00O0o", true,
                                            root.getContext().getClassLoader());
        Object owner = controller.getField("Ooooooo").get(null);
        Object sourceService = controller.getField("BsUTWEAMAI").get(owner);
        if (sourceService instanceof InputMethodService) service = (InputMethodService) sourceService;
      }
      if (service == null) { Log.w("LumaAi", "Source IME service is not attached"); return; }
      int marker = id(root, "flAskAiSlot");
      View button = root.findViewById(id(root, "ivAskAi"));
      View slot = root.findViewById(marker);
      if (button == null || slot == null || button.getTag(marker) != null) return;
      ReferenceAiPanel panel = new ReferenceAiPanel(root, service);
      button.setTag(marker, panel);
      View guideline = root.findViewById(id(root, "guidelineMenuStart"));
      if (guideline != null)
        guideline.getClass().getMethod("setGuidelinePercent", float.class).invoke(guideline, 1f / 7f);
      slot.setVisibility(View.VISIBLE);
      button.setContentDescription(text(root, "ask_ai", "Composer"));
      View.OnClickListener open = view -> {
        Log.i("LumaAi", "Reference Composer control clicked");
        if (panel.composer != null && panel.composer.isShown()) panel.close();
        else panel.open();
      };
      slot.setOnClickListener(open);
      button.setOnClickListener(open);
      slot.bringToFront();
      root.getViewTreeObserver().addOnGlobalLayoutListener(() -> {
        // Source theme/menu rebinding can reset this otherwise hidden slot.
        if (slot.getVisibility() != View.VISIBLE) slot.setVisibility(View.VISIBLE);
        if (button.getVisibility() != View.VISIBLE) button.setVisibility(View.VISIBLE);
        // Keep the icon and its complete source slot actionable after menu rebinding.
        slot.setOnClickListener(open);
        button.setOnClickListener(open);
        if (slot.getWidth() == 0 && guideline != null) {
          try { guideline.getClass().getMethod("setGuidelinePercent", float.class).invoke(guideline, 1f / 7f); }
          catch (ReflectiveOperationException ignored) { }
        }
        boolean allowed = !panel.sensitiveEditor();
        if (button.isEnabled() != allowed) {
          button.setEnabled(allowed);
          button.setAlpha(allowed ? 1f : 0.4f);
        }
        if (!allowed && panel.composer != null && panel.composer.isShown()) {
          View input = panel.view("et_composer_input");
          if (input instanceof EditText) ((EditText) input).setText("");
          panel.close();
        }
        if (panel.composer != null && panel.composer.isShown()
            && panel.openedEditor != serviceInfo(panel.ime)) {
          View input = panel.view("et_composer_input");
          if (input instanceof EditText) ((EditText) input).setText("");
          panel.close();
        }
      });
      Log.i("LumaAi", "Reference Composer attached to source IME");
    } catch (Exception error) {
      Log.e("LumaAi", "Could not attach the reference Composer control", error);
    }
  }

  private static int id(View root, String name) {
    Context context = root.getContext();
    return context.getResources().getIdentifier(name, "id", context.getPackageName());
  }

  private static String text(View root, String name, String fallback) {
    Context context = root.getContext();
    int resource = context.getResources().getIdentifier(name, "string", context.getPackageName());
    return resource != 0 ? context.getString(resource) : fallback;
  }

  private View view(String name) { return root.findViewById(id(root, name)); }

  private static EditorInfo serviceInfo(InputMethodService service) {
    return service.getCurrentInputEditorInfo();
  }

  private void visible(String name, boolean show) {
    View target = view(name);
    if (target != null) target.setVisibility(show ? View.VISIBLE : View.GONE);
  }

  private void click(String name, View.OnClickListener listener) {
    View target = view(name);
    if (target != null) target.setOnClickListener(listener);
  }

  private void open() {
    try {
      if (sensitiveEditor()) {
        Log.i("LumaAi", "Reference Composer excluded for sensitive or unavailable editor");
        return;
      }
      composer = view("layComposerSection");
      if (composer == null) {
        View stub = view("vsLayAskAi");
        if (stub instanceof ViewStub) ((ViewStub) stub).inflate();
        composer = view("con_composer_shell");
      }
      if (composer == null) throw new IllegalStateException("Recovered Composer layout is missing");
      openedEditor = ime.getCurrentInputEditorInfo();
      View keyboard = view("clLayKeyboard");
      if (keyboard != null && keyboard.getWidth() > 0) {
        // The source shell sits in a wrap-content IME container. Preserve its
        // actual keyboard width when hiding the keyboard beneath the panel.
        composer.getLayoutParams().width = keyboard.getWidth();
        composer.requestLayout();
      }
      // The include overrides the source shell's fixed height with wrap_content,
      // and its lower anchor is the keyboard that is hidden below. Preserve the
      // original _260sdp shell height so that wrap-content ancestors do not collapse.
      int heightId = root.getContext().getResources().getIdentifier(
          "_260sdp", "dimen", root.getContext().getPackageName());
      if (heightId != 0 && composer.getParent() instanceof View) {
        int height = root.getContext().getResources().getDimensionPixelSize(heightId);
        if (composerContainer == null) {
          composerContainer = (View) composer.getParent();
          previousContainerMinimumHeight = composerContainer.getMinimumHeight();
        }
        composer.getLayoutParams().height = height;
        composerContainer.setMinimumHeight(height);
        composer.requestLayout();
      }
      visible("clLayKeyboard", false);
      composer.setVisibility(View.VISIBLE);
      showInput();
      InputConnection connection = ime.getCurrentInputConnection();
      CharSequence selected = connection != null ? connection.getSelectedText(0) : null;
      View input = view("et_composer_input");
      if (input instanceof EditText && selected != null && selected.length() > 0)
        ((EditText) input).setText(selected);
      if (input instanceof EditText) {
        EditText field = (EditText) input;
        field.setShowSoftInputOnFocus(false);
        field.setOnClickListener(v -> beginTyping(field));
        field.setOnFocusChangeListener((v, focused) -> { if (focused) beginTyping(field); });
      }
      click("iv_composer_back", v -> close());
      click("iv_composer_info", v -> unavailable());
      click("btn_composer_generate", v -> unavailable());
      click("tv_composer_retry_error", v -> showInput());
      click("tv_composer_retry_no_internet", v -> showInput());
      click("tv_composer_refresh", v -> unavailable());
      // No provider/account is configured. In particular, no original service
      // credential, canned result, invented quota or purchase state is used.
      click("tv_composer_insert", v -> insertResult());
      choices("tv_composer_format", new String[] {"Standard", "Rewrite", "Shorten", "Expand", "Fix grammar"});
      choices("tv_composer_tone", new String[] {"Polite", "Friendly", "Professional", "Casual"});
      if (ValueAnimator.areAnimatorsEnabled()) {
        composer.setAlpha(0f);
        composer.animate().alpha(1f).setDuration(160).start();
      } else composer.setAlpha(1f);
      composer.post(() -> Log.i("LumaAi", "Reference Composer layout shown=" + composer.isShown()
          + " size=" + composer.getWidth() + "x" + composer.getHeight()));
    } catch (Exception error) {
      Log.e("LumaAi", "Could not open the recovered Composer panel", error);
      close();
    }
  }

  private void choices(String name, String[] values) {
    View anchor = view(name);
    if (!(anchor instanceof TextView)) return;
    anchor.setOnClickListener(v -> {
      PopupMenu menu = new PopupMenu(root.getContext(), anchor);
      for (String value : values) menu.getMenu().add(value);
      menu.setOnMenuItemClickListener(item -> {
        ((TextView) anchor).setText(item.getTitle());
        return true;
      });
      menu.show();
    });
  }

  /** Use the same internal EditText/InputConnection path as source GIF search. */
  private void beginTyping(EditText input) {
    if (typing || sensitiveEditor() || composer == null || !composer.isShown()) return;
    try {
      sourceInputHelper = ime.getClass().getField("OooOoo").get(ime);
      previousInternalConnection = sourceInputHelper.getClass().getField("OooOOoo").get(sourceInputHelper);
      previousInternalEditor = sourceInputHelper.getClass().getField("OooOOo").get(sourceInputHelper);
      previousInternalMode = ime.getClass().getField("OooOoO").getBoolean(ime);
      previousFontMode = ime.getClass().getField("OooOoO0").getBoolean(ime);
      typing = true;
      sourceInputHelper.getClass().getMethod("OooOO0O", EditText.class).invoke(sourceInputHelper, input);
      if (sourceInputHelper.getClass().getField("OooOOoo").get(sourceInputHelper) == null)
        throw new IllegalStateException("Composer input connection was not created");
      ime.getClass().getField("OooOoO").setBoolean(ime, true);
      ime.getClass().getField("OooOoO0").setBoolean(ime, false);
      View keyboard = view("clLayKeyboard");
      keyboardLayout = new ParentSlot(keyboard);
      composerLayout = new ParentSlot(composer);
      int keyboardHeight = keyboard.getHeight();
      if (keyboardHeight <= 0) keyboardHeight = Math.round(220 * root.getResources().getDisplayMetrics().density);
      int composerHeight = composer.getLayoutParams().height;
      typingHost = new LinearLayout(root.getContext());
      typingHost.setOrientation(LinearLayout.VERTICAL);
      composerLayout.parent.removeView(composer);
      keyboardLayout.parent.removeView(keyboard);
      typingHost.addView(composer, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, composerHeight));
      typingHost.addView(keyboard, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, keyboardHeight));
      ((ViewGroup) composerContainer).addView(typingHost, new ViewGroup.LayoutParams(
          ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
      typingHost.bringToFront();
      keyboard.setVisibility(View.VISIBLE);
      composerContainer.setMinimumHeight(composerHeight + keyboardHeight);
      ime.getClass().getMethod("OooO0oo").invoke(ime);
      root.requestLayout();
      Log.i("LumaAi", "Composer typing uses the source internal editor connection");
    } catch (Exception error) {
      Log.e("LumaAi", "Could not enter Composer typing mode", error);
      endTyping();
    }
  }

  private void endTyping() {
    if (!typing) return;
    try {
      boolean sameEditor = openedEditor == ime.getCurrentInputEditorInfo();
      sourceInputHelper.getClass().getField("OooOOoo").set(sourceInputHelper, sameEditor ? previousInternalConnection : null);
      sourceInputHelper.getClass().getField("OooOOo").set(sourceInputHelper, sameEditor ? previousInternalEditor : null);
      ime.getClass().getField("OooOoO").setBoolean(ime, sameEditor && previousInternalMode);
      if (sameEditor) ime.getClass().getField("OooOoO0").setBoolean(ime, previousFontMode);
      if (typingHost != null) {
        typingHost.removeAllViews();
        if (typingHost.getParent() instanceof ViewGroup) ((ViewGroup) typingHost.getParent()).removeView(typingHost);
      }
      if (composerLayout != null && keyboardLayout != null && composerLayout.index < keyboardLayout.index) {
        composerLayout.restore(); keyboardLayout.restore();
      } else {
        if (keyboardLayout != null) keyboardLayout.restore();
        if (composerLayout != null) composerLayout.restore();
      }
      if (composerContainer != null) composerContainer.setMinimumHeight(composer.getLayoutParams().height);
      ime.getClass().getMethod("OooO0oo").invoke(ime);
    } catch (Exception error) { Log.e("LumaAi", "Could not restore the external editor", error); }
    typing = false;
    keyboardLayout = null;
    composerLayout = null;
    typingHost = null;
    previousInternalConnection = null;
    previousInternalEditor = null;
  }

  private static final class ParentSlot {
    final View view;
    final ViewGroup.LayoutParams params;
    final ViewGroup parent;
    final int index;
    ParentSlot(View view) {
      this.view = view; this.params = view.getLayoutParams();
      this.parent = (ViewGroup) view.getParent(); this.index = parent.indexOfChild(view);
    }
    void restore() {
      if (view.getParent() instanceof ViewGroup) ((ViewGroup) view.getParent()).removeView(view);
      parent.addView(view, Math.min(index, parent.getChildCount()), params);
    }
  }

  private boolean sensitiveEditor() {
    EditorInfo info = ime.getCurrentInputEditorInfo();
    if (info == null) return true;
    int type = info.inputType & InputType.TYPE_MASK_CLASS;
    int variation = info.inputType & InputType.TYPE_MASK_VARIATION;
    return (type == InputType.TYPE_CLASS_TEXT && (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
        || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
        || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD))
        || (type == InputType.TYPE_CLASS_NUMBER && variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD);
  }

  private void showInput() {
    for (String state : new String[] {"loading", "output", "no_internet", "limit", "error"})
      visible("con_composer_" + state + "_state", false);
    visible("con_composer_input_state", true);
  }

  private void unavailable() {
    endTyping();
    visible("clLayKeyboard", false);
    showInput();
    visible("con_composer_input_state", false);
    visible("con_composer_error_state", true);
    View hint = view("tv_composer_error_hint");
    if (hint instanceof TextView)
      ((TextView) hint).setText("AI is currently unavailable. Your text has not been sent.");
  }

  private void insertResult() {
    View result = view("tv_composer_result");
    InputConnection connection = ime.getCurrentInputConnection();
    if (result instanceof TextView && connection != null && ((TextView) result).length() > 0) {
      connection.commitText(((TextView) result).getText(), 1);
      close();
    }
  }

  private void close() {
    endTyping();
    openedEditor = null;
    if (composer != null) composer.animate().cancel();
    if (composer != null) composer.setVisibility(View.GONE);
    if (composerContainer != null) {
      composerContainer.setMinimumHeight(previousContainerMinimumHeight);
      composerContainer = null;
    }
    visible("clLayKeyboard", true);
    root.requestLayout();
  }
}
