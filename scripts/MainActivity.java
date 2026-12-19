package com.shesher.safetube;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.content.pm.PackageInfo;
import android.webkit.ValueCallback;
import android.widget.Toast;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebViewClient;
import java.io.InputStream;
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
    String wv = "?";
    try {
      if (Build.VERSION.SDK_INT >= 26) {
        PackageInfo pi = WebView.getCurrentWebViewPackage();
        if (pi != null) wv = pi.packageName + " " + pi.versionName;
      }
    } catch (Throwable e) {}
    Toast.makeText(this, "Safe Tube v6 | android " + Build.VERSION.SDK_INT + " | webview " + wv + " | js " + js.length(), Toast.LENGTH_LONG).show();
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

    void inject(WebView v, final String url, final boolean show) {
      if (url == null || !isYt(Uri.parse(url).getHost())) return;
      if (js.length() == 0) {
        if (show) Toast.makeText(MainActivity.this, "Safe Tube: script file EMPTY", Toast.LENGTH_LONG).show();
        return;
      }
      v.evaluateJavascript("try{" + js + "\n;'ran'}catch(e){'ERR '+e.message}", new ValueCallback<String>() {
        @Override
        public void onReceiveValue(String r) {
          if (show) Toast.makeText(MainActivity.this, "Safe Tube script: " + r + " | " + Uri.parse(url).getHost(), Toast.LENGTH_LONG).show();
        }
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
