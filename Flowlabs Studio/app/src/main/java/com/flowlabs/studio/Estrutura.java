package com.flowlabs.studio;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mapa do projeto: descobre todas as telas e como elas se ligam.
 *  - Android/AIDE: Activities do AndroidManifest -> classe Java/Kotlin -> layout (setContentView / ViewBinding),
 *    para onde cada tela vai (Intent ... .class), fragments, adapters, todos os layouts e recursos.
 *  - FlowLabs: telas/*.xml (flow.json), componentes, eventos no codigo, navegacao, cenas, scripts e assets.
 * Java puro (org.json), sem Android, para poder testar no PC.
 */
public class Estrutura {

    static final Pattern NOME = Pattern.compile("android:name\\s*=\\s*\"([^\"]+)\"");
    static final Pattern ROTULO = Pattern.compile("android:label\\s*=\\s*\"([^\"]+)\"");
    static final Pattern PACOTE = Pattern.compile("\\bpackage\\s*=\\s*\"([^\"]+)\"");
    static final Pattern GRADLE_ID = Pattern.compile("(?:applicationId|namespace)\\s*=?\\s*[\"']([^\"']+)");
    static final Pattern R_LAYOUT = Pattern.compile("R\\.layout\\.(\\w+)");
    static final Pattern BINDING = Pattern.compile("\\b(\\w+)Binding\\.(?:inflate|bind)\\b");
    static final Pattern CLASSE_REF = Pattern.compile("\\b([A-Z]\\w*)(?:\\.class|::class\\.java)");
    static final Pattern EXTENDS = Pattern.compile("\\bclass\\s+(\\w+)[^{]*?(?:extends|:)\\s*([\\w.]+)");
    static final Pattern PACOTE_JAVA = Pattern.compile("^\\s*package\\s+([\\w.]+)", Pattern.MULTILINE);

    public static JSONObject analisar(Projeto p) {
        try {
            if (p.flow) return flow(p);
            if (p.ehAndroid()) return android(p);
            return pasta(p);
        } catch (Throwable t) {
            JSONObject e = new JSONObject();
            try { e.put("tipo", "erro"); e.put("erro", String.valueOf(t)); } catch (Throwable x) { }
            return e;
        }
    }

    static String rel(Projeto p, File f) { return Arq.relativo(p.pasta, f); }

    // =================================================================== Android

