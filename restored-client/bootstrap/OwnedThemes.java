package com.lumakeys.bootstrap;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** Install the owner's immutable packs and use the source Room/Apply flow. */
public final class OwnedThemes implements Application.ActivityLifecycleCallbacks {
  private static final ExecutorService worker = Executors.newSingleThreadExecutor();
  private static final Handler main = new Handler(Looper.getMainLooper());
  private final Context context;
  private final JSONArray themes;
  private boolean started;

  private OwnedThemes(Context context, JSONArray themes) {
    this.context = context.getApplicationContext();
    this.themes = themes;
  }

  public static void install(Context context) {
    try (InputStream input = context.getAssets().open("luma_my_themes.json")) {
      JSONObject manifest = new JSONObject(new String(read(input, 32768), StandardCharsets.UTF_8));
      ((Application) context.getApplicationContext()).registerActivityLifecycleCallbacks(
          new OwnedThemes(context, manifest.getJSONArray("themes")));
    } catch (Exception error) { Log.e("LumaOwnedThemes", "Owned theme manifest unavailable", error); }
  }

  private static byte[] read(InputStream input, int limit) throws Exception {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    byte[] buffer = new byte[8192]; int count;
    while ((count = input.read(buffer)) != -1) {
      if (output.size()+count > limit) throw new java.io.IOException("Owned theme size limit exceeded");
      output.write(buffer, 0, count);
    }
    return output.toByteArray();
  }

  private static String digest(byte[] data) throws Exception {
    StringBuilder text = new StringBuilder();
    for (byte item : MessageDigest.getInstance("SHA-256").digest(data))
      text.append(String.format(java.util.Locale.ROOT, "%02x", item & 255));
    return text.toString();
  }

  private JSONObject theme(String id) {
    for (int i=0; i<themes.length(); i++) {
      JSONObject item = themes.optJSONObject(i);
      if (item != null && item.optString("id").equals(id)) return item;
    }
    return null;
  }

