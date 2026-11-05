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
import android.animation.ValueAnimator;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;

/** Connects the supplied Composer layout to its otherwise hidden toolbar slot. */
public final class ReferenceAiPanel {
  private static final String[] FORMATS = {"Standard", "Rewrite", "Shorten", "Expand", "Fix grammar"};
  private static final String[] TONES = {"Polite", "Friendly", "Professional", "Casual"};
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
  private EditorInfo openedEditor;
  private int typingMinimumHeight;
  private AiService request;
  private int requestVersion;
  private String generatedText;
  private boolean sending;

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
        if (!allowed && panel.composer != null && (panel.typing || panel.composer.isShown())) {
          View input = panel.view("et_composer_input");
          if (input instanceof EditText) ((EditText) input).setText("");
          panel.close();
        }
        if (panel.composer != null && (panel.typing || panel.composer.isShown())
            && panel.openedEditor != serviceInfo(panel.ime)) {
          View input = panel.view("et_composer_input");
          if (input instanceof EditText) ((EditText) input).setText("");
          panel.close();
        }
        // The source key-layout refresh hides all auxiliary panels. Keep our
        // active internal editor visible while its ordinary keys are rebuilt.
        if (panel.typing && allowed && panel.openedEditor == serviceInfo(panel.ime)) {
          if (panel.composer.getVisibility() != View.VISIBLE) panel.composer.setVisibility(View.VISIBLE);
          if (panel.composerContainer != null && panel.composerContainer.getMinimumHeight() < panel.typingMinimumHeight)
            panel.composerContainer.setMinimumHeight(panel.typingMinimumHeight);
        }
      });
      root.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
        public void onViewAttachedToWindow(View view) { }
        public void onViewDetachedFromWindow(View view) { panel.close(); }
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
      click("iv_composer_info", v -> android.widget.Toast.makeText(root.getContext(),
          "Generate sends only this draft to the configured AI service. Review before inserting. Password fields are excluded.",
          android.widget.Toast.LENGTH_LONG).show());
      click("btn_composer_generate", v -> generate());
      click("tv_composer_retry_error", v -> showInput());
      click("tv_composer_retry_no_internet", v -> showInput());
      click("tv_composer_refresh", v -> generate());
      click("tv_composer_insert", v -> insertResult());
      choices("tv_composer_format", FORMATS);
      choices("tv_composer_tone", TONES);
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
      int keyboardHeight = keyboard.getHeight();
      if (keyboardHeight <= 0) keyboardHeight = Math.round(220 * root.getResources().getDisplayMetrics().density);
      int composerHeight = composer.getLayoutParams().height;
      // The source XML already anchors Composer above clLayKeyboard. Keep
      // MainKeyboardView attached: its source onAttachedToWindow adds a popup
      // child and cannot safely be detached/reparented during active input.
      keyboard.setVisibility(View.VISIBLE);
      typingMinimumHeight = composerHeight + keyboardHeight;
      composerContainer.setMinimumHeight(typingMinimumHeight);
      ime.getClass().getMethod("OooO0oo").invoke(ime);
      composer.setVisibility(View.VISIBLE);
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
      if (composerContainer != null) composerContainer.setMinimumHeight(composer.getLayoutParams().height);
      ime.getClass().getMethod("OooO0oo").invoke(ime);
      if (composer != null && openedEditor == ime.getCurrentInputEditorInfo() && !sensitiveEditor())
        composer.setVisibility(View.VISIBLE);
    } catch (Exception error) { Log.e("LumaAi", "Could not restore the external editor", error); }
    typing = false;
    typingMinimumHeight = 0;
    previousInternalConnection = null;
    previousInternalEditor = null;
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
    generatedText = null;
    View result = view("tv_composer_result");
    if (result instanceof TextView) ((TextView) result).setText("");
    for (String state : new String[] {"loading", "output", "no_internet", "limit", "error"})
      visible("con_composer_" + state + "_state", false);
    visible("con_composer_input_state", true);
  }

  private void failure(String message) {
    endTyping();
    visible("clLayKeyboard", false);
    showInput();
    visible("con_composer_input_state", false);
    visible("con_composer_error_state", true);
    View title = view("tv_composer_error_title");
    if (title instanceof TextView) ((TextView) title).setText("No AI result");
    View retry = view("tv_composer_retry_error");
    if (retry instanceof TextView) ((TextView) retry).setText("Edit draft");
    View hint = view("tv_composer_error_hint");
    if (hint instanceof TextView)
      ((TextView) hint).setText(message);
  }

  private String selection(String name, String fallback) {
    View value = view(name);
    String label = value instanceof TextView ? ((TextView) value).getText().toString() : "";
    // The source localizes its default labels (for example मानक / विनम्र).
    // The owned endpoint accepts stable protocol values, never translated UI text.
    String[] allowed = "tv_composer_format".equals(name) ? FORMATS : TONES;
    for (String option : allowed) if (option.equals(label)) return option;
    return fallback;
  }

  private void generate() {
    if (sending || sensitiveEditor() || openedEditor != serviceInfo(ime)) return;
    View field = view("et_composer_input");
    String input = field instanceof EditText ? ((EditText) field).getText().toString().trim() : "";
    if (input.isEmpty() || input.length() > AiService.MAX_TEXT) {
      if (field instanceof EditText) ((EditText) field).setError("Enter 1–4000 characters.");
      return;
    }
    final AiService client;
    try { client = AiService.configured(root.getContext()); }
    catch (Exception error) { failure("AI service configuration is invalid. Your text has not been sent."); return; }
    if (client == null) { failure("AI service is not set up yet. Your text has not been sent. Return to your draft and try again after setup."); return; }
    endTyping();
    visible("clLayKeyboard", false);
    showInput(); visible("con_composer_input_state", false); visible("con_composer_loading_state", true);
    final int version = ++requestVersion;
    final EditorInfo editor = openedEditor;
    String format = selection("tv_composer_format", "Standard");
    String tone = selection("tv_composer_tone", "Polite");
    request = client; sending = true;
    new Thread(() -> {
      String answer = null;
      String problem = null;
      try { answer = client.compose(input, format, tone); }
      catch (AiService.Failure error) { problem = AiService.message(error.code); }
      catch (Exception error) { problem = AiService.message("connection"); }
      final String result = answer;
      final String error = problem;
      root.post(() -> {
        if (version != requestVersion || editor != serviceInfo(ime) || sensitiveEditor()
            || composer == null || !composer.isShown()) return;
        request = null; sending = false;
        if (error != null) { failure(error); return; }
        showResult(result);
      });
    }, "LumaComposerRequest").start();
  }

  private void showResult(String result) {
    if (sensitiveEditor() || openedEditor != serviceInfo(ime) || composer == null || !composer.isShown()) return;
    if (result == null || result.trim().isEmpty() || result.length() > 8000) {
      failure(AiService.message("invalid_response")); return;
    }
    endTyping(); visible("clLayKeyboard", false);
    showInput(); visible("con_composer_input_state", false); visible("con_composer_output_state", true);
    generatedText = result.trim();
    View output = view("tv_composer_result");
    if (output instanceof TextView) ((TextView) output).setText(generatedText);
  }

  private void insertResult() {
    View result = view("tv_composer_result");
    InputConnection connection = ime.getCurrentInputConnection();
    if (!sensitiveEditor() && openedEditor == serviceInfo(ime) && generatedText != null
        && result instanceof TextView && connection != null && ((TextView) result).length() > 0) {
      if (connection.commitText(generatedText, 1)) close();
      else android.widget.Toast.makeText(root.getContext(), "Could not insert here. Your result is still available.",
          android.widget.Toast.LENGTH_LONG).show();
    }
  }

  private void close() {
    requestVersion++;
    if (request != null) request.cancel();
    request = null; sending = false;
    generatedText = null;
    View result = view("tv_composer_result");
    if (result instanceof TextView) ((TextView) result).setText("");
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
