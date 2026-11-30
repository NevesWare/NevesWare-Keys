package com.flowlabs.studio;

import android.content.Context;
import android.content.res.AssetManager;
import android.os.Environment;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Utilidades de arquivos e pastas do Studio. */
public class Arq {

    static File raizCache;

    /** /sdcard/FlowLabs (ou a pasta privada do app, se o armazenamento nao deixar). */
    public static File raiz(Context c) {
        if (raizCache != null) return raizCache;
        File r = new File(Environment.getExternalStorageDirectory(), "FlowLabs");
        r.mkdirs();
        if (!r.isDirectory() || !r.canWrite()) {
            File alt = c.getExternalFilesDir(null);
            if (alt == null) alt = c.getFilesDir();
            r = new File(alt, "FlowLabs");
            r.mkdirs();
        }
        raizCache = r;
        return r;
    }

    public static void esquecerRaiz() { raizCache = null; }

    public static File projetos(Context c) { return pasta(new File(raiz(c), "projetos")); }
    public static File zips(Context c) { return pasta(new File(raiz(c), "zips")); }
    public static File apks(Context c) { return pasta(new File(raiz(c), "apks")); }
    public static File assinatura(Context c) { return pasta(new File(raiz(c), ".assinatura")); }

    static File pasta(File f) { f.mkdirs(); return f; }

    // ---------- leitura / escrita ----------

    public static byte[] ler(InputStream in) throws IOException {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        return bo.toByteArray();
    }

    public static byte[] ler(File f) throws IOException {
        FileInputStream in = new FileInputStream(f);
        try { return ler(in); } finally { in.close(); }
    }

    public static String lerTexto(File f) throws IOException {
        return new String(ler(f), "UTF-8");
    }

    public static String lerTextoOu(File f, String padrao) {
        try { return lerTexto(f); } catch (Throwable t) { return padrao; }
    }

    public static void escrever(File f, byte[] dados) throws IOException {
        File pai = f.getParentFile();
        if (pai != null) pai.mkdirs();
        File tmp = new File(pai, "." + f.getName() + ".tmp");
        FileOutputStream o = new FileOutputStream(tmp);
        try { o.write(dados); o.getFD().sync(); } finally { o.close(); }
        if (!tmp.renameTo(f)) {
            f.delete();
            if (!tmp.renameTo(f)) {
                o = new FileOutputStream(f);
                try { o.write(dados); } finally { o.close(); }
                tmp.delete();
            }
        }
    }

    public static void escreverTexto(File f, String s) throws IOException {
        escrever(f, s.getBytes("UTF-8"));
    }

    public static void copiar(InputStream in, OutputStream out) throws IOException {
        byte[] b = new byte[16384];
        int n;
        while ((n = in.read(b)) > 0) out.write(b, 0, n);
    }

    public static void copiarArquivo(File de, File para) throws IOException {
        para.getParentFile().mkdirs();
        FileInputStream in = new FileInputStream(de);
        FileOutputStream out = new FileOutputStream(para);
        try { copiar(in, out); } finally { in.close(); out.close(); }
    }

    public static void copiarTudo(File de, File para) throws IOException {
        if (de.isDirectory()) {
            para.mkdirs();
            File[] fs = de.listFiles();
            if (fs != null) for (File f : fs) copiarTudo(f, new File(para, f.getName()));
        } else {
            copiarArquivo(de, para);
        }
    }

    public static boolean apagar(File f) {
        if (f == null || !f.exists()) return true;
        if (f.isDirectory()) {
            File[] fs = f.listFiles();
            if (fs != null) for (File x : fs) apagar(x);
        }
        return f.delete();
    }

    /** Copia uma pasta dos assets (recursiva) para o disco. */
    public static void copiarAsset(AssetManager am, String caminho, File destino) throws IOException {
        String[] filhos = am.list(caminho);
        if (filhos != null && filhos.length > 0) {
            destino.mkdirs();
            for (String n : filhos) copiarAsset(am, caminho + "/" + n, new File(destino, n));
        } else {
            InputStream in = am.open(caminho);
            try {
                destino.getParentFile().mkdirs();
                FileOutputStream out = new FileOutputStream(destino);
                try { copiar(in, out); } finally { out.close(); }
            } finally { in.close(); }
        }
    }

    public static String lerAsset(AssetManager am, String caminho) {
        try {
            InputStream in = am.open(caminho);
            try { return new String(ler(in), "UTF-8"); } finally { in.close(); }
        } catch (Throwable t) { return null; }
    }

    // ---------- zip ----------

    /** Compacta o conteudo da pasta (sem a pasta em si) no zip. */
    public static void zipar(File pasta, File zip) throws IOException {
        zip.getParentFile().mkdirs();
        ZipOutputStream z = new ZipOutputStream(new FileOutputStream(zip));
        try { ziparRec(z, pasta, ""); } finally { z.close(); }
    }

    static void ziparRec(ZipOutputStream z, File f, String nome) throws IOException {
        File[] fs = f.listFiles();
        if (fs == null) return;
        Arrays.sort(fs, POR_NOME);
        for (File x : fs) {
            if (ignorar(x.getName())) continue;
            String n = nome + x.getName();
            if (x.isDirectory()) {
                z.putNextEntry(new ZipEntry(n + "/"));
                z.closeEntry();
                ziparRec(z, x, n + "/");
            } else {
                ZipEntry e = new ZipEntry(n);
                e.setTime(x.lastModified());
                z.putNextEntry(e);
                FileInputStream in = new FileInputStream(x);
                try { copiar(in, z); } finally { in.close(); }
                z.closeEntry();
            }
        }
    }