    static JSONObject android(Projeto p) throws Exception {
        JSONObject r = new JSONObject();
        r.put("tipo", "android");
        File man = p.manifesto;
        File srcMain = man.getParentFile();
        String m = Arq.lerTextoOu(man, "");
        String pacote = grupo(PACOTE, m);
        File modulo = srcMain.getName().equals("main") ? srcMain.getParentFile().getParentFile() : srcMain;
        String gradle = Arq.lerTextoOu(new File(modulo, "build.gradle"), Arq.lerTextoOu(new File(modulo, "build.gradle.kts"), ""));
        String gid = grupo(GRADLE_ID, gradle);
        if (pacote == null) pacote = gid;
        r.put("pacote", pacote == null ? "" : pacote);
        r.put("manifesto", rel(p, man));

        // ---------- classes Java/Kotlin ----------
        List<File> fontes = new ArrayList<File>();
        for (String d : new String[]{"java", "kotlin"}) coletar(new File(srcMain, d), fontes, 0, ".java", ".kt");
        if (!new File(srcMain, "java").isDirectory()) coletar(new File(modulo, "src"), fontes, 0, ".java", ".kt");
        Map<String, File> porNome = new HashMap<String, File>();
        Map<String, String> textos = new HashMap<String, String>();
        Map<String, String> pai = new HashMap<String, String>();
        for (File f : fontes) {
            String n = f.getName().replaceAll("\\.(java|kt)$", "");
            porNome.put(n, f);
            String t = f.length() < 400000 ? Arq.lerTextoOu(f, "") : "";
            textos.put(n, t);
            Matcher e = EXTENDS.matcher(t);
            while (e.find()) if (e.group(1).equals(n)) { pai.put(n, e.group(2).replaceAll("^.*\\.", "")); break; }
        }

        // ---------- layouts ----------
        File res = new File(srcMain, "res");
        if (!res.isDirectory()) res = new File(modulo, "res");
        Map<String, List<String>> layouts = new LinkedHashMap<String, List<String>>();
        File[] pastasRes = res.listFiles();
        if (pastasRes != null) {
            Arrays.sort(pastasRes, Arq.POR_NOME);
            for (File d : pastasRes) {
                if (!d.isDirectory() || !d.getName().startsWith("layout")) continue;
                File[] xs = d.listFiles();
                if (xs == null) continue;
                Arrays.sort(xs, Arq.POR_NOME);
                for (File x : xs) {
                    if (!x.getName().endsWith(".xml")) continue;
                    String nome = x.getName().replaceAll("\\.xml$", "");
                    List<String> l = layouts.get(nome);
                    if (l == null) { l = new ArrayList<String>(); layouts.put(nome, l); }
                    l.add(rel(p, x));
                }
            }
        }
        // quem usa cada layout
        Map<String, Set<String>> usadoPor = new HashMap<String, Set<String>>();
        Map<String, Set<String>> layoutsDaClasse = new HashMap<String, Set<String>>();
        for (Map.Entry<String, String> e : textos.entrySet()) {
            Set<String> ls = new LinkedHashSet<String>();
            Matcher mr = R_LAYOUT.matcher(e.getValue());
            while (mr.find()) ls.add(mr.group(1));
            Matcher mb = BINDING.matcher(e.getValue());
            while (mb.find()) ls.add(cobra(mb.group(1)));
            layoutsDaClasse.put(e.getKey(), ls);
            for (String l : ls) {
                Set<String> u = usadoPor.get(l);
                if (u == null) { u = new LinkedHashSet<String>(); usadoPor.put(l, u); }
                u.add(e.getKey());
            }
        }

        // ---------- telas (activities) ----------
        JSONArray telas = new JSONArray();
        Set<String> nomesActivities = new LinkedHashSet<String>();
        List<String[]> acts = new ArrayList<String[]>();
        for (String bloco : blocosActivity(m)) {
            String nome = grupo(NOME, bloco);
            if (nome == null) continue;
            String completo = nome.startsWith(".") ? (pacote == null ? "" : pacote) + nome : (nome.contains(".") ? nome : (pacote == null ? "" : pacote + ".") + nome);
            String simples = completo.replaceAll("^.*\\.", "");
            boolean inicial = bloco.contains("android.intent.category.LAUNCHER");
            acts.add(new String[]{simples, completo, inicial ? "1" : "", grupo(ROTULO, bloco)});
            nomesActivities.add(simples);
        }
        for (String[] a : acts) {
            JSONObject t = new JSONObject();
            t.put("nome", a[0]);
            t.put("classe", a[1]);
            t.put("inicial", a[2].length() > 0);
            if (a[3] != null) t.put("rotulo", a[3]);
            File f = porNome.get(a[0]);
            t.put("arquivo", f == null ? "" : rel(p, f));
            JSONArray ls = new JSONArray();
            Set<String> usados = layoutsDaClasse.get(a[0]);
            if (usados != null) for (String l : usados) if (layouts.containsKey(l)) ls.put(layouts.get(l).get(0));
            t.put("layouts", ls);
            t.put("abre", destinos(textos.get(a[0]), a[0], nomesActivities));
            telas.put(t);
        }
        r.put("telas", telas);

        // ---------- todos os layouts ----------
        JSONArray jl = new JSONArray();
        for (Map.Entry<String, List<String>> e : layouts.entrySet()) {
            JSONObject o = new JSONObject();
            o.put("nome", e.getKey());
            o.put("arquivo", e.getValue().get(0));
            JSONArray var = new JSONArray();
            for (String v : e.getValue()) var.put(v);
            o.put("variantes", var);
            JSONArray u = new JSONArray();
            Set<String> us = usadoPor.get(e.getKey());
            if (us != null) for (String x : us) u.put(x);
            o.put("usadoPor", u);
            jl.put(o);
        }
        r.put("layouts", jl);

        // ---------- classes ----------
        JSONArray cl = new JSONArray();
        List<String> nomes = new ArrayList<String>(porNome.keySet());
        java.util.Collections.sort(nomes);
        for (String n : nomes) {
            JSONObject o = new JSONObject();
            o.put("nome", n);
            o.put("arquivo", rel(p, porNome.get(n)));
            String base = pai.get(n);
            String tipo = nomesActivities.contains(n) || (base != null && base.endsWith("Activity")) ? "activity"
                    : base != null && base.endsWith("Fragment") ? "fragment"
                    : base != null && (base.endsWith("Adapter") || base.endsWith("ViewHolder")) ? "adapter"
                    : base != null && (base.endsWith("Service")) ? "servico"
                    : base != null && base.endsWith("Receiver") ? "receiver"
                    : base != null && base.endsWith("Application") ? "application"
                    : base != null && base.endsWith("View") ? "view" : "classe";
            o.put("tipo", tipo);
            if (base != null) o.put("estende", base);
            JSONArray ls = new JSONArray();
            Set<String> usados = layoutsDaClasse.get(n);
            if (usados != null) for (String l : usados) if (layouts.containsKey(l)) ls.put(layouts.get(l).get(0));
            o.put("layouts", ls);
            cl.put(o);
        }
        r.put("classes", cl);

        // ---------- recursos ----------
        JSONObject rec = new JSONObject();
        JSONArray valores = new JSONArray(), menus = new JSONArray();
        int drawables = 0, mipmaps = 0;
        if (pastasRes != null) for (File d : pastasRes) {
            if (!d.isDirectory()) continue;
            File[] xs = d.listFiles();
            if (xs == null) continue;
            String dn = d.getName();
            if (dn.startsWith("values")) {
                for (File x : xs) if (x.getName().endsWith(".xml")) {
                    String t = Arq.lerTextoOu(x, "");
                    JSONObject v = new JSONObject();
                    v.put("arquivo", rel(p, x));
                    v.put("strings", contar(t, "<string "));
                    v.put("cores", contar(t, "<color "));
                    v.put("estilos", contar(t, "<style "));
                    v.put("dimensoes", contar(t, "<dimen "));
                    valores.put(v);
                }
            } else if (dn.startsWith("menu")) {
                for (File x : xs) if (x.getName().endsWith(".xml")) menus.put(rel(p, x));
            } else if (dn.startsWith("drawable")) drawables += xs.length;
            else if (dn.startsWith("mipmap")) mipmaps += xs.length;
        }
        rec.put("valores", valores);
        rec.put("menus", menus);
        rec.put("drawables", drawables);
        rec.put("mipmaps", mipmaps);
        rec.put("pasta", rel(p, res));
        r.put("recursos", rec);

        JSONArray conf = new JSONArray();
        conf.put(rel(p, man));
        for (File g : new File[]{new File(modulo, "build.gradle"), new File(modulo, "build.gradle.kts"), new File(p.pasta, "build.gradle"), new File(p.pasta, "settings.gradle"), new File(modulo, "proguard-rules.pro")})
            if (g.isFile() && !contem(conf, rel(p, g))) conf.put(rel(p, g));
        r.put("config", conf);
        return r;
    }

