package com.flowlabs.me;

import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conhecimento que funciona sem a IA online:
 * contas, datas, sorteios, Wikipédia e previsão do tempo (serviços gratuitos, sem chave).
 */
public final class Knowledge {
    private Knowledge() {}

    private static final Locale BR = new Locale("pt", "BR");

    // ---------------- calculadora ----------------

    /** "quanto é 25 vezes 4 mais 3" -> "103". null se não for uma conta. */
    public static String calc(String t) {
        Matcher m = Pattern.compile("^(?:quanto (?:e|da|vale|fica)|calcula|calcule|qual (?:e )?o resultado de|resolve)\\s+(.+)$").matcher(t);
        String expr;
        if (m.find()) expr = m.group(1);
        else if (t.matches("^[0-9 ().,+\\-*/x^%]+$") && t.matches(".*\\d.*[+\\-*/x^].*\\d.*")) expr = t;
        else return null;
        expr = " " + expr + " ";
        Matcher pc = Pattern.compile("(\\d+(?:[.,]\\d+)?) ?(?:%|por cento) de (\\d+(?:[.,]\\d+)?)").matcher(expr);
        if (pc.find()) {
            double a = num(pc.group(1)), b = num(pc.group(2));
            return fmt(a / 100.0 * b);
        }
        Matcher rq = Pattern.compile("raiz(?: quadrada)? de (\\d+(?:[.,]\\d+)?)").matcher(expr);
        if (rq.find()) expr = expr.replace(rq.group(0), fmt(Math.sqrt(num(rq.group(1)))).replace(',', '.'));
        expr = expr.replaceAll(" (mais) ", "+").replaceAll(" (menos) ", "-")
                .replaceAll(" (vezes|x|multiplicado por) ", "*")
                .replaceAll(" (dividido por|divide por|sobre|dividido) ", "/")
                .replaceAll(" (elevado a|elevado ao|na potencia) ", "^")
                .replaceAll("(\\d),(\\d)", "$1.$2")
                .replace(" ", "");
        if (!expr.matches("[0-9.+\\-*/^()]+") || !expr.matches(".*\\d.*")) return null;
        try {
            Parser p = new Parser(expr);
            double v = p.expr();
            if (p.pos != expr.length() || Double.isNaN(v) || Double.isInfinite(v)) return null;
            return fmt(v);
        } catch (Exception e) {
            return null;
        }
    }

    private static double num(String s) { return Double.parseDouble(s.replace(',', '.')); }

