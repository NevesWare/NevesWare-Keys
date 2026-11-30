package com.flowlabs.studio;

import android.content.Context;

import org.json.JSONObject;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Um projeto do Studio: uma pasta com flow.json na raiz. */
public class Projeto {

    public File pasta;
    public JSONObject json;

    public String nome = "Meu App";
    public String pacote = "com.flowlabs.meuapp";
    public String versao = "1.0";
    public int versaoCodigo = 1;
    public String inicio = "index.html";
    public String orientacao = "retrato";
    public boolean telaCheia = false;
    public String corBarra = "#0B0820";
    public String tipo = "app";

    /** false = pasta qualquer (projeto do AIDE/Android ou pasta solta), sem flow.json. */
    public boolean flow = true;
    /** Para projetos Android: pasta do modulo (onde fica src/main ou AndroidManifest.xml). */
    public File manifesto;

    /** Abre qualquer pasta: projeto FlowLabs (flow.json), projeto Android (AIDE) ou pasta simples. */
    public static Projeto abrirQualquer(File pasta) {
        Projeto p = abrir(pasta);
        if (p != null) return p;
        if (pasta == null || !pasta.isDirectory()) return null;
        p = new Projeto();
        p.pasta = pasta;
        p.flow = false;
        p.nome = pasta.getName();
        p.manifesto = acharManifesto(pasta);
        p.tipo = p.manifesto != null ? "android" : "pasta";
        p.versao = "";
        p.pacote = "";
        if (p.manifesto != null) {
            String m = Arq.lerTextoOu(p.manifesto, "");
            java.util.regex.Matcher k = java.util.regex.Pattern.compile("package=\"([^\"]+)\"").matcher(m);
            if (k.find()) p.pacote = k.group(1);
            File g = new File(p.manifesto.getParentFile().getParentFile().getParentFile(), "build.gradle");
            String gr = Arq.lerTextoOu(g, "");
            k = java.util.regex.Pattern.compile("applicationId\\s+[\"']([^\"']+)").matcher(gr);
            if (k.find()) p.pacote = k.group(1);
            k = java.util.regex.Pattern.compile("versionName\\s+[\"']([^\"']+)").matcher(gr);
            if (k.find()) p.versao = k.group(1);
        }
        return p;
    }

    /** Procura o AndroidManifest.xml (app/src/main, src/main ou raiz). */
    public static File acharManifesto(File pasta) {
        String[] c = {"app/src/main/AndroidManifest.xml", "src/main/AndroidManifest.xml", "AndroidManifest.xml"};
        for (String s : c) { File f = new File(pasta, s); if (f.isFile()) return f; }
        File[] fs = pasta.listFiles();
        if (fs != null) for (File d : fs) {
            if (!d.isDirectory() || d.getName().startsWith(".")) continue;
            File f = new File(d, "src/main/AndroidManifest.xml");
            if (f.isFile()) return f;
        }
        return null;
    }

    public boolean ehAndroid() { return "android".equals(tipo); }

    /** Pasta res/ do modulo Android (ou null). */
    public File pastaRes() {
        if (manifesto == null) return null;
        File r = new File(manifesto.getParentFile(), "res");
        return r.isDirectory() ? r : null;
    }

    public String descricao() {
        if (!flow) return ehAndroid() ? "Projeto Android (AIDE)" + (versao.length() > 0 ? " · v" + versao : "") : "Pasta";
        return (ehJogo() ? "Jogo" : "Aplicativo") + " · v" + versao + " (" + versaoCodigo + ")";
    }

    public static Projeto abrir(File pasta) {
        File fj = new File(pasta, "flow.json");
        if (!fj.isFile()) return null;
        Projeto p = new Projeto();
        p.pasta = pasta;
        try {
            p.json = new JSONObject(Arq.lerTexto(fj));
        } catch (Throwable t) {
            p.json = new JSONObject();
        }
        p.lerCampos();
        return p;
    }

    public static Projeto deTexto(String texto) {
        Projeto p = new Projeto();
        try { p.json = new JSONObject(texto); } catch (Throwable t) { p.json = new JSONObject(); }
        p.lerCampos();
        return p;
    }

    void lerCampos() {
        JSONObject j = json;
        nome = j.optString("nome", nome);
        pacote = j.optString("pacote", pacote);
        versao = j.optString("versao", versao);
        versaoCodigo = j.optInt("versaoCodigo", versaoCodigo);
        inicio = j.optString("inicio", inicio);
        orientacao = j.optString("orientacao", orientacao);
        telaCheia = j.optBoolean("telaCheia", telaCheia);
        corBarra = j.optString("corBarra", corBarra);
        tipo = j.optString("tipo", tipo);
    }

    public boolean ehJogo() { return "jogo".equals(tipo); }

