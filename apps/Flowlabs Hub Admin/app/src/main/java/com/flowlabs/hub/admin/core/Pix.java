package com.flowlabs.hub.admin.core;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Gera o "Pix Copia e Cola" (BR Code estático com valor) no padrão do Banco Central (EMV/MPM).
 * O cliente cola no app do banco e o valor e a chave já vêm preenchidos.
 */
public final class Pix {
    private Pix() {}

    /** Ajusta a chave ao formato aceito: telefone com +55, e-mail minúsculo, CPF/CNPJ só números. */
    public static String normalizeKey(String key, String type) {
        String k = key == null ? "" : key.trim();
        if ("telefone".equals(type)) {
            String d = k.replaceAll("[^0-9]", "");
            if (!d.startsWith("55")) d = "55" + d;
            return "+" + d;
        }
        if ("email".equals(type)) return k.toLowerCase(Locale.ROOT);
        if ("cpf".equals(type) || "cnpj".equals(type)) return k.replaceAll("[^0-9]", "");
        return k;
    }

    public static String payload(String key, String keyType, String name, String city, long cents, String txid, String description) {
        String k = normalizeKey(key, keyType);
        String gui = tlv("00", "br.gov.bcb.pix") + tlv("01", k);
        String desc = clean(description, 40);
        if (!desc.isEmpty() && gui.length() + desc.length() + 4 <= 99) gui += tlv("02", desc);
        StringBuilder sb = new StringBuilder();
        sb.append(tlv("00", "01"));
        sb.append(tlv("26", gui));
        sb.append(tlv("52", "0000"));
        sb.append(tlv("53", "986"));
        if (cents > 0) sb.append(tlv("54", String.format(Locale.ROOT, "%d.%02d", cents / 100, cents % 100)));
        sb.append(tlv("58", "BR"));
        sb.append(tlv("59", clean(name, 25).isEmpty() ? "FLOWLABS" : clean(name, 25)));
        sb.append(tlv("60", clean(city, 15).isEmpty() ? "SAO PAULO" : clean(city, 15)));
        String tx = txid == null ? "" : txid.replaceAll("[^A-Za-z0-9]", "");
        if (tx.isEmpty()) tx = "***";
        if (tx.length() > 25) tx = tx.substring(0, 25);
        sb.append(tlv("62", tlv("05", tx)));
        sb.append("6304");
        return sb.toString() + crc16(sb.toString());
    }

    static String tlv(String id, String value) {
        return id + String.format(Locale.ROOT, "%02d", value.length()) + value;
    }

    /** Remove acentos e caracteres especiais (o padrão só aceita ASCII simples). */
    static String clean(String s, int max) {
        if (s == null) return "";
        String n = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("[^\\p{ASCII}]", "");
        n = n.replaceAll("[^A-Za-z0-9 .,-]", "").trim().toUpperCase(Locale.ROOT);
        return n.length() > max ? n.substring(0, max).trim() : n;
    }

    /** CRC16-CCITT (polinômio 0x1021, início 0xFFFF), em hexadecimal maiúsculo. */
    public static String crc16(String s) {
        int crc = 0xFFFF;
        byte[] bytes;
        try { bytes = s.getBytes("UTF-8"); } catch (Exception e) { bytes = s.getBytes(); }
        for (byte b : bytes) {
            crc ^= (b & 0xFF) << 8;
            for (int i = 0; i < 8; i++) crc = (crc & 0x8000) != 0 ? ((crc << 1) ^ 0x1021) & 0xFFFF : (crc << 1) & 0xFFFF;
        }
        return String.format(Locale.ROOT, "%04X", crc);
    }
}