    /** Arquivos internos que nunca vao para zip/apk. */
    public static boolean ignorar(String nome) {
        return nome.endsWith(".tmp") || nome.equals(".DS_Store") || nome.equals("Thumbs.db") || nome.equals(".flowlabs");
    }

    // ---------- listagem ----------

    public static final Comparator<File> POR_NOME = new Comparator<File>() {
        public int compare(File a, File b) {
            if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
            return a.getName().compareToIgnoreCase(b.getName());
        }
    };

    public static File[] listar(File pasta) {
        File[] fs = pasta.listFiles();
        if (fs == null) return new File[0];
        List<File> l = new ArrayList<File>();
        for (File f : fs) if (!ignorar(f.getName()) && !f.getName().startsWith(".")) l.add(f);
        File[] r = l.toArray(new File[0]);
        Arrays.sort(r, POR_NOME);
        return r;
    }

    /** "Assinatura" de uma pasta: muda quando qualquer arquivo dentro muda. */
    public static long assinaturaPasta(File f) {
        long[] acc = new long[]{17};
        assinaturaRec(f, acc, 0);
        return acc[0];
    }

    static void assinaturaRec(File f, long[] acc, int nivel) {
        if (nivel > 12) return;
        File[] fs = f.listFiles();
        if (fs == null) return;
        for (File x : fs) {
            String n = x.getName();
            if (n.endsWith(".tmp")) continue;
            acc[0] = acc[0] * 31 + n.hashCode();
            if (x.isDirectory()) assinaturaRec(x, acc, nivel + 1);
            else acc[0] = acc[0] * 31 + x.lastModified() * 7 + x.length();
        }
    }

    // ---------- nomes e tipos ----------

    public static String extensao(String nome) {
        int i = nome.lastIndexOf('.');
        return i < 0 ? "" : nome.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean ehImagem(String nome) {
        String e = extensao(nome);
        return e.equals("png") || e.equals("jpg") || e.equals("jpeg") || e.equals("gif") || e.equals("webp") || e.equals("bmp");
    }

    public static boolean ehSom(String nome) {
        String e = extensao(nome);
        return e.equals("mp3") || e.equals("ogg") || e.equals("wav") || e.equals("m4a");
    }

    public static boolean ehModelo(String nome) {
        String e = extensao(nome);
        return e.equals("glb") || e.equals("gltf") || e.equals("obj") || e.equals("fbx");
    }

    public static boolean ehTexto(String nome) {
        String e = extensao(nome);
        return e.equals("html") || e.equals("htm") || e.equals("css") || e.equals("js") || e.equals("json") || e.equals("md")
                || e.equals("txt") || e.equals("xml") || e.equals("svg") || e.equals("csv") || e.equals("glsl") || e.equals("")
                || e.equals("java") || e.equals("kt") || e.equals("kts") || e.equals("gradle") || e.equals("properties") || e.equals("pro")
                || e.equals("py") || e.equals("c") || e.equals("cpp") || e.equals("h") || e.equals("sh") || e.equals("yml") || e.equals("yaml") || e.equals("ts");
    }

    public static String icone(File f) {
        if (f.isDirectory()) return "pasta";
        String n = f.getName();
        if (ehImagem(n)) return "imagem";
        if (ehSom(n)) return "som";
        String e = extensao(n);
        if (e.equals("json")) return "json";
        if (e.equals("zip")) return "zip";
        if (e.equals("apk")) return "apk";
        if (ehModelo(n)) return "cubo";
        if (e.equals("js") || e.equals("html") || e.equals("css") || e.equals("java") || e.equals("kt") || e.equals("gradle") || e.equals("xml")) return "codigo";
        return "arquivo";
    }

    public static String tamanho(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(Locale.ROOT, "%.1f KB", b / 1024f);
        return String.format(Locale.ROOT, "%.1f MB", b / 1048576f);
    }

    /** Nome de pasta seguro (sem barras e caracteres estranhos). */
    public static String nomeSeguro(String s) {
        String r = s.trim().replaceAll("[\\\\/:*?\"<>|\\n\\r\\t]", "_");
        if (r.startsWith(".")) r = "_" + r.substring(1);
        if (r.length() == 0) r = "projeto";
        if (r.length() > 60) r = r.substring(0, 60);
        return r;
    }

    public static File livre(File pasta, String nome) {
        File f = new File(pasta, nome);
        if (!f.exists()) return f;
        String base = nome, ext = "";
        int i = nome.lastIndexOf('.');
        if (i > 0 && !new File(pasta, nome).isDirectory()) { base = nome.substring(0, i); ext = nome.substring(i); }
        for (int k = 2; k < 1000; k++) {
            f = new File(pasta, base + " (" + k + ")" + ext);
            if (!f.exists()) return f;
        }
        return new File(pasta, base + System.currentTimeMillis() + ext);
    }

    /** Garante que 'f' esta dentro de 'pasta' (protege contra ../). */
    public static boolean dentro(File pasta, File f) {
        try {
            String a = pasta.getCanonicalPath(), b = f.getCanonicalPath();
            return b.equals(a) || b.startsWith(a + File.separator);
        } catch (IOException e) {
            return false;
        }
    }

    public static String relativo(File pasta, File f) {
        String a = pasta.getAbsolutePath(), b = f.getAbsolutePath();
        if (b.equals(a)) return "";
        if (b.startsWith(a + "/")) return b.substring(a.length() + 1);
        return f.getName();
    }
}
