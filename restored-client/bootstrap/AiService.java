package com.lumakeys.bootstrap;

import android.content.Context;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** Explicit Composer requests to the owner's endpoint; no inherited provider keys. */
final class AiService {
  static final int MAX_TEXT = 4000;
  private final URL endpoint;
  private volatile HttpsURLConnection active;
  private volatile boolean cancelled;

  static AiService configured(Context context) throws Exception {
    JSONObject config;
    try (InputStream input = context.getAssets().open("luma_services.json")) {
      config = new JSONObject(read(input, 4096));
    }
    String address = config.optString("ai_endpoint");
    if (address.isEmpty()) return null;
    URL url = new URL(address);
    if (!url.getProtocol().equals("https") || url.getUserInfo() != null
        || url.getQuery() != null || url.getRef() != null || !url.getPath().endsWith("/v1/compose")
        || (url.getPort() != -1 && url.getPort() != 443)) throw new java.io.IOException("Invalid AI service configuration");
    return new AiService(url);
  }

  private AiService(URL endpoint) { this.endpoint = endpoint; }

  private static String read(InputStream input, int limit) throws Exception {
    ByteArrayOutputStream output = new ByteArrayOutputStream();
    byte[] buffer = new byte[4096];
    int count;
    while ((count = input.read(buffer)) != -1) {
      if (output.size() + count > limit) throw new java.io.IOException("AI response is too large");
      output.write(buffer, 0, count);
    }
    return new String(output.toByteArray(), StandardCharsets.UTF_8);
  }

  String compose(String text, String format, String tone) throws Exception {
    if (text.trim().isEmpty() || text.length() > MAX_TEXT) throw new IllegalArgumentException("Invalid input length");
    JSONObject body = new JSONObject().put("text", text).put("format", format).put("tone", tone);
    HttpsURLConnection connection = (HttpsURLConnection) endpoint.openConnection();
    active = connection;
    try {
      if (cancelled) throw new java.io.InterruptedIOException();
      connection.setConnectTimeout(10000);
      connection.setReadTimeout(30000);
      connection.setInstanceFollowRedirects(false);
      connection.setRequestMethod("POST");
      connection.setDoOutput(true);
      connection.setUseCaches(false);
      connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      connection.setRequestProperty("Accept", "application/json");
      byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8);
      connection.setFixedLengthStreamingMode(payload.length);
      try (java.io.OutputStream output = connection.getOutputStream()) { output.write(payload); }
      int status = connection.getResponseCode();
      if (status == 429) throw new java.io.IOException("AI request limit reached. Please try again later.");
      if (status != 200) throw new java.io.IOException("AI service could not complete this request. Please try again.");
      String contentType = connection.getContentType();
      if (contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT).startsWith("application/json"))
        throw new java.io.IOException("AI service returned an invalid response.");
      JSONObject response;
      try (InputStream input = connection.getInputStream()) { response = new JSONObject(read(input, 65536)); }
      Object value = response.opt("text");
      if (!(value instanceof String) || ((String) value).trim().isEmpty() || ((String) value).length() > 8000)
        throw new java.io.IOException("AI service returned no usable text.");
      if (cancelled) throw new java.io.InterruptedIOException();
      return ((String) value).trim();
    } finally { connection.disconnect(); active = null; }
  }

  void cancel() {
    cancelled = true;
    HttpsURLConnection connection = active;
    if (connection != null) connection.disconnect();
  }
}
