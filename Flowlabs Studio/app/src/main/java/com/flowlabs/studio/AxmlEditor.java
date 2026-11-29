package com.flowlabs.studio;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Editor do AndroidManifest.xml BINARIO (formato AXML) que esta dentro do APK.
 * Java puro (sem classes do Android) para poder ser testado no PC.
 *
 * O que faz:
 * - troca package, versionCode, versionName;
 * - troca android:label de application/activity por um texto fixo;
 * - remove elementos (ex.: uses-permission de arquivos e o provider).
 *
 * Novas strings sao acrescentadas no FIM do string pool, assim os indices
 * antigos (e o mapa de resource ids) continuam validos.
 */
public class AxmlEditor {

    static final int RES_XML = 0x0003, RES_STRING_POOL = 0x0001, RES_RESOURCE_MAP = 0x0180;
    static final int START_NS = 0x0100, END_NS = 0x0101, START_EL = 0x0102, END_EL = 0x0103, CDATA = 0x0104;

    static final int ATTR_LABEL = 0x01010001;
    static final int ATTR_NAME = 0x01010003;
    static final int ATTR_VERSION_CODE = 0x0101021b;
    static final int ATTR_VERSION_NAME = 0x0101021c;
    static final int ATTR_SCREEN_ORIENTATION = 0x0101001e;

    static final int TYPE_REFERENCE = 0x01, TYPE_STRING = 0x03, TYPE_INT_DEC = 0x10;

    List<String> strings = new ArrayList<String>();
    int poolFlags;
    byte[] estilos; // dados de estilos (se houver), copiados como estao
    int[] offsetsEstilos = new int[0];
    int[] mapaRes = new int[0];
    List<byte[]> nos = new ArrayList<byte[]>();

    public AxmlEditor(byte[] axml) throws Exception {
        if (u16(axml, 0) != RES_XML) throw new Exception("AndroidManifest.xml nao e AXML binario");
        int total = u32(axml, 4);
        int pos = u16(axml, 2);
        while (pos < total && pos < axml.length) {
            int tipo = u16(axml, pos);
            int tam = u32(axml, pos + 4);
            if (tam <= 0) throw new Exception("AXML corrompido");
            if (tipo == RES_STRING_POOL) lerPool(axml, pos);
            else if (tipo == RES_RESOURCE_MAP) {
                int hs = u16(axml, pos + 2);
                int n = (tam - hs) / 4;
                mapaRes = new int[n];
                for (int i = 0; i < n; i++) mapaRes[i] = u32(axml, pos + hs + i * 4);
            } else {
                byte[] b = new byte[tam];
                System.arraycopy(axml, pos, b, 0, tam);
                nos.add(b);
            }
            pos += tam;
        }
    }

    // ---------- string pool ----------

    void lerPool(byte[] d, int pos) {
        int hs = u16(d, pos + 2);
        int count = u32(d, pos + 8);
        int styleCount = u32(d, pos + 12);
        poolFlags = u32(d, pos + 16);
        int strStart = u32(d, pos + 20);
        int stlStart = u32(d, pos + 24);
        int tam = u32(d, pos + 4);
        boolean utf8 = (poolFlags & 0x100) != 0;
        for (int i = 0; i < count; i++) {
            int off = pos + strStart + u32(d, pos + hs + i * 4);
            strings.add(utf8 ? lerUtf8(d, off) : lerUtf16(d, off));
        }
        if (styleCount > 0) {
            offsetsEstilos = new int[styleCount];
            for (int i = 0; i < styleCount; i++) offsetsEstilos[i] = u32(d, pos + hs + count * 4 + i * 4);
            int ini = pos + stlStart;
            int fim = pos + tam;
            estilos = new byte[fim - ini];
            System.arraycopy(d, ini, estilos, 0, estilos.length);
        }
    }

    static String lerUtf16(byte[] d, int off) {
        int n = u16(d, off);
        off += 2;
        if ((n & 0x8000) != 0) { n = ((n & 0x7FFF) << 16) | u16(d, off); off += 2; }
        char[] cs = new char[n];
        for (int i = 0; i < n; i++) cs[i] = (char) u16(d, off + i * 2);
        return new String(cs);
    }

    static String lerUtf8(byte[] d, int off) {
        int n16 = d[off] & 0xFF;
        off++;
        if ((n16 & 0x80) != 0) off++;
        int n8 = d[off] & 0xFF;
        off++;
        if ((n8 & 0x80) != 0) { n8 = ((n8 & 0x7F) << 8) | (d[off] & 0xFF); off++; }
        try { return new String(d, off, n8, "UTF-8"); } catch (Exception e) { return ""; }
    }

