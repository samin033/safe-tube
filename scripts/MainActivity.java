package com.shesher.safetube;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.webkit.ValueCallback;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebViewClient;
import android.webkit.WebResourceResponse;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Scanner;

public class MainActivity extends BridgeActivity {
  static final String UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36";
  String js = "";

  @Override
  public void onCreate(Bundle b) {
    super.onCreate(b);
    try {
      InputStream in = getAssets().open("public/safetube.js");
      js = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
      in.close();
    } catch (Exception e) {}
    WebView w = getBridge().getWebView();
    WebSettings s = w.getSettings();
    s.setUserAgentString(UA);
    s.setDomStorageEnabled(true);
    CookieManager cm = CookieManager.getInstance();
    cm.setAcceptCookie(true);
    cm.setAcceptThirdPartyCookies(w, true);
    w.addJavascriptInterface(new Api(this), "SafeTube");
    w.setWebViewClient(new Client(getBridge()));

  }

  static boolean dom(String h, String d) {
    return h != null && (h.equals(d) || h.endsWith("." + d));
  }

  static boolean isYt(String h) {
    return dom(h, "youtube.com") || dom(h, "youtu.be");
  }

  static boolean allowed(String h) {
    return isYt(h) || dom(h, "google.com") || dom(h, "gstatic.com") || dom(h, "googleapis.com")
        || dom(h, "googleusercontent.com") || dom(h, "ytimg.com") || dom(h, "ggpht.com");
  }

  class Client extends BridgeWebViewClient {
    Client(Bridge bridge) { super(bridge); }

    @Override
    public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
      Uri u = r.getUrl();
      String h = u.getHost();
      String sc = u.getScheme();
      if (sc != null && !sc.equals("http") && !sc.equals("https")) return true;
      if ("localhost".equals(h)) return false;
      if (isYt(h)) {
        String p = u.getPath();
        if (p != null && p.startsWith("/shorts/")) {
          String id = p.substring(8);
          int i = id.indexOf('/');
          if (i > 0) id = id.substring(0, i);
          v.loadUrl("https://m.youtube.com/watch?v=" + id);
          return true;
        }
        return false;
      }
      if (allowed(h)) return false;
      try {
        Intent it = new Intent(Intent.ACTION_VIEW, u);
        it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        v.getContext().startActivity(it);
      } catch (Exception e) {}
      return true;
    }

    @Override
    public void onPageStarted(WebView v, String url, Bitmap f) {
      super.onPageStarted(v, url, f);
      inject(v, url, false);
    }

    @Override
    public void onPageFinished(WebView v, String url) {
      super.onPageFinished(v, url);
      inject(v, url, true);
    }

    @Override
    public void onPageCommitVisible(WebView v, String url) {
      super.onPageCommitVisible(v, url);
      inject(v, url, false);
    }

    @Override
    public void doUpdateVisitedHistory(WebView v, String url, boolean isReload) {
      super.doUpdateVisitedHistory(v, url, isReload);
      inject(v, url, false);
    }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
      try {
        Uri u = r.getUrl();
        if (r.isForMainFrame() && "GET".equals(r.getMethod()) && isYt(u.getHost()) && js.length() > 0) {
          WebResourceResponse x = fetchAndInject(u, r);
          if (x != null) return x;
        }
      } catch (Throwable e) {}
      return super.shouldInterceptRequest(v, r);
    }

    WebResourceResponse fetchAndInject(Uri start, WebResourceRequest r) throws Exception {
      CookieManager cm = CookieManager.getInstance();
      String cur = start.toString();
      for (int n = 0; n < 6; n++) {
        URL url = new URL(cur);
        HttpURLConnection c = (HttpURLConnection) url.openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        for (Map.Entry<String, String> e : r.getRequestHeaders().entrySet()) {
          String k = e.getKey();
          if (k.equalsIgnoreCase("Accept-Encoding") || k.equalsIgnoreCase("Cookie") || k.equalsIgnoreCase("Host")) continue;
          c.setRequestProperty(k, e.getValue());
        }
        String ck = cm.getCookie(cur);
        if (ck != null) c.setRequestProperty("Cookie", ck);
        int code = c.getResponseCode();
        List<String> sc = c.getHeaderFields().get("Set-Cookie");
        if (sc != null) {
          for (String one : sc) cm.setCookie(cur, one);
        }
        if (code >= 300 && code < 400) {
          String loc = c.getHeaderField("Location");
          c.disconnect();
          if (loc == null) return null;
          cur = new URL(url, loc).toString();
          if (!isYt(Uri.parse(cur).getHost())) return null;
          continue;
        }
        if (n > 0 || code != 200) { c.disconnect(); return null; }
        String ct = c.getContentType();
        if (ct == null || !ct.toLowerCase(java.util.Locale.US).contains("text/html")) { c.disconnect(); return null; }
        InputStream in = c.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int len;
        while ((len = in.read(buf)) > 0) bo.write(buf, 0, len);
        in.close();
        String html = bo.toString("UTF-8");
        int i = html.indexOf("<head");
        int j = i < 0 ? -1 : html.indexOf(">", i);
        if (j < 0) return null;
        html = html.substring(0, j + 1) + "<script>" + js + "</script>" + html.substring(j + 1);
        Map<String, String> hd = new HashMap<String, String>();
        for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) {
          String k = e.getKey();
          if (k == null) continue;
          String l = k.toLowerCase(java.util.Locale.US);
          if (l.equals("set-cookie") || l.equals("content-security-policy") || l.equals("content-security-policy-report-only")
              || l.equals("content-encoding") || l.equals("content-length") || l.equals("transfer-encoding")
              || l.equals("content-type") || l.equals("connection")) continue;
          StringBuilder sb = new StringBuilder();
          for (String one : e.getValue()) { if (sb.length() > 0) sb.append(", "); sb.append(one); }
          hd.put(k, sb.toString());
        }
        return new WebResourceResponse("text/html", "UTF-8", 200, "OK", hd, new ByteArrayInputStream(html.getBytes("UTF-8")));
      }
      return null;
    }

    void inject(WebView v, final String url, final boolean show) {
      if (url == null || !isYt(Uri.parse(url).getHost())) return;
      if (js.length() == 0) return;
      v.evaluateJavascript("try{" + js + "\n;'ran'}catch(e){'ERR '+e.message}", new ValueCallback<String>() {
        @Override
        public void onReceiveValue(String r) {}
      });
    }
  }

  static class Api {
    Context c;
    Api(Context c) { this.c = c; }
    SharedPreferences p() { return c.getSharedPreferences("safetube", 0); }
    String today() { return new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date()); }
    int sec() { SharedPreferences q = p(); return today().equals(q.getString("day", "")) ? q.getInt("sec", 0) : 0; }

    @JavascriptInterface public int getLimit() { return p().getInt("limit", 60); }
    @JavascriptInterface public void setLimit(int m) { p().edit().putInt("limit", m).apply(); }
    @JavascriptInterface public void addWatched(int s) { p().edit().putString("day", today()).putInt("sec", sec() + s).apply(); }
    @JavascriptInterface public int watchedMin() { return sec() / 60; }
    @JavascriptInterface public boolean limitReached() { int l = getLimit(); return l > 0 && watchedMin() >= l; }
    @JavascriptInterface public boolean isSignedIn() {
      String k = CookieManager.getInstance().getCookie("https://m.youtube.com");
      return k != null && (k.contains("SAPISID") || k.contains("__Secure-3PSID"));
    }
    @JavascriptInterface public void signOut() {
      CookieManager.getInstance().removeAllCookies(null);
      CookieManager.getInstance().flush();
    }
  }
}
