package com.flowlabs.studio;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.math.BigInteger;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TimeZone;

/**
 * Assinatura de APK no esquema v1 (JAR): SHA-256 + RSA 2048.
 * O certificado X.509 e o PKCS#7 sao montados a mao em DER (Java puro).
 *
 * A chave fica em /sdcard/FlowLabs/.assinatura (chave.pk8 + certificado.der) e
 * precisa ser SEMPRE a mesma para conseguir atualizar os apps ja instalados.
 */
public class Assinador {

    public PrivateKey chave;
    public byte[] certificado; // DER
    byte[] emissorDer;         // Name (DER)
    BigInteger serial;

    final Map<String, String> digests = new LinkedHashMap<String, String>();

    // ---------- chave ----------

    public static Assinador carregarOuCriar(File pasta, String nomeCN) throws Exception {
        pasta.mkdirs();
        File fk = new File(pasta, "chave.pk8"), fc = new File(pasta, "certificado.der");
        Assinador a = new Assinador();
        if (fk.isFile() && fc.isFile()) {
            a.chave = KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Arq.ler(fk)));
            a.certificado = Arq.ler(fc);
            a.lerDadosDoCertificado();
            return a;
        }
        KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
        g.initialize(2048, new SecureRandom());
        KeyPair kp = g.generateKeyPair();
        a.chave = kp.getPrivate();
        a.serial = new BigInteger(63, new SecureRandom()).add(BigInteger.ONE);
        a.emissorDer = nome(nomeCN);
        a.certificado = a.criarCertificado(kp.getPublic());
        Arq.escrever(fk, a.chave.getEncoded());
        Arq.escrever(fc, a.certificado);
        Arq.escreverTexto(new File(pasta, "LEIA-ME.txt"),
                "Esta e a chave que assina os APKs gerados pelo FlowLabs Studio.\n"
                        + "FACA BACKUP desta pasta. Sem ela voce nao consegue ATUALIZAR os apps ja instalados\n"
                        + "(o Android exige a mesma assinatura). Nao compartilhe chave.pk8.\n");
        return a;
    }

    /** Le emissor e numero de serie de um certificado DER ja existente. */
    void lerDadosDoCertificado() throws Exception {
        Der cert = Der.ler(certificado, 0);
        Der tbs = Der.ler(certificado, cert.ini);
        int p = tbs.ini;
        Der x = Der.ler(certificado, p);
        if (x.tag == 0xA0) { p = x.fim; x = Der.ler(certificado, p); } // versao
        serial = new BigInteger(copia(certificado, x.ini, x.fim));
        p = x.fim;
        x = Der.ler(certificado, p); // algoritmo
        p = x.fim;
        x = Der.ler(certificado, p); // emissor
        emissorDer = copia(certificado, x.inicioTag, x.fim);
    }

    byte[] criarCertificado(PublicKey pub) throws Exception {
        Calendar ini = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        ini.add(Calendar.DAY_OF_YEAR, -1);
        Calendar fim = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        fim.add(Calendar.YEAR, 50);
        byte[] tbs = seq(
                tlv(0xA0, inteiro(BigInteger.valueOf(2))), // v3
                inteiro(serial),
                algSha256Rsa(),
                emissorDer,
                seq(tempoUtc(ini), tempoGeneralizado(fim)),
                emissorDer,
                pub.getEncoded()); // SubjectPublicKeyInfo ja vem em DER
        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(chave);
        s.update(tbs);
        byte[] sig = s.sign();
        return seq(tbs, algSha256Rsa(), bitString(sig));
    }

    // ---------- assinatura do APK ----------

    /** Registra o digest SHA-256 de uma entrada do APK. */
    public void registrar(String nome, byte[] dados) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        digests.put(nome, Base64.codificar(md.digest(dados)));
    }

    /** Gera os 3 arquivos META-INF e escreve no zip. */
    public void finalizar(ZipEscritor z) throws Exception {
        ByteArrayOutputStream mf = new ByteArrayOutputStream();
        String principal = "Manifest-Version: 1.0\r\nCreated-By: 1.0 (FlowLabs Studio)\r\n\r\n";
        escreverAscii(mf, principal);
        ByteArrayOutputStream sfCorpo = new ByteArrayOutputStream();
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        for (Map.Entry<String, String> e : digests.entrySet()) {
            String sec = linha("Name: " + e.getKey()) + linha("SHA-256-Digest: " + e.getValue()) + "\r\n";
            byte[] sb = sec.getBytes("UTF-8");
            mf.write(sb, 0, sb.length);
            md.reset();
            String secSf = linha("Name: " + e.getKey()) + linha("SHA-256-Digest: " + Base64.codificar(md.digest(sb))) + "\r\n";
            byte[] b2 = secSf.getBytes("UTF-8");
            sfCorpo.write(b2, 0, b2.length);
        }
        byte[] manifesto = mf.toByteArray();
        md.reset();
        String digestMf = Base64.codificar(md.digest(manifesto));
        md.reset();
        String digestPrincipal = Base64.codificar(md.digest(principal.getBytes("UTF-8")));
        ByteArrayOutputStream sf = new ByteArrayOutputStream();
        escreverAscii(sf, "Signature-Version: 1.0\r\nCreated-By: 1.0 (FlowLabs Studio)\r\n"
                + "SHA-256-Digest-Manifest: " + digestMf + "\r\n"
                + "SHA-256-Digest-Manifest-Main-Attributes: " + digestPrincipal + "\r\n\r\n");
        byte[] sc = sfCorpo.toByteArray();
        sf.write(sc, 0, sc.length);
        byte[] sfBytes = sf.toByteArray();

        Signature s = Signature.getInstance("SHA256withRSA");
        s.initSign(chave);
        s.update(sfBytes);
        byte[] rsa = pkcs7(s.sign());

        z.adicionar("META-INF/MANIFEST.MF", manifesto, false);
        z.adicionar("META-INF/CERT.SF", sfBytes, false);
        z.adicionar("META-INF/CERT.RSA", rsa, false);
    }

    /** Quebra linhas do manifesto em 72 bytes (continuacao comeca com espaco). */
    static String linha(String s) throws Exception {
        byte[] b = s.getBytes("UTF-8");
        if (b.length <= 70) return s + "\r\n";
        StringBuilder sb = new StringBuilder();
        int i = 0;
        boolean primeira = true;
        while (i < b.length) {
            int max = primeira ? 70 : 69;
            int fim = Math.min(b.length, i + max);
            // nao cortar no meio de um caractere UTF-8
            while (fim < b.length && fim > i && (b[fim] & 0xC0) == 0x80) fim--;
            if (!primeira) sb.append(' ');
            sb.append(new String(b, i, fim - i, "UTF-8")).append("\r\n");
            i = fim;
            primeira = false;
        }
        return sb.toString();
    }

    byte[] pkcs7(byte[] assinatura) {
        byte[] algSha256 = seq(oid("2.16.840.1.101.3.4.2.1"), nulo());
        byte[] algRsa = seq(oid("1.2.840.113549.1.1.1"), nulo());
        byte[] signerInfo = seq(
                inteiro(BigInteger.ONE),
                seq(emissorDer, inteiro(serial)),
                algSha256,
                algRsa,
                tlv(0x04, assinatura));
        byte[] signedData = seq(
                inteiro(BigInteger.ONE),
                tlv(0x31, algSha256),
                seq(oid("1.2.840.113549.1.7.1")),
                tlv(0xA0, certificado),
                tlv(0x31, signerInfo));
        return seq(oid("1.2.840.113549.1.7.2"), tlv(0xA0, signedData));
    }

    // ---------- DER ----------

    static byte[] nome(String cn) {
        try {
            return seq(
                    tlv(0x31, seq(oid("2.5.4.3"), tlv(0x0C, cn.getBytes("UTF-8")))),
                    tlv(0x31, seq(oid("2.5.4.10"), tlv(0x0C, "FlowLabs".getBytes("UTF-8")))));
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    static byte[] algSha256Rsa() { return seq(oid("1.2.840.113549.1.1.11"), nulo()); }

    static byte[] tempoUtc(Calendar c) {
        return tlv(0x17, String.format(java.util.Locale.ROOT, "%02d%02d%02d%02d%02d%02dZ",
                c.get(Calendar.YEAR) % 100, c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND)).getBytes());
    }

    static byte[] tempoGeneralizado(Calendar c) {
        return tlv(0x18, String.format(java.util.Locale.ROOT, "%04d%02d%02d%02d%02d%02dZ",
                c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), c.get(Calendar.SECOND)).getBytes());
    }

    static byte[] inteiro(BigInteger v) { return tlv(0x02, v.toByteArray()); }

    static byte[] nulo() { return new byte[]{0x05, 0x00}; }

    static byte[] bitString(byte[] b) {
        byte[] r = new byte[b.length + 1];
        System.arraycopy(b, 0, r, 1, b.length);
        return tlv(0x03, r);
    }

    static byte[] oid(String s) {
        String[] p = s.split("\\.");
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(Integer.parseInt(p[0]) * 40 + Integer.parseInt(p[1]));
        for (int i = 2; i < p.length; i++) {
            long v = Long.parseLong(p[i]);
            byte[] tmp = new byte[10];
            int n = 0;
            do { tmp[n++] = (byte) (v & 0x7F); v >>= 7; } while (v > 0);
            for (int k = n - 1; k >= 0; k--) o.write(tmp[k] | (k > 0 ? 0x80 : 0));
        }
        return tlv(0x06, o.toByteArray());
    }

    static byte[] seq(byte[]... partes) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        for (byte[] p : partes) o.write(p, 0, p.length);
        return tlv(0x30, o.toByteArray());
    }

    static byte[] tlv(int tag, byte[] v) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        o.write(tag);
        int n = v.length;
        if (n < 128) o.write(n);
        else if (n < 256) { o.write(0x81); o.write(n); }
        else if (n < 65536) { o.write(0x82); o.write(n >> 8); o.write(n & 0xFF); }
        else { o.write(0x83); o.write(n >> 16); o.write((n >> 8) & 0xFF); o.write(n & 0xFF); }
        o.write(v, 0, v.length);
        return o.toByteArray();
    }

    static byte[] copia(byte[] b, int i, int f) {
        byte[] r = new byte[f - i];
        System.arraycopy(b, i, r, 0, r.length);
        return r;
    }

    static void escreverAscii(ByteArrayOutputStream o, String s) throws Exception {
        byte[] b = s.getBytes("UTF-8");
        o.write(b, 0, b.length);
    }

    /** Leitor DER minimo (tag, inicio do valor, fim). */
    static class Der {
        int tag, inicioTag, ini, fim;

        static Der ler(byte[] b, int p) {
            Der d = new Der();
            d.inicioTag = p;
            d.tag = b[p] & 0xFF;
            int n = b[p + 1] & 0xFF;
            int q = p + 2;
            if ((n & 0x80) != 0) {
                int k = n & 0x7F;
                n = 0;
                for (int i = 0; i < k; i++) n = (n << 8) | (b[q++] & 0xFF);
            }
            d.ini = q;
            d.fim = q + n;
            return d;
        }
    }

    /** Base64 proprio (android.util.Base64 nao existe no PC; java.util.Base64 so no API 26+). */
    public static class Base64 {
        static final char[] T = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/".toCharArray();

        public static String codificar(byte[] d) {
            StringBuilder sb = new StringBuilder((d.length + 2) / 3 * 4);
            for (int i = 0; i < d.length; i += 3) {
                int b0 = d[i] & 0xFF;
                int b1 = i + 1 < d.length ? d[i + 1] & 0xFF : 0;
                int b2 = i + 2 < d.length ? d[i + 2] & 0xFF : 0;
                sb.append(T[b0 >> 2]);
                sb.append(T[((b0 & 3) << 4) | (b1 >> 4)]);
                sb.append(i + 1 < d.length ? T[((b1 & 15) << 2) | (b2 >> 6)] : '=');
                sb.append(i + 2 < d.length ? T[b2 & 63] : '=');
            }
            return sb.toString();
        }
    }
}
