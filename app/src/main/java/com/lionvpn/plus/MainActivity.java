package com.lionvpn.plus;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private static final int VPN_REQUEST_CODE = 1001;
    private WebView webView;
    private String pendingServer = "de1.lionvpn.local";
    private String pendingProto = "V2Ray";

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        webView.setBackgroundColor(0xFF050811);
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new LionNativeBridge(), "LionNative");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private class LionNativeBridge {
        @JavascriptInterface
        public void startVpn(String server, String protocol) {
            pendingServer = server;
            pendingProto = protocol;
            runOnUiThread(() -> {
                Intent prepare = VpnService.prepare(MainActivity.this);
                if (prepare != null) {
                    startActivityForResult(prepare, VPN_REQUEST_CODE);
                } else {
                    launchService();
                }
            });
        }

        @JavascriptInterface
        public void stopVpn() {
            Intent intent = new Intent(MainActivity.this, LionVpnService.class);
            intent.setAction(LionVpnService.ACTION_DISCONNECT);
            startService(intent);
        }
    }

    private void launchService() {
        Intent intent = new Intent(this, LionVpnService.class);
        intent.setAction(LionVpnService.ACTION_CONNECT);
        intent.putExtra("server", pendingServer);
        intent.putExtra("protocol", pendingProto);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VPN_REQUEST_CODE && resultCode == RESULT_OK) {
            launchService();
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
