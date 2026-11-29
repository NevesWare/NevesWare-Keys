package com.flowlabs.studio;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;

/**
 * Ponte JS "FlowNative": as funcoes nativas que o motor (js/flow.js) usa.
 * Funciona no preview (projeto na pasta) e no app gerado (projeto em assets/app).
 */
public class FlowBridge {

    final Activity a;
    final Projeto p;
    final File pasta;          // null no app gerado (le dos assets)
    final boolean preview;
    final SharedPreferences prefs;
    final Handler ui = new Handler(Looper.getMainLooper());
    public Runnable aoSair;

    public FlowBridge(Activity a, Projeto p, File pasta, boolean preview) {
        this.a = a;
        this.p = p;
        this.pasta = pasta;
        this.preview = preview;
        String chave = "flow_" + (p.pacote == null ? "app" : p.pacote) + (preview ? "_preview" : "");
        prefs = a.getSharedPreferences(chave, Context.MODE_PRIVATE);
    }

    @JavascriptInterface
    public void toast(final String msg) {
        ui.post(new Runnable() {
            public void run() { Toast.makeText(a, msg, Toast.LENGTH_SHORT).show(); }
        });
    }

    @JavascriptInterface
    @SuppressWarnings("deprecation")
    public void vibrar(int ms) {
        try {
            Vibrator v = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
            if (v != null) v.vibrate(Math.max(1, Math.min(ms, 5000)));
        } catch (Throwable t) { }
    }

    @JavascriptInterface
    public void salvar(String chave, String valor) { prefs.edit().putString(chave, valor).apply(); }

    @JavascriptInterface
    public String ler(String chave) { return prefs.getString(chave, null); }

    @JavascriptInterface
    public void remover(String chave) { prefs.edit().remove(chave).apply(); }

    @JavascriptInterface
    public void compartilhar(final String texto) {
        ui.post(new Runnable() {
            public void run() {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_TEXT, texto);
                try { a.startActivity(Intent.createChooser(i, "Compartilhar")); } catch (Throwable t) { }
            }
        });
    }

    @JavascriptInterface
    public void abrirLink(final String url) {
        ui.post(new Runnable() {
            public void run() {
                try { a.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
                catch (Throwable t) { Toast.makeText(a, "Link invalido", Toast.LENGTH_SHORT).show(); }
            }
        });
    }

    @JavascriptInterface
    public String info() {
        try {
            JSONObject j = new JSONObject();
            j.put("nome", p.nome);
            j.put("pacote", p.pacote);
            j.put("versao", p.versao);
            j.put("versaoCodigo", p.versaoCodigo);
            j.put("tipo", p.tipo);
            j.put("preview", preview);
            j.put("android", Build.VERSION.SDK_INT);
            j.put("modelo", Build.MANUFACTURER + " " + Build.MODEL);
            j.put("idioma", java.util.Locale.getDefault().toString());
            return j.toString();
        } catch (Throwable t) { return "{}"; }
    }

    @JavascriptInterface
    public void sair() {
        ui.post(new Runnable() {
            public void run() {
                if (aoSair != null) aoSair.run();
                else a.finish();
            }
        });
    }

    @JavascriptInterface
    public boolean ehPreview() { return preview; }

    /** Le um arquivo de texto do projeto (ex.: telas.json, cenas/x.json). */
    @JavascriptInterface
    public String lerArquivo(String rel) {
        if (rel == null) return null;
        rel = rel.replace('\\', '/');
        while (rel.startsWith("./")) rel = rel.substring(2);
        if (rel.contains("..")) return null;
        if (pasta != null) {
            File f = new File(pasta, rel);
            if (!f.isFile()) return null;
            return Arq.lerTextoOu(f, null);
        }
        return Arq.lerAsset(a.getAssets(), "app/" + rel);
    }

    @JavascriptInterface
    public boolean existe(String rel) {
        if (rel == null || rel.contains("..")) return false;
        if (pasta != null) return new File(pasta, rel).exists();
        try { a.getAssets().open("app/" + rel).close(); return true; } catch (Throwable t) { return false; }
    }

    @JavascriptInterface
    public void telaLigada(final boolean sim) {
        ui.post(new Runnable() {
            public void run() {
                if (sim) a.getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
                else a.getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
        });
    }
}