    int string(String s) {
        for (int i = mapaRes.length; i < strings.size(); i++) if (strings.get(i).equals(s)) return i;
        strings.add(s);
        return strings.size() - 1;
    }

    byte[] escreverPool() {
        ByteArrayOutputStream dados = new ByteArrayOutputStream();
        int[] offs = new int[strings.size()];
        for (int i = 0; i < strings.size(); i++) {
            offs[i] = dados.size();
            String s = strings.get(i);
            int n = s.length();
            if (n > 0x7FFF) { w16(dados, 0x8000 | (n >> 16)); w16(dados, n & 0xFFFF); }
            else w16(dados, n);
            for (int k = 0; k < n; k++) w16(dados, s.charAt(k));
            w16(dados, 0);
        }
        while (dados.size() % 4 != 0) dados.write(0);
        int hs = 28;
        int count = strings.size();
        int sc = offsetsEstilos.length;
        int strStart = hs + count * 4 + sc * 4;
        int stlStart = sc > 0 ? strStart + dados.size() : 0;
        int total = strStart + dados.size() + (sc > 0 ? estilos.length : 0);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        w16(o, RES_STRING_POOL); w16(o, hs); w32(o, total);
        w32(o, count); w32(o, sc);
        w32(o, poolFlags & ~0x100 & ~0x1); // UTF-16, sem "sorted"
        w32(o, strStart); w32(o, stlStart);
        for (int x : offs) w32(o, x);
        for (int x : offsetsEstilos) w32(o, x);
        byte[] b = dados.toByteArray();
        o.write(b, 0, b.length);
        if (sc > 0) o.write(estilos, 0, estilos.length);
        return o.toByteArray();
    }

    // ---------- elementos e atributos ----------

    String nomeElemento(byte[] no) { return strings.get(u32(no, 16 + 4)); }

    int qtdAtributos(byte[] no) { return u16(no, 16 + 12); }

    int posAtributo(byte[] no, int i) {
        int ini = u16(no, 16 + 8), tam = u16(no, 16 + 10);
        return 16 + ini + i * tam;
    }

    /** Procura atributo pelo resource id (android:xxx) ou, se resId==0, pelo nome sem namespace. */
    int acharAtributo(byte[] no, int resId, String nome) {
        int n = qtdAtributos(no);
        for (int i = 0; i < n; i++) {
            int p = posAtributo(no, i);
            int nomeIdx = u32(no, p + 4);
            if (resId != 0) {
                if (nomeIdx >= 0 && nomeIdx < mapaRes.length && mapaRes[nomeIdx] == resId) return p;
            } else if (u32(no, p) == -1 && nomeIdx >= 0 && nomeIdx < strings.size() && strings.get(nomeIdx).equals(nome)) {
                return p;
            }
        }
        return -1;
    }

    void definirTexto(byte[] no, int p, String valor) {
        int idx = string(valor);
        p32(no, p + 8, idx);
        p16(no, p + 12, 8);
        no[p + 14] = 0;
        no[p + 15] = (byte) TYPE_STRING;
        p32(no, p + 16, idx);
    }

    void definirInt(byte[] no, int p, int valor) {
        p32(no, p + 8, -1);
        p16(no, p + 12, 8);
        no[p + 14] = 0;
        no[p + 15] = (byte) TYPE_INT_DEC;
        p32(no, p + 16, valor);
    }

    String valorTexto(byte[] no, int p) {
        int raw = u32(no, p + 8);
        if (raw >= 0 && raw < strings.size()) return strings.get(raw);
        int tipo = no[p + 15] & 0xFF;
        if (tipo == TYPE_STRING) {
            int d = u32(no, p + 16);
            if (d >= 0 && d < strings.size()) return strings.get(d);
        }
        return null;
    }

    // ---------- operacoes de alto nivel ----------

    public String pacote() {
        for (byte[] no : nos) {
            if (u16(no, 0) == START_EL && nomeElemento(no).equals("manifest")) {
                int p = acharAtributo(no, 0, "package");
                return p < 0 ? null : valorTexto(no, p);
            }
        }
        return null;
    }

    public void trocarPacote(String pacote) throws Exception {
        for (byte[] no : nos) {
            if (u16(no, 0) == START_EL && nomeElemento(no).equals("manifest")) {
                int p = acharAtributo(no, 0, "package");
                if (p < 0) throw new Exception("manifest sem atributo package");
                definirTexto(no, p, pacote);
                return;
            }
        }
        throw new Exception("elemento <manifest> nao encontrado");
    }

