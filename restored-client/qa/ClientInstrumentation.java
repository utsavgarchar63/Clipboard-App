package com.lumakeys.qa;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Same-signature test APK; no test hooks or exported QA activities in the client. */
public final class ClientInstrumentation extends Instrumentation {
  private volatile Activity resumed;
  private File output;

  @Override
  public void callActivityOnResume(Activity activity) {
    super.callActivityOnResume(activity);
    resumed = activity;
  }

  @Override
  public void onCreate(Bundle arguments) {
    super.onCreate(arguments);
    start();
  }

  @Override
  public void onStart() {
    Bundle result = new Bundle();
    JSONArray checks = new JSONArray();
    try {
      output = new File(getTargetContext().getExternalFilesDir(null), "client-qa");
      if (!output.isDirectory() && !output.mkdirs())
        throw new IllegalStateException("Could not create test evidence directory");
      AccessibilityServiceInfo info = getUiAutomation().getServiceInfo();
      info.flags |=
          AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
              | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
      getUiAutomation().setServiceInfo(info);
      String[][] screens = {
        {"home", "com.grow.fotoaikeyboard.activity.HomeActivity"},
        {"settings", "com.grow.fotoaikeyboard.presentation.setting.SettingActivity"},
        {"typing", "com.grow.fotoaikeyboard.presentation.setting.SettingTypingActivity"},
        {"preferences", "com.grow.fotoaikeyboard.presentation.setting.SettingPreferencesActivity"},
        {
          "languages",
          "com.grow.fotoaikeyboard.presentation.setting.keyboardLanguage.latestFlow.KbLanguageActivity"
        },
        {
          "emoji-style",
          "com.grow.fotoaikeyboard.presentation.emojiStyle.activity.EmojiStyleActivity"
        },
        {"diy", "com.grow.diy.presentation.diy.ui.DIYActivity"},
        {"keyboard", "com.grow.diy.presentation.diy.ui.TestKeyboardActivity"}
      };
      for (String[] screen : screens) {
        JSONObject check = new JSONObject();
        check.put("screen", screen[0]);
        check.put("class", screen[1]);
        write("progress.json", checks.toString(2));
        write("started-screen.txt", screen[1]);
        Activity activity = null;
        try {
          Class<?> target = Class.forName(screen[1], true, getTargetContext().getClassLoader());
          Intent intent =
              new Intent(getTargetContext(), target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          startActivitySync(intent);
          activity = await(screen[1]);
          if (screen[0].equals("keyboard")) {
            Activity editorActivity = activity;
            runOnMainSync(
                () -> {
                  int id =
                      getTargetContext()
                          .getResources()
                          .getIdentifier("etTest", "id", getTargetContext().getPackageName());
                  EditText field = editorActivity.findViewById(id);
                  if (field != null) {
                    field.setText("Make every tap yours.");
                    field.setSelection(field.length());
                    field.requestFocus();
                    ((InputMethodManager) getTargetContext().getSystemService("input_method"))
                        .showSoftInput(field, InputMethodManager.SHOW_IMPLICIT);
                  }
                });
            long until = SystemClock.uptimeMillis() + 15000;
            while (SystemClock.uptimeMillis() < until && !ownImeVisible()) SystemClock.sleep(100);
          }
          SystemClock.sleep(1800);
          capture(screen[0]);
          if (screen[0].equals("keyboard")) {
            String imePackage = "";
            for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
              AccessibilityNodeInfo root = window.getRoot();
              if (window.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD && root != null)
                imePackage = String.valueOf(root.getPackageName());
            }
            check.put("ime_package", imePackage);
            check.put(
                "own_keyboard_visible", getTargetContext().getPackageName().equals(imePackage));
          }
          check.put("opened", true);
          check.put("note", "Screen opening and capture only; not a full feature acceptance test");
        } catch (Throwable error) {
          check.put("opened", false);
          check.put("error", android.util.Log.getStackTraceString(error));
          capture(screen[0] + "-failure");
        } finally {
          if (activity != null) {
            Activity done = activity;
            runOnMainSync(done::finish);
          }
        }
        checks.put(check);
        write("screens.json", checks.toString(2));
      }
      result.putString(
          "stream",
          "Client screen inspection saved to " + output + "\n" + checks.toString(2) + "\n");
      finish(Activity.RESULT_OK, result);
    } catch (Throwable error) {
      result.putString("stream", "FAIL: " + android.util.Log.getStackTraceString(error));
      finish(Activity.RESULT_CANCELED, result);
    }
  }

  private Activity await(String className) {
    long until = SystemClock.uptimeMillis() + 15000;
    while (SystemClock.uptimeMillis() < until) {
      Activity current = resumed;
      if (current != null
          && !current.isDestroyed()
          && current.getClass().getName().equals(className)
          && current.hasWindowFocus()) return current;
      SystemClock.sleep(100);
    }
    throw new AssertionError("Activity did not gain focus: " + className);
  }

  private boolean ownImeVisible() {
    for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
      AccessibilityNodeInfo root = window.getRoot();
      if (window.getType() == AccessibilityWindowInfo.TYPE_INPUT_METHOD
          && root != null
          && getTargetContext()
              .getPackageName()
              .contentEquals(root.getPackageName() == null ? "" : root.getPackageName()))
        return true;
    }
    return false;
  }

  private void capture(String name) throws Exception {
    Bitmap bitmap = getUiAutomation().takeScreenshot();
    if (bitmap != null) {
      try (FileOutputStream stream = new FileOutputStream(new File(output, name + ".png"))) {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream);
      }
      bitmap.recycle();
    }
    JSONArray windows = new JSONArray();
    for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
      JSONObject item = new JSONObject();
      item.put("type", window.getType());
      JSONArray nodes = new JSONArray();
      visit(window.getRoot(), nodes);
      item.put("nodes", nodes);
      windows.put(item);
    }
    write(name + "-windows.json", windows.toString(2));
  }

  private void visit(AccessibilityNodeInfo node, JSONArray nodes) throws Exception {
    if (node == null) return;
    JSONObject item = new JSONObject();
    item.put("text", String.valueOf(node.getText()));
    item.put("description", String.valueOf(node.getContentDescription()));
    item.put("id", node.getViewIdResourceName());
    item.put("clickable", node.isClickable());
    item.put("package", String.valueOf(node.getPackageName()));
    android.graphics.Rect bounds = new android.graphics.Rect();
    node.getBoundsInScreen(bounds);
    item.put("bounds", bounds.toShortString());
    nodes.put(item);
    for (int i = 0; i < node.getChildCount(); i++) visit(node.getChild(i), nodes);
  }

  private void write(String name, String text) throws Exception {
    try (FileOutputStream stream = new FileOutputStream(new File(output, name))) {
      stream.write(text.getBytes(StandardCharsets.UTF_8));
    }
  }
}
