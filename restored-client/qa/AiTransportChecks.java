package com.lumakeys.qa;

import android.content.Context;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.charset.StandardCharsets;
import java.security.cert.Certificate;
import javax.net.ssl.HttpsURLConnection;
import org.json.JSONObject;

/** Test-only HTTPS transport fixtures; never packaged in the client APK. */
final class AiTransportChecks {
  private static final class Response extends HttpsURLConnection {
    final int status;
    final String body;
    final String type;
    final ByteArrayOutputStream sent = new ByteArrayOutputStream();
    boolean disconnected;
    Response(int status, String body, String type) throws Exception {
      super(new URL("https://owned.invalid/v1/compose"));
      this.status=status;this.body=body;this.type=type;
    }
    public void connect() { }
    public void disconnect() { disconnected=true; }
    public boolean usingProxy() { return false; }
    public String getCipherSuite() { return "TEST_ONLY"; }
    public Certificate[] getLocalCertificates() { return null; }
    public Certificate[] getServerCertificates() { return null; }
    public java.io.OutputStream getOutputStream() { return sent; }
    public int getResponseCode() { return status; }
    public String getContentType() { return type; }
    public InputStream getInputStream() { return bytes(); }
    public InputStream getErrorStream() { return bytes(); }
    private InputStream bytes() { return new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)); }
  }

  static JSONObject run(Context context) throws Exception {
    Class<?> type=Class.forName("com.lumakeys.bootstrap.AiService",true,context.getClassLoader());
    Constructor<?> constructor=type.getDeclaredConstructor(URL.class);constructor.setAccessible(true);
    Method compose=type.getDeclaredMethod("compose",String.class,String.class,String.class);compose.setAccessible(true);
    Method cancel=type.getDeclaredMethod("cancel");cancel.setAccessible(true);
    int cases=0;
    Response ok=new Response(200,"{\"text\":\"  Transport fixture only  \"}","application/json; charset=utf-8");
    Object client=client(constructor,ok);
    if(!"Transport fixture only".equals(compose.invoke(client,"Draft","Rewrite","Friendly")))
      throw new AssertionError("Valid AI transport response was lost");
    JSONObject sent=new JSONObject(ok.sent.toString("UTF-8"));
    if(!sent.getString("text").equals("Draft") || !sent.getString("format").equals("Rewrite")
        || !sent.getString("tone").equals("Friendly") || sent.length()!=3 || ok.getInstanceFollowRedirects()
        || !ok.disconnected || !"POST".equals(ok.getRequestMethod()))
      throw new AssertionError("Explicit bounded no-redirect AI request contract failed");
    cases++;
    for(String[] fixture:new String[][] {
        {"503","{\"code\":\"provider_unconfigured\",\"error\":\"secret-detail\"}","provider_unconfigured"},
        {"401","{}","access_denied"},{"403","{}","access_denied"},{"429","{}","quota_exceeded"},
        {"504","{}","timeout"},{"422","{\"code\":\"response_blocked\"}","response_blocked"},
        {"422","{\"code\":\"response_incomplete\"}","response_incomplete"},
        {"502","{\"error\":\"secret-detail\"}","service_unavailable"},
        {"302","{\"text\":\"Never follow\"}","service_unavailable"},
        {"200","{}","invalid_response"},{"200","{\"text\":\" \"}","invalid_response"},
        {"200","not-json","invalid_response"}}) {
      Response response=new Response(Integer.parseInt(fixture[0]),fixture[1],"application/json");
      Throwable error=reject(compose,client(constructor,response),"Draft","Standard","Polite");
      java.lang.reflect.Field code=error.getClass().getDeclaredField("code");code.setAccessible(true);
      if(!fixture[2].equals(code.get(error)) || !response.disconnected)
        throw new AssertionError("Wrong AI error classification: "+fixture[2],error);
      Method message=type.getDeclaredMethod("message",String.class);message.setAccessible(true);
      if(String.valueOf(message.invoke(null,fixture[2])).contains("secret-detail"))
        throw new AssertionError("Remote diagnostic leaked into keyboard UI");
      cases++;
    }
    Response html=new Response(200,"<html>not writing</html>","text/html");
    reject(compose,client(constructor,html),"Draft","Standard","Polite");cases++;
    Response cancelled=new Response(200,"{\"text\":\"Late\"}","application/json");
    Object inactive=client(constructor,cancelled);cancel.invoke(inactive);
    if(!(reject(compose,inactive,"Draft","Standard","Polite") instanceof java.io.InterruptedIOException)
        || cancelled.sent.size()!=0 || !cancelled.disconnected)
      throw new AssertionError("Cancelled AI request wrote a draft");
    cases++;
    Response invalid=new Response(200,"{}","application/json");
    Object unused=client(constructor,invalid);
    if(!(reject(compose,unused,"Draft","Unknown","Polite") instanceof IllegalArgumentException)
        || invalid.sent.size()!=0) throw new AssertionError("Invalid option reached transport");
    cases++;
    JSONObject result=new JSONObject();result.put("passed",true);result.put("cases",cases);
    result.put("scope","Injected HTTPS transport only; no live AI provider or network requests");
    result.put("live_generation_verified",false);return result;
  }

  private static Object client(Constructor<?> constructor,Response response) throws Exception {
    URL address=new URL(null,"https://owned.invalid/v1/compose",new URLStreamHandler() {
      protected URLConnection openConnection(URL ignored) { return response; }
    });
    return constructor.newInstance(address);
  }
  private static Throwable reject(Method method,Object target,String text,String format,String tone) throws Exception {
    try { method.invoke(target,text,format,tone); }
    catch(InvocationTargetException error) { return error.getCause(); }
    throw new AssertionError("Invalid AI response/request was accepted");
  }
}
