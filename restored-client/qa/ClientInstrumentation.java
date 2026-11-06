package com.lumakeys.qa;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.InputType;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import org.json.JSONArray;
import org.json.JSONObject;

/** Same-signature test APK; no test hooks or exported QA activities in the client. */
public final class ClientInstrumentation extends Instrumentation {
  private volatile Activity resumed;
  private File output;
  private String scope="full";
  private final JSONArray brandingChecks = new JSONArray();

  @Override
  public void callActivityOnResume(Activity activity) {
    super.callActivityOnResume(activity);
    resumed = activity;
  }

  @Override
  public void onCreate(Bundle arguments) {
    super.onCreate(arguments);
    if(arguments!=null) scope=arguments.getString("scope","full");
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
      JSONObject device = new JSONObject();
      device.put("sdk", android.os.Build.VERSION.SDK_INT);
      android.content.pm.PackageInfo packageInfo = getTargetContext().getPackageManager().getPackageInfo(
          getTargetContext().getPackageName(), 0);
      device.put("version_code", packageInfo.getLongVersionCode());
      device.put("version_name", packageInfo.versionName);
      device.put("supported_abis", new JSONArray(java.util.Arrays.asList(android.os.Build.SUPPORTED_ABIS)));
      device.put("process_64bit", android.os.Process.is64Bit());
      device.put("native_library_directory", getTargetContext().getApplicationInfo().nativeLibraryDir);
      device.put("page_size", android.system.Os.sysconf(android.system.OsConstants._SC_PAGESIZE));
      write("device-context.json", device.toString(2));
      write("ai-transport-acceptance.json", AiTransportChecks.run(getTargetContext()).toString(2));
      AccessibilityServiceInfo info = getUiAutomation().getServiceInfo();
      info.flags |=
          AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS
              | AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS;
      getUiAutomation().setServiceInfo(info);
      if("view-lifecycle".equals(scope)) {
        viewLifecycleAcceptance();
        result.putString("stream","Native keyboard detach/reattach checks passed.");
        finish(Activity.RESULT_OK,result);return;
      }
      if("typing-stability".equals(scope)) {
        viewLifecycleAcceptance();
        typingStabilityAcceptance();
        result.putString("stream","Typing stability checks passed; synthetic text only.");
        finish(Activity.RESULT_OK,result);return;
      }
      // Exercise the reported input regressions first. Stop with their evidence
      // on failure instead of spending minutes on unrelated catalog navigation.
      keyboardAiPanel();
      gifTypingAcceptance();
      for (String report : new String[] {"keyboard-ai-acceptance.json", "gif-typing-acceptance.json"}) {
        JSONObject inputCheck = new JSONObject(new String(java.nio.file.Files.readAllBytes(
            new File(output, report).toPath()), StandardCharsets.UTF_8));
        if (!inputCheck.optBoolean("passed")) {
          result.putString("stream", "FAIL: input regression; inspect " + report);
          finish(Activity.RESULT_CANCELED, result); return;
        }
      }
      premiumCatalogAcceptance();
      JSONArray premiumChecks = new JSONArray(new String(java.nio.file.Files.readAllBytes(
          new File(output, "premium-acceptance.json").toPath()), StandardCharsets.UTF_8));
      if (premiumChecks.length() != 2) throw new AssertionError("Incomplete Premium checks");
      for (int index = 0; index < premiumChecks.length(); index++) {
        if (!premiumChecks.getJSONObject(index).optBoolean("passed")) {
          result.putString("stream", "FAIL: inspect premium-acceptance.json");
          finish(Activity.RESULT_CANCELED, result); return;
        }
      }
      fontKeyboardAcceptance();
      JSONObject fontCheck = new JSONObject(new String(java.nio.file.Files.readAllBytes(
          new File(output, "font-acceptance.json").toPath()), StandardCharsets.UTF_8));
      if (!fontCheck.optBoolean("passed")) {
        result.putString("stream", "FAIL: inspect font-acceptance.json");
        finish(Activity.RESULT_CANCELED, result); return;
      }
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
          // The recovered UI has continuously animated views. startActivitySync
          // waits for global UI idleness indefinitely; observe resumed/focused
          // activity state instead so the test has an explicit deadline.
          runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
          activity = await(screen[1]);
          if (screen[0].equals("diy")) {
            long until = SystemClock.uptimeMillis() + 12000;
            JSONObject state = diyAssets(activity);
            while ((!state.optBoolean("normal_key_bitmap_loaded")
                    || !state.optBoolean("bundled_diy_complete"))
                && SystemClock.uptimeMillis() < until) {
              SystemClock.sleep(200);
              state = diyAssets(activity);
            }
            check.put("diy_assets", state);
            check.put("diy_catalog", inspectDiyCatalog(activity));
            check.put("diy_tabs", inspectDiyTabs(activity));
          }
          if (screen[0].equals("keyboard")) {
            check.put("template", templateState());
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
          inspectBranding(activity, screen[0]);
          if (screen[0].equals("home")) inspectCatalogs(activity);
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
            if (getTargetContext().getPackageName().equals(imePackage)) keyboardChecks(activity);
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
      // Check the fresh-install Classic template before either owned theme changes selection.
      myThemesAcceptance();
      JSONObject ownedCheck = new JSONObject(new String(java.nio.file.Files.readAllBytes(
          new File(output, "my-themes-acceptance.json").toPath()), StandardCharsets.UTF_8));
      if (!ownedCheck.optBoolean("passed")) {
        result.putString("stream", "FAIL: inspect my-themes-acceptance.json");
        finish(Activity.RESULT_CANCELED, result); return;
      }
      thumbnailNavigation();
      themeFlow();
      themeFlow("67c5aa2c84bf7a4b625f3640", "happy_easter", "licensed-theme-acceptance.json", "licensed-", true);
      diySaveFlow();
      stickerPackFlow();
      localKeyboardPanels();
      searchAcceptance();
      expressiveKeyboardAcceptance();
      aboutIdentityAcceptance();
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
    Activity last = resumed;
    throw new AssertionError("Activity did not gain focus: " + className
        + "; last resumed=" + (last == null ? "none" : last.getClass().getName())
        + "; focused=" + (last != null && last.hasWindowFocus()));
  }

  private View activityView(Activity activity, String name) {
    return activity.findViewById(getTargetContext().getResources().getIdentifier(
        name, "id", getTargetContext().getPackageName()));
  }

  private void visibleLabels(View view, java.util.List<String> labels) {
    if (view == null || !view.isShown()) return;
    if (view instanceof android.widget.TextView) labels.add(((android.widget.TextView) view).getText().toString());
    if (view.getContentDescription() != null) labels.add(view.getContentDescription().toString());
    if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
      visibleLabels(((ViewGroup) view).getChildAt(i), labels);
  }

  private void inspectBranding(Activity activity, String screen) throws Exception {
    java.util.ArrayList<String> labels = new java.util.ArrayList<>();
    runOnMainSync(() -> visibleLabels(activity.getWindow().getDecorView(), labels));
    JSONArray reference = new JSONArray();
    for (String value : labels) if (java.util.regex.Pattern.compile("(?i)(foto|photo)[ _-]*ai").matcher(value).find())
      reference.put(value);
    JSONObject check = new JSONObject(); check.put("screen", screen);
    check.put("visible_labels_checked", labels.size()); check.put("reference_brand_labels", reference);
    check.put("passed", reference.length() == 0); brandingChecks.put(check);
    write("branding-acceptance.json", brandingChecks.toString(2));
    if (reference.length() != 0) throw new AssertionError("Reference branding remains on " + screen + ": " + reference);
  }

  private void aboutIdentityAcceptance() throws Exception {
    Activity activity = null;
    JSONObject check = new JSONObject();
    try {
      String name = "com.grow.fotoaikeyboard.presentation.setting.SettingAboutUsActivity";
      Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      activity = await(name);
      Activity about = activity;
      java.util.ArrayList<String> labels = new java.util.ArrayList<>();
      runOnMainSync(() -> visibleLabels(about.getWindow().getDecorView(), labels));
      android.content.pm.PackageInfo identity = getTargetContext().getPackageManager().getPackageInfo(getTargetContext().getPackageName(), 0);
      String expected = identity.versionName + " (" + identity.getLongVersionCode() + ")";
      if (!labels.toString().contains(expected)) throw new AssertionError("About does not identify " + expected + ": " + labels);
      String label = getTargetContext().getApplicationInfo().loadLabel(getTargetContext().getPackageManager()).toString();
      if (!label.equals("Luma Keyboard")) throw new AssertionError("Wrong application label: " + label);
      inspectBranding(about, "about");
      capture("about-luma"); check.put("passed", true); check.put("app_label", label); check.put("version_display_matches", true);
    } catch (Throwable error) {
      check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
      capture("about-luma-failure");
    } finally {
      write("about-identity-acceptance.json", check.toString(2));
      if (activity != null) { Activity done = activity; runOnMainSync(done::finish); }
    }
  }

  private void premiumCatalogAcceptance() throws Exception {
    JSONArray checks = new JSONArray();
    for (boolean offline : new boolean[] {false, true}) {
      Activity activity = null;
      JSONObject check = new JSONObject(); check.put("offline", offline);
      java.util.Map<String, Bitmap> expectedPreviews = new java.util.HashMap<>();
      try {
        shell("cmd connectivity airplane-mode " + (offline ? "enable" : "disable"));
        shell("svc wifi " + (offline ? "disable" : "enable"));
        shell("svc data " + (offline ? "disable" : "enable"));
        String name = "com.grow.fotoaikeyboard.activity.HomeActivity";
        Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
        activity = await(name);
        Activity home = activity;
        // The actual top crown must route to the free collection, not a paywall.
        SystemClock.sleep(1000);
        tapView(activityView(home, "ivPremium"));
        int[] count = {-1};
        int[] sharp = {0};
        Throwable[] previewFailure = new Throwable[1];
        long until = SystemClock.uptimeMillis() + 10000;
        do {
          runOnMainSync(() -> {
            try {
              View grid = activityView(home, "rvThemes");
              Object adapter = grid.getClass().getMethod("getAdapter").invoke(grid);
              count[0] = adapter == null ? -1 : (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
              sharp[0] = verifiedThemePreviews(grid, expectedPreviews);
            } catch (Throwable error) { previewFailure[0] = error; }
          });
          if (previewFailure[0] != null) throw new Exception("Cannot inspect visible theme previews", previewFailure[0]);
          if (count[0] == 24 && sharp[0] >= 6) break;
          SystemClock.sleep(150);
        } while (SystemClock.uptimeMillis() < until);
        if (count[0] != 24) throw new AssertionError("Premium should show 20 licensed and 4 existing free designs, got " + count[0]);
        if (sharp[0] < 6) throw new AssertionError("Premium thumbnails did not finish loading: " + sharp[0]);
        check.put("collection_records", count[0]);
        check.put("grid_resolution_previews", sharp[0]);
        check.put("visible_previews_match_catalog_assets", true);
        JSONArray licensedIds = assetJson("luma_free_themes.json").getJSONArray("theme_ids");
        java.util.Set<String> licensed = new java.util.HashSet<>();
        for (int i = 0; i < licensedIds.length(); i++) licensed.add(licensedIds.getString(i));
        try (java.io.InputStream input = getTargetContext().getAssets().open("themes_static.json")) {
          java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
          byte[] buffer = new byte[8192]; int size;
          while ((size = input.read(buffer)) != -1) bytes.write(buffer, 0, size);
          JSONArray records = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8)).getJSONArray("data");
          int free = 0;
          for (int i = 0; i < records.length(); i++) {
            JSONObject record = records.getJSONObject(i);
            if (!record.getJSONArray("category").toString().contains("65d48ce3a7a2e90d9190ccdf")) continue;
            if (record.optBoolean("isPremium") || record.optBoolean("isAdminPremium") || record.optBoolean("isFreeDailyPaid"))
              throw new AssertionError("Licensed design is still paywalled: " + record.getString("_id"));
            if (licensed.contains(record.getString("_id"))) free++;
          }
          if (free != 20) throw new AssertionError("Expected 20 free licensed designs, got " + free);
          check.put("licensed_free_records", free);
          check.put("source_premium_records", free);
        }
        check.put("crown_opens_free_collection", true);
        check.put("purchases_or_entitlements_simulated", false);
        check.put("passed", true);
        capture("premium-catalog-" + (offline ? "offline" : "online"));
      } catch (Throwable error) {
        check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
        capture("premium-catalog-failure");
      } finally {
        for (Bitmap preview : expectedPreviews.values()) preview.recycle();
        checks.put(check); write("premium-acceptance.json", checks.toString(2));
        if (activity != null) { Activity done = activity; runOnMainSync(done::finish); }
      }
    }
    shell("cmd connectivity airplane-mode disable"); shell("svc wifi enable"); shell("svc data enable");
  }

  private JSONObject assetJson(String name) throws Exception {
    try (java.io.InputStream input = getTargetContext().getAssets().open(name)) {
      java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
      byte[] buffer = new byte[8192]; int size;
      while ((size = input.read(buffer)) != -1) bytes.write(buffer, 0, size);
      return new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
    }
  }

  private AccessibilityNodeInfo described(AccessibilityNodeInfo node, String description) {
    if (node == null || !node.isVisibleToUser()) return null;
    if (node.getContentDescription() != null && description.contentEquals(node.getContentDescription())) return node;
    for (int index = 0; index < node.getChildCount(); index++) {
      AccessibilityNodeInfo found = described(node.getChild(index), description);
      if (found != null) return found;
    }
    return null;
  }

