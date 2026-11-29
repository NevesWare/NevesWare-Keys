package com.flowlabs.studio;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Importa um zip de projeto. Regras:
 * - so aceita zip com flow.json na raiz ou dentro de uma unica pasta;
 * - SUBSTITUI a pasta inteira do projeto (nada antigo sobra).
 */
public class Importador {

    /** Extrai o zip para uma pasta temporaria e devolve a pasta que contem o flow.json. */
    public static File extrair(Context c, InputStream in) throws Exception { return extrair(c, in, true); }

    /** exigirFlow=false: aceita projeto Android (build.gradle / AndroidManifest.xml) na raiz ou numa unica pasta. */
    public static File extrair(Context c, InputStream in, boolean exigirFlow) throws Exception {
        File tmp = new File(Arq.projetos(c), ".importando_" + System.currentTimeMillis());
        Arq.apagar(tmp);
        tmp.mkdirs();
        ZipInputStream z = new ZipInputStream(in);
        int arquivos = 0;
        try {
            ZipEntry e;
            byte[] buf = new byte[16384];
            while ((e = z.getNextEntry()) != null) {
                String nome = e.getName().replace('\\', '/');
                if (nome.startsWith("__MACOSX/") || nome.endsWith(".DS_Store")) continue;
                File f = new File(tmp, nome);
                if (!Arq.dentro(tmp, f)) throw new Exception("Zip invalido (caminho fora da pasta): " + nome);
                if (e.isDirectory()) { f.mkdirs(); continue; }
                f.getParentFile().mkdirs();
                FileOutputStream o = new FileOutputStream(f);
                try {
                    int n;
                    while ((n = z.read(buf)) > 0) o.write(buf, 0, n);
                } finally { o.close(); }
                if (e.getTime() > 0) f.setLastModified(e.getTime());
                arquivos++;
            }
        } finally {
            z.close();
        }
        if (arquivos == 0) { Arq.apagar(tmp); throw new Exception("O zip esta vazio."); }
        File raiz = acharRaiz(tmp);
        if (raiz == null && !exigirFlow) raiz = acharRaizAndroid(tmp);
        if (raiz == null && !exigirFlow) raiz = acharRaizQualquer(tmp);
        if (raiz == null) {
            Arq.apagar(tmp);
            throw new Exception(exigirFlow ? "Este zip nao tem flow.json na raiz (nem dentro de uma unica pasta). Nada foi alterado."
                    : "Este zip nao parece um projeto (sem flow.json, build.gradle ou AndroidManifest.xml). Nada foi alterado.");
        }
        return raiz;
    }

    static File acharRaiz(File tmp) {
        if (new File(tmp, "flow.json").isFile()) return tmp;
        File[] fs = tmp.listFiles();
        File unica = null;
        int pastas = 0;
        if (fs != null) for (File f : fs) {
            if (f.getName().startsWith(".") || f.getName().equals("__MACOSX")) continue;
            if (f.isDirectory()) { pastas++; unica = f; }
            else return null; // arquivos soltos na raiz sem flow.json
        }
        if (pastas == 1 && new File(unica, "flow.json").isFile()) return unica;
        return null;
    }

    /** Qualquer zip: se tiver uma unica pasta dentro, usa ela; senao a raiz do zip. */
    static File acharRaizQualquer(File tmp) {
        File[] fs = tmp.listFiles();
        File unica = null;
        int n = 0;
        if (fs != null) for (File f : fs) {
            if (f.getName().equals("__MACOSX")) continue;
            n++;
            if (f.isDirectory()) unica = f;
        }
        return n == 1 && unica != null ? unica : tmp;
    }

    /** Tipo do conteudo extraido: "flow", "android" ou "pasta". */
    public static String tipo(File extraido) {
        if (new File(extraido, "flow.json").isFile()) return "flow";
        if (Projeto.acharManifesto(extraido) != null || pareceAndroid(extraido)) return "android";
        return "pasta";
    }

