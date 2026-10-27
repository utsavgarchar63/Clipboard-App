package com.lumakeys.bootstrap;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.widget.TextView;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.Collection;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import org.json.JSONArray;
import org.json.JSONObject;

/** Local queries over the supplied catalog, consumed by the original adapters. */
public final class CatalogSearch {
  // Main-thread observer state; weak keys never retain closed search screens.
  private static final Map<Activity, Integer> resultCounts = new WeakHashMap<>();
  private CatalogSearch() { }

  private static JSONArray catalog(Context context) throws Exception {
    try (InputStream input = context.getAssets().open("themes_static.json")) {
      ByteArrayOutputStream data = new ByteArrayOutputStream();
      byte[] buffer = new byte[8192];
      int count;
      while ((count = input.read(buffer)) != -1) data.write(buffer, 0, count);
      return new JSONObject(new String(data.toByteArray(), StandardCharsets.UTF_8)).getJSONArray("data");
    }
  }

  private static String normalize(Object value) {
    if (value == null || value == JSONObject.NULL) return "";
    return Normalizer.normalize(String.valueOf(value), Normalizer.Form.NFKC)
        .toLowerCase(Locale.ROOT).replace('#', ' ').trim().replaceAll("\\s+", " ");
  }

  private static boolean matchesText(JSONObject item, String query) {
    if (query.isEmpty()) return true;
    StringBuilder text = new StringBuilder(normalize(item.optString("name")));
    for (String field : new String[] {"category", "tag", "hashtag", "color"}) {
      JSONArray values = item.optJSONArray(field);
      if (values != null) for (int index = 0; index < values.length(); index++) {
        JSONObject value = values.optJSONObject(index);
        if (value != null) text.append(' ').append(normalize(value.optString("name")));
      }
    }
    String searchable = text.toString();
    for (String token : query.split(" ")) if (!searchable.contains(token)) return false;
    return true;
  }

  private static boolean matchesField(JSONObject item, String field, Object requested) {
    if (requested == null || normalize(requested).isEmpty()) return true;
    if (requested instanceof Collection) {
      Collection<?> values = (Collection<?>) requested;
      if (values.isEmpty()) return true;
      for (Object value : values) if (matchesField(item, field, value)) return true;
      return false;
    }
    String expected = normalize(requested);
    JSONArray values = item.optJSONArray(field);
    if (values != null) for (int index = 0; index < values.length(); index++) {
      JSONObject value = values.optJSONObject(index);
      if (value != null && (expected.equals(normalize(value.optString("_id")))
          || expected.equals(normalize(value.optString("name"))))) return true;
    }
    return false;
  }

  /** Filter the existing ThemeResponse objects without losing premium metadata. */
  public static List<?> filterSource(Object model, String category, String color, String query) {
    ArrayList<Object> matches = new ArrayList<>();
    try {
      Object items = model.getClass().getField("OooOoO").get(model);
      if (!(items instanceof Collection)) return matches;
      boolean all = category == null || category.isEmpty() || category.equals("669e53b1d2993209fd292282");
      boolean premium = "65d48ce3a7a2e90d9190ccdf".equals(category);
      String search = normalize(query);
      for (Object item : (Collection<?>) items) {
        String name = normalize(item.getClass().getMethod("getName").invoke(item));
        boolean textMatches = true;
        if (!search.isEmpty()) for (String token : search.split(" "))
          if (!name.contains(token)) { textMatches = false; break; }
        if (!textMatches) continue;
        if (premium) {
          if (!Boolean.TRUE.equals(item.getClass().getMethod("isPremium").invoke(item))) continue;
        } else if (!all && !sourceFieldMatches(item, "getCategory", category)) continue;
        if (color != null && !color.isEmpty() && !sourceFieldMatches(item, "getColor", color)) continue;
        matches.add(item);
      }
    } catch (Exception error) {
      android.util.Log.e("LumaCatalog", "Cannot filter the recovered theme catalog", error);
      matches.clear();
    }
    return matches;
  }

  private static boolean sourceFieldMatches(Object item, String getter, String expected) throws Exception {
    Object value = item.getClass().getMethod(getter).invoke(item);
    if (value == null) return false;
    JSONArray values = new JSONArray(value.toString());
    for (int index = 0; index < values.length(); index++) {
      JSONObject field = values.optJSONObject(index);
      if (field != null && (expected.equals(field.optString("_id")) || expected.equalsIgnoreCase(field.optString("name"))))
        return true;
    }
    return false;
  }

  private static JSONArray filter(JSONArray catalog, Map<?, ?> query) throws Exception {
    JSONArray result = new JSONArray();
    String search = normalize(query.get("search"));
    for (int index = 0; index < catalog.length(); index++) {
      JSONObject item = catalog.getJSONObject(index);
      if (!item.optBoolean("isActive", true) || !matchesText(item, search)) continue;
      boolean include = true;
      for (String field : new String[] {"category", "tag", "hashtag", "color"})
        if (!matchesField(item, field, query.get(field))) { include = false; break; }
      if (include) result.put(item);
    }
    return result;
  }

