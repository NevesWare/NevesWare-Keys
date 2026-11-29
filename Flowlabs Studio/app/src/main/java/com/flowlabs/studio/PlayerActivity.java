package com.flowlabs.studio;

import android.app.Activity;
import android.os.Bundle;
import android.util.Log;
import android.webkit.WebView;
import android.widget.FrameLayout;

/** Roda o app/jogo gerado: o projeto fica em assets/app/ dentro do APK. */
public class PlayerActivity extends Activity {

    WebView web;
    Projeto p;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        String json = Arq.lerAsset(getAssets(), "app/flow.json");
        p = Projeto.deTexto(json == null ? "{}" : json);
        FlowWeb.aplicarConfig(this, p);
        FlowBridge ponte = new FlowBridge(this, p, null, false);
        web = FlowWeb.criar(this, ponte, "FlowNative", new FlowWeb.Console() {
            public void mensagem(String nivel, String texto, String arquivo, int linha) {
                Log.i("FlowApp", nivel + ": " + texto + " (" + arquivo + ":" + linha + ")");
            }
        });
        FrameLayout raiz = new FrameLayout(this);
        raiz.setBackgroundColor(0xFF000000);
        raiz.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
        if (b != null) web.restoreState(b);
        else web.loadUrl("file:///android_asset/app/" + p.inicio);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        if (web != null) web.saveState(b);
    }

    @Override
    public void onBackPressed() {
        FlowWeb.voltar(web, new Runnable() {
            public void run() { finish(); }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            web.evaluateJavascript("window.Flow&&Flow._evento&&Flow._evento('retomar')", null);
        }
        if (p != null && p.telaCheia) FlowWeb.aplicarConfig(this, p);
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.evaluateJavascript("window.Flow&&Flow._evento&&Flow._evento('pausar')", null);
            web.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