    /** Salva os campos no flow.json mantendo qualquer campo extra que a IA tenha colocado. */
    public void salvar() throws Exception {
        if (json == null) json = new JSONObject();
        json.put("nome", nome);
        json.put("pacote", pacote);
        json.put("versao", versao);
        json.put("versaoCodigo", versaoCodigo);
        json.put("inicio", inicio);
        json.put("orientacao", orientacao);
        json.put("telaCheia", telaCheia);
        json.put("corBarra", corBarra);
        json.put("tipo", tipo);
        Arq.escreverTexto(new File(pasta, "flow.json"), json.toString(2));
    }

    public File arquivo(String rel) { return new File(pasta, rel); }

    public File icone() {
        File f = new File(pasta, "icon.png");
        return f.isFile() ? f : null;
    }

    // ---------- lista de projetos ----------

    public static List<Projeto> todos(Context c) {
        List<Projeto> l = new ArrayList<Projeto>();
        File[] fs = Arq.projetos(c).listFiles();
        if (fs == null) return l;
        for (File f : fs) {
            if (!f.isDirectory() || f.getName().startsWith(".")) continue;
            Projeto p = abrir(f);
            if (p != null) l.add(p);
        }
        java.util.Collections.sort(l, new java.util.Comparator<Projeto>() {
            public int compare(Projeto a, Projeto b) {
                long x = a.pasta.lastModified(), y = b.pasta.lastModified();
                File fa = new File(a.pasta, "flow.json"), fb = new File(b.pasta, "flow.json");
                x = Math.max(x, fa.lastModified());
                y = Math.max(y, fb.lastModified());
                return x == y ? 0 : (x > y ? -1 : 1);
            }
        });
        return l;
    }

    /** Modelos de projeto: id, nome, descricao, icone. */
    public static final String[][] MODELOS = {
            {"app", "Aplicativo (exemplo)", "Duas telas em XML, lista, campo e codigo pronto", "app"},
            {"app_vazio", "Aplicativo em branco", "Uma tela vazia para comecar do zero", "tela"},
            {"jogo", "Jogo 2D", "Plataforma: fisica, tilemap, moedas, joystick", "jogo"},
            {"jogo3d", "Jogo 3D", "three.js offline: andar, pular, sombras, moedas", "cubo"},
            {"web", "Pagina web (HTML)", "So index.html, css e js para escrever na mao", "web"}
    };

    public static Projeto criar(Context c, String nome, String tipo) throws Exception {
        return criar(c, nome, tipo, null, null, null);
    }

    /** Cria um projeto novo a partir de um modelo dos assets. pasta == null: /FlowLabs/projetos. */
    public static Projeto criar(Context c, String nome, String modelo, String pacote, String orientacao, File pastaBase) throws Exception {
        File base = pastaBase != null ? pastaBase : Arq.projetos(c);
        base.mkdirs();
        File destino = Arq.livre(base, Arq.nomeSeguro(nome));
        String m = modelo == null ? "app" : modelo;
        String origem = m.equals("jogo3d") ? "template/jogo3d" : m.equals("jogo") ? "template/jogo" : "template/app";
        Arq.copiarAsset(c.getAssets(), origem, destino);
        Arq.copiarAsset(c.getAssets(), "template/motor/flow.js", new File(destino, "js/flow.js"));
        Arq.copiarAsset(c.getAssets(), "template/motor/LEIA-ME.md", new File(destino, "LEIA-ME.md"));
        Arq.copiarAsset(c.getAssets(), "template/motor/icon.png", new File(destino, "icon.png"));
        Projeto p = abrir(destino);
        if (p == null) throw new Exception("Modelo sem flow.json");
        if (m.equals("app_vazio")) {
            Arq.apagar(new File(destino, "telas/sobre.xml"));
            Arq.escreverTexto(new File(destino, "telas/inicio.xml"), "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<Tela nome=\"inicio\" titulo=\"" + esc(nome) + "\">\n  <Barra id=\"barra\" titulo=\"" + esc(nome) + "\"/>\n  <Coluna id=\"conteudo\" preenchimento=\"16\" espaco=\"12\">\n    <Texto id=\"titulo\" texto=\"Ola!\" estilo=\"titulo\"/>\n  </Coluna>\n</Tela>\n");
            Arq.escreverTexto(new File(destino, "js/app.js"), "// Codigo do app. Componentes pelo id: Flow.ui.texto('titulo', 'Novo texto')\n// Eventos: Flow.ao('toque:id', function () { ... });\n\nFlow.ao('iniciar', function () {\n});\n");
            p.json.put("telas", new org.json.JSONArray().put("telas/inicio.xml"));
        } else if (m.equals("web")) {
            Arq.apagar(new File(destino, "telas"));
            p.json.remove("telas");
            p.json.remove("telaInicial");
            Arq.escreverTexto(new File(destino, "index.html"), "<!doctype html>\n<html lang=\"pt-BR\">\n<head>\n  <meta charset=\"utf-8\">\n  <meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">\n  <title>" + esc(nome) + "</title>\n  <link rel=\"stylesheet\" href=\"css/estilo.css\">\n</head>\n<body>\n  <section data-tela=\"inicio\" class=\"ativa\">\n    <h1>" + esc(nome) + "</h1>\n    <p>Edite index.html, css/estilo.css e js/app.js.</p>\n    <button id=\"botao\">Tocar</button>\n  </section>\n\n  <script src=\"js/flow.js\"></script>\n  <script src=\"js/app.js\"></script>\n</body>\n</html>\n");
            Arq.escreverTexto(new File(destino, "js/app.js"), "// Funcoes nativas: Flow.toast, Flow.vibrar, Flow.salvar, Flow.ler...\ndocument.getElementById('botao').addEventListener('click', function () {\n  Flow.toast('Ola!');\n});\n");
            Arq.escreverTexto(new File(destino, "css/estilo.css"), "body { margin: 0; padding: 24px; font-family: sans-serif; background: #fafafa; color: #111; }\nbutton { padding: 12px 20px; border: 0; border-radius: 12px; background: #111; color: #fff; font-size: 15px; }\n");
        }
        p.nome = nome;
        p.tipo = m.startsWith("jogo") ? "jogo" : "app";
        p.pacote = pacote != null && pacoteValido(pacote) ? pacote : pacoteDe(nome);
        if (orientacao != null) p.orientacao = orientacao;
        p.versao = "1.0";
        p.versaoCodigo = 1;
        p.salvar();
        String tit = Arq.lerTextoOu(new File(destino, "index.html"), null);
        if (tit != null) Arq.escreverTexto(new File(destino, "index.html"), tit.replaceFirst("<title>[^<]*</title>", "<title>" + esc(nome) + "</title>"));
        return p;
    }