    static boolean pareceAndroid(File d) {
        return new File(d, "build.gradle").isFile() || new File(d, "settings.gradle").isFile() || new File(d, "AndroidManifest.xml").isFile() || new File(d, "app/src/main/AndroidManifest.xml").isFile();
    }

    static File acharRaizAndroid(File tmp) {
        if (pareceAndroid(tmp)) return tmp;
        File[] fs = tmp.listFiles();
        File unica = null;
        int n = 0;
        if (fs != null) for (File f : fs) {
            if (f.getName().startsWith(".") || f.getName().equals("__MACOSX")) continue;
            n++;
            if (f.isDirectory()) unica = f;
        }
        if (n == 1 && unica != null && pareceAndroid(unica)) return unica;
        return null;
    }

    /** Copia de seguranca (zip) da pasta antes de substituir: /FlowLabs/zips/backup/. */
    public static File backup(Context c, File pasta) {
        try {
            File d = new File(Arq.zips(c), "backup");
            File z = new File(d, Arq.nomeSeguro(pasta.getName()) + "_" + new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.ROOT).format(new java.util.Date()) + ".zip");
            Arq.zipar(pasta, z);
            // guarda so os 10 backups mais novos
            File[] fs = d.listFiles();
            if (fs != null && fs.length > 10) {
                java.util.Arrays.sort(fs, new java.util.Comparator<File>() {
                    public int compare(File a, File b) { return a.lastModified() < b.lastModified() ? -1 : (a.lastModified() > b.lastModified() ? 1 : 0); }
                });
                for (int i = 0; i < fs.length - 10; i++) fs[i].delete();
            }
            return z;
        } catch (Throwable t) { return null; }
    }

    /** Substitui a pasta 'destino' pelo conteudo extraido. */
    public static Projeto substituir(Context c, File extraido, File destino) throws Exception {
        if (destino.exists()) backup(c, destino);
        File base = extraido;
        while (!base.getParentFile().equals(Arq.projetos(c))) base = base.getParentFile();
        File velho = null;
        if (destino.exists()) {
            velho = new File(Arq.projetos(c), ".antigo_" + System.currentTimeMillis());
            if (!destino.renameTo(velho)) { velho = null; Arq.apagar(destino); }
        }
        if (!extraido.renameTo(destino)) {
            Arq.copiarTudo(extraido, destino);
        }
        destino.setLastModified(System.currentTimeMillis());
        Arq.apagar(base);
        if (velho != null) Arq.apagar(velho);
        Projeto p = Projeto.abrirQualquer(destino);
        if (p == null) throw new Exception("pasta ilegivel");
        return p;
    }

    /** Importa como projeto novo (ou substitui o de mesmo nome de pasta). */
    public static File destinoPara(Context c, File extraido, String nomeZip) {
        Projeto p = Projeto.abrir(extraido);
        String nome = p != null ? p.nome : nomeZip;
        if (nome == null || nome.length() == 0) nome = "Projeto importado";
        return new File(Arq.projetos(c), Arq.nomeSeguro(nome));
    }

    public static String nomeDoUri(Context c, Uri u) {
        String n = null;
        try {
            Cursor cur = c.getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cur != null) {
                if (cur.moveToFirst()) n = cur.getString(0);
                cur.close();
            }
        } catch (Throwable t) { }
        if (n == null) n = u.getLastPathSegment();
        if (n == null) n = "projeto.zip";
        int i = n.lastIndexOf('/');
        if (i >= 0) n = n.substring(i + 1);
        if (n.toLowerCase().endsWith(".zip")) n = n.substring(0, n.length() - 4);
        return n;
    }

    /** Limpa sobras de importacoes interrompidas. */
    public static void limpar(Context c) {
        File[] fs = Arq.projetos(c).listFiles();
        if (fs == null) return;
        for (File f : fs) if (f.getName().startsWith(".importando_") || f.getName().startsWith(".antigo_")) Arq.apagar(f);
    }
}