    /** Cada <activity ...> ... </activity> (ou <activity .../>) do manifesto. */
    static List<String> blocosActivity(String m) {
        List<String> l = new ArrayList<String>();
        int i = 0;
        while ((i = m.indexOf("<activity", i)) >= 0) {
            char c = i + 9 < m.length() ? m.charAt(i + 9) : ' ';
            if (c != ' ' && c != '\n' && c != '\r' && c != '\t') { i += 9; continue; } // ex.: <activity-alias
            int fimTag = m.indexOf('>', i);
            if (fimTag < 0) break;
            int fim;
            if (m.charAt(fimTag - 1) == '/') fim = fimTag + 1;
            else { fim = m.indexOf("</activity>", fimTag); fim = fim < 0 ? m.length() : fim + 11; }
            l.add(m.substring(i, fim));
            i = fim;
        }
        return l;
    }

    /** Para quais activities esta classe vai (Intent(this, X.class)). */
    static JSONArray destinos(String texto, String eu, Set<String> activities) {
        JSONArray a = new JSONArray();
        if (texto == null) return a;
        Set<String> s = new LinkedHashSet<String>();
        Matcher m = CLASSE_REF.matcher(texto);
        while (m.find()) if (!m.group(1).equals(eu) && activities.contains(m.group(1))) s.add(m.group(1));
        for (String x : s) a.put(x);
        return a;
    }

