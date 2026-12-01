package com.example.tragaperras.ui;

import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.view.ViewGroup;
import com.example.tragaperras.R;
import com.example.tragaperras.settings.AppLanguages;
import java.io.ByteArrayInputStream;
import java.io.IOException;

/** Ayuda local en WebView, con el aspecto del juego y sin conexión a Internet. */
public final class HelpActivity extends BaseActivity {
    private WebView web;
    /** Carga solamente el HTML incluido en assets; no ejecuta JavaScript ni abre archivos ajenos. */
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_help); configureScreen(R.string.help_title);
        web = findViewById(R.id.help_webview);
        WebSettings settings = web.getSettings();
        settings.setJavaScriptEnabled(false); settings.setAllowFileAccess(false); settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setBuiltInZoomControls(true); settings.setDisplayZoomControls(false);
        String path = "/help/" + AppLanguages.helpLanguage(this) + ".html";
        web.setWebViewClient(new WebViewClient() {
            /** Resuelve la página desde los recursos locales en el hilo de carga del WebView. */
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                if ("https".equals(request.getUrl().getScheme()) && "appassets.androidplatform.net".equals(request.getUrl().getHost())
                        && path.equals(request.getUrl().getPath())) {
                    try { return new WebResourceResponse("text/html", "UTF-8", getAssets().open(path.substring(1))); }
                    catch (IOException ignored) { /* Un recurso ausente se responde vacío, sin acceder a la red. */ }
                }
                return new WebResourceResponse("text/plain", "UTF-8", new ByteArrayInputStream(new byte[0]));
            }
            /** Impide que un enlace saque al usuario de la ayuda local. */
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) { return true; }
        });
        web.loadUrl("https://appassets.androidplatform.net" + path);
        findViewById(R.id.help_back).setOnClickListener(view -> finish());
    }
    /** Libera el motor web y su vista al cerrar la pantalla. */
    @Override protected void onDestroy() {
        web.stopLoading(); ((ViewGroup) web.getParent()).removeView(web); web.destroy(); super.onDestroy();
    }
}
