package com.lumakeys.bootstrap;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.util.Log;
import android.widget.ImageView;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Decode verified local catalog files at useful grid resolution, off the UI thread. */
public final class CatalogArtwork {
  private static final ExecutorService workers = Executors.newFixedThreadPool(2);
  private static final Handler main = new Handler(Looper.getMainLooper());
  private static final WeakHashMap<ImageView, Object> requests = new WeakHashMap<>();
  private static final LruCache<String, Bitmap> cache = new LruCache<String, Bitmap>(16 * 1024 * 1024) {
    @Override protected int sizeOf(String key, Bitmap bitmap) { return bitmap.getAllocationByteCount(); }
  };

  private CatalogArtwork() { }

  public static boolean show(ImageView view, String address, int placeholder) {
    if (view == null || Looper.myLooper() != Looper.getMainLooper()) return false;
    if (requests.remove(view) != null) { view.animate().cancel(); view.setAlpha(1f); }
    if (address == null || !address.matches("file:///android_asset/offline_previews/[a-f0-9]{64}\\.(?:png|jpg|jpeg|webp)")) return false;
    Object token = new Object();
    requests.put(view, token);
    view.animate().cancel(); view.setAlpha(1f);
    Bitmap available = cache.get(address);
    if (available != null) { view.setImageBitmap(available); return true; }
    if (placeholder != 0) view.setImageResource(placeholder);
    WeakReference<ImageView> target = new WeakReference<>(view);
    Context context = view.getContext().getApplicationContext();
    String asset = address.substring("file:///android_asset/".length());
    workers.execute(() -> {
      Bitmap bitmap = cache.get(address);
      if (bitmap == null) {
        try {
          BitmapFactory.Options options = new BitmapFactory.Options();
          options.inJustDecodeBounds = true;
          try (InputStream input = context.getAssets().open(asset)) { BitmapFactory.decodeStream(input, null, options); }
          if (options.outWidth <= 0 || options.outHeight <= 0 || (long) options.outWidth * options.outHeight > 64000000)
            throw new IllegalStateException("Invalid or oversized bundled artwork");
          options.inSampleSize = 1;
          while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 1280) options.inSampleSize *= 2;
          options.inJustDecodeBounds = false;
          options.inPreferredConfig = Bitmap.Config.ARGB_8888;
          try (InputStream input = context.getAssets().open(asset)) { bitmap = BitmapFactory.decodeStream(input, null, options); }
          if (bitmap == null) throw new IllegalStateException("Bundled artwork decoder returned no image");
          cache.put(address, bitmap);
        } catch (Exception error) { Log.w("LumaArtwork", "Cannot decode bundled catalog artwork", error); }
        catch (OutOfMemoryError error) { cache.evictAll(); Log.w("LumaArtwork", "Catalog decode exceeded available memory", error); }
      }
      Bitmap decoded = bitmap;
      main.post(() -> {
        ImageView image = target.get();
        // A catalog may bind before its Fragment's first window attachment.
        // Recycled cells are rejected by token; detached live cells can still
        // receive their bitmap and display it when the source view reattaches.
        if (image == null || requests.get(image) != token || decoded == null) return;
        image.setImageBitmap(decoded);
        if (ValueAnimator.areAnimatorsEnabled()) {
          image.setAlpha(0.8f); image.animate().alpha(1f).setDuration(120).start();
        }
      });
    });
    return true;
  }
}
