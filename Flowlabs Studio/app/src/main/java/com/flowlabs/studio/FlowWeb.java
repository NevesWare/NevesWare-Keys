package com.flowlabs.studio;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.view.View;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/** Configuracao comum do WebView do motor (preview, player e editores visuais). */
public class FlowWeb {

    public interface Console {
        void mensagem(String nivel, String texto, String arquivo, int linha);
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    public static WebView criar(final Activity a, Object ponte, String nomePonte, final Console console) {
        WebView w = new WebView(a);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setAllowContentAccess(true);
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setTextZoom(100);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        if (Build.VERSION.SDK_INT >= 21) s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        w.setBackgroundColor(Color.TRANSPARENT);
        w.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        w.setOverScrollMode(View.OVER_SCROLL_NEVER);
        if (ponte != null) w.addJavascriptInterface(ponte, nomePonte);
        w.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                if (console != null) {
                    String nivel = "log";
                    ConsoleMessage.MessageLevel l = m.messageLevel();
                    if (l == ConsoleMessage.MessageLevel.ERROR) nivel = "erro";
                    else if (l == ConsoleMessage.MessageLevel.WARNING) nivel = "aviso";
                    else if (l == ConsoleMessage.MessageLevel.DEBUG) nivel = "debug";
                    console.mensagem(nivel, m.message(), m.sourceId(), m.lineNumber());
                }
                return true;
            }
        });
        w.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, String url) {
                return abrirFora(a, url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return abrirFora(a, r.getUrl().toString());
            }
        });
        return w;
    }

    static boolean abrirFora(Activity a, String url) {
        if (url.startsWith("file:") || url.startsWith("about:") || url.startsWith("javascript:") || url.startsWith("data:")) return false;
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            Ui.aviso(a, "Nao consegui abrir: " + url);
        }
        return true;
    }

    /** Aplica orientacao, tela cheia e cor da barra do flow.json. */
    public static void aplicarConfig(Activity a, Projeto p) {
        if ("paisagem".equals(p.orientacao)) a.setRequestedOrientation(6); // SENSOR_LANDSCAPE
        else if ("retrato".equals(p.orientacao)) a.setRequestedOrientation(7); // SENSOR_PORTRAIT
        else a.setRequestedOrientation(-1);
        int cor = Ui.FUNDO_1;
        try { cor = Color.parseColor(p.corBarra); } catch (Throwable t) { }
        a.getWindow().setStatusBarColor(cor);
        a.getWindow().setNavigationBarColor(cor);
        View d = a.getWindow().getDecorView();
        if (p.telaCheia) {
            a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            d.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        } else {
            a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
            int f = 0;
            if (Build.VERSION.SDK_INT >= 23 && claro(cor)) f |= 0x00002000; // LIGHT_STATUS_BAR
            d.setSystemUiVisibility(f);
        }
    }

    static boolean claro(int c) {
        double l = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0;
        return l > 0.7;
    }

    /** Pergunta ao motor se ele trata o botao voltar; se nao, roda 'senao'. */
    public static void voltar(final WebView w, final Runnable senao) {
        try {
            w.evaluateJavascript("(function(){try{return window.Flow&&Flow._voltar?!!Flow._voltar():false}catch(e){return false}})()",
                    new android.webkit.ValueCallback<String>() {
                        public void onReceiveValue(String v) {
                            if (!"true".equals(v)) senao.run();
                        }
                    });
        } catch (Throwable t) {
            senao.run();
        }
    }
}
