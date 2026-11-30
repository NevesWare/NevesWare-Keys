package com.flowlabs.studio;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * O "compilador" do Studio: usa o proprio APK do Studio como casca e gera um APK novo.
 *
 * 1. copia todas as entradas do APK do Studio (menos META-INF e assets/template, assets/editor);
 * 2. edita o AndroidManifest.xml binario (pacote, nome, versao, remove permissoes/provider);
 * 3. troca o ic_launcher.png pelo icon.png do projeto;
 * 4. coloca o projeto em assets/app/;
 * 5. assina no esquema v1 (SHA-256 + RSA).
 *
 * Java puro: roda no celular e tambem no PC (para testes).
 */
public class Reempacotador {

    public interface Log { void log(String s); }

    public static final Set<String> PERMISSOES_REMOVIDAS = new HashSet<String>(Arrays.asList(
            "android.permission.READ_EXTERNAL_STORAGE",
            "android.permission.WRITE_EXTERNAL_STORAGE",
            "android.permission.MANAGE_EXTERNAL_STORAGE",
            "android.permission.REQUEST_INSTALL_PACKAGES"));

    /** Telas que so existem no Studio (abrir pasta, receber zip): saem do app gerado. */
    public static final Set<String> ACTIVITIES_REMOVIDAS = new HashSet<String>(Arrays.asList(
            "com.flowlabs.studio.ImportarActivity",
            "com.flowlabs.studio.PastaActivity",
            "com.flowlabs.studio.LoginActivity",
            "com.flowlabs.studio.AjustesActivity",
            "com.flowlabs.studio.ComunidadeActivity",
            "com.flowlabs.studio.NovoProjetoActivity",
            "com.flowlabs.studio.EstruturaActivity"));

    public static void gerar(File apkCasca, File pastaProjeto, Projeto p, File saida, File pastaChave, Log log) throws Exception {
        if (!Projeto.pacoteValido(p.pacote)) throw new Exception("Pacote invalido: " + p.pacote + " (ex.: com.minhaempresa.meuapp)");
        byte[] icone = null;
        File fi = new File(pastaProjeto, "icon.png");
        if (fi.isFile()) icone = Arq.ler(fi);
        if (!new File(pastaProjeto, p.inicio).isFile()) throw new Exception("Arquivo inicial nao existe: " + p.inicio);

        log.log("Carregando chave de assinatura...");
        Assinador assinador = Assinador.carregarOuCriar(pastaChave, "FlowLabs Studio");

        File tmp = new File(saida.getParentFile(), "." + saida.getName() + ".tmp");
        saida.getParentFile().mkdirs();
        ZipEscritor z = new ZipEscritor(new BufferedOutputStream(new FileOutputStream(tmp), 65536));
        ZipFile casca = new ZipFile(apkCasca);
        int copiados = 0, icones = 0;
        try {
            log.log("Lendo a casca (" + Arq.tamanho(apkCasca.length()) + ")...");
            Enumeration<? extends ZipEntry> en = casca.entries();
            // manifesto primeiro
            ZipEntry man = casca.getEntry("AndroidManifest.xml");
            if (man == null) throw new Exception("APK casca sem AndroidManifest.xml");
            byte[] manifesto = editarManifesto(lerEntrada(casca, man), p, log);
            colocar(z, assinador, "AndroidManifest.xml", manifesto);
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (e.isDirectory() || n.equals("AndroidManifest.xml")) continue;
                if (n.startsWith("META-INF/") || n.startsWith("assets/template/") || n.startsWith("assets/editor/")
                        || n.startsWith("assets/app/")) continue;
                byte[] dados = lerEntrada(casca, e);
                if (icone != null && ehIconeLauncher(n)) { dados = icone; icones++; }
                colocar(z, assinador, n, dados);
                copiados++;
            }
        } finally {
            casca.close();
        }
        log.log("Casca: " + copiados + " arquivos" + (icones > 0 ? ", icone trocado (" + icones + ")" : ""));

        log.log("Empacotando o projeto em assets/app/ ...");
        int[] cont = new int[]{0};
        empacotar(z, assinador, pastaProjeto, "assets/app/", cont);
        log.log("Projeto: " + cont[0] + " arquivos");

        log.log("Assinando (v1, SHA-256 + RSA 2048)...");
        assinador.finalizar(z);
        z.fechar();
        if (saida.exists()) saida.delete();
        if (!tmp.renameTo(saida)) throw new Exception("Nao consegui gravar " + saida);
        log.log("APK pronto: " + saida.getName() + " (" + Arq.tamanho(saida.length()) + ")");
    }

    static boolean ehIconeLauncher(String n) {
        return (n.startsWith("res/drawable") || n.startsWith("res/mipmap"))
                && (n.endsWith("/ic_launcher.png") || n.endsWith("/ic_launcher_round.png"));
    }

    static byte[] editarManifesto(byte[] axml, Projeto p, Log log) throws Exception {
        AxmlEditor a = new AxmlEditor(axml);
        String antigo = a.pacote();
        a.trocarPacote(p.pacote);
        a.trocarVersao(p.versaoCodigo, p.versao);
        int rot = a.trocarRotulo(p.nome);
        int perm = a.remover("uses-permission", PERMISSOES_REMOVIDAS);
        int prov = a.remover("provider", null);
        int acts = a.remover("activity", ACTIVITIES_REMOVIDAS);
        log.log("Manifesto: " + antigo + " -> " + p.pacote + ", versao " + p.versao + " (" + p.versaoCodigo + ")"
                + ", rotulos " + rot + ", permissoes removidas " + perm + ", providers removidos " + prov + ", telas do Studio removidas " + acts);
        return a.gerar();
    }

    static void colocar(ZipEscritor z, Assinador a, String nome, byte[] dados) throws Exception {
        a.registrar(nome, dados);
        z.adicionar(nome, dados);
    }

    static void empacotar(ZipEscritor z, Assinador a, File pasta, String prefixo, int[] cont) throws Exception {
        File[] fs = pasta.listFiles();
        if (fs == null) return;
        Arrays.sort(fs, Arq.POR_NOME);
        for (File f : fs) {
            String n = f.getName();
            if (Arq.ignorar(n) || n.startsWith(".")) continue;
            if (f.isDirectory()) empacotar(z, a, f, prefixo + n + "/", cont);
            else {
                colocar(z, a, prefixo + n, Arq.ler(f));
                cont[0]++;
            }
        }
    }

    static byte[] lerEntrada(ZipFile z, ZipEntry e) throws Exception {
        InputStream in = z.getInputStream(e);
        try { return Arq.ler(in); } finally { in.close(); }
    }
}