    public static String fmt(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9 && Math.abs(v) < 1e15) return String.valueOf((long) Math.rint(v));
        String s = String.format(Locale.ROOT, "%.6f", v).replaceAll("0+$", "").replaceAll("\\.$", "");
        return s.replace('.', ',');
    }

    private static class Parser {
        final String s;
        int pos = 0;
        Parser(String s) { this.s = s; }
        char peek() { return pos < s.length() ? s.charAt(pos) : '\0'; }
        double expr() {
            double v = term();
            while (peek() == '+' || peek() == '-') {
                char op = s.charAt(pos++);
                double r = term();
                v = op == '+' ? v + r : v - r;
            }
            return v;
        }
        double term() {
            double v = factor();
            while (peek() == '*' || peek() == '/') {
                char op = s.charAt(pos++);
                double r = factor();
                v = op == '*' ? v * r : v / r;
            }
            return v;
        }
        double factor() {
            double b = unary();
            if (peek() == '^') { pos++; return Math.pow(b, factor()); }
            return b;
        }
        double unary() {
            if (peek() == '-') { pos++; return -unary(); }
            if (peek() == '+') { pos++; return unary(); }
            if (peek() == '(') {
                pos++;
                double v = expr();
                if (peek() == ')') pos++;
                return v;
            }
            int st = pos;
            while (Character.isDigit(peek()) || peek() == '.') pos++;
            if (st == pos) throw new IllegalArgumentException("número esperado");
            return Double.parseDouble(s.substring(st, pos));
        }
    }

    // ---------------- datas ----------------

    private static final String[] MONTHS = {"janeiro", "fevereiro", "marco", "abril", "maio", "junho", "julho", "agosto",
            "setembro", "outubro", "novembro", "dezembro"};

    public static String dates(String t) {
        Calendar c = Calendar.getInstance();
        SimpleDateFormat full = new SimpleDateFormat("EEEE, d 'de' MMMM", BR);
        if (Text.has(t, "\\bque dia (e|vai ser|sera) amanha\\b")) { c.add(Calendar.DAY_OF_MONTH, 1); return "Amanhã é " + full.format(c.getTime()) + "."; }
        if (Text.has(t, "\\bque dia foi ontem\\b")) { c.add(Calendar.DAY_OF_MONTH, -1); return "Ontem foi " + full.format(c.getTime()) + "."; }
        if (Text.has(t, "\\b(que ano e|em que ano estamos)\\b")) return "Estamos em " + c.get(Calendar.YEAR) + ".";
        if (Text.has(t, "\\b(que mes e|em que mes estamos)\\b")) return "Estamos em " + new SimpleDateFormat("MMMM", BR).format(c.getTime()) + ".";
        Matcher m = Pattern.compile("\\bquantos dias (?:faltam|falta) (?:pro|para o|para a|pra|ate o|ate a|ate)\\s+(.+)$").matcher(t);
        if (m.find()) {
            String what = m.group(1).trim();
            Calendar target = Calendar.getInstance();
            int month = -1, day = -1;
            if (what.contains("natal")) { month = 11; day = 25; }
            else if (what.contains("ano novo") || what.contains("reveillon")) { month = 0; day = 1; }
            else if (what.contains("dia das criancas")) { month = 9; day = 12; }
            else if (what.contains("halloween")) { month = 9; day = 31; }
            else {
                Matcher d = Pattern.compile("(\\d{1,2}) de (\\w+)").matcher(what);
                if (d.find()) {
                    day = Integer.parseInt(d.group(1));
                    for (int i = 0; i < 12; i++) if (MONTHS[i].equals(d.group(2))) month = i;
                }
            }
            if (month < 0 || day < 1) return null;
            target.set(Calendar.MONTH, month);
            target.set(Calendar.DAY_OF_MONTH, day);
            target.set(Calendar.HOUR_OF_DAY, 0);
            Calendar today = Calendar.getInstance();
            today.set(Calendar.HOUR_OF_DAY, 0);
            if (target.before(today)) target.add(Calendar.YEAR, 1);
            long days = Math.round((target.getTimeInMillis() - today.getTimeInMillis()) / 86400000.0);
            return days == 0 ? "É hoje!" : "Faltam " + days + (days == 1 ? " dia." : " dias.");
        }
        return null;
    }

    // ---------------- sorteios ----------------

    public static String random(String t) {
        if (Text.has(t, "\\bcara ou coroa\\b")) return Text.RND.nextBoolean() ? "Deu cara!" : "Deu coroa!";
        if (Text.has(t, "\\b(joga|jogar|rola|rolar) (um )?dado\\b")) return "Deu " + (1 + Text.RND.nextInt(6)) + "!";
        Matcher m = Pattern.compile("\\bnumero (?:aleatorio )?(?:de|entre) (\\d+) (?:e|a|ate) (\\d+)").matcher(t);
        if (m.find()) {
            int a = Integer.parseInt(m.group(1)), b = Integer.parseInt(m.group(2));
            if (b < a) { int x = a; a = b; b = x; }
            return "Saiu o " + (a + Text.RND.nextInt(b - a + 1)) + ".";
        }
        m = Pattern.compile("\\b(?:escolhe|escolha|decide|sorteia) entre (.+)$").matcher(t);
        if (m.find()) {
            String[] opts = m.group(1).split(" ou | e |, ");
            if (opts.length >= 2) return "Eu escolho " + opts[Text.RND.nextInt(opts.length)].trim() + ". Confia.";
        }
        return null;
    }

    // ---------------- internet (sem chave) ----------------

    private static String get(String url) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(10000);
        con.setReadTimeout(15000);
        con.setRequestProperty("User-Agent", "FlowLabsMe/2.0 (Android)");
        InputStream in = con.getResponseCode() >= 400 ? con.getErrorStream() : con.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while (in != null && (n = in.read(buf)) > 0) out.write(buf, 0, n);
        if (in != null) in.close();
        con.disconnect();
        return out.toString("UTF-8");
    }

    /** Resumo da Wikipédia em português (1 a 2 frases). Bloqueante. */
    public static String wiki(String query) {
        try {
            JSONObject s = new JSONObject(get("https://pt.wikipedia.org/w/api.php?action=query&list=search&format=json&srlimit=1&srsearch="
                    + Uri.encode(query)));
            JSONArray hits = s.getJSONObject("query").getJSONArray("search");
            if (hits.length() == 0) return null;
            String title = hits.getJSONObject(0).getString("title");
            JSONObject sum = new JSONObject(get("https://pt.wikipedia.org/api/rest_v1/page/summary/" + Uri.encode(title.replace(' ', '_'))));
            String ex = sum.optString("extract");
            if (ex.length() == 0) return null;
            String[] sentences = ex.split("(?<=[.!?])\\s+");
            StringBuilder sb = new StringBuilder(sentences[0]);
            if (sentences.length > 1 && sb.length() < 160) sb.append(' ').append(sentences[1]);
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    /** Clima agora numa cidade (Open-Meteo). Bloqueante. */
    public static String weather(String city) {
        try {
            JSONObject g = new JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=pt&name=" + Uri.encode(city)));
            JSONArray res = g.optJSONArray("results");
            if (res == null || res.length() == 0) return "Não achei a cidade " + city + ".";
            JSONObject place = res.getJSONObject(0);
            double lat = place.getDouble("latitude"), lon = place.getDouble("longitude");
            JSONObject w = new JSONObject(get(String.format(Locale.ROOT,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,apparent_temperature,weather_code"
                            + "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=1", lat, lon)));
            JSONObject cur = w.getJSONObject("current");
            JSONObject daily = w.getJSONObject("daily");
            int temp = (int) Math.round(cur.getDouble("temperature_2m"));
            int feels = (int) Math.round(cur.getDouble("apparent_temperature"));
            int max = (int) Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0));
            int min = (int) Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0));
            int rain = daily.getJSONArray("precipitation_probability_max").optInt(0, 0);
            String sky = sky(cur.optInt("weather_code"));
            return "Em " + place.optString("name", city) + " agora faz " + temp + " graus, " + sky
                    + (feels != temp ? ", sensação de " + feels : "") + ". Hoje vai de " + min + " a " + max + " graus, com "
                    + rain + "% de chance de chuva.";
        } catch (Exception e) {
            return null;
        }
    }

    private static String sky(int code) {
        if (code == 0) return "céu limpo";
        if (code <= 2) return "poucas nuvens";
        if (code == 3) return "nublado";
        if (code == 45 || code == 48) return "com neblina";
        if (code >= 51 && code <= 57) return "com garoa";
        if (code >= 61 && code <= 67) return "chovendo";
        if (code >= 71 && code <= 77) return "nevando";
        if (code >= 80 && code <= 82) return "com pancadas de chuva";
        if (code >= 95) return "com tempestade";
        return "tempo instável";
    }
}