  private AccessibilityNodeInfo recipient() {
    for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
      AccessibilityNodeInfo found = described(window.getRoot(), "qa-gif-recipient");
      if (found != null) return found;
    }
    return null;
  }

  private void gifTypingAcceptance() throws Exception {
    JSONObject check = new JSONObject();
    try {
      Intent intent = new Intent().setClassName("com.lumakeys.android.restored.test", "com.lumakeys.qa.GifEditorActivity")
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      getTargetContext().startActivity(intent);
      long until = SystemClock.uptimeMillis() + 15000;
      boolean ready = false;
      int stable = 0;
      boolean recipientSeen = false, keyboardSeen = false;
      do {
        boolean editorReady = recipient() != null;
        boolean keyboardReady = ownImeVisible();
        recipientSeen |= editorReady; keyboardSeen |= keyboardReady;
        stable = editorReady && keyboardReady ? stable + 1 : 0;
        if (stable >= 2) { ready = true; break; }
        SystemClock.sleep(200);
      } while (SystemClock.uptimeMillis() < until);
      // Do not immediately take a different accessibility snapshot after the
      // successful pair: window trees transiently disappear during IME resize.
      if (!ready) throw new AssertionError("GIF test editor not ready: recipient=" + recipientSeen + ", keyboard=" + keyboardSeen);
      check.put("recipient_and_keyboard_stably_visible", true);
      View letters = keyboardView("ivKeyboard");
      if (letters != null && letters.isShown()) { tapView(letters); SystemClock.sleep(400); }
      tapView(keyboardView("ivMenuSticker")); SystemClock.sleep(600);
      tapView(keyboardView("imageViewGIF")); SystemClock.sleep(800);
      View search = shownKeyboardView("clSearch");
      if (search == null) search = shownKeyboardView("consGifSearch");
      if (search == null || !search.isShown()) throw new AssertionError("GIF search action is missing for a capable recipient");
      tapView(search);
      View input = null;
      until = SystemClock.uptimeMillis() + 8000;
      do {
        input = shownKeyboardView("edtSearchGif");
        if (input instanceof EditText && input.isShown()) break;
        SystemClock.sleep(150);
      } while (SystemClock.uptimeMillis() < until);
      if (!(input instanceof EditText) || !input.isShown()) throw new AssertionError("Source GIF input did not open");
      tapView(input);
      tapKey('h'); tapKey('i');
      String typed = ((EditText) input).getText().toString();
      if (!typed.equalsIgnoreCase("hi")) throw new AssertionError("GIF input keys did not type into search: " + typed);
      AccessibilityNodeInfo external = recipient();
      if (external == null || !"External recipient unchanged".contentEquals(external.getText()))
        throw new AssertionError("GIF search incorrectly modified the external recipient");
      tapKey(-5);
      if (((EditText) input).length() != 1) throw new AssertionError("GIF search delete did not edit its input");
      check.put("actual_search_key_typing_and_delete", true);
      check.put("external_recipient_unchanged", true);
      check.put("real_mime_capable_recipient", true);
      check.put("provider_results_verified", false);
      check.put("passed", true);
      capture("keyboard-gif-typing");
    } catch (Throwable error) {
      check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
      capture("keyboard-gif-failure");
    } finally {
      write("gif-typing-acceptance.json", check.toString(2));
      for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
        AccessibilityNodeInfo close = nodeWithText(window.getRoot(), "Close test editor");
        if (close != null) { Rect bounds = new Rect(); close.getBoundsInScreen(bounds); tapPoint(bounds.exactCenterX(), bounds.exactCenterY()); break; }
      }
    }
  }

  private int searchCount(Activity activity) {
    try {
      Object adapter = activity.getClass().getField("OooOoO").get(activity);
      return adapter == null ? -1 : (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
    } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
  }

  private void awaitSearch(Activity activity, int expected) {
    boolean[] ready = {false};
    long until = SystemClock.uptimeMillis() + 10000;
    do {
      runOnMainSync(() -> {
        View shimmer = activityView(activity, "shimmer_effect");
        View error = activityView(activity, "errorContainer");
        View content = activityView(activity, "inc_theme_container");
        boolean empty = error != null && error.isShown();
        ready[0] = (shimmer == null || !shimmer.isShown()) && (expected == 0
            ? empty && (content == null || !content.isShown())
            : !empty && content != null && content.isShown() && searchCount(activity) == expected);
      });
      if (ready[0]) return;
      SystemClock.sleep(150);
    } while (SystemClock.uptimeMillis() < until);
    throw new AssertionError("Search expected " + expected + " visible results; adapter count=" + searchCount(activity));
  }

  private void searchAcceptance() throws Exception {
    JSONArray checks = new JSONArray();
    for (boolean offline : new boolean[] {false, true}) {
      Activity activity = null;
      JSONObject check = new JSONObject(); check.put("offline", offline);
      JSONArray queries = new JSONArray(); check.put("queries", queries);
      try {
        shell("cmd connectivity airplane-mode " + (offline ? "enable" : "disable"));
        shell("svc wifi " + (offline ? "disable" : "enable"));
        shell("svc data " + (offline ? "disable" : "enable"));
        String name = "com.grow.fotoaikeyboard.presentation.search.SearchActivity";
        Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
        activity = await(name);
        Activity search = activity;
        awaitSearch(search, assetJson("themes_static.json").getJSONArray("data").length());
        EditText field = (EditText) activityView(search, "etSearch");
        for (String[] query : new String[][] {{"  rAmAdAn  ", "4"}, {"black classic", "18"},
            {"#classic", "86"}, {"luma_no_such_theme_92831", "0"}, {"cat", "2"}}) {
          runOnMainSync(() -> field.setText(query[0]));
          awaitSearch(search, Integer.parseInt(query[1]));
          JSONObject item = new JSONObject(); item.put("query", query[0]);
          item.put("expected_results", Integer.parseInt(query[1])); item.put("passed", true); queries.put(item);
        }
        // A newer query must replace an in-flight/debounced older query.
        runOnMainSync(() -> field.setText("luma_no_such_theme_92831"));
        SystemClock.sleep(320);
        runOnMainSync(() -> field.setText("ramadan"));
        awaitSearch(search, 4);
        SystemClock.sleep(500);
        awaitSearch(search, 4);
        check.put("latest_query_wins", true);
        capture("search-results-" + (offline ? "offline" : "online"));
        tapView(activityView(search, "ivClearText"));
        awaitSearch(search, assetJson("themes_static.json").getJSONArray("data").length());
        check.put("clear_restores_catalog", true);
        View[] tag = new View[1];
        runOnMainSync(() -> tag[0] = visibleText(search.getWindow().getDecorView(), "festival"));
        if (tag[0] == null) throw new AssertionError("Recovered festival search-tag chip is missing");
        tapView(tag[0]);
        Activity tagged = await("com.grow.fotoaikeyboard.presentation.themes.view.ThemesHashtagActivity");
        int[] count = {-1};
        long until = SystemClock.uptimeMillis() + 10000;
        do {
          runOnMainSync(() -> {
            try {
              Object adapter = tagged.getClass().getField("OooOoO").get(tagged);
              count[0] = adapter == null ? -1 : (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
            } catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
          });
          if (count[0] == 18) break;
          SystemClock.sleep(150);
        } while (SystemClock.uptimeMillis() < until);
        if (count[0] != 18) throw new AssertionError("Festival chip expected 18 actual filtered themes, got " + count[0]);
        check.put("tag_touch_filtered_results", count[0]);
        capture("search-tag-" + (offline ? "offline" : "online"));
        runOnMainSync(tagged::finish);
        check.put("passed", true);
      } catch (Throwable error) {
        check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
        capture("search-failure-" + (offline ? "offline" : "online"));
      } finally {
        checks.put(check); write("search-acceptance.json", checks.toString(2));
        if (activity != null) { Activity done = activity; runOnMainSync(done::finish); }
      }
    }
    shell("cmd connectivity airplane-mode disable"); shell("svc wifi enable"); shell("svc data enable");
  }

  private void expressiveKeyboardAcceptance() throws Exception {
    JSONArray checks = new JSONArray();
    for (String[] panel : new String[][] {{"kaomoji", "ivKamoji", "tvItemKamojiText"},
        {"text-art", "ivArtMoji", "tvItemMainText"}}) {
      JSONObject check = new JSONObject(); check.put("panel", panel[0]);
      Activity activity = null;
      try {
        String name = "com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
        Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
        activity = await(name);
        EditText editor = (EditText) activityView(activity, "etTest");
        setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
        View letters = keyboardView("ivKeyboard");
        if (letters != null && letters.isShown()) { tapView(letters); SystemClock.sleep(400); }
        tapView(keyboardView("ivMenuSticker"));
        SystemClock.sleep(500);
        tapView(keyboardView(panel[1]));
        java.util.ArrayList<View> cells = new java.util.ArrayList<>();
        int cellId = getTargetContext().getResources().getIdentifier(panel[2], "id", getTargetContext().getPackageName());
        long until = SystemClock.uptimeMillis() + 10000;
        View prior = null; Rect previousBounds = new Rect(); int stable = 0;
        do {
          View root = keyboardRoot(); Rect bounds = new Rect();
          runOnMainSync(() -> { cells.clear(); visibleViews(root, cellId, cells);
            if (!cells.isEmpty()) cells.get(0).getGlobalVisibleRect(bounds); });
          View candidate = cells.isEmpty() ? null : cells.get(0);
          if (candidate != null && candidate == prior && !bounds.isEmpty() && bounds.equals(previousBounds)) stable++;
          else stable = 0;
          if (stable >= 2) break;
          prior=candidate;previousBounds.set(bounds);SystemClock.sleep(100);
        } while (SystemClock.uptimeMillis() < until);
        if (cells.isEmpty()) throw new AssertionError("Original " + panel[0] + " panel has no visible content");
        View cell = cells.get(0);
        String expected = String.valueOf(cell.getClass().getField("OooOOo0").get(cell));
        if (expected.isEmpty() || expected.equals("null")) throw new AssertionError("Empty source expressive-text cell");
        check.put("before_cell_tap", fontState());
        tapView(cell);
        check.put("after_cell_tap", fontState());
        expect(editor, expected);
        SystemClock.sleep(300); expect(editor, expected);
        check.put("actual_source_text", expected); check.put("settled_insert_verified", true);
        capture("keyboard-" + panel[0]);
        letters = keyboardView("ivKeyboard");
        if (letters != null && letters.isShown()) tapView(letters);
        check.put("passed", true);
      } catch (Throwable error) {
        check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
        capture("keyboard-" + panel[0] + "-failure");
      } finally {
        checks.put(check); write("expressive-keyboard-acceptance.json", checks.toString(2));
        if (activity != null) { Activity done = activity; runOnMainSync(done::finish); }
      }
    }
  }

  private View fontChoice(String text) throws Exception {
    View[] choice = new View[1];
    View previous=null;Rect lastBounds=new Rect();int stable=0;
    long until = SystemClock.uptimeMillis() + 8000;
    do {
      View root = keyboardRoot();
      Rect bounds=new Rect();
      runOnMainSync(() -> {
        View target = visibleText(root, text);
        while (target != null && target != root && !target.hasOnClickListeners())
          target = target.getParent() instanceof View ? (View) target.getParent() : null;
        choice[0] = target != null && target.hasOnClickListeners() && target.isEnabled()
            && target.isShown() && target.isAttachedToWindow() && !target.isLayoutRequested()
            && target.getAlpha() >= 0.99f ? target : null;
        if(choice[0]!=null) {
          int[] location=new int[2];choice[0].getLocationOnScreen(location);
          bounds.set(location[0],location[1],location[0]+choice[0].getWidth(),location[1]+choice[0].getHeight());
        }
      });
      // The strip is rebuilt after its async source-data callback and IME
      // resize. A merely visible row can be replaced between DOWN and UP.
      // Await one unchanged, laid-out touch target; selection still uses one tap.
      if(choice[0]!=null && choice[0]==previous && !bounds.isEmpty() && bounds.equals(lastBounds)) stable++;
      else stable=0;
      if(stable>=4) return choice[0];
      previous=choice[0];lastBounds.set(bounds);
      SystemClock.sleep(150);
    } while (SystemClock.uptimeMillis() < until);
    throw new AssertionError("Original font choice is not visible: " + text);
  }

  private void selectFont(String label, String id) throws Exception {
    tapView(fontChoice(label));
    // RecyclerView posts its click callback after touch delivery. Await the
    // selected ID from this one tap, without retrying or waiting for the map.
    long until = SystemClock.uptimeMillis() + 2500;
    JSONObject state = fontState();
    while (!id.equals(state.optString("selected_font_id")) && SystemClock.uptimeMillis() < until) {
      SystemClock.sleep(25); state = fontState();
    }
    if (!id.equals(state.optString("selected_font_id")))
      throw new AssertionError("Single " + label + " tap did not select its source row: " + state);
  }

  private void openFontPanel() throws Exception {
    tapView(keyboardView("ivMenu"));
    SystemClock.sleep(500);
    View[] option = new View[1];
    View root = keyboardRoot();
    runOnMainSync(() -> {
      for (String text : new String[] {"Insta Fonts", "Insta Font", "Fonts"}) {
        option[0] = visibleText(root, text);
        if (option[0] != null) return;
      }
    });
    if (option[0] == null) throw new AssertionError("Source keyboard menu has no visible font action");
    tapView(option[0]);
    SystemClock.sleep(500);
    View onboarding = keyboardView("ivOnboardingInstaFont");
    if (onboarding != null && onboarding.isShown()) { tapView(onboarding); SystemClock.sleep(300); }
  }

  private void fontKeyboardAcceptance() throws Exception {
    JSONObject check = new JSONObject();
    Activity activity = null;
    try {
      String name = "com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      activity = await(name);
      EditText editor = (EditText) activityView(activity, "etTest");
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      View letters = keyboardView("ivKeyboard");
      if (letters != null && letters.isShown()) { tapView(letters); SystemClock.sleep(400); }
      openFontPanel();
      selectFont("ⓒⓘⓡⓒⓛⓔⓢ", "dsvfaddfsda");
      // Exercise the selected style while the source strip is open.
      check.put("before_first_keys", fontState());
      tapKey('a'); tapKey('b');
      check.put("after_first_keys", fontState());
      expect(editor, "ⓐⓑ");
      SystemClock.sleep(300); expect(editor, "ⓐⓑ");
      check.put("source_circles_mapping_inserted", true);
      capture("keyboard-font-circles");
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      tapKey('a'); expect(editor, "ⓐ");
      check.put("selection_survives_input_restart", true);
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, "");
      tapKey('a'); expect(editor, "a");
      check.put("password_remains_plain", true);
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      openFontPanel(); selectFont("Default", "default_instafont_id");
      View close = keyboardView("ivInstaFontBack");
      if (close != null && close.isShown()) tapView(close);
      tapKey('a'); expect(editor, "a");
      check.put("default_restores_plain_typing", true);
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      openFontPanel(); selectFont("ⓒⓘⓡⓒⓛⓔⓢ", "dsvfaddfsda");
      check.put("before_strip_close", fontState());
      close = keyboardView("ivInstaFontBack");
      if (close == null || !close.isShown()) throw new AssertionError("Source font strip close control is missing");
      tapView(close);
      check.put("after_strip_close", fontState());
      tapKey('a');
      check.put("after_strip_close_key", fontState());
      expect(editor, "ⓐ");
      check.put("font_back_preserves_selection", true);
      // ivInstaFontBack is the strip-close action (source click case 14).
      // The full-picker back action (case 11) has different reset semantics.
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "");
      openFontPanel(); selectFont("Default", "default_instafont_id");
      close = keyboardView("ivInstaFontBack");
      if (close != null && close.isShown()) tapView(close);
      tapKey('a'); expect(editor, "a");
      check.put("passed", true);
    } catch (Throwable error) {
      check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
      capture("keyboard-font-failure");
    } finally {
      write("font-acceptance.json", check.toString(2));
      if (activity != null) { Activity done = activity; runOnMainSync(done::finish); }
    }
  }

  private JSONObject fontState() throws Exception {
    JSONObject state = new JSONObject();
    Throwable[] failure = new Throwable[1];
    runOnMainSync(() -> { try {
      Class<?> type = Class.forName("com.grow.fotoaikeyboard.o0oo0Ooo.oO00O0o", true, getTargetContext().getClassLoader());
      Object controller = type.getField("Ooooooo").get(null);
      Object service = type.getField("BsUTWEAMAI").get(controller);
      state.put("font_allowed", service.getClass().getField("OooOoO0").getBoolean(service));
      state.put("internal_editor", service.getClass().getField("OooOoO").getBoolean(service));
      Object mapping = type.getField("OooOoO0").get(controller);
      state.put("mapped_a", mapping instanceof java.util.Map ? String.valueOf(((java.util.Map<?, ?>) mapping).get(97)) : "plain");
      Object adapter = type.getField("OoooO00").get(controller);
      state.put("selected_font_id", adapter == null ? "no adapter" : String.valueOf(adapter.getClass().getField("OooO0OO").get(adapter)));
      Class<?> helper = Class.forName("com.grow.fotoaikeyboard.o0oo0o00.o000000O", true, getTargetContext().getClassLoader());
      state.put("saved_font_id", String.valueOf(helper.getMethod("R7N8DF4OVS", android.content.Context.class).invoke(null, service)));
    } catch (Throwable error) { failure[0] = error; } });
    if (failure[0] != null) throw new Exception("Cannot inspect source font state", failure[0]);
    return state;
  }

  private void myThemesAcceptance() throws Exception {
    JSONObject result = new JSONObject();
    Activity home = null;
    JSONArray packs=assetJson("luma_my_themes.json").getJSONArray("themes");
    int wanted=packs.length();
    int catalogSize=assetJson("themes_static.json").getJSONArray("data").length();
    java.util.Set<String> matched=new java.util.HashSet<>();
    java.util.Set<String> wantedPreviews=new java.util.HashSet<>();
    for(int index=0;index<packs.length();index++)
      wantedPreviews.add("file:///android_asset/offline_previews/"+packs.getJSONObject(index).getString("preview"));
    java.util.Map<String, Bitmap> previews = new java.util.HashMap<>();
    try {
      shell("cmd connectivity airplane-mode enable"); shell("svc wifi disable"); shell("svc data disable");
      String name = "com.grow.fotoaikeyboard.activity.HomeActivity";
      Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      home = await(name); Activity current = home;
      runOnMainSync(() -> activityView(current, "navigation_themes").performClick());
      // Wait for the initial All catalog to bind before taking a category's
      // touch target. An attaching RecyclerView can replace that first holder.
      int[] initial={0}; Throwable[] initialProblem=new Throwable[1];
      long initialUntil=SystemClock.uptimeMillis()+10000;
      do {
        runOnMainSync(() -> {try {
          View grid=activityView(current,"rvThemes");
          Object adapter=grid.getClass().getMethod("getAdapter").invoke(grid);
          initial[0]=adapter==null?0:(Integer)adapter.getClass().getMethod("getItemCount").invoke(adapter);
        } catch(Throwable error) {initialProblem[0]=error;} });
        if(initialProblem[0]!=null) throw new Exception("Cannot await initial Themes catalog",initialProblem[0]);
        if(initial[0]==catalogSize) break;
        SystemClock.sleep(100);
      } while(SystemClock.uptimeMillis()<initialUntil);
      if(initial[0]!=catalogSize) throw new AssertionError("Initial Themes catalog did not bind: "+initial[0]);
      SystemClock.sleep(500);
      View[] chip = new View[1];
      long until = SystemClock.uptimeMillis()+10000;
      do {
        runOnMainSync(() -> {
          View target=visibleText(current.getWindow().getDecorView(), "My Themes");
          while(target!=null && !target.hasOnClickListeners())
            target=target.getParent() instanceof View?(View)target.getParent():null;
          chip[0]=target!=null && target.isShown() && target.isEnabled() && target.getAlpha()>=0.99f?target:null;
        });
        if (chip[0] != null) break;
        SystemClock.sleep(100);
      } while (SystemClock.uptimeMillis()<until);
      if (chip[0] == null) throw new AssertionError("My Themes tab is missing");
      runOnMainSync(() -> chip[0].requestRectangleOnScreen(new Rect(0, 0, chip[0].getWidth(), chip[0].getHeight()), false));
      SystemClock.sleep(400); tapView(chip[0]);
      int[] count={-1}, loaded={0}; Throwable[] problem=new Throwable[1];
      until=SystemClock.uptimeMillis()+20000;
      long nextScroll=SystemClock.uptimeMillis()+800;
      do {
        runOnMainSync(() -> { try {
          View grid=activityView(current,"rvThemes");
          Object adapter=grid.getClass().getMethod("getAdapter").invoke(grid);
          count[0]=(Integer)adapter.getClass().getMethod("getItemCount").invoke(adapter);
          if(count[0]==wanted) verifiedThemePreviews(grid,previews,matched);
          matched.retainAll(wantedPreviews);
          loaded[0]=matched.size();
        } catch(Throwable error) {problem[0]=error;} });
        if(problem[0]!=null) throw new Exception("My Themes grid inspection failed",problem[0]);
        if(count[0]==wanted && loaded[0]==wanted) break;
        if(count[0]==wanted && SystemClock.uptimeMillis()>=nextScroll) {
          runOnMainSync(() -> { View grid=activityView(current,"rvThemes");grid.scrollBy(0,Math.max(200,grid.getHeight()/2)); });
          nextScroll=SystemClock.uptimeMillis()+600;
        }
        SystemClock.sleep(100);
      } while(SystemClock.uptimeMillis()<until);
      result.put("observed_grid_items",count[0]);result.put("observed_matching_previews",loaded[0]);
      if(count[0]!=wanted || loaded[0]!=wanted) throw new AssertionError("All owned theme previews did not load: items="+count[0]+", matching="+loaded[0]);
      capture("my-themes-tab-bottom");
      runOnMainSync(() -> activityView(current,"rvThemes").scrollBy(0,-100000));
      SystemClock.sleep(500);
      // A decoded drawable can be bound before SurfaceFlinger presents the
      // next frame. Wait for two real frame callbacks before a store capture.
      java.util.concurrent.CountDownLatch frames=new java.util.concurrent.CountDownLatch(1);
      runOnMainSync(() -> current.getWindow().getDecorView().postOnAnimation(() ->
          current.getWindow().getDecorView().postOnAnimation(frames::countDown)));
      if(!frames.await(5,java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("My Themes frame was not presented");
      SystemClock.sleep(150);
      result.put("tab_items",count[0]); result.put("previews_match_pack_assets",loaded[0]);
      result.put("offline",true); capture("my-themes-tab");
      runOnMainSync(current::finish);home=null;
      JSONArray flows=new JSONArray();
      for(int index=0;index<packs.length();index++) {
        JSONObject item=packs.getJSONObject(index);String prefix="owned-"+item.getString("folder")+"-";
        String report=prefix+"acceptance.json";
        themeFlow(item.getString("id"),item.getString("folder"),report,prefix,false,true);
        JSONArray checks=new JSONArray(new String(java.nio.file.Files.readAllBytes(new File(output,report).toPath()),StandardCharsets.UTF_8));
        if(checks.length()!=5) throw new AssertionError("Incomplete owned theme Apply checks: "+item.getString("name"));
        for(int check=0;check<checks.length();check++)
          if(!checks.getJSONObject(check).optBoolean("passed")) throw new AssertionError("Owned theme Apply/typing failed: "+checks);
        JSONObject flow=new JSONObject();flow.put("id",item.getString("id"));flow.put("name",item.getString("name"));
        flow.put("installed_files",item.getInt("files"));flow.put("offline_apply_and_typing",true);flows.put(flow);
        flow.put("toolbar_contrast_verified",true);
      }
      result.put("themes",flows);result.put("passed",true);
    } catch(Throwable error) {
      result.put("passed",false);result.put("error",android.util.Log.getStackTraceString(error));capture("my-themes-failure");
    } finally {
      for(Bitmap preview:previews.values()) preview.recycle();
      write("my-themes-acceptance.json",result.toString(2));
      if(home!=null){Activity done=home;runOnMainSync(done::finish);}
      shell("cmd connectivity airplane-mode disable");shell("svc wifi enable");shell("svc data enable");
    }
  }

  private void themeFlow() throws Exception {
    themeFlow("67985da8e78891c5389666a4", "ramadan_theme", "theme-acceptance.json", "", false);
  }

  private void themeFlow(String id, String selectedName, String reportName, String prefix, boolean licensed) throws Exception {
    themeFlow(id,selectedName,reportName,prefix,licensed,false);
  }

  private void themeFlow(String id, String selectedName, String reportName, String prefix, boolean licensed, boolean bundled) throws Exception {
    JSONArray checks = new JSONArray();
    Activity detail = null;
    try {
      String detailClass = "com.grow.fotoaikeyboard.presentation.theme_details.views.ThemeDetailsActivity";
      Class<?> target = Class.forName(detailClass, true, getTargetContext().getClassLoader());
      Intent intent = new Intent(getTargetContext(), target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      intent.putExtra("themeId", id);
      // Start each independent download case from the focused Home screen.
      // Apply can leave its own playground below the explicit typing recipient;
      // finish() is asynchronous, so a new app-context launch can otherwise race
      // that activity's resume and Android's background-start restrictions.
      String homeClass = "com.grow.fotoaikeyboard.activity.HomeActivity";
      Intent homeIntent = new Intent(getTargetContext(), Class.forName(homeClass, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(homeIntent); });
      Activity home = await(homeClass);
      runOnMainSync(() -> { resumed = null; home.startActivity(intent); });
      detail = await(detailClass);
      Activity current = detail;
      long until = SystemClock.uptimeMillis() + 20000;
      while (SystemClock.uptimeMillis() < until && detail.getClass().getField("Oooo00o").get(detail) == null)
        SystemClock.sleep(150);
      Object metadata = detail.getClass().getField("Oooo00o").get(detail);
      if (metadata == null) throw new AssertionError("Theme details did not load from the bundled catalog");
      if (licensed || bundled) {
        if (!Boolean.FALSE.equals(metadata.getClass().getMethod("isPremium").invoke(metadata)))
          throw new AssertionError("Licensed theme detail still requires Premium");
        addFlowCheck(checks, bundled ? "owned bundled design is free in detail metadata" : "licensed source design is free in detail metadata", true);
      }
      awaitThemeReady(detail);
      addFlowCheck(checks, "selected theme metadata loaded", true);
      capture(prefix + "theme-detail");
      Object binding = detail.getClass().getField("OooOo0o").get(detail);
      Object downloaded = null;
      if (bundled) {
        until = SystemClock.uptimeMillis()+15000;
        while(SystemClock.uptimeMillis()<until) {
          downloaded=detail.getClass().getField("Oooo0o").get(detail);
          if(downloaded!=null) break;
          SystemClock.sleep(100);
        }
        if(downloaded==null) throw new AssertionError("Bundled theme was not installed and registered offline");
      } else {
      Object downloadBinding = binding.getClass().getField("OyIbF7L6XB").get(binding);
      View download = (View) downloadBinding.getClass().getField("eyd3OXAZgV").get(downloadBinding);
      until = SystemClock.uptimeMillis() + 15000;
      while (!download.isShown() && SystemClock.uptimeMillis() < until) SystemClock.sleep(150);
      if (!download.isShown()) throw new AssertionError("Original download button is not visible");
      tapView(download);
      until = SystemClock.uptimeMillis() + 60000;

      while (SystemClock.uptimeMillis() < until) {
        downloaded = detail.getClass().getField("Oooo0o").get(detail);
        if (downloaded != null) break;
        SystemClock.sleep(250);
      }
      if (downloaded == null) {
        capture(prefix + "theme-download-failure");
        throw new AssertionError("Public theme package did not finish download/extraction/database registration");
      }
      }
      String path = (String) downloaded.getClass().getMethod("getThemePath").invoke(downloaded);
      if (!new File(path, "data.json").isFile()
          || !new File(path, "key/drawable/normal_key.png").isFile())
        throw new AssertionError("Downloaded theme has no usable model/key artwork: " + path);
      addFlowCheck(checks, bundled ? "bundled pack installed and registered offline" : "real theme package downloaded and extracted", true);
      binding = detail.getClass().getField("OooOo0o").get(detail);
      Object applyBinding = binding.getClass().getField("cWbN6pumKk").get(binding);
      View apply = (View) applyBinding.getClass().getField("eyd3OXAZgV").get(applyBinding);
      until = SystemClock.uptimeMillis() + 10000;
      while (!apply.isShown() && SystemClock.uptimeMillis() < until) SystemClock.sleep(150);
      if (!apply.isShown()) throw new AssertionError("Original apply button did not appear after download");
      tapView(apply);
      SystemClock.sleep(2000);
      Class<?> preferences = Class.forName("com.grow.fotoaikeyboard.o00ooo0o.o0O00O0o", true, getTargetContext().getClassLoader());
      String selected = String.valueOf(preferences.getMethod("Wja3o2vx62", Object.class, String.class)
          .invoke(null, "", "pref_theme_model"));
      if (!selected.contains(selectedName) || !selected.contains("theme_path"))
        throw new AssertionError("Apply did not select the downloaded theme: " + selected);
      addFlowCheck(checks, "original apply flow selected downloaded theme", true);
      String editorClass = "com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      Class<?> editorTarget = Class.forName(editorClass, true, getTargetContext().getClassLoader());
      Intent editorIntent = new Intent(getTargetContext(), editorTarget).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      // Apply can open its own TestKeyboardActivity. Await the newly requested
      // activity's resume, rather than retaining an earlier same-class editor.
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(editorIntent); });
      Activity editorActivity = await(editorClass);
      int fieldId = getTargetContext().getResources().getIdentifier("etTest", "id", getTargetContext().getPackageName());
      EditText editor = editorActivity.findViewById(fieldId);
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
      SystemClock.sleep(1500);
      if (!ownImeVisible()) throw new AssertionError("Applied-theme keyboard is not visible");
      tapKey(97);
      expect(editor, "a");
      tapKey(-5);
      expect(editor, "");
      addFlowCheck(checks, "typing and deletion work after theme application", true);
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "Make every tap yours.");
      if (bundled) verifyOwnedToolbar(prefix);
      capture(prefix + "applied-theme-keyboard");
      runOnMainSync(editorActivity::finish);
    } catch (Throwable error) {
      JSONObject failed = new JSONObject();
      failed.put("check", "theme download/apply flow");
      failed.put("passed", false);
      failed.put("error", android.util.Log.getStackTraceString(error));
      checks.put(failed);
      capture(prefix + "theme-flow-failure");
    } finally {
      write(reportName, checks.toString(2));
      if (detail != null) {
        Activity done = detail;
        runOnMainSync(done::finish);
      }
    }
  }

  private void thumbnailNavigation() throws Exception {
    JSONArray checks = new JSONArray();
    for (boolean offline : new boolean[] {false, true}) {
    shell("cmd connectivity airplane-mode " + (offline ? "enable" : "disable"));
    shell("svc wifi " + (offline ? "disable" : "enable"));
    shell("svc data " + (offline ? "disable" : "enable"));
    SystemClock.sleep(1500);
    for (String[] route : new String[][] {{"home-first", "navigation_home", "0"},
        {"themes-first", "navigation_themes", "0"}, {"themes-fifth", "navigation_themes", "4"},
        {"store-stickers", "navigation_store", "0"}}) {
      JSONObject check = new JSONObject();
      check.put("route", route[0]);
      check.put("offline", offline);
      String captureName = (offline ? "offline-" : "online-") + route[0];
      Activity home = null;
      Activity detail = null;
      try {
        String name = "com.grow.fotoaikeyboard.activity.HomeActivity";
        Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
        home = await(name);
        Activity activity = home;
        int navId = getTargetContext().getResources().getIdentifier(route[1], "id", getTargetContext().getPackageName());
        runOnMainSync(() -> activity.findViewById(navId).performClick());
        SystemClock.sleep(2500);
        capture(captureName + "-before");
        if (route[0].equals("store-stickers")) {
          int[] count = {0};
          long until = SystemClock.uptimeMillis() + 18000;
          do {
            runOnMainSync(() -> count[0] = visibleCatalogItems(activity.getWindow().getDecorView()));
            if (count[0] >= 3) break;
            SystemClock.sleep(200);
          } while (SystemClock.uptimeMillis() < until);
          check.put("visible_catalog_items", count[0]);
          if (count[0] < 3) throw new AssertionError("Store sticker content did not replace its loader");
          check.put("tabs", inspectStoreTabs(activity, offline));
        } else {
          int preview = getTargetContext().getResources().getIdentifier("imgSmallPreview", "id", getTargetContext().getPackageName());
          java.util.ArrayList<View> targets = new java.util.ArrayList<>();
          runOnMainSync(() -> visibleViews(activity.getWindow().getDecorView(), preview, targets));
          int index = Integer.parseInt(route[2]);
          if (targets.size() <= index) throw new AssertionError("Requested visible theme thumbnail is missing");
          resumed = null;
          tapView(targets.get(index));
          detail = await("com.grow.fotoaikeyboard.presentation.theme_details.views.ThemeDetailsActivity");
          check.put("theme_id_extra", detail.getIntent().getStringExtra("themeId"));
          long until = SystemClock.uptimeMillis() + 18000;
          while (detail.getClass().getField("Oooo00o").get(detail) == null && SystemClock.uptimeMillis() < until)
            SystemClock.sleep(150);
          if (detail.getClass().getField("Oooo00o").get(detail) == null)
            throw new AssertionError("Actual thumbnail navigation did not resolve theme details");
          awaitThemeReady(detail);
          check.put("loading_overlay_dismissed", true);
        }
        capture(captureName + "-after");
        check.put("passed", true);
      } catch (Throwable error) {
        check.put("passed", false);
        check.put("error", android.util.Log.getStackTraceString(error));
        capture(captureName + "-failure");
      } finally {
        if (detail != null) { Activity done = detail; runOnMainSync(done::finish); }
        if (home != null) { Activity done = home; runOnMainSync(done::finish); }
      }
      checks.put(check);
      write("navigation-acceptance.json", checks.toString(2));
    }
    }
    shell("cmd connectivity airplane-mode disable");
    shell("svc wifi enable");
    shell("svc data enable");
    SystemClock.sleep(2000);
  }

  private void awaitThemeReady(Activity activity) throws Exception {
    int loadingId = getTargetContext().getResources().getIdentifier("mThemeLoadingContent", "id", getTargetContext().getPackageName());
    boolean[] ready = {false};
    long until = SystemClock.uptimeMillis() + 18000;
    do {
      runOnMainSync(() -> {
        View loading = activity.findViewById(loadingId);
        View root = activity.getWindow().getDecorView();
        ready[0] = loading != null && !loading.isShown()
            && (visibleText(root, "DOWNLOAD") != null || visibleText(root, "APPLY") != null
                || visibleText(root, "Free Unlock") != null)
            && visibleText(root, "No Data Found") == null;
      });
      if (ready[0]) return;
      SystemClock.sleep(200);
    } while (SystemClock.uptimeMillis() < until);
    throw new AssertionError("Theme data resolved but actual detail UI is still loading, unavailable or untappable");
  }

  private void shell(String command) throws Exception {
    try (java.io.InputStream input = new android.os.ParcelFileDescriptor.AutoCloseInputStream(
        getUiAutomation().executeShellCommand(command))) {
      byte[] buffer = new byte[1024];
      while (input.read(buffer) >= 0) { }
    }
  }

  private JSONArray inspectStoreTabs(Activity activity, boolean offline) throws Exception {
    int id = getTargetContext().getResources().getIdentifier("fragment_view_pager_2", "id", getTargetContext().getPackageName());
    View pager = activity.findViewById(id);
    if (pager == null) throw new AssertionError("Original Store pager is missing");
    Method select = pager.getClass().getMethod("setCurrentItem", int.class);
    JSONArray result = new JSONArray();
    String[] names = {"Sticker", "Insta Fonts", "Text Arts", "Kaomoji"};
    for (int index = 0; index < 4; index++) {
      final int target = index;
      Throwable[] error = new Throwable[1];
      runOnMainSync(() -> { try { select.invoke(pager, target); } catch (ReflectiveOperationException e) { error[0] = e; } });
      if (error[0] != null) throw new Exception("Cannot select Store tab", error[0]);
      SystemClock.sleep(1000);
      int[] items = {0};
      long until = SystemClock.uptimeMillis() + 15000;
      do {
        runOnMainSync(() -> items[0] = visibleCatalogItems(activity.getWindow().getDecorView()));
        if (items[0] > 0) break;
        SystemClock.sleep(200);
      } while (SystemClock.uptimeMillis() < until);
      JSONObject tab = new JSONObject();
      tab.put("tab", names[index]); tab.put("items", items[0]); tab.put("passed", items[0] > 0);
      result.put(tab);
      capture((offline ? "offline" : "online") + "-store-tab-" + index);
    }
    return result;
  }

  private View keyboardRoot() throws Exception {
    View[] root = new View[1];
    Throwable[] problem = new Throwable[1];
    runOnMainSync(() -> {
      try {
        Class<?> main = Class.forName("com.grow.fotoaikeyboard.keyboardBase.keyboard.MainKeyboardView", true,
                                     getTargetContext().getClassLoader());
        Class<?> switcher = main.getDeclaredField("o00000o0").getType();
        Object manager = null;
        for (Field field : switcher.getDeclaredFields())
          if (Modifier.isStatic(field.getModifiers()) && field.getType() == switcher) {
            field.setAccessible(true); manager = field.get(null); break;
          }
        for (Method method : switcher.getMethods())
          if (method.getParameterCount() == 0 && main.isAssignableFrom(method.getReturnType())) {
            View keyboard = (View) method.invoke(manager);
            // Source panels can hide the key grid while retaining its attached
            // input-view window. Inspect that actual window, including its panels.
            if (keyboard != null && keyboard.isAttachedToWindow()) {
              View window = keyboard.getRootView();
              if (window.isShown() && window.getWindowVisibility() == View.VISIBLE) {
                root[0] = window;
                break;
              }
            }
          }
      } catch (Throwable error) { problem[0] = error; }
    });
    if (problem[0] != null) throw new Exception("Cannot inspect actual IME view", problem[0]);
    if (root[0] == null) throw new AssertionError("Actual IME view is unavailable");
    return root[0];
  }

  private static double renderedLuminance(int color) {
    double result=0;double[] weights={.2126,.7152,.0722};
    for(int channel=0;channel<3;channel++) {
      double value=((color>>(16-channel*8))&255)/255.0;
      result+=weights[channel]*(value<=.04045?value/12.92:Math.pow((value+.055)/1.055,2.4));
    }
    return result;
  }

  private void verifyOwnedToolbar(String prefix) throws Exception {
    View root=keyboardRoot();JSONArray checks=new JSONArray();Throwable[] problem=new Throwable[1];
    runOnMainSync(() -> {try {
      for(String name:new String[]{"ivMenu","ivMenuSticker","ivMenuTranslator","ivClipboard","ivSetting","ivVoice"}) {
        ImageView view=root.findViewById(getTargetContext().getResources().getIdentifier(name,"id",getTargetContext().getPackageName()));
        if(view==null || !view.isShown() || view.getWidth()<16 || view.getHeight()<16)
          throw new AssertionError("Owned toolbar icon is not visible: "+name);
        Bitmap pixels=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
        try {
          view.draw(new Canvas(pixels));
          // Centered top padding is inside the circular button, above its glyph.
          int background=pixels.getPixel(pixels.getWidth()/2,pixels.getHeight()/8);
          if(android.graphics.Color.alpha(background)<240) throw new AssertionError("Toolbar backing is not opaque: "+name);
          double backing=renderedLuminance(background),brightest=backing;
          for(int y=0;y<pixels.getHeight();y++) for(int x=0;x<pixels.getWidth();x++) {
            int color=pixels.getPixel(x,y);
            if(android.graphics.Color.alpha(color)>=240) brightest=Math.max(brightest,renderedLuminance(color));
          }
          double contrast=(brightest+.05)/(backing+.05);
          JSONObject check=new JSONObject();check.put("icon",name);check.put("rendered_icon_background_contrast",contrast);
          check.put("passed",contrast>=4.5);checks.put(check);
          if(contrast<4.5) throw new AssertionError("Owned toolbar contrast is too low: "+name+" = "+contrast);
        } finally {pixels.recycle();}
      }
    } catch(Throwable error) {problem[0]=error;} });
    write(prefix+"toolbar-contrast.json",checks.toString(2));
    if(problem[0]!=null) throw new Exception("Actual toolbar pixel contrast failed",problem[0]);
    if(checks.length()!=6) throw new AssertionError("Incomplete owned toolbar inspection");
  }

  private void composerWireOptions(View root, View ai) throws Exception {
    Throwable[] failure = new Throwable[1];
    runOnMainSync(() -> { try {
      int marker = getTargetContext().getResources().getIdentifier("flAskAiSlot", "id", getTargetContext().getPackageName());
      Object panel = ai.getTag(marker);
      if (panel == null) throw new AssertionError("Composer controller is unavailable");
      Method selection = panel.getClass().getDeclaredMethod("selection", String.class, String.class);
      selection.setAccessible(true);
      android.widget.TextView format = (android.widget.TextView) root.findViewById(
          getTargetContext().getResources().getIdentifier("tv_composer_format", "id", getTargetContext().getPackageName()));
      android.widget.TextView tone = (android.widget.TextView) root.findViewById(
          getTargetContext().getResources().getIdentifier("tv_composer_tone", "id", getTargetContext().getPackageName()));
      CharSequence oldFormat = format.getText(), oldTone = tone.getText();
      try {
        for (String language : new String[] {"hi", "ar"}) {
          android.content.res.Configuration configuration = new android.content.res.Configuration(getTargetContext().getResources().getConfiguration());
          configuration.setLocale(java.util.Locale.forLanguageTag(language));
          android.content.Context localized = getTargetContext().createConfigurationContext(configuration);
          format.setText(localized.getString(getTargetContext().getResources().getIdentifier("composer_format_standard", "string", getTargetContext().getPackageName())));
          tone.setText(localized.getString(getTargetContext().getResources().getIdentifier("composer_tone_polite", "string", getTargetContext().getPackageName())));
          if ("hi".equals(language) && "Standard".contentEquals(format.getText()))
            throw new AssertionError("Hindi resource fixture did not localize the Composer label");
          if (!"Standard".equals(selection.invoke(panel, "tv_composer_format", "Standard"))
              || !"Polite".equals(selection.invoke(panel, "tv_composer_tone", "Polite")))
            throw new AssertionError("Localized Composer labels leaked into the request protocol: " + language);
        }
        format.setText("Rewrite"); tone.setText("Friendly");
        if (!"Rewrite".equals(selection.invoke(panel, "tv_composer_format", "Standard"))
            || !"Friendly".equals(selection.invoke(panel, "tv_composer_tone", "Polite")))
          throw new AssertionError("Explicit Composer choices were lost");
      } finally { format.setText(oldFormat); tone.setText(oldTone); }
    } catch (Throwable error) { failure[0] = error; } });
    if (failure[0] != null) throw new Exception("Composer option protocol failed", failure[0]);
  }

  private void keyboardAiPanel() throws Exception {
    JSONObject check = new JSONObject();
    Activity editorActivity = null;
    try {
      String name = "com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      editorActivity = await(name);
      int fieldId = getTargetContext().getResources().getIdentifier("etTest", "id", getTargetContext().getPackageName());
      EditText editor = editorActivity.findViewById(fieldId);
      String selected = "Please make this friendly.";
      setEditor(editor, InputType.TYPE_CLASS_TEXT, selected);
      runOnMainSync(() -> editor.selectAll());
      SystemClock.sleep(1000);
      View root = keyboardRoot();
      int buttonId = getTargetContext().getResources().getIdentifier("ivAskAi", "id", getTargetContext().getPackageName());
      View ai = root.findViewById(buttonId);
      if (ai == null || !ai.isShown() || !ai.isEnabled()) throw new AssertionError("Composer toolbar control is hidden");
      check.put("control_visible", true);
      tapView(ai);
      SystemClock.sleep(1000);
      composerWireOptions(root, ai);
      check.put("localized_labels_keep_wire_options", true);
      View input = root.findViewById(getTargetContext().getResources().getIdentifier("et_composer_input", "id", getTargetContext().getPackageName()));
      if (!(input instanceof EditText) || !input.isShown()) throw new AssertionError("Original Composer layout did not open");
      expect((EditText) input, selected);
      check.put("source_layout_and_selected_text_verified", true);
      capture("keyboard-composer");
      tapView(input);
      SystemClock.sleep(600);
      runOnMainSync(() -> ((EditText) input).selectAll());
      tapKey('h'); tapKey('i');
      String typed = ((EditText) input).getText().toString();
      if (!typed.equalsIgnoreCase("hi")) throw new AssertionError("Actual Composer keys did not edit its input: " + typed);
      expect(editor, selected);
      tapKey(-5);
      if (((EditText) input).length() != 1) throw new AssertionError("Composer delete key did not edit its own input");
      expect(editor, selected);
      check.put("source_key_typing_and_delete_verified", true);
      check.put("external_editor_unchanged_while_composing", true);
      capture("keyboard-composer-typing");
      View generate = root.findViewById(getTargetContext().getResources().getIdentifier("btn_composer_generate", "id", getTargetContext().getPackageName()));
      tapView(generate);
      SystemClock.sleep(500);
      View failure = root.findViewById(getTargetContext().getResources().getIdentifier("con_composer_error_state", "id", getTargetContext().getPackageName()));
      if (failure == null || !failure.isShown()) throw new AssertionError("Unconfigured AI must settle into a bounded error state");
      check.put("bounded_unavailable_state_verified", true);
      capture("keyboard-composer-unavailable");
      View errorHint=keyboardView("tv_composer_error_hint");
      if(!(errorHint instanceof android.widget.TextView)
          || !((android.widget.TextView)errorHint).getText().toString().contains("not been sent"))
        throw new AssertionError("Missing-provider state must explain that the draft was not sent");
      String savedDraft=((EditText)input).getText().toString();
      tapView(keyboardView("tv_composer_retry_error"));SystemClock.sleep(300);
      expect((EditText)input,savedDraft);expect(editor,selected);
      check.put("error_returns_to_saved_draft",true);
      // Inject a labelled transport fixture into the ordinary result renderer,
      // then physically tap the original Insert control. No provider is faked.
      Object panel=ai.getTag(getTargetContext().getResources().getIdentifier("flAskAiSlot","id",getTargetContext().getPackageName()));
      Method showResult=panel.getClass().getDeclaredMethod("showResult",String.class);showResult.setAccessible(true);
      Throwable[] renderError=new Throwable[1];
      runOnMainSync(() -> {try {showResult.invoke(panel,"Composer insertion fixture");}
        catch(Throwable error){renderError[0]=error;} });
      if(renderError[0]!=null) throw new Exception("Cannot render transport result fixture",renderError[0]);
      expect(editor,selected);
      tapView(keyboardView("tv_composer_insert"));
      expect(editor,"Composer insertion fixture");
      check.put("explicit_insert_with_transport_fixture",true);
      check.put("insert_fixture_is_live_generation",false);
      // Reopen for the independent Back/lifecycle checks below.
      tapView(keyboardRoot().findViewById(buttonId));SystemClock.sleep(300);
      View back = root.findViewById(getTargetContext().getResources().getIdentifier("iv_composer_back", "id", getTargetContext().getPackageName()));
      tapView(back);
      View keyboard = root.findViewById(getTargetContext().getResources().getIdentifier("clLayKeyboard", "id", getTargetContext().getPackageName()));
      long closeUntil = SystemClock.uptimeMillis() + 5000;
      boolean[] restored = {false};
      do {
        runOnMainSync(() -> {
          Rect bounds = new Rect();
          restored[0] = keyboard != null && keyboard.isShown() && keyboard.getWidth() > 0
              && keyboard.getHeight() > 0 && keyboard.getGlobalVisibleRect(bounds) && !bounds.isEmpty();
        });
        if (restored[0]) break;
        SystemClock.sleep(100);
      } while (SystemClock.uptimeMillis() < closeUntil);
      if (!restored[0]) throw new AssertionError("Composer Back did not restore visible keyboard bounds");
      check.put("back_restored_keyboard", true);
      capture("keyboard-composer-closed");
      tapView(keyboardRoot().findViewById(buttonId)); SystemClock.sleep(500);
      View reopened = keyboardView("et_composer_input");
      tapView(reopened); SystemClock.sleep(400);
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD, "private");
      // Restarting the same editor's input type can dismiss the IME. A real
      // password-field tap requests it again after that lifecycle transition.
      tapView(editor);
      long visibleUntil = SystemClock.uptimeMillis() + 5000;
      while (!ownImeVisible() && SystemClock.uptimeMillis() < visibleUntil) SystemClock.sleep(100);
      if (!ownImeVisible()) throw new AssertionError("Password editor tap did not display the source keyboard");
      SystemClock.sleep(300);
      View sensitiveButton = keyboardRoot().findViewById(buttonId);
      if (sensitiveButton != null && sensitiveButton.isEnabled()) throw new AssertionError("Composer must not collect password editor text");
      check.put("password_control_disabled", true);
      if (reopened.isShown() || ((EditText) reopened).length() != 0)
        throw new AssertionError("Composer draft was not cleared/closed on password editor restart");
      check.put("editor_restart_clears_internal_draft", true);
      runOnMainSync(() -> editor.setSelection(editor.length()));
      tapKey(97);
      expect(editor, "privatea");
      tapKey(-5);
      expect(editor, "private");
      check.put("password_typing_after_composer_verified", true);
      check.put("passed", true);
      check.put("checks", "Visible source toolbar control, original Composer layout, selected-text transfer, bounded unconfigured-provider state, back navigation and password restriction");
    } catch (Throwable error) {
      check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
      capture("keyboard-composer-failure");
    } finally {
      check.put("generation_provider_configured", false);
      check.put("generation_verified", false);
      write("keyboard-ai-acceptance.json", check.toString(2));
      if (editorActivity != null) { Activity done = editorActivity; runOnMainSync(done::finish); }
    }
  }

  private View visibleText(View view, String value) {
    Rect bounds = new Rect();
    if (!view.isShown() || !view.getGlobalVisibleRect(bounds) || bounds.isEmpty()) return null;
    if (view instanceof android.widget.TextView
        && value.equalsIgnoreCase(((android.widget.TextView) view).getText().toString().trim())) return view;
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int index = 0; index < group.getChildCount(); index++) {
        View found = visibleText(group.getChildAt(index), value);
        if (found != null) return found;
      }
    }
    return null;
  }

  private void stickerPackFlow() throws Exception {
    JSONObject check = new JSONObject();
    Activity detail = null;
    try {
      String packId = "67cea17f84bf7a4b6215545c";
      String name = "com.grow.fotoaikeyboard.presentation.sticker.activity.StickerDetailActivity";
      Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      intent.putExtra(getTargetContext().getString(2132018245), packId);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      detail = await(name);
      long until = SystemClock.uptimeMillis() + 18000;
      while (detail.getClass().getField("OooOoO").get(detail) == null && SystemClock.uptimeMillis() < until)
        SystemClock.sleep(150);
      Object metadata = detail.getClass().getField("OooOoO").get(detail);
      if (metadata == null) throw new AssertionError("Original Sticker detail did not resolve the pack metadata");
      int count = ((java.util.List<?>) metadata.getClass().getMethod("getPreview").invoke(metadata)).size();
      if (count != 18) throw new AssertionError("Actual pack preview images are missing: " + count);
      check.put("actual_preview_files", count);
      capture("sticker-pack-detail");
      Activity current = detail;
      View[] add = new View[1];
      runOnMainSync(() -> {
        add[0] = visibleText(current.getWindow().getDecorView(), "ADD");
        if (add[0] == null) add[0] = visibleText(current.getWindow().getDecorView(), "Unlock");
      });
      if (add[0] == null) throw new AssertionError("Original Sticker Add/Unlock button did not appear");
      boolean unlock = add[0] instanceof android.widget.TextView
          && "Unlock".equalsIgnoreCase(((android.widget.TextView) add[0]).getText().toString().trim());
      tapView(add[0]);
      if (unlock) {
        SystemClock.sleep(600);
        AccessibilityNodeInfo choice = null;
        until = SystemClock.uptimeMillis() + 10000;
        do {
          for (AccessibilityWindowInfo window : getUiAutomation().getWindows()) {
            choice = nodeWithText(window.getRoot(), "Free Unlock", "Download");
            if (choice != null) break;
          }
          if (choice != null) break;
          SystemClock.sleep(200);
        } while (SystemClock.uptimeMillis() < until);
        if (choice == null) throw new AssertionError("Original free-pack unlock/download dialog did not appear");
        Rect bounds = new Rect(); choice.getBoundsInScreen(bounds);
        tapPoint(bounds.centerX(), bounds.centerY());
        check.put("source_free_unlock_dialog_used", true);
      }
      Class<?> database = Class.forName("com.example.basemodule.room.RoomAppSingleton", true, getTargetContext().getClassLoader());
      Object companion = database.getField("OooO0Oo").get(null);
      Object db = companion.getClass().getMethod("OooO0oO", android.content.Context.class).invoke(companion, getTargetContext());
      Object dao = database.getMethod("OooOO0").invoke(db);
      Method downloaded = dao.getClass().getMethod("OooO0o0", String.class);
      downloaded.setAccessible(true);
      until = SystemClock.uptimeMillis() + 60000;
      boolean installed = false;
      while (SystemClock.uptimeMillis() < until) {
        installed = Boolean.TRUE.equals(downloaded.invoke(dao, packId));
        if (installed) break;
        SystemClock.sleep(250);
      }
      if (!installed) throw new AssertionError("Original Sticker Add did not download/extract/register the real pack");
      check.put("downloaded_pack_registered", true);
      check.put("passed", true);
      capture("sticker-pack-added");
    } catch (Throwable error) {
      check.put("passed", false); check.put("error", android.util.Log.getStackTraceString(error));
      capture("sticker-pack-failure");
    } finally {
      write("sticker-pack-acceptance.json", check.toString(2));
      if (detail != null) { Activity done = detail; runOnMainSync(done::finish); }
    }
  }

  private View keyboardView(String name) throws Exception {
    return keyboardRoot().findViewById(getTargetContext().getResources().getIdentifier(
        name, "id", getTargetContext().getPackageName()));
  }

  private View shownKeyboardView(String name) throws Exception {
    View root = keyboardRoot();
    java.util.ArrayList<View> matches = new java.util.ArrayList<>();
    int id = getTargetContext().getResources().getIdentifier(name, "id", getTargetContext().getPackageName());
    runOnMainSync(() -> visibleViews(root, id, matches));
    return matches.isEmpty() ? null : matches.get(0);
  }

  private void localKeyboardPanels() throws Exception {
    JSONArray checks = new JSONArray();
    Activity activity = null;
    try {
      String name = "com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      Intent intent = new Intent(getTargetContext(), Class.forName(name, true, getTargetContext().getClassLoader()))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      activity = await(name);
      EditText editor = activity.findViewById(getTargetContext().getResources().getIdentifier(
          "etTest", "id", getTargetContext().getPackageName()));
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
      SystemClock.sleep(1000);
      tapView(keyboardView("ivClipboard"));
      SystemClock.sleep(700);
      View historySwitch = keyboardView("switch_turn_on_clipboard");
      if (!(historySwitch instanceof android.widget.CompoundButton))
        throw new AssertionError("Original Clipboard opt-in switch is missing");
      if (((android.widget.CompoundButton) historySwitch).isChecked()) {
        tapView(historySwitch);
        SystemClock.sleep(400);
      }
      View enable = keyboardView("bn_turn_on_clipboard");
      if (enable == null || !enable.isShown()) throw new AssertionError("Clipboard Turn On action did not appear after disabling history");
      tapView(enable);
      SystemClock.sleep(500);
      if (!((android.widget.CompoundButton) historySwitch).isChecked())
        throw new AssertionError("Turn On did not restore the Clipboard switch");
      // Copy normally happens outside this panel. Return to the keys before
      // exercising the source's separate inline copied-text chip.
      tapView(keyboardView("img_clipboard_back"));
      SystemClock.sleep(400);
      String sample = "Luma clipboard acceptance";
      runOnMainSync(() -> ((android.content.ClipboardManager) getTargetContext().getSystemService(
          android.content.Context.CLIPBOARD_SERVICE)).setPrimaryClip(android.content.ClipData.newPlainText("QA", sample)));
      // The source shortens the chip label; insertion must retain the full text.
      View[] chip = new View[1];
      long chipUntil = SystemClock.uptimeMillis() + 5000;
      do {
        View candidate = keyboardView("tvCopiedText");
        Rect visible = new Rect();
        if (candidate != null && candidate.isShown() && candidate.getGlobalVisibleRect(visible)
            && !visible.isEmpty()) { chip[0] = candidate; break; }
        SystemClock.sleep(150);
      } while (SystemClock.uptimeMillis() < chipUntil);
      if (chip[0] == null) throw new AssertionError("Source copied-text chip did not appear");
      tapView(chip[0]);
      expect(editor, sample);
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
      SystemClock.sleep(500);
      tapView(keyboardView("ivClipboard"));
      SystemClock.sleep(500);
      View[] clip = new View[1];
      long until = SystemClock.uptimeMillis() + 10000;
      do {
        View root = keyboardRoot();
        runOnMainSync(() -> clip[0] = visibleText(root, sample));
        if (clip[0] != null) break;
        SystemClock.sleep(200);
      } while (SystemClock.uptimeMillis() < until);
      if (clip[0] == null) throw new AssertionError("Copied text did not appear in original Clipboard panel");
      tapView(clip[0]);
      expect(editor, sample);
      JSONObject clipboard = new JSONObject();
      clipboard.put("check", "Clipboard disabled then explicitly re-enabled, inline chip paste, history reopen and actual history-row paste into external editor");
      clipboard.put("passed", true); checks.put(clipboard);
      capture("keyboard-clipboard");
      tapView(keyboardView("img_clipboard_back"));
      SystemClock.sleep(400);
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
      tapView(keyboardView("ivMenuSticker"));
      SystemClock.sleep(700);
      View emojiTab = keyboardView("imageViewEmoji");
      if (emojiTab != null && emojiTab.isShown()) tapView(emojiTab);
      View picker = keyboardView("emoji_picker");
      if (picker == null) throw new AssertionError("Original Emoji picker is missing");
      View grid = (View) picker.getClass().getMethod("getRecyclerView").invoke(picker);
      java.util.ArrayList<View> emoji = new java.util.ArrayList<>();
      until = SystemClock.uptimeMillis() + 10000;
      do {
        runOnMainSync(() -> { emoji.clear(); visibleEmojiCells(grid, emoji); });
        if (!emoji.isEmpty()) break;
        SystemClock.sleep(200);
      } while (SystemClock.uptimeMillis() < until);
      if (emoji.isEmpty()) throw new AssertionError("Original Emoji picker has no visible emoji cells");
      View cell = emoji.get(0);
      Object sourceEmoji = cell.getClass().getMethod("getEmoji").invoke(cell);
      if (sourceEmoji == null) throw new AssertionError("Emoji cell has no source model");
      String expected = sourceEmoji.toString();
      if (expected.isEmpty()) throw new AssertionError("Visible Emoji model has empty Unicode; insertion cannot be certified");
      tapView(cell);
      expect(editor, expected);
      SystemClock.sleep(300);
      expect(editor, expected);
      JSONObject inserted = new JSONObject();
      inserted.put("check", "Original Emoji picker cell touch inserts its actual source Unicode into external editor");
      inserted.put("passed", true); checks.put(inserted);
      JSONArray points = new JSONArray();
      expected.codePoints().forEach(points::put);
      inserted.put("unicode_codepoints", points);
      inserted.put("unicode_nonempty_verified", true);
      inserted.put("settled_inserted_text_verified", true);
      android.graphics.drawable.Drawable previous = ((ImageView) cell).getDrawable();
      runOnMainSync(() -> ((ImageView) cell).setImageDrawable(null));
      android.graphics.drawable.Drawable fallback = ((ImageView) cell).getDrawable();
      if (fallback == null) throw new AssertionError("Missing emoji artwork did not get a system Unicode fallback");
      Bitmap rendered = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888);
      runOnMainSync(() -> { fallback.setBounds(0, 0, 96, 96); fallback.draw(new Canvas(rendered)); });
      int nonemptyPixels = 0;
      for (int y = 0; y < 96; y++) for (int x = 0; x < 96; x++)
        if (android.graphics.Color.alpha(rendered.getPixel(x, y)) != 0) nonemptyPixels++;
      if (nonemptyPixels == 0) throw new AssertionError("System emoji fallback rendered no glyph");
      inserted.put("missing_artwork_fallback_rendered", true);
      inserted.put("fallback_nonempty_pixels", nonemptyPixels);
      runOnMainSync(() -> ((ImageView) cell).setImageDrawable(previous));
      capture("keyboard-emoji");
    } catch (Throwable error) {
      JSONObject failure = new JSONObject(); failure.put("check", "Clipboard/Emoji keyboard panels");
      failure.put("passed", false); failure.put("error", android.util.Log.getStackTraceString(error));
      checks.put(failure); capture("keyboard-panels-failure");
    } finally {
      write("keyboard-panels-acceptance.json", checks.toString(2));
      if (activity != null) { Activity done = activity; runOnMainSync(done::finish); }
    }
  }

  private void visibleViews(View view, int id, java.util.List<View> result) {
    Rect bounds = new Rect();
    if (!view.isShown() || !view.getGlobalVisibleRect(bounds) || bounds.isEmpty()) return;
    if (view.getId() == id) result.add(view);
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) visibleViews(group.getChildAt(i), id, result);
    }
  }

  private void visibleEmojiCells(View view, java.util.List<View> result) {
    Rect bounds = new Rect();
    if (view == null || !view.isShown() || !view.getGlobalVisibleRect(bounds) || bounds.isEmpty()) return;
    // The source adapter constructs these cells in Java, without the optional
    // emoji_item.xml ID. Limit inspection to the picker's real RecyclerView.
    if (view.getClass().getName().equals("com.grow.emoji.emojiview.view.AXEmojiImageView")) {
      try { if (view.getClass().getMethod("getEmoji").invoke(view) != null) result.add(view); }
      catch (ReflectiveOperationException error) { throw new IllegalStateException(error); }
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int index = 0; index < group.getChildCount(); index++) visibleEmojiCells(group.getChildAt(index), result);
    }
  }

  private AccessibilityNodeInfo nodeWithText(AccessibilityNodeInfo node, String... expected) {
    if (node == null || !node.isVisibleToUser()) return null;
    if (node.getText() != null) for (String text : expected)
      if (text.equalsIgnoreCase(node.getText().toString().trim())) return node;
    for (int index = 0; index < node.getChildCount(); index++) {
      AccessibilityNodeInfo found = nodeWithText(node.getChild(index), expected);
      if (found != null) return found;
    }
    return null;
  }

  private void tapView(View view) {
    Rect bounds = new Rect();
    if(view==null) throw new AssertionError("Cannot tap a missing source view");
    // IME panel resizing can update the Java view tree before InputDispatcher
    // receives the corresponding window geometry. Await stable screen bounds
    // and two presented frames before sending one physical DOWN/UP gesture.
    Rect previous=new Rect();int stable=0;
    long until=SystemClock.uptimeMillis()+4000;
    do {
      Rect current=new Rect();
      runOnMainSync(() -> {
        if(!view.isAttachedToWindow() || !view.isShown() || view.isLayoutRequested()) return;
        int[] position=new int[2];view.getLocationOnScreen(position);
        current.set(position[0],position[1],position[0]+view.getWidth(),position[1]+view.getHeight());
      });
      if(!current.isEmpty() && current.equals(previous)) stable++;else stable=0;
      if(stable>=3) break;
      previous.set(current);SystemClock.sleep(75);
    } while(SystemClock.uptimeMillis()<until);
    if(stable<3) throw new AssertionError("Source touch target did not settle");
    java.util.concurrent.CountDownLatch frames=new java.util.concurrent.CountDownLatch(1);
    runOnMainSync(() -> view.postOnAnimation(() -> view.postOnAnimation(frames::countDown)));
    try {
      if(!frames.await(3,java.util.concurrent.TimeUnit.SECONDS)) throw new AssertionError("Source touch target frame was not presented");
    } catch(InterruptedException error) {Thread.currentThread().interrupt();throw new AssertionError(error);}
    runOnMainSync(() -> {
      if (view == null || !view.isShown() || !view.getGlobalVisibleRect(bounds)) return;
      // View's global rectangle is in its root/window coordinate space. The
      // IME window can start partway down the screen after a panel resize.
      int[] screen = new int[2];
      int[] window = new int[2];
      view.getLocationOnScreen(screen);
      view.getLocationInWindow(window);
      bounds.offset(screen[0] - window[0], screen[1] - window[1]);
      android.util.Log.i("ClientQA", "Tap view=" + Integer.toHexString(view.getId())
          + " screenBounds=" + bounds.toShortString() + " windowOffset="
          + (screen[0] - window[0]) + "," + (screen[1] - window[1]));
    });
    if (bounds.isEmpty()) throw new AssertionError("Cannot tap an invisible source view");
    tapPoint(bounds.centerX(), bounds.centerY());
  }

  private void tapPoint(float x, float y) {
    long downTime = SystemClock.uptimeMillis();
    MotionEvent down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0);
    down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
    boolean accepted = getUiAutomation().injectInputEvent(down, true);
    down.recycle();
    if (!accepted) throw new AssertionError("Touch DOWN was rejected");
    // Use actual elapsed contact time. A future-dated UP injected immediately
    // can put the next gesture's DOWN before that UP in event-time order.
    SystemClock.sleep(50);
    MotionEvent up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y, 0);
    up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
    accepted = getUiAutomation().injectInputEvent(up, true);
    up.recycle();
    if (!accepted) throw new AssertionError("Touch UP was rejected");
  }

  private void diySaveFlow() throws Exception {
    JSONArray checks = new JSONArray();
    Activity diy = null;
    try {
      String name = "com.grow.diy.presentation.diy.ui.DIYActivity";
      Class<?> target = Class.forName(name, true, getTargetContext().getClassLoader());
      Intent intent = new Intent(getTargetContext(), target).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(intent); });
      diy = await(name);
      int id = getTargetContext().getResources().getIdentifier("btnSave", "id", getTargetContext().getPackageName());
      View save = diy.findViewById(id);
      long until = SystemClock.uptimeMillis() + 15000;
      while ((save == null || !save.isShown() || !save.isClickable()
              || diy.getClass().getField("OooooOO").getBoolean(diy)
              || !diyAssets(diy).optBoolean("normal_key_bitmap_loaded"))
          && SystemClock.uptimeMillis() < until)
        SystemClock.sleep(150);
      if (save == null || !save.isShown() || !save.isClickable())
        throw new AssertionError("Original DIY Save button is unavailable");
      runOnMainSync(save::performClick);
      Class<?> preferences = Class.forName("com.grow.fotoaikeyboard.o00ooo0o.o0O00O0o", true, getTargetContext().getClassLoader());
      Method read = preferences.getMethod("Wja3o2vx62", Object.class, String.class);
      String selected = "";
      until = SystemClock.uptimeMillis() + 60000;
      while (SystemClock.uptimeMillis() < until) {
        selected = String.valueOf(read.invoke(null, "", "pref_theme_model"));
        if (selected.contains("SavedThemes")) break;
        SystemClock.sleep(200);
      }
      if (!selected.contains("SavedThemes")) throw new AssertionError("DIY Save did not apply a saved theme");
      JSONObject model = new JSONObject(selected);
      File keyPath = new File(model.getString("theme_path"));
      if (!keyPath.isDirectory() || !new File(keyPath, "normal_key.png").isFile())
        throw new AssertionError("Saved DIY theme has no usable extracted key artwork");
      JSONObject saved = new JSONObject();
      saved.put("check", "original DIY Save persisted and selected a usable theme");
      saved.put("passed", true);
      saved.put("theme_path", keyPath.toString());
      checks.put(saved);
      write("diy-save-acceptance.json", checks.toString(2));
      capture("diy-saved");
      String editorClass = "com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      Class<?> editorTarget = Class.forName(editorClass, true, getTargetContext().getClassLoader());
      Intent editorIntent = new Intent(getTargetContext(), editorTarget).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(() -> { resumed = null; getTargetContext().startActivity(editorIntent); });
      Activity editorActivity = await(editorClass);
      int fieldId = getTargetContext().getResources().getIdentifier("etTest", "id", getTargetContext().getPackageName());
      EditText editor = editorActivity.findViewById(fieldId);
      setEditor(editor, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
      SystemClock.sleep(1500);
      if (!ownImeVisible()) throw new AssertionError("Saved DIY keyboard is not visible");
      tapKey(97);
      expect(editor, "a");
      tapKey(-5);
      expect(editor, "");
      JSONObject typed = new JSONObject();
      typed.put("check", "typing and deletion work after DIY Save");
      typed.put("passed", true);
      checks.put(typed);
      setEditor(editor, InputType.TYPE_CLASS_TEXT, "Made with Luma Keyboard.");
      capture("saved-diy-keyboard");
      runOnMainSync(editorActivity::finish);
    } catch (Throwable error) {
      JSONObject failed = new JSONObject();
      failed.put("check", "DIY Save/apply/typing flow");
      failed.put("passed", false);
      failed.put("error", android.util.Log.getStackTraceString(error));
      checks.put(failed);
      capture("diy-save-failure");
    } finally {
      write("diy-save-acceptance.json", checks.toString(2));
      if (diy != null) {
        Activity done = diy;
        runOnMainSync(done::finish);
      }
    }
  }

  private void addFlowCheck(JSONArray checks, String name, boolean passed) throws Exception {
    JSONObject item = new JSONObject();
    item.put("check", name);
    item.put("passed", passed);
    checks.put(item);
  }

  private JSONObject templateState() throws Exception {
    JSONObject state = new JSONObject();
    state.put("expected_name", "Luma Classic");
    state.put("selected_model_found", false);
    File directory = new File(getTargetContext().getApplicationInfo().dataDir, "shared_prefs");
    File[] preferences = directory.listFiles();
    if (preferences == null) return state;
    for (File file : preferences) {
      if (!file.getName().endsWith(".xml")) continue;
      String name = file.getName().substring(0, file.getName().length() - 4);
      for (Object value : getTargetContext().getSharedPreferences(name, 0).getAll().values()) {
        if (!(value instanceof String)) continue;
        String text = (String) value;
        if (!text.contains("\"theme_name\"") || !text.contains("Luma Classic")) continue;
        JSONObject model = new JSONObject(text);
        if (!model.has("theme_path")) continue;
        File portrait = new File(model.getString("theme_path"), "normal_key.png");
        File landscape = new File(model.optString("land_theme_path"), "normal_key.png");
        state.put("selected_model_found", portrait.isFile() && landscape.isFile());
        state.put("portrait_key_present", portrait.isFile());
        state.put("landscape_key_present", landscape.isFile());
      }
    }
    return state;
  }

  private JSONObject diyAssets(Activity activity) throws Exception {
    JSONObject state = new JSONObject();
    File defaults = new File(getTargetContext().getFilesDir(), "DIY/DefaultData");
    boolean complete = true;
    for (String name :
        new String[] {
          "default_key/data.json",
          "default_key/drawable/normal_key.png",
          "diy_default/data.json",
          "diy_love/data.json",
          "diy_love/Radhistone.ttf",
          "diy_love/key/drawable/normal_key.png"
        }) complete &= new File(defaults, name).isFile();
    state.put("bundled_diy_complete", complete);
    Field bindingField = activity.getClass().getField("OooOo0O");
    Object binding = bindingField.get(activity);
    if (binding == null) return state;
    Object view = binding.getClass().getField("OooO0oO").get(binding);
    state.put("normal_key_bitmap_loaded", view.getClass().getField("OoooO00").get(view) != null);
    for (String[] item : new String[][] {{"key_directory", "OooOo"}, {"font_path", "OooOoOO"}}) {
      Object value = activity.getClass().getField(item[1]).get(activity);
      String path = value == null ? "" : value.toString();
      state.put(item[0], path);
      state.put(item[0] + "_exists", !path.isEmpty() && new File(path).exists());
      if (item[0].equals("key_directory"))
        state.put("normal_key_file_exists", new File(path, "drawable/normal_key.png").isFile());
    }
    JSONArray files = new JSONArray();
    templateFiles(getTargetContext().getFilesDir(), getTargetContext().getFilesDir(), files);
    state.put("local_template_files", files);
    return state;
  }

  private void templateFiles(File root, File folder, JSONArray files) throws Exception {
    File[] entries = folder.listFiles();
    if (entries == null || files.length() >= 150) return;
    for (File file : entries) {
      if (file.isDirectory()) templateFiles(root, file, files);
      else if (file.getName().equals("data.json")
          || file.getName().equals("normal_key.png")
          || file.getName().endsWith(".ttf")) {
        JSONObject item = new JSONObject();
        item.put("path", root.toURI().relativize(file.toURI()).toString());
        item.put("bytes", file.length());
        files.put(item);
      }
    }
  }

  private void inspectCatalogs(Activity activity) throws Exception {
    JSONArray checks = new JSONArray();
    String[][] tabs = {
      {"home", "navigation_home", "recycler_view"},
      {"themes", "navigation_themes", "rvThemes"}
    };
    for (String[] tab : tabs) {
      runOnMainSync(
          () -> {
            int id =
                getTargetContext()
                    .getResources()
                    .getIdentifier(tab[1], "id", getTargetContext().getPackageName());
            View navigation = activity.findViewById(id);
            if (navigation != null) navigation.performClick();
          });
      int[] count = {0};
      int[] previews = {0};
      int[] sharpPreviews = {0};
      long until = SystemClock.uptimeMillis() + 18000;
      while ((count[0] <= 0 || (tab[0].equals("themes") && (previews[0] < 6 || sharpPreviews[0] < 6)))
          && SystemClock.uptimeMillis() < until) {
        runOnMainSync(
            () -> {
              try {
                int id =
                    getTargetContext()
                        .getResources()
                        .getIdentifier(tab[2], "id", getTargetContext().getPackageName());
                View recycler = activity.findViewById(id);
                if (recycler == null || !recycler.isShown()) return;
                Object adapter = recycler.getClass().getMethod("getAdapter").invoke(recycler);
                if (adapter != null)
                  count[0] = (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
                previews[0] = loadedPreviews(recycler);
                sharpPreviews[0] = gridResolutionPreviews(recycler);
              } catch (ReflectiveOperationException error) {
                android.util.Log.e("ClientQA", "Catalog inspection failed", error);
              }
            });
        SystemClock.sleep(150);
      }
      SystemClock.sleep(1000);
      capture("catalog-" + tab[0]);
      JSONObject check = new JSONObject();
      check.put("catalog", tab[0]);
      check.put("items", count[0]);
      check.put("loaded_preview_images", previews[0]);
      check.put("grid_resolution_previews", sharpPreviews[0]);
      check.put("passed", count[0] > 0 && (!tab[0].equals("themes") || (previews[0] >= 6 && sharpPreviews[0] >= 6)));
      checks.put(check);
      write("catalog-acceptance.json", checks.toString(2));
    }
  }

  private int loadedPreviews(View view) {
    int count = 0;
    int diyImage = getTargetContext().getResources().getIdentifier(
        "set_photo", "id", getTargetContext().getPackageName());
    if (view instanceof ImageView && view.isShown()
        && (view.getClass().getName().endsWith("ShapeableImageView") || view.getId() == diyImage)) {
      Drawable current = ((ImageView) view).getDrawable();
      int id = getTargetContext().getResources().getIdentifier(
          "homescreen_features_banner_loading", "drawable", getTargetContext().getPackageName());
      if (current != null && id != 0) {
        Drawable placeholder = getTargetContext().getResources().getDrawable(id, null).mutate();
        Bitmap actual = drawablePixels(current);
        Bitmap expected = drawablePixels(placeholder);
        if (!actual.sameAs(expected)) count++;
        actual.recycle();
        expected.recycle();
      }
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) count += loadedPreviews(group.getChildAt(i));
    }
    return count;
  }

  /** Match visible row pixels to that row's actual bundled source preview. */
  private int verifiedThemePreviews(View grid, java.util.Map<String, Bitmap> expected) throws Exception {
    return verifiedThemePreviews(grid,expected,null);
  }
  private int verifiedThemePreviews(View grid, java.util.Map<String, Bitmap> expected, java.util.Set<String> matched) throws Exception {
    if (!(grid instanceof ViewGroup)) return 0;
    Object adapter = grid.getClass().getMethod("getAdapter").invoke(grid);
    if (adapter == null) return 0;
    Object records = adapter.getClass().getField("BsUTWEAMAI").get(adapter);
    if (!(records instanceof java.util.List)) throw new AssertionError("Missing original theme adapter records");
    java.util.List<?> items = (java.util.List<?>) records;
    int id = getTargetContext().getResources().getIdentifier("imgSmallPreview", "id", getTargetContext().getPackageName());
    int count = 0;
    for (int index = 0; index < ((ViewGroup) grid).getChildCount(); index++) {
      View child = ((ViewGroup) grid).getChildAt(index);
      // This R8 build renamed RecyclerView.getChildViewHolderInt to OooOooo.
      Object holder = grid.getClass().getMethod("OooOooo", View.class).invoke(null, child);
      if (holder == null) continue;
      int position = (Integer) holder.getClass().getMethod("getBindingAdapterPosition").invoke(holder);
      if (position < 0 || position >= items.size()) continue;
      View view = child.findViewById(id);
      if (!(view instanceof ImageView) || !view.isShown()) continue;
      Drawable drawable = ((ImageView) view).getDrawable();
      if (!(drawable instanceof android.graphics.drawable.BitmapDrawable)) continue;
      Bitmap actual = ((android.graphics.drawable.BitmapDrawable) drawable).getBitmap();
      if (actual.getWidth() < 256 || actual.getHeight() < 128) continue;
      Object item = items.get(position);
      String address = (String) item.getClass().getMethod("getSmallImg").invoke(item);
      if (address == null || !address.matches("file:///android_asset/offline_previews/[a-f0-9]{64}\\.(?:png|jpg|jpeg|webp)"))
        throw new AssertionError("Theme row does not use its bundled preview");
      Bitmap reference = expected.get(address);
      if (reference == null) {
        String asset = address.substring("file:///android_asset/".length());
        android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (java.io.InputStream input = getTargetContext().getAssets().open(asset)) {
          android.graphics.BitmapFactory.decodeStream(input, null, options);
        }
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1280) options.inSampleSize *= 2;
        options.inJustDecodeBounds = false;
        options.inPreferredConfig = Bitmap.Config.ARGB_8888;
        try (java.io.InputStream input = getTargetContext().getAssets().open(asset)) {
          reference = android.graphics.BitmapFactory.decodeStream(input, null, options);
        }
        if (reference == null) throw new AssertionError("Cannot decode source theme preview");
        expected.put(address, reference);
      }
      Rect visible=new Rect();
      if (actual.sameAs(reference) && view.getGlobalVisibleRect(visible) && !visible.isEmpty()) {
        count++;if(matched!=null)matched.add(address);
      }
    }
    return count;
  }

  private int gridResolutionPreviews(View view) {
    int count = 0;
    if (view instanceof ImageView && view.isShown() && view.getClass().getName().endsWith("ShapeableImageView")) {
      Drawable current = ((ImageView) view).getDrawable();
      if (current instanceof android.graphics.drawable.BitmapDrawable) {
        Bitmap bitmap = ((android.graphics.drawable.BitmapDrawable) current).getBitmap();
        if (bitmap.getWidth() >= 256 && bitmap.getHeight() >= 128) count++;
      }
    }
    if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
      count += gridResolutionPreviews(((ViewGroup) view).getChildAt(i));
    return count;
  }

  private Bitmap drawablePixels(Drawable drawable) {
    Rect previous = new Rect(drawable.getBounds());
    Bitmap bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
    try {
      drawable.setBounds(0, 0, 48, 48);
      drawable.draw(new Canvas(bitmap));
    } finally {
      drawable.setBounds(previous);
    }
    return bitmap;
  }

  private JSONObject inspectDiyCatalog(Activity activity) throws Exception {
    int[] state = {0, 0};
    long until = SystemClock.uptimeMillis() + 12000;
    while ((state[0] <= 0 || state[1] <= 0) && SystemClock.uptimeMillis() < until) {
      runOnMainSync(() -> {
        int id = getTargetContext().getResources().getIdentifier(
            "rvCollection", "id", getTargetContext().getPackageName());
        View recycler = activity.findViewById(id);
        if (recycler == null || !recycler.isShown()) return;
        try {
          Object adapter = recycler.getClass().getMethod("getAdapter").invoke(recycler);
          if (adapter != null)
            state[0] = (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
          state[1] = loadedPreviews(recycler);
        } catch (ReflectiveOperationException error) {
          android.util.Log.e("ClientQA", "DIY catalog inspection failed", error);
        }
      });
      SystemClock.sleep(150);
    }
    JSONObject result = new JSONObject();
    result.put("catalog", "diy_backgrounds");
    result.put("categories", state[0]);
    result.put("loaded_preview_images", state[1]);
    result.put("passed", state[0] > 0 && state[1] > 0);
    return result;
  }

  private JSONArray inspectDiyTabs(Activity activity) throws Exception {
    JSONArray result = new JSONArray();
    int pagerId = getTargetContext().getResources().getIdentifier("viewPager2", "id", getTargetContext().getPackageName());
    View pager = activity.findViewById(pagerId);
    Method select = pager.getClass().getMethod("setCurrentItem", int.class);
    Object adapter = pager.getClass().getMethod("getAdapter").invoke(pager);
    int count = (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
    for (int index = 0; index < count; index++) {
      int selected = index;
      Throwable[] problem = new Throwable[1];
      runOnMainSync(() -> {
        try {
          select.invoke(pager, selected);
        } catch (ReflectiveOperationException error) { problem[0] = error; }
      });
      if (problem[0] != null) throw new Exception("Could not select DIY tab " + index, problem[0]);
      SystemClock.sleep(800);
      int[] items = {0};
      long until = SystemClock.uptimeMillis() + 12000;
      while (items[0] <= 0 && SystemClock.uptimeMillis() < until) {
        runOnMainSync(() -> items[0] = visibleCatalogItems(activity.getWindow().getDecorView()));
        SystemClock.sleep(150);
      }
      SystemClock.sleep(500);
      capture("diy-tab-" + index);
      JSONObject tab = new JSONObject();
      tab.put("index", index);
      tab.put("visible_catalog_items", items[0]);
      tab.put("passed", items[0] > 0);
      result.put(tab);
      write("diy-tabs.json", result.toString(2));
    }
    Throwable[] problem = new Throwable[1];
    runOnMainSync(() -> {
      try { select.invoke(pager, 0); }
      catch (ReflectiveOperationException error) { problem[0] = error; }
    });
    if (problem[0] != null) throw new Exception("Could not restore DIY background tab", problem[0]);
    SystemClock.sleep(600);
    return result;
  }

  private int visibleCatalogItems(View view) {
    Rect visible = new Rect();
    if (!view.isShown() || !view.getGlobalVisibleRect(visible) || visible.isEmpty()) return 0;
    int count = 0;
    // ViewPager2's internal adapter is not content. Only recovered resource-ID
    // RecyclerViews qualify, preventing an empty tab from passing on page count.
    if (view.getId() >= 0x7f000000 && view.getClass().getName().equals("androidx.recyclerview.widget.RecyclerView")) {
      try {
        Object adapter = view.getClass().getMethod("getAdapter").invoke(view);
        if (adapter != null) count = (Integer) adapter.getClass().getMethod("getItemCount").invoke(adapter);
      } catch (ReflectiveOperationException error) { android.util.Log.e("ClientQA", "DIY tab read failed", error); }
    }
    if (view instanceof ViewGroup) {
      ViewGroup group = (ViewGroup) view;
      for (int i = 0; i < group.getChildCount(); i++) count = Math.max(count, visibleCatalogItems(group.getChildAt(i)));
    }
    return count;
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

  private interface KeyCheck {
    void run() throws Exception;
  }

  private void keyboardChecks(Activity activity) throws Exception {
    int id =
        getTargetContext()
            .getResources()
            .getIdentifier("etTest", "id", getTargetContext().getPackageName());
    EditText editor = activity.findViewById(id);
    if (editor == null) throw new AssertionError("Source keyboard test editor missing");
    JSONArray checks = new JSONArray();
    int text = InputType.TYPE_CLASS_TEXT;
    checkKey(
        checks,
        "plain email insertion",
        () -> {
          setEditor(editor, text | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "");
          tapKey(97);
          expect(editor, "a");
        });
    checkKey(
        checks,
        "delete inserted letter",
        () -> {
          setEditor(editor, text, "a");
          tapKey(-5);
          expect(editor, "");
        });
    checkKey(
        checks,
        "supplementary emoji deletion",
        () -> {
          setEditor(editor, text, "A😀");
          tapKey(-5);
          expect(editor, "A");
        });
    checkKey(
        checks,
        "ZWJ emoji deletion",
        () -> {
          setEditor(editor, text, "A👩‍💻");
          tapKey(-5);
          expect(editor, "A");
        });
    checkKey(
        checks,
        "combining accent deletion matches reference platform behavior",
        () -> {
          setEditor(editor, text, "e\u0301");
          tapKey(-5);
          expect(editor, platformDelete("e\u0301"));
        });
    checkKey(
        checks,
        "selection replacement",
        () -> {
          setEditor(editor, text | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS, "replace");
          runOnMainSync(() -> editor.setSelection(0, 7));
          tapKey(98);
          expect(editor, "b");
        });
    checkKey(
        checks,
        "password plain insertion",
        () -> {
          setEditor(editor, text | InputType.TYPE_TEXT_VARIATION_PASSWORD, "");
          tapKey(97);
          expect(editor, "a");
        });
    checkKey(
        checks,
        "numeric insertion",
        () -> {
          setEditor(editor, InputType.TYPE_CLASS_NUMBER, "");
          tapKey(55);
          expect(editor, "7");
        });
    checkKey(
        checks,
        "phone insertion",
        () -> {
          setEditor(editor, InputType.TYPE_CLASS_PHONE, "");
          tapKey(51);
          expect(editor, "3");
        });
    write("keyboard-acceptance.json", checks.toString(2));
    setEditor(editor, text, "Make every tap yours.");
    SystemClock.sleep(400);
    capture("keyboard");
  }

  private void checkKey(JSONArray checks, String name, KeyCheck body) throws Exception {
    JSONObject result = new JSONObject();
    result.put("check", name);
    try {
      body.run();
      result.put("passed", true);
    } catch (Throwable error) {
      result.put("passed", false);
      result.put("error", android.util.Log.getStackTraceString(error));
    }
    checks.put(result);
    write("keyboard-acceptance.json", checks.toString(2));
  }

  private void setEditor(EditText editor, int type, String value) {
    boolean[] focused = new boolean[1];
    runOnMainSync(() -> focused[0] = editor.isAttachedToWindow() && editor.hasWindowFocus());
    if (!focused[0]) throw new AssertionError("Test must target the attached editor in the focused activity");
    runOnMainSync(
        () -> {
          editor.setInputType(type);
          editor.setText(value);
          editor.setSelection(editor.length());
          editor.requestFocus();
          InputMethodManager manager =
              (InputMethodManager) getTargetContext().getSystemService("input_method");
          manager.restartInput(editor);
          manager.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT);
        });
    SystemClock.sleep(1000);
  }

  private void expect(EditText editor, String expected) {
    String[] actual = new String[1];
    long until = SystemClock.uptimeMillis() + 2500;
    do {
      runOnMainSync(() -> actual[0] = editor.getText().toString());
      if (expected.equals(actual[0])) return;
      SystemClock.sleep(50);
    } while (SystemClock.uptimeMillis() < until);
    if (!expected.equals(actual[0]))
      throw new AssertionError("Expected " + expected + "; received " + actual[0]);
  }

  private String platformDelete(String text) {
    String[] result = new String[1];
    runOnMainSync(
        () -> {
          EditText baseline = new EditText(getTargetContext());
          baseline.setInputType(InputType.TYPE_CLASS_TEXT);
          baseline.setText(text);
          baseline.setSelection(baseline.length());
          android.text.method.TextKeyListener.getInstance(
                  false, android.text.method.TextKeyListener.Capitalize.NONE)
              .backspace(
                  baseline,
                  baseline.getText(),
                  KeyEvent.KEYCODE_DEL,
                  new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
          result[0] = baseline.getText().toString();
        });
    return result[0];
  }

  private void viewLifecycleAcceptance() throws Exception {
    JSONObject report=new JSONObject();JSONArray cycles=new JSONArray();Activity activity=null;
    try {
      String name="com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      Intent intent=new Intent(getTargetContext(),Class.forName(name,true,getTargetContext().getClassLoader())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
      runOnMainSync(()->{resumed=null;getTargetContext().startActivity(intent);});activity=await(name);
      EditText editor=(EditText)activityView(activity,"etTest");setEditor(editor,InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,"");
      for(int cycle=0;cycle<8;cycle++) {
        View keyboard=keyboardView("keyboard_view");Throwable[] problem=new Throwable[1];
        if(keyboard==null || !keyboard.getClass().getName().endsWith(".MainKeyboardView")) throw new AssertionError("Native key view is missing");
        runOnMainSync(()->{try {
          ViewGroup parent=(ViewGroup)keyboard.getParent();int position=parent.indexOfChild(keyboard);ViewGroup.LayoutParams params=keyboard.getLayoutParams();
          // The native view must survive valid framework detach/reattach.
          parent.removeView(keyboard);parent.addView(keyboard,position,params);
          Field field=keyboard.getClass().getDeclaredField("o0Oo0oo");field.setAccessible(true);View preview=(View)field.get(keyboard);
          if(preview==null || preview.getParent()==null) throw new AssertionError("Drawing preview was not attached");
          ViewGroup owner=(ViewGroup)preview.getParent();int count=0;
          for(int index=0;index<owner.getChildCount();index++)if(owner.getChildAt(index)==preview)count++;
          if(count!=1)throw new AssertionError("Drawing preview has duplicate ownership");
        }catch(Throwable error){problem[0]=error;}});
        if(problem[0]!=null)throw new Exception("Native keyboard reattachment failed",problem[0]);
        SystemClock.sleep(100);tapKey('a');expect(editor,"a");tapKey(-5);expect(editor,"");
        JSONObject check=new JSONObject();check.put("cycle",cycle);check.put("reattached_and_typed",true);cycles.put(check);
      }
      report.put("passed",true);
    }catch(Throwable error){report.put("passed",false);report.put("error",android.util.Log.getStackTraceString(error));capture("view-lifecycle-failure");throw new Exception(error);}
    finally {report.put("cycles",cycles);write("view-lifecycle-acceptance.json",report.toString(2));if(activity!=null){Activity last=activity;runOnMainSync(last::finish);}}
  }

  private void typingStabilityAcceptance() throws Exception {
    JSONObject report=new JSONObject();JSONArray cycles=new JSONArray();Activity activity=null;
    int events=0;
    try {
      String name="com.grow.diy.presentation.diy.ui.TestKeyboardActivity";
      int[] types={InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
          InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
          InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD,
          InputType.TYPE_CLASS_NUMBER};
      for(int cycle=0;cycle<32;cycle++) {
        if(activity==null || cycle%4==0) {
          if(activity!=null) {Activity old=activity;runOnMainSync(old::finish);SystemClock.sleep(200);}
          Intent intent=new Intent(getTargetContext(),Class.forName(name,true,getTargetContext().getClassLoader())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
          runOnMainSync(()->{resumed=null;getTargetContext().startActivity(intent);});activity=await(name);
        }
        EditText editor=(EditText)activityView(activity,"etTest");int type=types[cycle%types.length];
        setEditor(editor,type,"");
        java.util.concurrent.CountDownLatch frames=new java.util.concurrent.CountDownLatch(1);View settledRoot=keyboardRoot();
        runOnMainSync(()->settledRoot.postOnAnimation(()->settledRoot.postOnAnimation(frames::countDown)));
        if(!frames.await(3,java.util.concurrent.TimeUnit.SECONDS))throw new AssertionError("Rapid typing started before an IME frame was presented");
        SystemClock.sleep(200);
        String text=type==InputType.TYPE_CLASS_NUMBER?"12345678901234567890":"qwertyuiopasdfghjklz";
        for(char c:text.toCharArray()) {tapKey(c,0);events++;}
        long until=SystemClock.uptimeMillis()+4000;String[] actual={""};
        do {runOnMainSync(()->actual[0]=editor.getText().toString());if(actual[0].length()==text.length())break;SystemClock.sleep(30);}while(SystemClock.uptimeMillis()<until);
        if(!actual[0].equalsIgnoreCase(text)) {report.put("synthetic_expected",text);report.put("synthetic_observed",actual[0]);throw new AssertionError("Rapid keys lost, duplicated or changed in cycle "+cycle+": expected length "+text.length()+", observed "+actual[0].length());}
        for(int i=0;i<text.length();i++){tapKey(-5,0);events++;}
        expect(editor,"");
        runOnMainSync(()->((InputMethodManager)getTargetContext().getSystemService("input_method")).hideSoftInputFromWindow(editor.getWindowToken(),0));
        // Android can finish an earlier hide after a too-early show request.
        // Observe a settled hidden window, then reopen through one real tap.
        int hidden=0;until=SystemClock.uptimeMillis()+5000;
        do {hidden=ownImeVisible()?0:hidden+1;if(hidden>=3)break;SystemClock.sleep(100);}while(SystemClock.uptimeMillis()<until);
        if(hidden<3)throw new AssertionError("Keyboard did not finish hiding in cycle "+cycle);
        tapView(editor);
        until=SystemClock.uptimeMillis()+5000;while(!ownImeVisible()&&SystemClock.uptimeMillis()<until)SystemClock.sleep(50);
        if(!ownImeVisible()) throw new AssertionError("Keyboard did not reopen after typing cycle "+cycle);
        JSONObject item=new JSONObject();item.put("cycle",cycle);item.put("input_type",type);item.put("typed_and_deleted",text.length());item.put("reopened",true);cycles.put(item);
        report.put("cycles",cycles);report.put("key_events",events);write("typing-stability-acceptance.json",report.toString(2));
      }
      report.put("passed",true);report.put("scope","32 synthetic rapid typing/delete cycles; normal, email, password and numeric editors; eight activity instances and repeated hide/reopen. No personal typing captured.");
      capture("typing-stability-complete");
    } catch(Throwable error) {
      report.put("passed",false);report.put("error",android.util.Log.getStackTraceString(error));capture("typing-stability-failure");
      throw new Exception("Typing stability failed",error);
    } finally {
      report.put("cycles",cycles);report.put("key_events",events);write("typing-stability-acceptance.json",report.toString(2));
      if(activity!=null) {Activity last=activity;runOnMainSync(last::finish);}
    }
  }

  private void tapKey(int code) throws Exception {tapKey(code,220);}
  private void tapKey(int code,int settleMs) throws Exception {
    float[] point = new float[2];
    Throwable[] error = new Throwable[1];
    runOnMainSync(
        () -> {
          try {
            Class<?> mainType =
                Class.forName(
                    "com.grow.fotoaikeyboard.keyboardBase.keyboard.MainKeyboardView",
                    true,
                    getTargetContext().getClassLoader());
            Class<?> switcher = mainType.getDeclaredField("o00000o0").getType();
            Object manager = null;
            for (Field field : switcher.getDeclaredFields())
              if (Modifier.isStatic(field.getModifiers()) && field.getType() == switcher) {
                field.setAccessible(true);
                manager = field.get(null);
                break;
              }
            View keyboard = null;
            for (Method method : switcher.getMethods())
              if (method.getParameterCount() == 0
                  && mainType.isAssignableFrom(method.getReturnType())) {
                keyboard = (View) method.invoke(manager);
                if (keyboard != null) break;
              }
            if (keyboard == null || !keyboard.isShown())
              throw new AssertionError("Recovered MainKeyboardView is not visible");
            Object model = keyboard.getClass().getMethod("getKeyboard").invoke(keyboard);
            Object key = model.getClass().getMethod("HISPj7KHQ7", int.class).invoke(model, code);
            if (key == null) throw new AssertionError("No key in source layout for code " + code);
            Class<?> keyType = key.getClass();
            float x =
                keyType.getField("OooOoO").getInt(key)
                    + keyType.getField("OooOo0O").getInt(key) / 2f;
            float y =
                keyType.getField("OooOoOO").getInt(key)
                    + keyType.getField("OooOo0o").getInt(key) / 2f;
            int[] location = new int[2];
            keyboard.getLocationOnScreen(location);
            point[0] = location[0] + keyboard.getPaddingLeft() + x;
            point[1] = location[1] + keyboard.getPaddingTop() + y;
          } catch (Throwable problem) {
            error[0] = problem;
          }
        });
    if (error[0] != null) throw new Exception("Could not locate source key " + code, error[0]);
    tapPoint(point[0], point[1]);
    if(settleMs>0)SystemClock.sleep(settleMs);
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