  private Object prepare(JSONObject item) throws Exception {
    String folder = item.getString("folder");
    if (!folder.matches("[a-z0-9_]+")) throw new java.io.IOException("Invalid owned folder");
    byte[] payload;
    try (InputStream input = context.getAssets().open(item.getString("asset"))) {
      payload = read(input, 8*1024*1024);
    }
    if (!digest(payload).equals(item.getString("sha256")))
      throw new java.io.IOException("Owned theme checksum mismatch");
    File root = new File(context.getFilesDir(), "OwnedThemes").getCanonicalFile();
    File destination = new File(root, folder).getCanonicalFile();
    String prefix = destination.getPath()+File.separator;
    int count=0, bytes=0;
    try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(payload))) {
      ZipEntry entry;
      while ((entry=zip.getNextEntry()) != null) {
        if (entry.isDirectory()) continue;
        String name=entry.getName();
        if (!name.startsWith(folder+"/") || name.contains("\\") || name.contains("../")
            || !name.matches(".*\\.(json|png|jpg|ttf|ogg)"))
          throw new java.io.IOException("Unexpected owned pack entry");
        File target = new File(root, name).getCanonicalFile();
        if (!target.getPath().startsWith(prefix) || ++count > 128)
          throw new java.io.IOException("Unsafe owned pack entry");
        byte[] data=read(zip, 8*1024*1024); bytes+=data.length;
        if (bytes > 24*1024*1024) throw new java.io.IOException("Owned pack exceeds size limit");
        boolean matches=false;
        if (target.isFile() && target.length()==data.length) {
          try (InputStream existing=new java.io.FileInputStream(target)) {
            matches=digest(read(existing, 8*1024*1024)).equals(digest(data));
          }
        }
        if (!matches) {
          File parent=target.getParentFile();
          if (!parent.isDirectory() && !parent.mkdirs()) throw new java.io.IOException("Cannot create owned folder");
          File staging=new File(parent, target.getName()+".luma-tmp");
          try (FileOutputStream output=new FileOutputStream(staging)) { output.write(data); }
          if (!staging.renameTo(target)) throw new java.io.IOException("Cannot install owned theme file");
        }
      }
    }
    if (count != item.getInt("files") || !new File(destination, "data.json").isFile()
        || !new File(destination, "key/drawable/normal_key.png").isFile())
      throw new java.io.IOException("Owned theme components are incomplete");
    return register(item, destination);
  }

  private Object register(JSONObject item, File destination) throws Exception {
    ClassLoader loader=context.getClassLoader();
    Class<?> databaseType=Class.forName("com.example.basemodule.room.RoomAppSingleton", true, loader);
    Object database=databaseType.getField("OooO0o0").get(null);
    if (database == null) {
      Object companion=databaseType.getField("OooO0Oo").get(null);
      database=companion.getClass().getMethod("OooO0oO", Context.class).invoke(companion, context);
    }
    Object dao=database.getClass().getMethod("OooOO0O").invoke(database);
    Method lookup=dao.getClass().getMethod("OooO0Oo", String.class);
    Object previous=lookup.invoke(dao, item.getString("id"));
    if (previous != null && destination.getPath().equals(previous.getClass().getMethod("getThemePath").invoke(previous))
        && Boolean.FALSE.equals(previous.getClass().getMethod("isPremiumTheme").invoke(previous)))
      return previous;
    Class<?> entityType=Class.forName("com.example.basemodule.room.db_entities.DownloadedThemeEntity", true, loader);
    Object entity=entityType.getConstructor(String.class, String.class, String.class, String.class,
        String.class, boolean.class, boolean.class, long.class)
        .newInstance(item.getString("id"), item.getString("name"), destination.getPath(),
                     item.getString("folder"), "0", false, false, 0L);
    // Exact acquired-statement/bind/execute/transaction contract from the source
    // downloaded_themes DAO; no separate SQLite connection or purchase state.
    Object adapter=dao.getClass().getField("OooOOo").get(dao);
    Object statement=adapter.getClass().getMethod("HISPj7KHQ7").invoke(adapter);
    Class<?> statementType=statement.getClass();
    boolean begun=false;
    try {
      database.getClass().getMethod("eyd3OXAZgV").invoke(database);
      begun=true;
      adapter.getClass().getMethod("OooOO0o", statementType, Object.class).invoke(adapter, statement, entity);
      statementType.getMethod("Wja3o2vx62").invoke(statement);
      database.getClass().getMethod("OooO0o").invoke(database);
    } finally {
      try { if (begun) database.getClass().getMethod("OooO0O0").invoke(database); }
      finally { adapter.getClass().getMethod("OooO0oO", statementType).invoke(adapter, statement); }
    }
    Object saved=lookup.invoke(dao, item.getString("id"));
    if (saved == null) throw new java.io.IOException("Owned theme was not registered");
    Log.i("LumaOwnedThemes", "Installed and registered "+item.getString("id"));
    return saved;
  }

  public void onActivityCreated(Activity activity, Bundle state) {
    if (started) return;
    started=true;
    worker.execute(() -> {
      for (int i=0; i<themes.length(); i++) try { prepare(themes.getJSONObject(i)); }
      catch (Exception error) { Log.e("LumaOwnedThemes", "Cannot prepare bundled theme", error); }
    });
  }

  public void onActivityResumed(Activity activity) {
    if (!activity.getClass().getName().equals("com.grow.fotoaikeyboard.presentation.theme_details.views.ThemeDetailsActivity")) return;
    JSONObject item=theme(activity.getIntent().getStringExtra("themeId"));
    if (item == null) return;
    WeakReference<Activity> reference=new WeakReference<>(activity);
    worker.execute(() -> {
      try {
        Object entity=prepare(item);
        String id=item.getString("id");
        main.post(() -> showReady(reference, id, entity, 5));
      } catch (Exception error) {
        Log.e("LumaOwnedThemes", "Cannot open bundled theme", error);
      }
    });
  }

  private void showReady(WeakReference<Activity> reference, String id, Object entity, int remaining) {
    Activity activity=reference.get();
    if (activity == null || activity.isFinishing() || activity.isDestroyed()
        || !id.equals(activity.getIntent().getStringExtra("themeId"))) return;
    try {
      if (activity.getClass().getField("OooOo0o").get(activity) == null) return;
      activity.getClass().getField("Oooo0o").set(activity, entity);
      activity.getClass().getMethod("Oooo0").invoke(activity);
      if (remaining > 0) main.postDelayed(() -> showReady(reference, id, entity, remaining-1), 150);
    } catch (Exception error) { Log.e("LumaOwnedThemes", "Cannot bind installed theme controls", error); }
  }

  public void onActivityStarted(Activity activity) { }
  public void onActivityPaused(Activity activity) { }
  public void onActivityStopped(Activity activity) { }
  public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
  public void onActivityDestroyed(Activity activity) { }
}
