package com.flowlabs.studio;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.widget.FrameLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.InputStream;

/**
 * Editores visuais (HTML/JS em assets/editor/) rodando num WebView:
 * designer de layouts (XML, Design | Dividir | Codigo) e cena 2D. Eles leem e gravam os arquivos
 * do projeto pela ponte JS "Studio" — tudo vira arquivo de texto no projeto.
 */
public class VisualActivity extends Activity {

    static final int PEDIR_MIDIA = 41;

    WebView web;
    File pasta;
    Projeto p;
    String editor;
    final Handler h = new Handler(Looper.getMainLooper());
    String destinoMidia = "img";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        pasta = new File(getIntent().getStringExtra("pasta"));
        p = Projeto.abrirQualquer(pasta);
        if (p == null) { finish(); return; }
        editor = getIntent().getStringExtra("editor");
        String or = Ui.prefs(this).getString("orientacaoEditor", "auto");
        if (or.equals("retrato")) setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
        else if (or.equals("paisagem")) setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        if (editor == null) editor = p.flow && p.ehJogo() ? "cena" : "designer";
        FrameLayout raiz = Ui.janela(this);
        web = FlowWeb.criar(this, new Ponte(), "Studio", new FlowWeb.Console() {
            public void mensagem(String nivel, String texto, String arquivo, int linha) {
                Log.i("FlowEditor", nivel + ": " + texto + " @" + arquivo + ":" + linha);
                if ("erro".equals(nivel)) Ui.aviso(VisualActivity.this, "Editor: " + texto);
            }
        });
        web.setBackgroundColor(Ui.FUNDO_1);
        web.getSettings().setTextZoom(100);
        raiz.addView(web, new FrameLayout.LayoutParams(-1, -1));
        setContentView(raiz);
        abrir(editor, getIntent().getStringExtra("arquivo"));
    }

    void abrir(String ed, String arquivo) {
        editor = ed;
        float d = getResources().getDisplayMetrics().density;
        int topo = (int) (Ui.alturaStatus(this) / d);
        String url = "file:///android_asset/editor/" + ed + ".html?topo=" + topo + "&tema=" + Ui.TEMA
                + "&proj=" + Uri.encode(pasta.getAbsolutePath())
                + (arquivo != null ? "&arquivo=" + Uri.encode(arquivo) : "");
        web.loadUrl(url);
    }

    File arq(String rel) {
        if (rel == null) return null;
        File f = new File(pasta, rel);
        return Arq.dentro(pasta, f) ? f : null;
    }

    /** Ponte JS chamada pelos editores visuais. */
    class Ponte {
        @JavascriptInterface
        public String projeto() { return pasta.getAbsolutePath(); }

        @JavascriptInterface
        public String flow() { return Arq.lerTextoOu(new File(pasta, "flow.json"), "{}"); }

        @JavascriptInterface
        public String tipo() { return p.tipo; }

        @JavascriptInterface
        public String lerArquivo(String rel) {
            File f = arq(rel);
            return f != null && f.isFile() ? Arq.lerTextoOu(f, null) : null;
        }

        @JavascriptInterface
        public boolean escreverArquivo(String rel, String texto) {
            File f = arq(rel);
            if (f == null) return false;
            if (rel.equals("js/flow.js")) return false; // o motor nao e editado pelos editores visuais
            try {
                String atual = f.isFile() ? Arq.lerTextoOu(f, null) : null;
                if (texto.equals(atual)) return true;
                Arq.escreverTexto(f, texto);
                return true;
            } catch (Throwable t) { return false; }
        }

        @JavascriptInterface
        public boolean existe(String rel) {
            File f = arq(rel);
            return f != null && f.exists();
        }

        @JavascriptInterface
        public boolean apagar(String rel) {
            File f = arq(rel);
            if (f == null || rel.equals("flow.json") || rel.startsWith("js/flow.js")) return false;
            return Arq.apagar(f);
        }

        @JavascriptInterface
        public double modificado(String rel) {
            File f = arq(rel);
            return f != null && f.exists() ? (double) f.lastModified() : 0;
        }

        /** Lista uma pasta: [{nome, pasta, tamanho}] */
        @JavascriptInterface
        public String listar(String rel) {
            JSONArray a = new JSONArray();
            File d = arq(rel == null ? "" : rel);
            if (d != null && d.isDirectory()) {
                for (File f : Arq.listar(d)) {
                    try {
                        JSONObject o = new JSONObject();
                        o.put("nome", f.getName());
                        o.put("pasta", f.isDirectory());
                        o.put("tamanho", f.length());
                        a.put(o);
                    } catch (Throwable t) { }
                }
            }
            return a.toString();
        }

        /** Todos os arquivos do projeto com uma das extensoes (ex.: "png,jpg,gif"). */
        @JavascriptInterface
        public String buscar(String extensoes) {
            JSONArray a = new JSONArray();
            String[] ex = extensoes.toLowerCase().split(",");
            buscarRec(pasta, ex, a, 0);
            return a.toString();
        }

        void buscarRec(File d, String[] ex, JSONArray a, int nivel) {
            if (nivel > 8) return;
            for (File f : Arq.listar(d)) {
                if (f.isDirectory()) buscarRec(f, ex, a, nivel + 1);
                else {
                    String e = Arq.extensao(f.getName());
                    for (String x : ex) if (x.trim().equals(e)) { a.put(Arq.relativo(pasta, f)); break; }
                }
            }
        }

        @JavascriptInterface
        public void toast(final String s) {
            h.post(new Runnable() {
                public void run() { Ui.aviso(VisualActivity.this, s); }
            });
        }

        @JavascriptInterface
        public void preview(final String cena) {
            h.post(new Runnable() {
                public void run() {
                    Intent i = new Intent(VisualActivity.this, PreviewActivity.class);
                    i.putExtra("pasta", pasta.getAbsolutePath());
                    if (cena != null && cena.length() > 0) i.putExtra("cena", cena);
                    startActivity(i);
                }
            });
        }

        @JavascriptInterface
        public void codigo(final String rel, final int linha) {
            h.post(new Runnable() {
                public void run() {
                    File f = arq(rel);
                    if (f == null || !f.isFile()) { Ui.aviso(VisualActivity.this, "Arquivo nao existe: " + rel); return; }
                    Intent i = new Intent(VisualActivity.this, EditorActivity.class);
                    i.putExtra("arquivo", f.getAbsolutePath());
                    i.putExtra("projeto", pasta.getAbsolutePath());
                    i.putExtra("linha", linha);
                    startActivity(i);
                }
            });
        }

        @JavascriptInterface
        public void editor(final String nome, final String arquivo) {
            h.post(new Runnable() {
                public void run() { abrir(nome, arquivo == null || arquivo.length() == 0 ? null : arquivo); }
            });
        }

        /** Abre a galeria; o arquivo copiado vai para 'pasta' e o JS recebe Editor.aoImportar(rel). */
        @JavascriptInterface
        public void importarMidia(final String pastaDestino) {
            h.post(new Runnable() {
                public void run() {
                    destinoMidia = pastaDestino == null || pastaDestino.length() == 0 ? "img" : pastaDestino;
                    Intent i = new Intent(Intent.ACTION_GET_CONTENT);
                    i.setType("*/*");
                    // modelos 3D (glb, gltf, obj, fbx) nao tem tipo padrao: aceita qualquer arquivo
                    if (destinoMidia.startsWith("img") || destinoMidia.startsWith("texturas")) i.setType("image/*");
                    else if (destinoMidia.startsWith("sons")) i.setType("audio/*");
                    i.addCategory(Intent.CATEGORY_OPENABLE);
                    try { startActivityForResult(Intent.createChooser(i, "Escolha"), PEDIR_MIDIA); } catch (Throwable t) { }
                }
            });
        }

        @JavascriptInterface
        public void copiar(final String t) {
            h.post(new Runnable() {
                public void run() { Ui.copiar(VisualActivity.this, t); }
            });
        }

        /** Le a area de transferencia (na thread da tela, como o Android exige). */
        @JavascriptInterface
        public String colar() {
            final String[] r = new String[1];
            final java.util.concurrent.CountDownLatch l = new java.util.concurrent.CountDownLatch(1);
            h.post(new Runnable() {
                public void run() { r[0] = Ui.colar(VisualActivity.this); l.countDown(); }
            });
            try { l.await(2, java.util.concurrent.TimeUnit.SECONDS); } catch (Throwable t) { }
            return r[0];
        }

        @JavascriptInterface
        public String tema() { return Ui.TEMA; }

        /** Mapa do projeto (telas, layouts, classes) em JSON. */
        @JavascriptInterface
        public String estrutura() { return Estrutura.analisar(Projeto.abrirQualquer(pasta)).toString(); }

        /** Deixa o projeto pronto para 3D: copia three.js + carregadores e coloca no index.html. */
        @JavascriptInterface
        public boolean prepararTres() { return Projeto.prepararTres(VisualActivity.this, pasta); }

        @JavascriptInterface
        public void vibrar(int ms) {
            try { ((android.os.Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(Math.max(1, Math.min(ms, 200))); } catch (Throwable t) { }
        }

        @JavascriptInterface
        /** Gira a tela: retrato -> paisagem -> retrato. Devolve "paisagem" ou "retrato". */
        public String girarTela() {
            final boolean deitar = getResources().getConfiguration().orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE;
            h.post(new Runnable() {
                public void run() {
                    setRequestedOrientation(deitar ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
                }
            });
            return deitar ? "paisagem" : "retrato";
        }

        @JavascriptInterface
        public boolean renomear(String de, String para) {
            File a = arq(de), b = arq(para);
            if (a == null || b == null || !a.exists() || b.exists() || "flow.json".equals(de)) return false;
            File pai = b.getParentFile();
            if (pai != null) pai.mkdirs();
            return a.renameTo(b);
        }

        @JavascriptInterface
        public boolean criarPasta(String rel) {
            File d = arq(rel);
            return d != null && (d.isDirectory() || d.mkdirs());
        }

        /** Grava bytes (imagem PNG do editor de pixel art) vindos em base64. */
        @JavascriptInterface
        public boolean escreverBase64(String rel, String b64) {
            File f = arq(rel);
            if (f == null || b64 == null) return false;
            try {
                int v = b64.indexOf(',');
                if (b64.startsWith("data:") && v > 0) b64 = b64.substring(v + 1);
                byte[] dados = android.util.Base64.decode(b64, android.util.Base64.DEFAULT);
                File pai = f.getParentFile();
                if (pai != null) pai.mkdirs();
                Arq.escrever(f, dados);
                return true;
            } catch (Throwable t) { return false; }
        }

        @JavascriptInterface
        public String lerBase64(String rel) {
            File f = arq(rel);
            if (f == null || !f.isFile()) return null;
            try { return android.util.Base64.encodeToString(Arq.ler(f), android.util.Base64.NO_WRAP); } catch (Throwable t) { return null; }
        }

        @JavascriptInterface
        public void sair() {
            h.post(new Runnable() {
                public void run() { finish(); }
            });
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PEDIR_MIDIA || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            Uri u = data.getData();
            String nome = Importador.nomeDoUri(this, u);
            String tipo = getContentResolver().getType(u);
            if (Arq.extensao(nome).length() == 0) {
                if (tipo != null && tipo.startsWith("image/")) nome += "." + tipo.substring(6).replace("jpeg", "jpg");
                else if (ehPastaModelo()) nome += tipo != null && tipo.contains("gltf+json") ? ".gltf" : ".glb";
                else nome += ".mp3";
            }
            if (ehPastaModelo() && !Arq.ehModelo(nome) && !Arq.ehImagem(nome) && !nome.toLowerCase().endsWith(".mtl") && !nome.toLowerCase().endsWith(".bin")) {
                Ui.aviso(this, "Formato de modelo nao suportado: " + nome + " (use .glb, .gltf, .obj ou .fbx)");
                return;
            }
            File dir = new File(pasta, destinoMidia);
            if (!Arq.dentro(pasta, dir)) dir = new File(pasta, "img");
            File d = Arq.livre(dir, Arq.nomeSeguro(nome));
            InputStream in = getContentResolver().openInputStream(u);
            try { Arq.escrever(d, Arq.ler(in)); } finally { in.close(); }
            String rel = Arq.relativo(pasta, d);
            web.evaluateJavascript("window.Editor&&Editor.aoImportar&&Editor.aoImportar(" + JSONObject.quote(rel) + ")", null);
        } catch (Throwable t) {
            Ui.aviso(this, "Erro: " + t.getMessage());
        }
    }

    boolean ehPastaModelo() { return destinoMidia.startsWith("modelos") || destinoMidia.startsWith("animacoes"); }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        // a pagina continua aberta (sem recarregar); so avisa o editor do novo tamanho
        if (web != null) web.evaluateJavascript("window.dispatchEvent(new Event('resize'))", null);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (web != null) {
            web.onResume();
            web.evaluateJavascript("window.Editor&&Editor.aoVoltarAoEditor&&Editor.aoVoltarAoEditor()", null);
        }
    }

    @Override
    protected void onPause() {
        if (web != null) {
            web.evaluateJavascript("window.Editor&&Editor.salvarJa&&Editor.salvarJa()", null);
            web.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(function(){try{return window.Editor&&Editor.voltar?!!Editor.voltar():false}catch(e){return false}})()",
                new android.webkit.ValueCallback<String>() {
                    public void onReceiveValue(String v) {
                        if (!"true".equals(v)) finish();
                    }
                });
    }
}