  private static Object decode(Context context, String name, JSONObject response) throws Exception {
    ClassLoader loader = context.getClassLoader();
    Class<?> gson = Class.forName("com.grow.fotoaikeyboard.o0o000OO.o00Oo0", true, loader);
    Class<?> model = Class.forName("com.example.basemodule.di.apiModels." + name, true, loader);
    return gson.getMethod("R7N8DF4OVS", Class.class, String.class)
        .invoke(gson.getDeclaredConstructor().newInstance(), model, response.toString());
  }

  /** Search page and typed queries retain the source response/observer contract. */
  public static Object search(Context context, Map<?, ?> query) throws Exception {
    JSONArray items = catalog(context);
    JSONArray matches = filter(items, query);
    LinkedHashMap<String, JSONObject> tags = new LinkedHashMap<>();
    for (int index = 0; index < items.length(); index++) {
      JSONArray values = items.getJSONObject(index).optJSONArray("tag");
      if (values != null) for (int tagIndex = 0; tagIndex < values.length(); tagIndex++) {
        JSONObject tag = values.getJSONObject(tagIndex);
        String id = tag.optString("_id");
        if (!id.isEmpty() && tag.optBoolean("isActive", true)) tags.put(id, tag);
      }
    }
    JSONObject data = new JSONObject();
    data.put("trendingTheme", matches);
    data.put("tag", new JSONArray(tags.values()));
    data.put("aiCreationData", new JSONArray());
    data.put("trendingSticker", new JSONArray());
    JSONObject response = new JSONObject();
    response.put("status", true);
    response.put("message", "Bundled theme search");
    response.put("data", data);
    return decode(context, "GetSearchItemsResponse", response);
  }

  private static int positive(Object value, int fallback, int maximum) {
    try { return Math.max(1, Math.min(maximum, Integer.parseInt(String.valueOf(value)))); }
    catch (NumberFormatException ignored) { return fallback; }
  }

  /** Original category/tag/search-result screen, including its pagination. */
  public static Object themes(Object operation, Map<?, ?> query) throws Exception {
    Context context = (Context) operation.getClass().getField("OooOo0").get(operation);
    JSONArray matches = filter(catalog(context), query);
    int page = positive(query.get("page"), 1, 100000);
    int perPage = positive(query.get("perPage"), 20, 100);
    int first = (page - 1) * perPage;
    JSONArray data = new JSONArray();
    for (int index = first; index < matches.length() && index < first + perPage; index++)
      data.put(matches.getJSONObject(index));
    JSONObject response = new JSONObject();
    response.put("status", true);
    response.put("message", "Bundled filtered themes");
    response.put("data", data);
    response.put("exclusive", new JSONArray());
    response.put("page", page);
    response.put("perPage", perPage);
    response.put("totalPage", (matches.length() + perPage - 1) / perPage);
    return decode(context, "ThemeResponse", response);
  }

  public static void observeResponse(Object observer, Object response) {
    if (response == null || !response.getClass().getName().equals(
        "com.example.basemodule.di.apiModels.GetSearchItemsResponse")) return;
    try {
      int kind = observer.getClass().getField("OooOOo0").getInt(observer);
      if (kind != 0 && kind != 4) return;
      Activity activity = (Activity) observer.getClass().getField("OooOOo").get(observer);
      Object data = response.getClass().getMethod("getData").invoke(response);
      Object themes = data == null ? null : data.getClass().getMethod("getTrendingTheme").invoke(data);
      resultCounts.put(activity, themes instanceof Collection ? ((Collection<?>) themes).size() : 0);
    } catch (ReflectiveOperationException error) {
      android.util.Log.e("LumaCatalog", "Cannot inspect bundled search response", error);
    }
  }

  /** Run after the source response observer; use its existing empty-state views. */
  public static void finishObserver(Object observer) {
    try {
      int kind = observer.getClass().getField("OooOOo0").getInt(observer);
      if (kind != 0 && kind != 4) return;
      Activity activity = (Activity) observer.getClass().getField("OooOOo").get(observer);
      if (activity.isFinishing() || activity.isDestroyed() || !resultCounts.containsKey(activity)) return;
      activity.getClass().getMethod("OooOo00").invoke(activity);
      int count = resultCounts.get(activity);
      TextView query = (TextView) activity.findViewById(id(activity, "etSearch"));
      View error = activity.findViewById(id(activity, "errorContainer"));
      if (error == null || query == null) return;
      boolean empty = query.length() > 0 && count == 0;
      error.setVisibility(empty ? View.VISIBLE : View.GONE);
      if (empty) {
        ((TextView) error.getClass().getField("Oooo0").get(error))
            .setText(activity.getResources().getIdentifier("no_data_found", "string", activity.getPackageName()));
        ((TextView) error.getClass().getField("Oooo0O0").get(error))
            .setText(activity.getResources().getIdentifier("no_data_found_content", "string", activity.getPackageName()));
        ((View) error.getClass().getField("Oooo0OO").get(error)).setVisibility(View.GONE);
      }
    } catch (Exception error) {
      android.util.Log.e("LumaCatalog", "Cannot finish bundled search rendering", error);
    }
  }

  private static int id(Context context, String name) {
    return context.getResources().getIdentifier(name, "id", context.getPackageName());
  }
}
