package com.devshell.app;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private static final String URL = "http://127.0.0.1:8765";
    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.setBackgroundColor(0xFF070B14);
        setContentView(web);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (r.isForMainFrame()) {
                    v.loadData("<body style='background:#070b14;color:#d7e3ff;font-family:monospace;text-align:center;padding:40px'>"
                        + "<h2 style='color:#00ffa3'>DevShell offline</h2>"
                        + "<p>Jalankan di Termux:<br><b>python devshell.py</b></p>"
                        + "<button onclick=\"location.href='" + URL + "'\" style='padding:12px 24px;border:0;border-radius:10px;background:#00ffa3;font-weight:bold'>COBA LAGI</button>",
                        "text/html", "utf-8");
                }
            }
        });
        web.loadUrl(URL);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
