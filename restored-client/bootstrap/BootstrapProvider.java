package com.lumakeys.bootstrap;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/** Installs only immutable, bundled DIY defaults; saved user themes are untouched. */
public final class BootstrapProvider extends ContentProvider {
  private static final java.util.WeakHashMap<Object, java.lang.ref.WeakReference<Object>> fontBindings = new java.util.WeakHashMap<>();
  public static void enableOwnFontPlayground(Context context, EditorInfo info) {
    if (info == null || !context.getPackageName().equals(info.packageName)) return;
    int kind = info.inputType & InputType.TYPE_MASK_CLASS;
    int variation = info.inputType & InputType.TYPE_MASK_VARIATION;
    boolean allowed = kind == InputType.TYPE_CLASS_TEXT && (variation == InputType.TYPE_TEXT_VARIATION_NORMAL
        || variation == InputType.TYPE_TEXT_VARIATION_SHORT_MESSAGE || variation == InputType.TYPE_TEXT_VARIATION_LONG_MESSAGE);
    try {
      context.getClass().getField("OooOoO0").setBoolean(context, allowed);
      if (allowed) {
        // The source skipped this setup before disabling its own package.
        // Enabling the menu flag afterward alone leaves a freshly inflated,
        // visible strip with no manager/adapter, so the menu skips initialization.
        Object controller = context.getClass().getField("Oooo000").get(context);
        Object binding = controller.getClass().getField("OooO0OO").get(controller);
        Object existingManager = controller.getClass().getField("OoooO0O").get(controller);
        Object existingAdapter = controller.getClass().getField("OoooO00").get(controller);
        Object existingStrip = controller.getClass().getField("OooO").get(controller);
        java.lang.ref.WeakReference<Object> remembered = fontBindings.get(controller);
        if (remembered != null && remembered.get() == binding && existingManager != null
            && existingAdapter != null && existingStrip instanceof android.view.View) return;
        Object lifecycle = context.getClass().getField("Oooo0o0").get(context);
        ClassLoader loader = context.getClassLoader();
        Class<?> lifecycleType = Class.forName("com.grow.fotoaikeyboard.o000OoOO.Oooo0", true, loader);
        Class<?> managerType = Class.forName("com.grow.fotoaikeyboard.o0oo0o00.o00000O0", true, loader);
        Object manager = managerType.getConstructor(Context.class, lifecycleType).newInstance(context, lifecycle);
        controller.getClass().getField("OoooO0O").set(controller, manager);
        controller.getClass().getMethod("OooOo00").invoke(controller);
        // LiveData may synchronously deliver its cached list before the source
        // initializer creates the adapter. Supply the same original adapter
        // type first; the source initializer then installs its final instance.
        Class<?> adapterType = Class.forName("com.grow.fotoaikeyboard.o0oo0o00.o000OOo", true, loader);
        Class<?> callbackType = Class.forName("com.grow.fotoaikeyboard.o0oo0Ooo.oO000O0", true, loader);
        Object callback = callbackType.getConstructor(controller.getClass(), int.class).newInstance(controller, 1);
        Object[] values = new Object[9];
        values[0] = context; values[1] = controller;
        String[] colors = {"OooOOoo", "OooOo0O", "OooOo0o", "OooOo00", "OooOo0", "OooOo"};
        for (int index = 0; index < colors.length; index++)
          values[index + 2] = controller.getClass().getField(colors[index]).getInt(controller);
        values[8] = callback;
        java.lang.reflect.Constructor<?> constructor = null;
        for (java.lang.reflect.Constructor<?> candidate : adapterType.getConstructors())
          if (candidate.getParameterTypes().length == 9) { constructor = candidate; break; }
        if (constructor == null) throw new NoSuchMethodException("Original font adapter constructor");
        controller.getClass().getField("OoooO00").set(controller, constructor.newInstance(values));
        controller.getClass().getMethod("o000oOoO").invoke(controller);
        Object strip = controller.getClass().getField("OooO").get(controller);
        if (strip instanceof android.view.View) ((android.view.View) strip).setVisibility(android.view.View.GONE);
        fontBindings.put(controller, new java.lang.ref.WeakReference<>(binding));
        Log.i("LumaCatalog", "Initialized original font manager and strip for safe playground text");
      }
    }
    catch (ReflectiveOperationException error) { Log.e("LumaCatalog", "Cannot apply playground font policy", error); }
  }
  /** Network is unnecessary for the explicitly bundled, hash-named previews. */
  public static boolean isBundledPreview(String address) {
    if (address == null) return false;
    if (address.matches("file:///android_asset/offline_previews/[a-f0-9]{64}\\.(png|jpg|jpeg|webp|gif)")) return true;
    Uri uri = Uri.parse(address);
    return "https".equals(uri.getScheme()) && "s3.growsolutions.tech".equals(uri.getHost())
        && uri.getQuery() == null && uri.getPath() != null
        && uri.getPath().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpg|jpeg|webp|gif)");
  }

  public static List<InetAddress> resolveAllowedHost(String host) throws UnknownHostException {
    if (!"s3.growsolutions.tech".equals(host))
      throw new UnknownHostException("Owned service is not configured for this host");
    return Arrays.asList(InetAddress.getAllByName(host));
  }

  /** Only local catalog operations bypass the inherited remote token scheduler. */
  public static boolean useBundledOperation(Object model, Object operation) {
    if (model == null || operation == null) return false;
    String name = model.getClass().getName();
    if (name.equals("com.grow.fotoaikeyboard.o0ooo00o.o00O0O00")) {
      String action = operation.getClass().getName();
      if (action.equals("com.grow.fotoaikeyboard.o0ooo00o.o00O0")) return true;
      if (action.equals("com.grow.fotoaikeyboard.o.R7N8DF4OVS")) {
        try { return operation.getClass().getField("OooOOo0").getInt(operation) == 5; }
        catch (ReflectiveOperationException error) { return false; }
      }
    }
    if (name.equals("com.grow.fotoaikeyboard.o.BsUTWEAMAI")
        && operation.getClass().getName().equals("com.grow.fotoaikeyboard.o.Wja3o2vx62")) return true;
    if (name.equals("com.grow.fotoaikeyboard.o0ooooOo.oO000o00")
        && operation.getClass().getName().equals("com.grow.fotoaikeyboard.o0ooooOo.oO0OOo0o")) {
      try { return operation.getClass().getField("OooOOo0").getInt(operation) == 2; }
      catch (ReflectiveOperationException error) { return false; }
    }
    if (name.equals("com.grow.fotoaikeyboard.o0oooOo.oO0OOO00")
        && operation.getClass().getName().equals("com.grow.fotoaikeyboard.o0oooOo.oO00o00")) return true;
    if (Arrays.asList(
        "com.grow.fotoaikeyboard.o0oOOoo0.oOO00O",
        "com.grow.fotoaikeyboard.o0oOOooo.o0O0O0Oo",
        "com.grow.fotoaikeyboard.o0oOo0.o000000",
        "com.grow.fotoaikeyboard.o0oOo00.o000O0",
        "com.grow.fotoaikeyboard.o0oOo00O.o000O000",
        "com.grow.fotoaikeyboard.o0oOo0O.o0O000o0",
        "com.grow.fotoaikeyboard.o0oOooOO.oo0oO0").contains(name)) return true;
    if (name.equals("com.grow.fotoaikeyboard.o0ooooOo.oO000o00")
        && operation.getClass().getName().equals("com.grow.fotoaikeyboard.o.DxDJysLV5r")) {
      try {
        return operation.getClass().getField("OooOOo0").getInt(operation) == 5;
      } catch (ReflectiveOperationException error) {
        Log.e("LumaCatalog", "Cannot inspect local detail operation", error);
      }
    }
    return false;
  }

  /** Reuse exact recovered metadata for the selected ID; no server/user state is invented. */
  public static Object themeDetails(Context context, Map<?, ?> query) throws Exception {
    JSONObject catalog;
    try (InputStream input = context.getAssets().open("themes_static.json")) {
      ByteArrayOutputStream data = new ByteArrayOutputStream();
      copy(input, data);
      catalog = new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
    }
    JSONArray selected = new JSONArray();
    JSONArray items = catalog.getJSONArray("data");
    for (int i = 0; i < items.length(); i++) {
      JSONObject item = items.getJSONObject(i);
      String id = item.optString("_id");
      if (!id.isEmpty() && query.containsValue(id)) {
        selected.put(item);
        break;
      }
    }
    JSONObject response = new JSONObject();
    response.put("status", selected.length() == 1);
    response.put("message", selected.length() == 1 ? "Bundled theme metadata" : "Theme is not in the bundled catalog");
    response.put("data", selected);
    ClassLoader loader = context.getClassLoader();
    Class<?> gson = Class.forName("com.grow.fotoaikeyboard.o0o000OO.o00Oo0", true, loader);
    Class<?> result = Class.forName("com.example.basemodule.di.apiModels.ThemeDetailsResponse", true, loader);
    return gson.getMethod("R7N8DF4OVS", Class.class, String.class)
        .invoke(gson.getDeclaredConstructor().newInstance(), result, response.toString());
  }

  /** Related themes from the recovered catalog, excluding the selected theme. */
  public static Object themeRecommendations(Context context, Map<?, ?> query) throws Exception {
    JSONObject catalog;
    try (InputStream input = context.getAssets().open("themes_static.json")) {
      ByteArrayOutputStream data = new ByteArrayOutputStream();
      copy(input, data);
      catalog = new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
    }
    JSONArray items = catalog.getJSONArray("data");
    JSONArray related = new JSONArray();
    for (int i = 0; i < items.length() && related.length() < 20; i++) {
      JSONObject item = items.getJSONObject(i);
      if (!query.containsValue(item.optString("_id"))) related.put(item);
    }
    JSONObject response = new JSONObject();
    response.put("status", true);
    response.put("message", "Bundled catalog recommendations");
    response.put("data", related);
    ClassLoader loader = context.getClassLoader();
    Class<?> gson = Class.forName("com.grow.fotoaikeyboard.o0o000OO.o00Oo0", true, loader);
    Class<?> result = Class.forName("com.example.basemodule.di.apiModels.ThemeDetailsRecommendedResponse", true, loader);
    return gson.getMethod("R7N8DF4OVS", Class.class, String.class)
        .invoke(gson.getDeclaredConstructor().newInstance(), result, response.toString());
  }

  /** Actual free-pack images and catalog fields recovered from their public ZIPs. */
  public static Object stickerDetails(Context context, Map<?, ?> query) throws Exception {
    JSONObject catalog;
    try (InputStream input = context.getAssets().open("luma_sticker_details.json")) {
      ByteArrayOutputStream data = new ByteArrayOutputStream();
      copy(input, data);
      catalog = new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
    }
    JSONObject selected = null;
    java.util.Iterator<String> ids = catalog.keys();
    while (ids.hasNext()) {
      String id = ids.next();
      if (query.containsValue(id)) { selected = catalog.getJSONObject(id); break; }
    }
    JSONObject response = new JSONObject();
    response.put("status", selected != null);
    response.put("message", selected != null ? "Bundled sticker metadata" : "Sticker is not in the bundled catalog");
    response.put("data", selected != null ? selected : JSONObject.NULL);
    ClassLoader loader = context.getClassLoader();
    Class<?> gson = Class.forName("com.grow.fotoaikeyboard.o0o000OO.o00Oo0", true, loader);
    Class<?> result = Class.forName("com.example.basemodule.di.apiModels.ItemStickerDetailsResponse", true, loader);
    return gson.getMethod("R7N8DF4OVS", Class.class, String.class)
        .invoke(gson.getDeclaredConstructor().newInstance(), result, response.toString());
  }

  @Override
  public boolean onCreate() {
    Context context = getContext();
    if (context == null) return false;
    FreeThemeCollection.install(context);
    OwnedThemes.install(context);
    try {
      JSONObject manifest;
      try (InputStream input = context.getAssets().open("luma_bootstrap/manifest.json")) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        copy(input, data);
        manifest = new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8));
      }
      File root = new File(context.getFilesDir(), "DIY/DefaultData").getCanonicalFile();
      String prefix = root.getPath() + File.separator;
      JSONArray files = manifest.getJSONArray("files");
      for (int index = 0; index < files.length(); index++) {
        JSONObject item = files.getJSONObject(index);
        String relative = item.getString("path");
        if (!(relative.startsWith("default_key/")
            || relative.startsWith("diy_default/")
            || relative.startsWith("diy_love/"))) throw new IOException("Unexpected bundled pack");
        File target = new File(root, relative).getCanonicalFile();
        if (!target.getPath().startsWith(prefix)) throw new IOException("Unsafe bundled path");
        String expected = item.getString("sha256");
        if (target.isFile()
            && target.length() == item.getLong("bytes")
            && expected.equals(digest(target))) continue;
        File parent = target.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs())
          throw new IOException("Cannot create template directory");
        File temporary = File.createTempFile(".luma-", ".tmp", parent);
        try {
          try (InputStream input = context.getAssets().open("luma_bootstrap/" + relative);
              FileOutputStream output = new FileOutputStream(temporary)) {
            copy(input, output);
            output.getFD().sync();
          }
          if (!expected.equals(digest(temporary)))
            throw new IOException("Bundled asset checksum mismatch");
          Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } finally {
          if (temporary.exists()) temporary.delete();
        }
      }
      Log.i("LumaTemplates", "Verified " + files.length() + " bundled DIY template files");
      return true;
    } catch (Exception error) {
      // The recovered loader can still retry its original bundled archives. An
      // unavailable default asset must never turn startup into a process crash.
      Log.e("LumaTemplates", "Could not prepare bundled defaults", error);
      return false;
    }
  }

  private static void copy(InputStream input, java.io.OutputStream output) throws IOException {
    byte[] buffer = new byte[8192];
    int count;
    while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
  }

  private static String digest(File file) throws Exception {
    MessageDigest digest = MessageDigest.getInstance("SHA-256");
    try (InputStream input = new FileInputStream(file)) {
      byte[] buffer = new byte[8192];
      int count;
      while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
    }
    StringBuilder text = new StringBuilder();
    for (byte value : digest.digest())
      text.append(String.format(java.util.Locale.ROOT, "%02x", value & 255));
    return text.toString();
  }

  @Override
  public String getType(Uri uri) {
    return null;
  }

  @Override
  public Cursor query(
      Uri uri, String[] projection, String selection, String[] arguments, String order) {
    throw new UnsupportedOperationException();
  }

  @Override
  public Uri insert(Uri uri, ContentValues values) {
    throw new UnsupportedOperationException();
  }

  @Override
  public int delete(Uri uri, String selection, String[] arguments) {
    throw new UnsupportedOperationException();
  }

  @Override
  public int update(Uri uri, ContentValues values, String selection, String[] arguments) {
    throw new UnsupportedOperationException();
  }
}