    /** Copia js/lib/three.min.js e three-extras.min.js (se faltarem) e inclui no index.html antes do motor. */
    public static boolean prepararTres(Context c, File pasta) {
        try {
            String[] libs = {"three.min.js", "three-extras.min.js", "THREE-LICENSE.txt"};
            for (String l : libs) {
                File d = new File(pasta, "js/lib/" + l);
                if (!d.isFile()) Arq.copiarAsset(c.getAssets(), "template/jogo3d/js/lib/" + l, d);
            }
            File idx = new File(pasta, "index.html");
            String h = Arq.lerTextoOu(idx, null);
            if (h != null) {
                String novo = h;
                if (!novo.contains("three.min.js")) novo = novo.replaceFirst("(<script[^>]*js/flow\\.js)", "<script src=\"js/lib/three.min.js\"></script>\n  $1");
                if (!novo.contains("three-extras.min.js")) novo = novo.replaceFirst("(<script[^>]*js/flow\\.js)", "<script src=\"js/lib/three-extras.min.js\"></script>\n  $1");
                if (!novo.equals(h)) Arq.escreverTexto(idx, novo);
            }
            return true;
        } catch (Throwable t) { return false; }
    }

    static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;"); }

    /** Renomeia o projeto (nome no flow.json e, se quiser, a pasta). */
    public File renomear(String novo, boolean pastaTambem) throws Exception {
        if (flow) { nome = novo; salvar(); }
        if (pastaTambem) {
            File d = new File(pasta.getParentFile(), Arq.nomeSeguro(novo));
            if (!d.exists() && pasta.renameTo(d)) pasta = d;
        }
        return pasta;
    }

    /** Tipo para filtros e etiquetas: app, jogo2d, jogo3d, android, pasta. */
    public String categoria() {
        if (!flow) return ehAndroid() ? "android" : "pasta";
        if (!ehJogo()) return "app";
        return "3d".equals(json.optString("dimensao")) || new File(pasta, "js/lib/three.min.js").isFile() ? "jogo3d" : "jogo2d";
    }

    public long modificado() {
        long m = pasta.lastModified();
        File f = new File(pasta, "flow.json");
        if (f.lastModified() > m) m = f.lastModified();
        return m;
    }

    /** Atualiza o js/flow.js do projeto com o motor que vem no Studio. */
    public void atualizarMotor(Context c) throws Exception {
        Arq.copiarAsset(c.getAssets(), "template/motor/flow.js", new File(pasta, "js/flow.js"));
        Arq.copiarAsset(c.getAssets(), "template/motor/LEIA-ME.md", new File(pasta, "LEIA-ME.md"));
    }

    /** Comeco do pacote dos projetos novos (Configuracoes > Projetos). */
    public static String PREFIXO = "com.flowlabs";

    public static String pacoteDe(String nome) {
        String s = Normalizer.normalize(nome, Normalizer.Form.NFD).replaceAll("[^\\p{ASCII}]", "");
        s = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        if (s.length() == 0) s = "app";
        if (Character.isDigit(s.charAt(0))) s = "a" + s;
        if (s.length() > 30) s = s.substring(0, 30);
        return (PREFIXO == null || PREFIXO.length() == 0 ? "com.flowlabs" : PREFIXO) + "." + s;
    }

    public static boolean pacoteValido(String p) {
        return p != null && p.matches("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z][a-zA-Z0-9_]*)+") && !p.equals("com.flowlabs.studio");
    }
}
