package com.flowlabs.me;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Random;

/** Utilitários de texto em português. */
public final class Text {
    private Text() {}

    public static final Random RND = new Random();

    /** "Abre o WhatsApp, por favor!" -> "abre o whatsapp por favor" */
    public static String norm(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        t = t.replaceAll("\\p{Mn}+", "");
        t = t.replaceAll("[^a-z0-9: ]", " ");
        return t.replaceAll("\\s+", " ").trim();
    }

    /** Como norm(), mas mantém símbolos de conta (+ - * / ^ % , . parênteses). */
    public static String normMath(String s) {
        if (s == null) return "";
        String t = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        t = t.replaceAll("\\p{Mn}+", "").replace("×", "*").replace("÷", "/");
        t = t.replaceAll("[^a-z0-9 +\\-*/^%.,()]", " ");
        t = t.replaceAll("(\\d)\\s*([+\\-*/^])\\s*(\\d)", "$1 $2 $3");
        return t.replaceAll("\\s+", " ").replaceAll("[.,]$", "").trim();
    }

    /** Similaridade 0..1 (Levenshtein). */
    public static float similarity(String a, String b) {
        if (a == null || b == null || a.length() == 0 || b.length() == 0) return 0f;
        int[] dp = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) dp[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            int prev = dp[0];
            dp[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int tmp = dp[j];
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                dp[j] = Math.min(Math.min(dp[j] + 1, dp[j - 1] + 1), prev + cost);
                prev = tmp;
            }
        }
        return 1f - (float) dp[b.length()] / Math.max(a.length(), b.length());
    }

    public static String pick(String... options) {
        return options[RND.nextInt(options.length)];
    }

    public static boolean chance(float p) {
        return RND.nextFloat() < p;
    }

    public static boolean has(String text, String regex) {
        return java.util.regex.Pattern.compile(regex).matcher(text).find();
    }

    public static String cap(String s) {
        if (s == null || s.length() == 0) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Troca "eu/meu/minha" por "você/seu/sua" para guardar fatos. */
    public static String toSecondPerson(String s) {
        String t = " " + s + " ";
        t = t.replaceAll("(?i) eu sou ", " você é ");
        t = t.replaceAll("(?i) eu ", " você ");
        t = t.replaceAll("(?i) meu ", " seu ");
        t = t.replaceAll("(?i) minha ", " sua ");
        t = t.replaceAll("(?i) meus ", " seus ");
        t = t.replaceAll("(?i) minhas ", " suas ");
        t = t.replaceAll("(?i) comigo ", " com você ");
        t = t.replaceAll("(?i) me ", " te ");
        return t.trim();
    }
}
