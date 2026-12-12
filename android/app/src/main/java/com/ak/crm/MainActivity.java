package com.ak.crm;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Message;
import android.text.InputType;
import android.view.Gravity;
import android.webkit.DownloadListener;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.security.MessageDigest;

public class MainActivity extends Activity {
  static final String HASH = "5b12a61324ddafd0e4b2fedaa5b55c822bdadab2f79cac94e257528e4ecaa7d7";
  static final String APP = "https://script.google.com/macros/s/AKfycby0GDNY5_0f6ai94hHd5ka_58adkoi9_7MgMgv1zS06-z5U_WsYeq2jVL1LDwrar-hdVA/exec";
  WebView wv;
  ValueCallback<Uri[]> fcb;
  SharedPreferences sp;

  @Override
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    sp = getSharedPreferences("ak", 0);
    if (sp.getBoolean("ok", false)) web(); else login();
  }

  static String sha(String s) {
    try {
      byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
      StringBuilder sb = new StringBuilder();
      for (byte x : d) sb.append(String.format("%02x", x));
      return sb.toString();
    } catch (Exception e) { return ""; }
  }

  void login() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    l.setGravity(Gravity.CENTER);
    l.setBackgroundColor(Color.parseColor("#0F2A4A"));
    l.setPadding(80, 80, 80, 80);
    TextView t = new TextView(this);
    t.setText("AK");
    t.setTextSize(64);
    t.setTextColor(Color.parseColor("#E8C45A"));
    t.setGravity(Gravity.CENTER);
    final EditText e = new EditText(this);
    e.setHint("Password");
    e.setHintTextColor(Color.parseColor("#8FA3BC"));
    e.setTextColor(Color.WHITE);
    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    final TextView er = new TextView(this);
    er.setTextColor(Color.parseColor("#FCA5A5"));
    er.setGravity(Gravity.CENTER);
    Button bt = new Button(this);
    bt.setText("Open");
    bt.setOnClickListener(new android.view.View.OnClickListener() {
      public void onClick(android.view.View v) {
        if (sha("akcrm|" + e.getText().toString()).equals(HASH)) {
          sp.edit().putBoolean("ok", true).apply();
          web();
        } else {
          er.setText("Wrong password");
        }
      }
    });
    l.addView(t);
    l.addView(e);
    l.addView(bt);
    l.addView(er);
    setContentView(l);
  }

  boolean route(Uri u) {
    String h = u.getHost();
    String sc = u.getScheme();
    if (h != null && (sc.equals("https") || sc.equals("http")) && (h.endsWith("google.com") || h.endsWith("googleusercontent.com"))) return false;
    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception x) { }
    return true;
  }

  void web() {
    wv = new WebView(this);
    setContentView(wv);
    WebSettings ws = wv.getSettings();
    ws.setJavaScriptEnabled(true);
    ws.setDomStorageEnabled(true);
    ws.setSupportMultipleWindows(true);
    ws.setJavaScriptCanOpenWindowsAutomatically(true);
    ws.setUserAgentString(ws.getUserAgentString() + " AKApp");
    wv.setWebViewClient(new WebViewClient() {
      @Override
      public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) { return route(r.getUrl()); }
    });
    wv.setWebChromeClient(new WebChromeClient() {
      @Override
      public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (fcb != null) fcb.onReceiveValue(null);
        fcb = cb;
        try { startActivityForResult(p.createIntent(), 1); } catch (Exception x) { fcb = null; return false; }
        return true;
      }
      @Override
      public boolean onCreateWindow(WebView v, boolean d, boolean g, Message m) {
        WebView t = new WebView(MainActivity.this);
        t.setWebViewClient(new WebViewClient() {
          @Override
          public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) { route(r.getUrl()); return true; }
        });
        ((WebView.WebViewTransport) m.obj).setWebView(t);
        m.sendToTarget();
        return true;
      }
    });
    wv.setDownloadListener(new DownloadListener() {
      public void onDownloadStart(String url, String ua, String cd, String mime, long len) {
        try {
          DownloadManager.Request q = new DownloadManager.Request(Uri.parse(url));
          q.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
          q.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, android.webkit.URLUtil.guessFileName(url, cd, mime));
          ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(q);
        } catch (Exception x) {
          try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); } catch (Exception y) { }
        }
      }
    });
    wv.loadUrl(APP);
  }

  @Override
  protected void onActivityResult(int rq, int rs, Intent d) {
    if (rq == 1 && fcb != null) {
      fcb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(rs, d));
      fcb = null;
    }
  }

  @Override
  public void onBackPressed() {
    if (wv != null && wv.canGoBack()) wv.goBack(); else super.onBackPressed();
  }
}