    /** ActivityMainBinding -> activity_main */
    static String cobra(String camel) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char c = camel.charAt(i);
            if (Character.isUpperCase(c) && i > 0) b.append('_');
            b.append(Character.toLowerCase(c));
        }
        return b.toString();
    }

    // =================================================================== FlowLabs

    static final Pattern ID_XML = Pattern.compile("\\bid\\s*=\\s*\"([^\"]+)\"");
    static final Pattern TAG_XML = Pattern.compile("<([A-Z]\\w*)\\b");
    static final Pattern IR_XML = Pattern.compile("(?:aoTocar\\s*=\\s*\"ir:|\\btela\\s*=\\s*\")(\\w+)");
    static final Pattern NOME_TELA = Pattern.compile("<Tela\\b[^>]*\\bnome\\s*=\\s*\"([^\"]+)\"");
    static final Pattern IR_JS = Pattern.compile("Flow\\.tela\\(\\s*['\"](\\w+)");
    static final Pattern EVENTO_JS = Pattern.compile("Flow\\.ao\\(\\s*['\"](\\w+):(\\w+)");
    static final Pattern SCRIPT_CENA = Pattern.compile("\"arquivo\"\\s*:\\s*\"([^\"]+\\.js)\"");

    static JSONObject flow(Projeto p) throws Exception {
        JSONObject r = new JSONObject();
        r.put("tipo", p.ehJogo() ? "jogo" : "app");
        r.put("pacote", p.pacote);
        String js = Arq.lerTextoOu(new File(p.pasta, "js/app.js"), "");
        Map<String, Set<String>> eventos = new HashMap<String, Set<String>>();
        Matcher me = EVENTO_JS.matcher(js);
        while (me.find()) {
            Set<String> s = eventos.get(me.group(2));
            if (s == null) { s = new LinkedHashSet<String>(); eventos.put(me.group(2), s); }
            s.add(me.group(1));
        }
        Set<String> irJs = new LinkedHashSet<String>();
        Matcher mi = IR_JS.matcher(js);
        while (mi.find()) irJs.add(mi.group(1));

        JSONArray telas = new JSONArray();
        JSONArray lista = p.json.optJSONArray("telas");
        String inicial = p.json.optString("telaInicial", "");
        if (lista != null) for (int i = 0; i < lista.length(); i++) {
            String arq = lista.optString(i);
            File f = new File(p.pasta, arq);
            String x = Arq.lerTextoOu(f, null);
            JSONObject t = new JSONObject();
            String nome = x == null ? null : grupo(NOME_TELA, x);
            if (nome == null) nome = f.getName().replaceAll("\\.xml$", "");
            t.put("nome", nome);
            t.put("arquivo", arq);
            t.put("existe", x != null);
            t.put("inicial", nome.equals(inicial) || (inicial.length() == 0 && i == 0));
            if (x != null) {
                int comps = 0;
                Matcher mt = TAG_XML.matcher(x);
                while (mt.find()) { String tg = mt.group(1); if (!tg.equals("Tela") && !tg.equals("Item") && !tg.equals("Aba")) comps++; }
                t.put("componentes", comps);
                JSONArray ids = new JSONArray(), comCodigo = new JSONArray();
                Matcher mid = ID_XML.matcher(x);
                while (mid.find()) {
                    ids.put(mid.group(1));
                    if (eventos.containsKey(mid.group(1))) comCodigo.put(mid.group(1) + " (" + juntar(eventos.get(mid.group(1))) + ")");
                }
                t.put("ids", ids);
                t.put("eventos", comCodigo);
                Set<String> vai = new LinkedHashSet<String>();
                Matcher mv = IR_XML.matcher(x);
                while (mv.find()) if (!mv.group(1).equals(nome)) vai.add(mv.group(1));
                JSONArray va = new JSONArray();
                for (String v : vai) va.put(v);
                t.put("vaiPara", va);
            }
            telas.put(t);
        }
        r.put("telas", telas);
        JSONArray irs = new JSONArray();
        for (String s : irJs) irs.put(s);
        r.put("navegacaoNoCodigo", irs);

        // cenas
        JSONArray cenas = new JSONArray();
        File dc = new File(p.pasta, "cenas");
        File[] fs = dc.listFiles();
        String cenaInicial = p.json.optString("cena", "");
        if (fs != null) {
            Arrays.sort(fs, Arq.POR_NOME);
            for (File f : fs) {
                if (!f.getName().endsWith(".json")) continue;
                JSONObject c = new JSONObject();
                c.put("arquivo", rel(p, f));
                c.put("inicial", rel(p, f).equals(cenaInicial));
                try {
                    JSONObject cj = new JSONObject(Arq.lerTexto(f));
                    c.put("nome", cj.optString("nome", f.getName()));
                    c.put("dimensao", cj.optString("dimensao", "2d"));
                    JSONArray ob = cj.optJSONArray("objetos");
                    c.put("objetos", ob == null ? 0 : ob.length());
                    Set<String> sc = new LinkedHashSet<String>();
                    Matcher ms = SCRIPT_CENA.matcher(cj.toString().replace("\\/", "/"));
                    while (ms.find()) sc.add(ms.group(1));
                    JSONArray sa = new JSONArray();
                    for (String x : sc) sa.put(x);
                    c.put("scripts", sa);
                } catch (Throwable t) { c.put("erro", "JSON invalido"); }
                cenas.put(c);
            }
        }
        r.put("cenas", cenas);

        List<File> l = new ArrayList<File>();
        coletar(new File(p.pasta, "scripts"), l, 0, ".js");
        r.put("scripts", rels(p, l));
        l = new ArrayList<File>();
        coletar(new File(p.pasta, "js"), l, 0, ".js");
        coletar(new File(p.pasta, "css"), l, 0, ".css");
        for (File f : Arq.listar(p.pasta)) if (f.isFile() && (f.getName().endsWith(".html") || f.getName().endsWith(".json") || f.getName().endsWith(".md"))) l.add(f);
        List<File> semLib = new ArrayList<File>();
        for (File f : l) if (!rel(p, f).startsWith("js/lib/")) semLib.add(f);
        r.put("codigo", rels(p, semLib));
        JSONObject assets = new JSONObject();
        l = new ArrayList<File>();
        coletar(p.pasta, l, 0, ".png", ".jpg", ".jpeg", ".gif", ".webp");
        assets.put("imagens", l.size());
        l = new ArrayList<File>();
        coletar(p.pasta, l, 0, ".mp3", ".ogg", ".wav", ".m4a");
        assets.put("sons", l.size());
        l = new ArrayList<File>();
        coletar(p.pasta, l, 0, ".glb", ".gltf", ".obj", ".fbx");
        assets.put("modelos", rels(p, l));
        r.put("assets", assets);
        return r;
    }

    // =================================================================== pasta comum

    static JSONObject pasta(Projeto p) throws Exception {
        JSONObject r = new JSONObject();
        r.put("tipo", "pasta");
        String[][] grupos = {{"Paginas (HTML)", ".html", ".htm"}, {"Codigo", ".js", ".ts", ".java", ".kt", ".py", ".c", ".cpp", ".h"}, {"Estilos", ".css"},
                {"Dados e config", ".json", ".xml", ".yml", ".yaml", ".gradle", ".properties"}, {"Textos", ".md", ".txt"}};
        JSONArray g = new JSONArray();
        for (String[] gr : grupos) {
            List<File> l = new ArrayList<File>();
            coletar(p.pasta, l, 0, Arrays.copyOfRange(gr, 1, gr.length));
            if (l.isEmpty()) continue;
            JSONObject o = new JSONObject();
            o.put("nome", gr[0]);
            o.put("arquivos", rels(p, l));
            g.put(o);
        }
        r.put("grupos", g);
        return r;
    }

    // =================================================================== utilidades

    static void coletar(File d, List<File> l, int nivel, String... ext) {
        if (nivel > 12 || l.size() > 800 || d == null) return;
        File[] fs = d.listFiles();
        if (fs == null) return;
        Arrays.sort(fs, Arq.POR_NOME);
        for (File f : fs) {
            String n = f.getName();
            if (n.startsWith(".") || n.equals("build") || n.equals("node_modules")) continue;
            if (f.isDirectory()) coletar(f, l, nivel + 1, ext);
            else for (String e : ext) if (n.toLowerCase().endsWith(e)) { l.add(f); break; }
        }
    }

    static JSONArray rels(Projeto p, List<File> l) {
        JSONArray a = new JSONArray();
        for (File f : l) a.put(rel(p, f));
        return a;
    }

    static String grupo(Pattern p, String s) {
        Matcher m = p.matcher(s);
        return m.find() ? m.group(1) : null;
    }

    static int contar(String t, String s) {
        int n = 0, i = 0;
        while ((i = t.indexOf(s, i)) >= 0) { n++; i += s.length(); }
        return n;
    }

    static boolean contem(JSONArray a, String s) {
        for (int i = 0; i < a.length(); i++) if (s.equals(a.optString(i))) return true;
        return false;
    }

    static String juntar(Set<String> s) {
        StringBuilder b = new StringBuilder();
        for (String x : s) { if (b.length() > 0) b.append(", "); b.append(x); }
        return b.toString();
    }
}
