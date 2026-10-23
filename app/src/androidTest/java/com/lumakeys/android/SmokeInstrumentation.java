package com.lumakeys.android;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.accessibility.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

/** Dependency-free end-to-end tests against the installed IME on an isolated emulator. */
public final class SmokeInstrumentation extends Instrumentation {
  @Override
  public void onCreate(Bundle args) {
    super.onCreate(args);
    start();
  }

  @Override
  public void onStart() {
    Bundle result = new Bundle();
    Activity activity = null;
    try {
      AccessibilityServiceInfo info = getUiAutomation().getServiceInfo();
      info.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
      getUiAutomation().setServiceInfo(info);
      Prefs prefs = new Prefs(getTargetContext());
      prefs.style("Bold");
      prefs.theme("ocean");
      Intent intent =
          new Intent(getTargetContext(), SandboxActivity.class)
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      activity = startActivitySync(intent);
      final Activity target = activity;
      EditText editor = target.findViewById(SandboxActivity.EDITOR_ID);
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      click("a");
      assertText(editor, "𝐚");
      click("Delete");
      assertText(editor, "");
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "A👩‍💻");
      click("Delete");
      assertText(editor, "A");
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "e\u0301");
      click("Delete");
      assertText(editor, "");
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "replace");
      runOnMainSync(() -> editor.setSelection(0, 7));
      click("b");
      assertText(editor, "𝐛");
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, "");
      click("a");
      assertText(editor, "a");
      setEditor(
          editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
      click("b");
      assertText(editor, "b");
      setEditor(editor, InputType.TYPE_CLASS_NUMBER, "");
      click("7");
      assertText(editor, "7");
      prefs.style("Original");
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      click("Emoji");
      click("😀");
      assertText(editor, "😀");
      click("Delete");
      assertText(editor, "");
      result.putString(
          "stream",
          "PASS: styled insertion, supplementary/ZWJ/combining deletion, selection replacement,"
              + " password/email plain text, numeric layout, emoji insertion.\n");
      result.putInt("passed", 9);
      finish(Activity.RESULT_OK, result);
    } catch (Throwable error) {
      result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(error));
      finish(Activity.RESULT_CANCELED, result);
    } finally {
      if (activity != null) {
        Activity done = activity;
        runOnMainSync(done::finish);
      }
      new Prefs(getTargetContext()).style("Original");
    }
  }

  private void setEditor(EditText editor, int type, String text) {
    runOnMainSync(
        () -> {
          editor.setInputType(type);
          editor.setText(text);
          editor.setSelection(editor.length());
          editor.requestFocus();
          InputMethodManager im =
              (InputMethodManager)
                  getTargetContext().getSystemService(Context.INPUT_METHOD_SERVICE);
          im.restartInput(editor);
          im.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT);
        });
    waitForIdleSync();
    SystemClock.sleep(750);
  }

  private void assertText(EditText editor, String expected) {
    waitForIdleSync();
    String[] value = new String[1];
    runOnMainSync(() -> value[0] = editor.getText().toString());
    if (!expected.equals(value[0]))
      throw new AssertionError("Expected " + expected + "; received " + value[0]);
  }

  private void click(String description) {
    long deadline = SystemClock.uptimeMillis() + 5000;
    while (SystemClock.uptimeMillis() < deadline) {
      for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
        AccessibilityNodeInfo match = find(window.getRoot(), description);
        if (match != null) {
          if (!match.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            throw new AssertionError("Click rejected: " + description);
          waitForIdleSync();
          SystemClock.sleep(180);
          return;
        }
      }
      SystemClock.sleep(100);
    }
    throw new AssertionError("Could not find keyboard key: " + description);
  }

  private AccessibilityNodeInfo find(AccessibilityNodeInfo node, String description) {
    if (node == null) return null;
    if (description.contentEquals(
            node.getContentDescription() == null ? "" : node.getContentDescription())
        && node.isClickable()) return node;
    for (int i = 0; i < node.getChildCount(); i++) {
      AccessibilityNodeInfo found = find(node.getChild(i), description);
      if (found != null) return found;
    }
    return null;
  }
}
