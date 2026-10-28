package com.lumakeys.bootstrap;

import android.content.Context;
import android.util.Log;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;

/** Keep source built-in fonts available without waiting for a remote catalog/lifecycle. */
public final class BundledFonts {
  private static final java.util.WeakHashMap<Object, Object> pending = new java.util.WeakHashMap<>();
  private BundledFonts() { }

  /** Built-in records are already available; their selection needs no DB wait. */
  public static boolean selectPredefined(Object controller, Object item, boolean showKeyboard, long delay) {
    try {
      if (item == null || !Boolean.TRUE.equals(item.getClass().getMethod("isPredefineData").invoke(item))) return false;
      Context context = (Context) controller.getClass().getField("BsUTWEAMAI").get(controller);
      Class<?> helper = Class.forName("com.grow.fotoaikeyboard.o0oo0o00.o000000O", true, context.getClassLoader());
      Class<?> itemType = Class.forName("com.example.basemodule.room.db_entities.ItemInstaFont", true, context.getClassLoader());
      String id = (String) item.getClass().getMethod("get_id").invoke(item);
      String type = (String) item.getClass().getMethod("getItemType").invoke(item);
      helper.getMethod("SJowARcXwM", Context.class, String.class).invoke(null, context, id);
      helper.getMethod("OyIbF7L6XB", Context.class, String.class).invoke(null, context, type);
      Object holder = controller.getClass().getField("OooO0OO").get(controller);
      Object views = holder.getClass().getField("eyd3OXAZgV").get(holder);
      Object drawer = views.getClass().getField("eyd3OXAZgV").get(views);
      if (drawer instanceof android.view.View) ((android.view.View) drawer).setVisibility(android.view.View.GONE);
      controller.getClass().getMethod("OoooO0", itemType, Boolean.class, long.class)
          .invoke(controller, item, Boolean.valueOf(showKeyboard), delay);
      Log.i("LumaCatalog", "Selected predefined font immediately");
      return true;
    } catch (Exception error) {
      Log.e("LumaCatalog", "Cannot select predefined font", error);
      return false;
    }
  }

  /** Source mapping algorithm, committed atomically before the next key event. */
  public static void applyMapping(Object controller, Object item) {
    try {
      java.util.HashMap<Integer, String> mapping = new java.util.HashMap<>();
      if (item != null) {
        Context context = (Context) controller.getClass().getField("BsUTWEAMAI").get(controller);
        Class<?> helper = Class.forName("com.grow.fotoaikeyboard.o0oo0o00.o000000O", true, context.getClassLoader());
        Class<?> itemType = Class.forName("com.example.basemodule.room.db_entities.ItemInstaFont", true, context.getClassLoader());
        if (Boolean.TRUE.equals(helper.getMethod("cWbN6pumKk", itemType, Context.class).invoke(null, item, context))) {
          controller.getClass().getField("OooOoO0").set(controller, null);
          return;
        }
        String[] data = (String[]) item.getClass().getMethod("getFontData").invoke(item);
        if (data == null || data.length < 52) throw new IllegalArgumentException("Source font requires 52 entries");
        for (int index = 0; index < 26; index++) {
          mapping.put(97 + index, String.valueOf(data[index]));
          mapping.put(65 + index, String.valueOf(data[26 + index]));
        }
        helper.getField("HISPj7KHQ7").set(null, mapping);
      }
      controller.getClass().getField("OooOoO0").set(controller, mapping);
      Log.i("LumaCatalog", "Applied source font mapping atomically: " + mapping.size());
    } catch (Exception error) {
      try { controller.getClass().getField("OooOoO0").set(controller, null); }
      catch (Exception ignored) { }
      Log.e("LumaCatalog", "Cannot apply source font mapping", error);
    }
  }

  private static ArrayList<Object> merge(Object manager, Object incoming) throws Exception {
    Context context = (Context) manager.getClass().getField("OooOOo0").get(manager);
    ClassLoader loader = context.getClassLoader();
    Class<?> options = Class.forName("com.grow.fotoaikeyboard.keyboardBase.keyboard.instaFont.InstaFontHelper$InstaFontDataController", true, loader);
    // The original strip callback inserts its own All and Default controls.
    Object config = options.getConstructor(boolean.class, boolean.class, int.class).newInstance(false, false, 0);
    Class<?> builtins = Class.forName("com.grow.fotoaikeyboard.o0oo0o00.o000000O", true, loader);
    Collection<?> source = (Collection<?>) builtins.getMethod("BsUTWEAMAI", Context.class, options).invoke(null, context, config);
    Object defaultItem = builtins.getMethod("DxDJysLV5r", Context.class).invoke(null, context);
    String defaultId = (String) defaultItem.getClass().getMethod("get_id").invoke(defaultItem);
    LinkedHashMap<String, Object> records = new LinkedHashMap<>();
    for (Object item : source) records.put((String) item.getClass().getMethod("get_id").invoke(item), item);
    if (incoming instanceof Collection) for (Object item : (Collection<?>) incoming) {
      String id = (String) item.getClass().getMethod("get_id").invoke(item);
      if (!id.equals("all") && !id.equals(defaultId)) records.put(id, item);
    }
    return new ArrayList<>(records.values());
  }

  public static void prime(Object manager, Object callback) {
    try {
      Object current = manager.getClass().getField("OooOo00").get(manager);
      ArrayList<Object> records = merge(manager, current);
      manager.getClass().getField("OooOo00").set(manager, records);
      Object token = new Object();
      pending.put(manager, token);
      // The source creates its RecyclerView adapter immediately after asking
      // for data. Deliver after that setup, just like its original async query.
      new android.os.Handler(android.os.Looper.getMainLooper()).post(() -> {
        try {
          if (pending.get(manager) != token) return;
          pending.remove(manager);
          Object context = manager.getClass().getField("OooOOo0").get(manager);
          if (context instanceof android.inputmethodservice.InputMethodService) {
            Object controller = context.getClass().getField("Oooo000").get(context);
            if (controller.getClass().getField("OoooO0O").get(controller) != manager) return;
          }
          // The original observer clears/replaces the earlier ArrayList during
          // synchronous delivery. Read the current list after adapter setup.
          ArrayList<Object> latest = merge(manager, manager.getClass().getField("OooOo00").get(manager));
          manager.getClass().getField("OooOo00").set(manager, latest);
          callback.getClass().getMethod("invoke", Object.class).invoke(callback, latest);
          Log.i("LumaCatalog", "Delivered source font records: " + latest.size());
        }
        catch (Exception error) { Log.e("LumaCatalog", "Cannot deliver source font records", error); }
      });
    } catch (Exception error) { Log.e("LumaCatalog", "Cannot bind source built-in fonts", error); }
  }

  public static Object observe(Object observer, Object incoming) {
    try {
      if (observer.getClass().getField("OooOOo0").getInt(observer) != 1) return incoming;
      Object manager = observer.getClass().getField("OooOOo").get(observer);
      if (manager == null || !manager.getClass().getName().equals("com.grow.fotoaikeyboard.o0oo0o00.o00000O0")) return incoming;
      return merge(manager, incoming);
    } catch (Exception error) { Log.e("LumaCatalog", "Cannot retain source built-in fonts", error); return incoming; }
  }
}
