package com.flowlabs.studio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * Escritor de zip simples, feito a mao, que alinha os dados dos arquivos
 * guardados sem compressao (STORED) em 4 bytes (como o zipalign) e 4096
 * bytes para bibliotecas .so. Java puro.
 */
public class ZipEscritor {

    static class Entrada {
        String nome;
        byte[] nomeB;
        int metodo, crc, tamC, tam;
        long offset;
        int extraLen;
    }

    final OutputStream out;
    long pos = 0;
    final List<Entrada> entradas = new ArrayList<Entrada>();
    final Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
    // data/hora DOS fixa (2008-01-01) para builds reproduziveis
    static final int DOS_HORA = 0, DOS_DATA = ((2008 - 1980) << 9) | (1 << 5) | 1;

    public ZipEscritor(OutputStream out) { this.out = out; }

    public static boolean deveGuardar(String nome) {
        String n = nome.toLowerCase();
        return n.equals("resources.arsc") || n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg")
                || n.endsWith(".gif") || n.endsWith(".webp") || n.endsWith(".mp3") || n.endsWith(".ogg")
                || n.endsWith(".m4a") || n.endsWith(".mp4") || n.endsWith(".zip") || n.endsWith(".so");
    }

    public void adicionar(String nome, byte[] dados) throws IOException {
        adicionar(nome, dados, deveGuardar(nome));
    }

    public void adicionar(String nome, byte[] dados, boolean guardar) throws IOException {
        Entrada e = new Entrada();
        e.nome = nome;
        e.nomeB = nome.getBytes("UTF-8");
        CRC32 crc = new CRC32();
        crc.update(dados);
        e.crc = (int) crc.getValue();
        e.tam = dados.length;
        byte[] corpo = dados;
        e.metodo = 0;
        if (!guardar && dados.length > 0) {
            deflater.reset();
            deflater.setInput(dados);
            deflater.finish();
            ByteArrayOutputStream bo = new ByteArrayOutputStream(Math.max(64, dados.length / 2));
            byte[] buf = new byte[16384];
            while (!deflater.finished()) {
                int n = deflater.deflate(buf);
                bo.write(buf, 0, n);
            }
            byte[] c = bo.toByteArray();
            if (c.length < dados.length) { corpo = c; e.metodo = 8; }
        }
        e.tamC = corpo.length;
        e.offset = pos;
        e.extraLen = 0;
        if (e.metodo == 0) {
            int alinhar = nome.endsWith(".so") ? 4096 : 4;
            long inicioDados = pos + 30 + e.nomeB.length;
            int resto = (int) (inicioDados % alinhar);
            if (resto != 0) e.extraLen = alinhar - resto;
        }
        // cabecalho local
        w32(0x04034b50);
        w16(e.metodo == 8 ? 20 : 10);
        w16(0x0800); // nomes em UTF-8
        w16(e.metodo);
        w16(DOS_HORA); w16(DOS_DATA);
        w32(e.crc); w32(e.tamC); w32(e.tam);
        w16(e.nomeB.length); w16(e.extraLen);
        escrever(e.nomeB);
        if (e.extraLen > 0) escrever(new byte[e.extraLen]);
        escrever(corpo);
        entradas.add(e);
    }

    public void fechar() throws IOException {
        long inicioCD = pos;
        for (Entrada e : entradas) {
            w32(0x02014b50);
            w16(20); // versao que criou
            w16(e.metodo == 8 ? 20 : 10);
            w16(0x0800);
            w16(e.metodo);
            w16(DOS_HORA); w16(DOS_DATA);
            w32(e.crc); w32(e.tamC); w32(e.tam);
            w16(e.nomeB.length); w16(0); w16(0);
            w16(0); w16(0); w32(0);
            w32((int) e.offset);
            escrever(e.nomeB);
        }
        long tamCD = pos - inicioCD;
        w32(0x06054b50);
        w16(0); w16(0);
        w16(entradas.size()); w16(entradas.size());
        w32((int) tamCD); w32((int) inicioCD);
        w16(0);
        out.flush();
        out.close();
        deflater.end();
    }

    void escrever(byte[] b) throws IOException { out.write(b); pos += b.length; }

    void w16(int v) throws IOException { out.write(v & 0xFF); out.write((v >> 8) & 0xFF); pos += 2; }

    void w32(int v) throws IOException {
        out.write(v & 0xFF); out.write((v >> 8) & 0xFF); out.write((v >> 16) & 0xFF); out.write((v >> 24) & 0xFF);
        pos += 4;
    }
}
