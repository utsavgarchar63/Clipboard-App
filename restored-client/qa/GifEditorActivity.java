package com.lumakeys.qa;

import android.app.Activity;
import android.os.Bundle;
import android.view.inputmethod.InputConnection;
import android.view.inputmethod.InputConnectionWrapper;
import android.view.inputmethod.InputContentInfo;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.ImageView;

/** Separate, disposable GIF-capable recipient; never included in the client APK. */
public final class GifEditorActivity extends Activity {
  @Override public void onCreate(Bundle state) {
    super.onCreate(state);
    LinearLayout page = new LinearLayout(this);
    page.setOrientation(LinearLayout.VERTICAL);
    page.setPadding(24, 24, 24, 24);
    ImageView image = new ImageView(this);
    EditText editor = new EditText(this) {
      @Override public InputConnection onCreateInputConnection(EditorInfo info) {
        InputConnection connection = super.onCreateInputConnection(info);
        info.contentMimeTypes = new String[] {"image/gif", "image/png"};
        return connection == null ? null : new InputConnectionWrapper(connection, false) {
          @Override public boolean commitContent(InputContentInfo content, int flags, Bundle options) {
            try {
              if ((flags & InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION) != 0) content.requestPermission();
              // Exercise a real recipient contract, without sending a message.
              try (java.io.InputStream input = getContentResolver().openInputStream(content.getContentUri())) {
                android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(input);
                if (bitmap == null) return false;
                image.setImageBitmap(bitmap);
                image.setContentDescription("qa-gif-content-received");
              }
              return true;
            } catch (Exception error) { return false; }
          }
        };
      }
    };
    editor.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
    editor.setText("External recipient unchanged");
    editor.setSelection(editor.length());
    editor.setContentDescription("qa-gif-recipient");
    page.addView(editor, new LinearLayout.LayoutParams(-1, 240));
    page.addView(image, new LinearLayout.LayoutParams(-1, 160));
    Button close = new Button(this);
    close.setText("Close test editor");
    close.setOnClickListener(view -> finish());
    page.addView(close);
    setContentView(page);
    editor.requestFocus();
    editor.postDelayed(() -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
        .showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT), 400);
  }
}