    public void trocarVersao(int codigo, String nome) throws Exception {
        for (byte[] no : nos) {
            if (u16(no, 0) == START_EL && nomeElemento(no).equals("manifest")) {
                int p = acharAtributo(no, ATTR_VERSION_CODE, null);
                if (p >= 0) definirInt(no, p, codigo);
                else throw new Exception("manifest sem android:versionCode");
                p = acharAtributo(no, ATTR_VERSION_NAME, null);
                if (p >= 0) definirTexto(no, p, nome);
                return;
            }
        }
    }

    /** Troca android:label de application e activities (que ja tenham label). */
    public int trocarRotulo(String rotulo) {
        int n = 0;
        for (byte[] no : nos) {
            if (u16(no, 0) != START_EL) continue;
            String el = nomeElemento(no);
            if (el.equals("application") || el.equals("activity") || el.equals("activity-alias")) {
                int p = acharAtributo(no, ATTR_LABEL, null);
                if (p >= 0) { definirTexto(no, p, rotulo); n++; }
            }
        }
        return n;
    }

    /** Remove elementos (e tudo dentro deles). Se 'nomes' nao for null, so remove se android:name estiver nele. */
    public int remover(String elemento, Set<String> nomes) {
        List<byte[]> novo = new ArrayList<byte[]>();
        int removidos = 0;
        int profundidade = 0;
        for (byte[] no : nos) {
            int tipo = u16(no, 0);
            if (profundidade > 0) {
                if (tipo == START_EL) profundidade++;
                else if (tipo == END_EL) profundidade--;
                continue;
            }
            if (tipo == START_EL && nomeElemento(no).equals(elemento)) {
                boolean tirar = true;
                if (nomes != null) {
                    int p = acharAtributo(no, ATTR_NAME, null);
                    String v = p < 0 ? null : valorTexto(no, p);
                    tirar = v != null && nomes.contains(v);
                }
                if (tirar) { profundidade = 1; removidos++; continue; }
            }
            novo.add(no);
        }
        nos = novo;
        return removidos;
    }

    /** Lista os valores android:name de um tipo de elemento (para conferencia). */
    public List<String> nomes(String elemento) {
        List<String> l = new ArrayList<String>();
        for (byte[] no : nos) {
            if (u16(no, 0) == START_EL && nomeElemento(no).equals(elemento)) {
                int p = acharAtributo(no, ATTR_NAME, null);
                if (p >= 0) l.add(valorTexto(no, p));
            }
        }
        return l;
    }

    public byte[] gerar() {
        ByteArrayOutputStream corpo = new ByteArrayOutputStream();
        byte[] pool = escreverPool();
        corpo.write(pool, 0, pool.length);
        if (mapaRes.length > 0) {
            ByteArrayOutputStream m = new ByteArrayOutputStream();
            w16(m, RES_RESOURCE_MAP); w16(m, 8); w32(m, 8 + mapaRes.length * 4);
            for (int x : mapaRes) w32(m, x);
            byte[] mb = m.toByteArray();
            corpo.write(mb, 0, mb.length);
        }
        for (byte[] no : nos) corpo.write(no, 0, no.length);
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        w16(o, RES_XML); w16(o, 8); w32(o, 8 + corpo.size());
        byte[] cb = corpo.toByteArray();
        o.write(cb, 0, cb.length);
        return o.toByteArray();
    }

    // ---------- bytes little-endian ----------

    static int u16(byte[] d, int p) { return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8); }

    static int u32(byte[] d, int p) {
        return (d[p] & 0xFF) | ((d[p + 1] & 0xFF) << 8) | ((d[p + 2] & 0xFF) << 16) | ((d[p + 3] & 0xFF) << 24);
    }

    static void p16(byte[] d, int p, int v) { d[p] = (byte) v; d[p + 1] = (byte) (v >> 8); }

    static void p32(byte[] d, int p, int v) {
        d[p] = (byte) v; d[p + 1] = (byte) (v >> 8); d[p + 2] = (byte) (v >> 16); d[p + 3] = (byte) (v >> 24);
    }

    static void w16(ByteArrayOutputStream o, int v) { o.write(v & 0xFF); o.write((v >> 8) & 0xFF); }

    static void w32(ByteArrayOutputStream o, int v) {
        o.write(v & 0xFF); o.write((v >> 8) & 0xFF); o.write((v >> 16) & 0xFF); o.write((v >> 24) & 0xFF);
    }
}
