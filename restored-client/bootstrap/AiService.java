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
  static final class Failure extends java.io.IOException {
    final String code;
    Failure(String code) { super(code); this.code = code; }
  }

  // Display only our known messages. A proxy/provider error body can contain
  // implementation details or credentials and must never become keyboard UI.
  static String message(String code) {
    switch (code) {
      case "provider_unconfigured": return "AI service is not set up yet. Your draft is saved here; no result was generated.";
      case "access_denied": return "AI access needs attention. The app owner must check the service account and permissions.";
      case "quota_exceeded": return "AI request limit reached. Wait before trying again; your draft is saved.";
      case "request_rejected": return "AI could not process this request. Edit your draft and try again.";
      case "response_blocked": return "AI could not return this writing. Edit your draft and try again.";
      case "response_incomplete": return "AI did not finish its response. Try a shorter request; your draft is saved.";
      case "timeout": return "AI took too long to respond. Your draft is saved; try again later.";
      case "invalid_response": return "AI returned an unreadable response. Your draft is saved; try again later.";
      case "service_unavailable": return "AI service is temporarily unavailable. Your draft is saved; try again later.";
      default: return "Could not connect to the AI service. Your draft is saved; check your connection.";
    }
  }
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
    if (!java.util.Arrays.asList("Standard", "Rewrite", "Shorten", "Expand", "Fix grammar").contains(format)
        || !java.util.Arrays.asList("Polite", "Friendly", "Professional", "Casual").contains(tone))
      throw new IllegalArgumentException("Invalid writing option");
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
      if (status != 200) {
        String code = status == 429 ? "quota_exceeded" : status == 401 || status == 403 ? "access_denied"
            : status == 408 || status == 504 ? "timeout" : status == 400 || status == 413 ? "request_rejected"
            : "service_unavailable";
        // Read only a bounded error code. Never display the remote error string.
        try (InputStream input = connection.getErrorStream()) {
          if (input != null) {
            String reported = new JSONObject(read(input, 4096)).optString("code");
            if ((status == 503 && reported.equals("provider_unconfigured"))
                || (status == 422 && (reported.equals("response_blocked") || reported.equals("response_incomplete"))))
              code = reported;
          }
        } catch (Exception ignored) { /* Keep the status-derived, safe message. */ }
        throw new Failure(code);
      }
      String contentType = connection.getContentType();
      if (contentType == null || !contentType.toLowerCase(java.util.Locale.ROOT).startsWith("application/json"))
        throw new Failure("invalid_response");
      JSONObject response;
      try (InputStream input = connection.getInputStream()) { response = new JSONObject(read(input, 65536)); }
      catch (java.net.SocketTimeoutException error) { throw error; }
      catch (Exception error) { throw new Failure("invalid_response"); }
      Object value = response.opt("text");
      if (!(value instanceof String) || ((String) value).trim().isEmpty() || ((String) value).length() > 8000)
        throw new Failure("invalid_response");
      if (cancelled) throw new java.io.InterruptedIOException();
      return ((String) value).trim();
    } catch (java.net.SocketTimeoutException error) { throw new Failure("timeout"); }
    finally { connection.disconnect(); active = null; }
  }

  void cancel() {
    cancelled = true;
    HttpsURLConnection connection = active;
    if (connection != null) connection.disconnect();
  }
}
