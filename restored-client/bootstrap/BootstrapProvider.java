package com.lumakeys.bootstrap;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;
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
import org.json.JSONArray;
import org.json.JSONObject;

/** Installs only immutable, bundled DIY defaults; saved user themes are untouched. */
public final class BootstrapProvider extends ContentProvider {
  /** Network is unnecessary for the explicitly bundled, hash-named previews. */
  public static boolean isBundledPreview(String address) {
    return address != null && address.matches(
        "file:///android_asset/offline_previews/[a-f0-9]{64}\\.(png|jpg|jpeg|webp|gif)");
  }

  @Override
  public boolean onCreate() {
    Context context = getContext();
    if (context == null) return false;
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
