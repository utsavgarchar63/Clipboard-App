package com.lumakeys.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
  private static final int PICK_PHOTO = 41;
  private Prefs prefs;
  private LinearLayout root, body;
  private FrameLayout content;
  private int tab;
  private String filter = "All";
  private final ExecutorService imageWorker = Executors.newSingleThreadExecutor();

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    prefs = new Prefs(this);
    if (state != null) {
      tab = state.getInt("tab");
      filter = state.getString("filter", "All");
    }
    root = Ui.column(this);
    root.setBackgroundColor(Ui.BG);
    if (Build.VERSION.SDK_INT >= 30) {
      getWindow().setDecorFitsSystemWindows(false);
      root.setOnApplyWindowInsetsListener(
          (v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars());
            android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return insets;
          });
    } else root.setFitsSystemWindows(true);
    content = new FrameLayout(this);
    root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    setContentView(root);
    showTab(tab);
    if (getIntent().getBooleanExtra("open_sandbox", false)) {
      startActivity(new Intent(this, SandboxActivity.class));
      getIntent().removeExtra("open_sandbox");
    }
  }

  @Override
  protected void onResume() {
    super.onResume();
    if (content != null) showTab(tab);
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    state.putInt("tab", tab);
    state.putString("filter", filter);
    super.onSaveInstanceState(state);
  }

  @Override
  protected void onDestroy() {
    imageWorker.shutdown();
    super.onDestroy();
  }

  private void showTab(int selected) {
    tab = selected;
    content.removeAllViews();
    if (root.getChildCount() > 1) root.removeViewAt(1);
    ScrollView scroll = new ScrollView(this);
    scroll.setFillViewport(true);
    scroll.setClipToPadding(false);
    scroll.setVerticalScrollBarEnabled(false);
    body = Ui.column(this);
    body.setPadding(dp(22), dp(19), dp(22), dp(24));
    scroll.addView(body);
    content.addView(scroll);
    header();
    switch (tab) {
      case 1:
        studio();
        break;
      case 2:
        styles();
        break;
      case 3:
        settings();
        break;
      default:
        themes();
    }
    nav();
  }

  private int dp(float value) {
    return Ui.dp(this, value);
  }

  private void header() {
    LinearLayout header = Ui.row(this);
    TextView logo = Ui.text(this, "L", 24, Color.WHITE, true);
    logo.setGravity(Gravity.CENTER);
    logo.setBackground(Ui.shape(Ui.ACCENT, 13, this));
    header.addView(logo, new LinearLayout.LayoutParams(dp(40), dp(40)));
    TextView name = Ui.text(this, "Luma Keys", 20, Ui.INK, true);
    name.setPadding(dp(11), 0, 0, 0);
    header.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
    TextView badge = Ui.text(this, "ON DEVICE", 9, Ui.ACCENT, true);
    badge.setLetterSpacing(.1f);
    badge.setPadding(dp(9), dp(7), dp(9), dp(7));
    badge.setBackground(Ui.shape(0xFFECE9FF, 20, this));
    header.addView(badge);
    body.addView(header);
    Ui.space(body, 26);
  }

  private void title(String value, String subtitle) {
    TextView title = Ui.text(this, value, 30, Ui.INK, true);
    title.setLetterSpacing(-.035f);
    title.setLineSpacing(0, 1.03f);
    body.addView(title);
    Ui.space(body, 8);
    TextView sub = Ui.text(this, subtitle, 14, Ui.MUTED, false);
    sub.setLineSpacing(dp(3), 1);
    body.addView(sub);
    Ui.space(body, 22);
  }

  private void section(String name, String trailing) {
    LinearLayout row = Ui.row(this);
    row.addView(Ui.text(this, name, 19, Ui.INK, true), new LinearLayout.LayoutParams(0, -2, 1));
    if (trailing != null) row.addView(Ui.text(this, trailing, 11, Ui.MUTED, false));
    body.addView(row);
    Ui.space(body, 13);
  }

  private void themes() {
    title("A little more you.\nIn every message.", "A keyboard that feels as good as it looks.");
    KeyboardPreview preview = new KeyboardPreview(this, prefs.theme(), true);
    body.addView(preview, new LinearLayout.LayoutParams(-1, dp(203)));
    LinearLayout label = Ui.row(this);
    TextView current =
        Ui.text(this, "●  " + prefs.theme().name + " · current theme", 11, Ui.MUTED, false);
    label.addView(current, new LinearLayout.LayoutParams(0, -2, 1));
    TextView tryIt = Ui.text(this, "Try it  ↗", 12, Ui.ACCENT, true);
    tryIt.setPadding(dp(8), dp(14), 0, dp(14));
    tryIt.setOnClickListener(v -> openSandbox());
    tryIt.setContentDescription("Try your keyboard");
    tryIt.setFocusable(true);
    label.addView(tryIt);
    body.addView(label);
    if (!isDefault()) {
      setupCard();
      Ui.space(body, 24);
    } else Ui.space(body, 12);
    section("Find your mood", "6 original themes");
    LinearLayout chips = Ui.row(this);
    for (String category : new String[] {"All", "Gradient", "Minimal"}) {
      TextView chip =
          Ui.button(
              this,
              category,
              filter.equals(category) ? Ui.INK : Color.WHITE,
              filter.equals(category) ? Color.WHITE : Ui.MUTED,
              () -> {
                filter = category;
                showTab(0);
              });
      chip.setMinHeight(dp(37));
      LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, dp(40));
      p.setMargins(0, 0, dp(8), 0);
      chips.addView(chip, p);
    }
    body.addView(chips);
    Ui.space(body, 14);
    LinearLayout row = null;
    int index = 0;
    for (ThemeSpec theme : ThemeSpec.PRESETS) {
      if (!filter.equals("All") && !filter.equals(theme.category)) continue;
      if (index % 2 == 0) {
        row = Ui.row(this);
        row.setGravity(Gravity.TOP);
        body.addView(row);
      }
      LinearLayout card = Ui.column(this);
      card.setPadding(dp(7), dp(7), dp(7), dp(11));
      android.graphics.drawable.GradientDrawable bg = Ui.shape(Color.WHITE, 21, this);
      boolean active = theme.id.equals(prefs.themeId());
      if (active) bg.setStroke(dp(2), Ui.ACCENT);
      card.setBackground(bg);
      KeyboardPreview thumb = new KeyboardPreview(this, theme, false);
      card.addView(thumb, new LinearLayout.LayoutParams(-1, dp(105)));
      LinearLayout caption = Ui.row(this);
      caption.setPadding(dp(5), dp(11), dp(5), 0);
      caption.addView(
          Ui.text(this, theme.name, 14, Ui.INK, true), new LinearLayout.LayoutParams(0, -2, 1));
      caption.addView(Ui.text(this, active ? "✓" : "↗", 15, active ? Ui.ACCENT : Ui.MUTED, true));
      card.addView(caption);
      LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(0, -2, 1);
      cardParams.setMargins(index % 2 == 0 ? 0 : dp(6), 0, index % 2 == 0 ? dp(6) : 0, dp(12));
      row.addView(card, cardParams);
      card.setContentDescription("Apply " + theme.name + " theme" + (active ? ", selected" : ""));
      card.setFocusable(true);
      card.setOnClickListener(
          v -> {
            prefs.theme(theme.id);
            showTab(0);
            toast(theme.name + " applied");
          });
      index++;
    }
    Ui.space(body, 4);
    TextView studio =
        Ui.button(this, "Make a photo keyboard  ↗", 0xFFECE9FF, Ui.ACCENT, () -> showTab(1));
    body.addView(studio, new LinearLayout.LayoutParams(-1, dp(50)));
  }

  private void setupCard() {
    LinearLayout card = Ui.column(this);
    card.setPadding(dp(17), dp(15), dp(17), dp(15));
    card.setBackground(Ui.shape(0xFFEDEAFB, 19, this));
    card.addView(Ui.text(this, "Make yourself at home", 16, Ui.INK, true));
    Ui.space(card, 5);
    TextView note = Ui.text(this, "Two quick steps. Then type your way.", 12, Ui.MUTED, false);
    card.addView(note);
    Ui.space(card, 13);
    LinearLayout buttons = Ui.row(this);
    boolean enabled = isEnabled();
    TextView enable =
        Ui.button(
            this,
            enabled ? "1. Enabled ✓" : "1. Enable",
            enabled ? 0xFFDAD5F2 : Ui.ACCENT,
            enabled ? Ui.ACCENT : Color.WHITE,
            () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)));
    buttons.addView(enable, Ui.weighted());
    View gap = new View(this);
    buttons.addView(gap, new LinearLayout.LayoutParams(dp(8), 1));
    TextView choose =
        Ui.button(
            this,
            "2. Choose Luma",
            Color.WHITE,
            Ui.ACCENT,
            () ->
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .showInputMethodPicker());
    buttons.addView(choose, Ui.weighted());
    card.addView(buttons);
    body.addView(card);
  }

  private boolean isEnabled() {
    InputMethodManager im = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
    for (InputMethodInfo info : im.getEnabledInputMethodList())
      if (getPackageName().equals(info.getPackageName())) return true;
    return false;
  }

  private boolean isDefault() {
    String current =
        Settings.Secure.getString(getContentResolver(), Settings.Secure.DEFAULT_INPUT_METHOD);
    ComponentName component = current == null ? null : ComponentName.unflattenFromString(current);
    return component != null && getPackageName().equals(component.getPackageName());
  }

  private void studio() {
    title("Your photo.\nYour keyboard.", "Turn a favorite moment into your everyday backdrop.");
    boolean hasPhoto = PhotoStore.file(this).exists();
    ThemeSpec t = hasPhoto ? ThemeSpec.find("photo") : prefs.theme();
    body.addView(new KeyboardPreview(this, t, true), new LinearLayout.LayoutParams(-1, dp(220)));
    Ui.space(body, 17);
    body.addView(
        Ui.button(
            this,
            hasPhoto ? "Choose another photo" : "Choose a photo",
            Ui.ACCENT,
            Color.WHITE,
            this::choosePhoto),
        new LinearLayout.LayoutParams(-1, dp(52)));
    Ui.space(body, 14);
    TextView privacy =
        Ui.text(
            this,
            "Your image stays on this device. Photos are centered to fill the keyboard.",
            12,
            Ui.MUTED,
            false);
    privacy.setLineSpacing(dp(3), 1);
    body.addView(privacy);
    Ui.space(body, 28);
    if (hasPhoto) {
      section("Set the atmosphere", null);
      body.addView(Ui.text(this, "Background shade", 14, Ui.INK, true));
      SeekBar shade = new SeekBar(this);
      shade.setMax(80);
      shade.setProgress(prefs.photoShade());
      shade.setContentDescription("Photo background shade");
      shade.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.ACCENT));
      shade.setOnSeekBarChangeListener(
          new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean user) {}

            public void onStartTrackingTouch(SeekBar bar) {}

            public void onStopTrackingTouch(SeekBar bar) {
              prefs.photoShade(bar.getProgress());
              showTab(1);
            }
          });
      body.addView(shade, new LinearLayout.LayoutParams(-1, dp(54)));
      Ui.space(body, 16);
      body.addView(
          Ui.button(
              this,
              prefs.themeId().equals("photo") ? "Photo theme is active ✓" : "Apply photo theme",
              Ui.INK,
              Color.WHITE,
              () -> {
                prefs.theme("photo");
                showTab(1);
                toast("Your photo theme is ready");
              }),
          new LinearLayout.LayoutParams(-1, dp(52)));
    }
    Ui.space(body, 30);
    section("Made to feel like you", null);
    infoCard("01", "Pick a moment", "A landscape, a pet, a color you love.");
    infoCard("02", "Find the balance", "Adjust shade to keep your keys readable.");
    infoCard("03", "Make it yours", "Apply it and try your new keyboard.");
  }

  private void choosePhoto() {
    Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
    i.setType("image/*");
    i.addCategory(Intent.CATEGORY_OPENABLE);
    try {
      startActivityForResult(i, PICK_PHOTO);
    } catch (ActivityNotFoundException e) {
      toast("No photo picker is available on this device.");
    }
  }

  @Override
  protected void onActivityResult(int request, int result, Intent data) {
    super.onActivityResult(request, result, data);
    if (request != PICK_PHOTO || result != RESULT_OK || data == null || data.getData() == null)
      return;
    Uri uri = data.getData();
    toast("Preparing your photo…");
    imageWorker.execute(
        () -> {
          try {
            PhotoStore.importPhoto(getApplicationContext(), uri);
            runOnUiThread(
                () -> {
                  if (!isDestroyed()) {
                    prefs.theme("photo");
                    showTab(1);
                    toast("Photo theme applied");
                  }
                });
          } catch (Exception error) {
            runOnUiThread(
                () -> {
                  if (!isDestroyed())
                    new AlertDialog.Builder(this)
                        .setTitle("Couldn't open that photo")
                        .setMessage("Try a different image or a smaller file.")
                        .setPositiveButton("OK", null)
                        .show();
                });
          }
        });
  }

  private void styles() {
    title("Say it with style.", "Same words. A whole new personality.");
    LinearLayout note = Ui.column(this);
    note.setPadding(dp(18), dp(19), dp(18), dp(19));
    note.setBackground(Ui.shape(0xFFEDEAFB, 20, this));
    note.addView(Ui.text(this, "Small details. Big energy.", 20, Ui.ACCENT, true));
    Ui.space(note, 8);
    note.addView(
        Ui.text(
            this,
            "Choose a style here, or tap the style name on your keyboard to cycle through them.",
            13,
            Ui.MUTED,
            false));
    body.addView(note);
    Ui.space(body, 23);
    for (String name : TextStyles.NAMES) {
      boolean chosen = prefs.style().equals(name);
      LinearLayout card = Ui.column(this);
      card.setPadding(dp(18), dp(16), dp(18), dp(16));
      android.graphics.drawable.GradientDrawable bg = Ui.shape(Color.WHITE, 18, this);
      if (chosen) bg.setStroke(dp(2), Ui.ACCENT);
      card.setBackground(bg);
      LinearLayout label = Ui.row(this);
      label.addView(
          Ui.text(this, name, 12, chosen ? Ui.ACCENT : Ui.MUTED, true),
          new LinearLayout.LayoutParams(0, -2, 1));
      label.addView(Ui.text(this, chosen ? "SELECTED ✓" : "↗", 10, Ui.ACCENT, true));
      card.addView(label);
      Ui.space(card, 10);
      card.addView(Ui.text(this, TextStyles.apply("Hello, lovely", name), 23, Ui.INK, false));
      card.setContentDescription("Select " + name + " text style");
      card.setFocusable(true);
      card.setOnClickListener(
          v -> {
            prefs.style(name);
            showTab(2);
            toast(name + " text style selected");
          });
      body.addView(card);
      Ui.space(body, 11);
    }
    Ui.space(body, 8);
    TextView explanation =
        Ui.text(
            this,
            "Styles use Unicode characters. Some apps and fonts may display them differently."
                + " Password, email, and number fields always use plain text.",
            12,
            Ui.MUTED,
            false);
    explanation.setLineSpacing(dp(3), 1);
    body.addView(explanation);
  }

  private void settings() {
    title("A quieter kind\nof keyboard.", "Made for your words. Designed to stay on your device.");
    LinearLayout badge = Ui.column(this);
    badge.setPadding(dp(20), dp(20), dp(20), dp(20));
    badge.setBackground(Ui.shape(Ui.INK, 22, this));
    badge.addView(Ui.text(this, "PRIVATE BY DESIGN", 10, 0xFFBEB2FF, true));
    Ui.space(badge, 10);
    badge.addView(Ui.text(this, "Your words stay yours.", 22, Color.WHITE, true));
    Ui.space(badge, 8);
    badge.addView(
        Ui.text(
            this,
            "No accounts, ads, or network access.\nTyped text is never saved by Luma.",
            13,
            0xFFCFCDDB,
            false));
    body.addView(badge);
    Ui.space(body, 26);
    section("The little things", null);
    toggle("Gentle haptics", "A small tap with every key.", prefs.haptics(), prefs::haptics);
    toggle("Key sounds", "Subtle feedback while you type.", prefs.sound(), prefs::sound);
    Ui.space(body, 24);
    section("Make Luma your keyboard", isDefault() ? "Active ✓" : "Not active");
    body.addView(
        Ui.button(
            this,
            "Open keyboard settings",
            Color.WHITE,
            Ui.INK,
            () -> startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))),
        new LinearLayout.LayoutParams(-1, dp(52)));
    Ui.space(body, 10);
    body.addView(
        Ui.button(
            this,
            "Choose input method",
            Color.WHITE,
            Ui.INK,
            () ->
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                    .showInputMethodPicker()),
        new LinearLayout.LayoutParams(-1, dp(52)));
    Ui.space(body, 10);
    body.addView(
        Ui.button(this, "Open typing playground  ↗", 0xFFECE9FF, Ui.ACCENT, this::openSandbox),
        new LinearLayout.LayoutParams(-1, dp(52)));
    Ui.space(body, 29);
    section("First edition", "0.1.0");
    body.addView(
        Ui.text(
            this,
            "English keyboard · 6 original themes · photo backgrounds\n32 emoji · 5 text styles",
            12,
            Ui.MUTED,
            false));
  }

  private void toggle(
      String title, String detail, boolean value, java.util.function.Consumer<Boolean> save) {
    LinearLayout row = Ui.row(this);
    row.setPadding(0, dp(12), 0, dp(12));
    LinearLayout words = Ui.column(this);
    words.addView(Ui.text(this, title, 15, Ui.INK, true));
    Ui.space(words, 4);
    words.addView(Ui.text(this, detail, 12, Ui.MUTED, false));
    row.addView(words, new LinearLayout.LayoutParams(0, -2, 1));
    Switch control = new Switch(this);
    control.setContentDescription(title);
    control.setChecked(value);
    control.setThumbTintList(
        new android.content.res.ColorStateList(
            new int[][] {new int[] {android.R.attr.state_checked}, new int[] {}},
            new int[] {Ui.ACCENT, 0xFFAAAABD}));
    control.setOnCheckedChangeListener((v, checked) -> save.accept(checked));
    row.addView(control);
    body.addView(row);
  }

  private void infoCard(String number, String title, String detail) {
    LinearLayout row = Ui.row(this);
    row.setPadding(0, dp(11), 0, dp(11));
    TextView n = Ui.text(this, number, 12, Ui.ACCENT, true);
    n.setGravity(Gravity.CENTER);
    n.setBackground(Ui.shape(0xFFECE9FF, 12, this));
    row.addView(n, new LinearLayout.LayoutParams(dp(39), dp(39)));
    LinearLayout text = Ui.column(this);
    text.setPadding(dp(13), 0, 0, 0);
    text.addView(Ui.text(this, title, 14, Ui.INK, true));
    Ui.space(text, 4);
    text.addView(Ui.text(this, detail, 12, Ui.MUTED, false));
    row.addView(text, new LinearLayout.LayoutParams(0, -2, 1));
    body.addView(row);
  }

  private void nav() {
    LinearLayout nav = Ui.row(this);
    nav.setPadding(dp(13), dp(10), dp(13), dp(8));
    nav.setBackgroundColor(Color.WHITE);
    String[] icons = {"◈", "✦", "Aa", "☷"}, names = {"Themes", "Studio", "Styles", "Settings"};
    for (int i = 0; i < 4; i++) {
      final int index = i;
      LinearLayout item = Ui.column(this);
      item.setGravity(Gravity.CENTER);
      TextView icon = Ui.text(this, icons[i], 23, i == tab ? Ui.ACCENT : Ui.MUTED, true);
      icon.setGravity(Gravity.CENTER);
      item.addView(icon);
      Ui.space(item, 4);
      item.addView(Ui.text(this, names[i], 10, i == tab ? Ui.ACCENT : Ui.MUTED, i == tab));
      item.setContentDescription(names[i]);
      item.setFocusable(true);
      item.setOnClickListener(v -> showTab(index));
      nav.addView(item, new LinearLayout.LayoutParams(0, dp(52), 1));
    }
    root.addView(nav, new LinearLayout.LayoutParams(-1, -2));
  }

  private void openSandbox() {
    startActivity(new Intent(this, SandboxActivity.class));
  }

  private void toast(String text) {
    Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
  }
}
