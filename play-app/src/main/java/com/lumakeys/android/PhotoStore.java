package com.lumakeys.android;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public final class PhotoStore {
  private static Bitmap cached;

  private PhotoStore() {}

  public static File file(Context c) {
    return new File(c.getFilesDir(), "keyboard-photo.jpg");
  }

  public static synchronized Bitmap load(Context c) {
    if (cached == null && file(c).exists())
      cached = BitmapFactory.decodeFile(file(c).getAbsolutePath());
    return cached;
  }

  public static void importPhoto(Context context, Uri uri) throws Exception {
    Bitmap bitmap;
    if (Build.VERSION.SDK_INT >= 28) {
      bitmap =
          ImageDecoder.decodeBitmap(
              ImageDecoder.createSource(context.getContentResolver(), uri),
              (decoder, info, source) -> {
                int w = info.getSize().getWidth(), h = info.getSize().getHeight();
                float scale = Math.min(1f, 1200f / Math.max(w, h));
                decoder.setTargetSize(
                    Math.max(1, Math.round(w * scale)), Math.max(1, Math.round(h * scale)));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
              });
    } else {
      BitmapFactory.Options options = new BitmapFactory.Options();
      options.inJustDecodeBounds = true;
      try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
        BitmapFactory.decodeStream(stream, null, options);
      }
      int sample = 1;
      while (Math.max(options.outWidth, options.outHeight) / sample > 1600) sample *= 2;
      options.inJustDecodeBounds = false;
      options.inSampleSize = sample;
      try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
        bitmap = BitmapFactory.decodeStream(stream, null, options);
      }
    }
    if (bitmap == null) throw new IllegalArgumentException("This image could not be read.");
    File pending = new File(context.getFilesDir(), "keyboard-photo.pending");
    try (FileOutputStream stream = new FileOutputStream(pending)) {
      if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 88, stream))
        throw new IllegalStateException("Unable to save image.");
      stream.getFD().sync();
    }
    java.nio.file.Files.move(
        pending.toPath(),
        file(context).toPath(),
        java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    synchronized (PhotoStore.class) {
      cached = bitmap;
    }
  }
}
