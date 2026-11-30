package com.flowlabs.me;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A memória do robô. Tudo que ele aprende fica aqui (arquivo brain.json no celular):
 *  - fatos sobre você ("você gosta de pizza")
 *  - respostas ensinadas ("quando eu falar X, responde Y")
 *  - atalhos ensinados ("quando eu falar X, abre Y")
 *  - quanto tempo você passa em cada app
 *  - conversa recente
 *  - "pontuação" do aprendizado por reforço (piadas, pegadinhas, deboche, mau humor)
 */
public class Brain {

    public static final String[] RL_KEYS = {"piadas", "pegadinhas", "deboche", "brabeza", "conversa"};

    private static Brain instance;
    private final File file;
    private final Handler io;
    private JSONObject root;

    private Brain(Context c) {
        file = new File(c.getApplicationContext().getFilesDir(), "brain.json");
        HandlerThread t = new HandlerThread("brain-io");
        t.start();
        io = new Handler(t.getLooper());
        load();
    }

    public static synchronized Brain get(Context c) {
        if (instance == null) instance = new Brain(c);
        return instance;
    }

    // ---------------- persistência ----------------

    private synchronized void load() {
        root = new JSONObject();
        if (file.exists()) {
            try {
                FileInputStream in = new FileInputStream(file);
                byte[] buf = new byte[(int) file.length()];
                int off = 0;
                while (off < buf.length) {
                    int r = in.read(buf, off, buf.length - off);
                    if (r < 0) break;
                    off += r;
                }
                in.close();
                root = new JSONObject(new String(buf, 0, off, "UTF-8"));
            } catch (Exception e) {
                root = new JSONObject();
            }
        }
        ensure("facts", new JSONArray());
        ensure("teach", new JSONArray());
        ensure("macros", new JSONArray());
        ensure("usage", new JSONObject());
        ensure("log", new JSONArray());
        ensure("rl", new JSONObject());
        ensure("words", new JSONObject());
        ensure("stats", new JSONObject());
        JSONObject st = root.optJSONObject("stats");
        try {
            if (!st.has("born")) st.put("born", System.currentTimeMillis());
        } catch (JSONException ignored) {}
    }

    private void ensure(String k, Object def) {
        if (!root.has(k)) {
            try { root.put(k, def); } catch (JSONException ignored) {}
        }
    }

    private final Runnable saveTask = new Runnable() {
        @Override
        public void run() {
            String data;
            synchronized (Brain.this) { data = root.toString(); }
            try {
                File tmp = new File(file.getPath() + ".tmp");
                FileOutputStream out = new FileOutputStream(tmp);
                out.write(data.getBytes("UTF-8"));
                out.close();
                tmp.renameTo(file);
            } catch (Exception ignored) {}
        }
    };

    private void save() {
        io.removeCallbacks(saveTask);
        io.postDelayed(saveTask, 800);
    }

    public synchronized String exportJson() {
        try { return root.toString(2); } catch (JSONException e) { return root.toString(); }
    }

    public synchronized void wipe() {
        file.delete();
        load();
        save();
    }

    // ---------------- fatos ----------------

    public synchronized void addFact(String text) {
        String t = text.trim();
        if (t.length() < 3) return;
        JSONArray a = root.optJSONArray("facts");
        String n = Text.norm(t);
        for (int i = 0; i < a.length(); i++) {
            JSONObject f = a.optJSONObject(i);
            if (f != null && Text.similarity(Text.norm(f.optString("t")), n) > 0.85f) {
                try { f.put("t", t); f.put("at", System.currentTimeMillis()); } catch (JSONException ignored) {}
                save();
                return;
            }
        }
        try {
            JSONObject f = new JSONObject();
            f.put("t", t);
            f.put("at", System.currentTimeMillis());
            a.put(f);
            while (a.length() > 400) a.remove(0);
        } catch (JSONException ignored) {}
        save();
    }

    public synchronized List<String> facts() {
        List<String> out = new ArrayList<String>();
        JSONArray a = root.optJSONArray("facts");
        for (int i = 0; i < a.length(); i++) out.add(a.optJSONObject(i).optString("t"));
        return out;
    }

    public synchronized void removeFact(int index) {
        JSONArray a = root.optJSONArray("facts");
        if (index >= 0 && index < a.length()) { a.remove(index); save(); }
    }

    /** Esquece fatos/ensinamentos que contenham o texto. @return quantos esqueceu */
    public synchronized int forget(String query) {
        String q = Text.norm(query);
        if (q.length() < 2) return 0;
        int n = 0;
        String[] lists = {"facts", "teach", "macros"};
        for (String l : lists) {
            JSONArray a = root.optJSONArray(l);
            for (int i = a.length() - 1; i >= 0; i--) {
                JSONObject o = a.optJSONObject(i);
                String all = Text.norm(o.optString("t") + " " + o.optString("q") + " " + o.optString("a") + " " + o.optString("cmd"));
                if (all.contains(q)) { a.remove(i); n++; }
            }
        }
        if (n > 0) save();
        return n;
    }

    // ---------------- respostas ensinadas ----------------

    public synchronized void teach(String trigger, String answer) {
        putPair("teach", trigger, "a", answer);
    }

    public synchronized void addMacro(String trigger, String command) {
        putPair("macros", trigger, "cmd", command);
    }

    private void putPair(String list, String trigger, String field, String value) {
        JSONArray a = root.optJSONArray(list);
        String q = Text.norm(trigger);
        try {
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (q.equals(o.optString("q"))) {
                    o.put(field, value.trim());
                    o.put("at", System.currentTimeMillis());
                    save();
                    return;
                }
            }
            JSONObject o = new JSONObject();
            o.put("q", q);
            o.put("raw", trigger.trim());
            o.put(field, value.trim());
            o.put("at", System.currentTimeMillis());
            o.put("w", 0);
            a.put(o);
        } catch (JSONException ignored) {}
        save();
    }

    /** Procura uma resposta ensinada parecida com a frase. */
    public synchronized String findTaught(String normalized) {
        JSONObject o = findPair("teach", normalized);
        return o == null ? null : o.optString("a");
    }

    public synchronized String findMacro(String normalized) {
        JSONObject o = findPair("macros", normalized);
        return o == null ? null : o.optString("cmd");
    }

    private JSONObject findPair(String list, String t) {
        JSONArray a = root.optJSONArray(list);
        JSONObject best = null;
        float bestScore = 0f;
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            String q = o.optString("q");
            float s = q.equals(t) ? 1f : Text.similarity(q, t);
            if (s < 0.82f && t.length() > q.length() + 3 && q.length() >= 4 && (" " + t + " ").contains(" " + q + " ")) s = 0.83f;
            if (s > bestScore) { bestScore = s; best = o; }
        }
        return bestScore >= 0.82f ? best : null;
    }

    public synchronized List<String[]> pairs(String list) {
        List<String[]> out = new ArrayList<String[]>();
        JSONArray a = root.optJSONArray(list);
        String field = "teach".equals(list) ? "a" : "cmd";
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            out.add(new String[]{o.optString("raw"), o.optString(field)});
        }
        return out;
    }

    public synchronized void removePair(String list, int index) {
        JSONArray a = root.optJSONArray(list);
        if (index >= 0 && index < a.length()) { a.remove(index); save(); }
    }

    // ---------------- uso de apps ----------------

    public synchronized void trackApp(String pkg, String label, long ms) {
        if (pkg == null || ms <= 0) return;
        JSONObject u = root.optJSONObject("usage");
        try {
            JSONObject a = u.optJSONObject(pkg);
            if (a == null) { a = new JSONObject(); u.put(pkg, a); }
            a.put("label", label == null ? pkg : label);
            a.put("ms", a.optLong("ms") + ms);
            a.put("last", System.currentTimeMillis());
        } catch (JSONException ignored) {}
        save();
    }

    public synchronized void countOpen(String pkg) {
        JSONObject u = root.optJSONObject("usage");
        JSONObject a = u.optJSONObject(pkg);
        if (a != null) {
            try { a.put("opens", a.optInt("opens") + 1); } catch (JSONException ignored) {}
        }
    }

    /** Apps mais usados: {label, minutos} */
    public synchronized List<String[]> topApps(int n) {
        List<String[]> out = new ArrayList<String[]>();
        final JSONObject u = root.optJSONObject("usage");
        List<String> keys = new ArrayList<String>();
        Iterator<String> it = u.keys();
        while (it.hasNext()) keys.add(it.next());
        Collections.sort(keys, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                long x = u.optJSONObject(a).optLong("ms"), y = u.optJSONObject(b).optLong("ms");
                return x > y ? -1 : (x < y ? 1 : 0);
            }
        });
        for (int i = 0; i < Math.min(n, keys.size()); i++) {
            JSONObject a = u.optJSONObject(keys.get(i));
            out.add(new String[]{a.optString("label"), String.valueOf(a.optLong("ms") / 60000)});
        }
        return out;
    }

    // ---------------- conversa ----------------

    private static final Set<String> STOP = new HashSet<String>();
    static {
        String[] w = ("para pra porque quando entao voce voces ainda agora depois antes sobre aquele aquela isso esse essa " +
                "isto este esta estou estava tenho tinha fazer falar abre abrir coloca muito mais menos onde como qual quais " +
                "quero queria sabe saber tambem nada tudo algum alguma coisa coisas assim aqui dele dela deles meu minha seu sua").split(" ");
        Collections.addAll(STOP, w);
    }

    public synchronized void log(String who, String text) {
        if (text == null || text.trim().length() == 0) return;
        JSONArray a = root.optJSONArray("log");
        try {
            JSONObject o = new JSONObject();
            o.put("who", who);
            o.put("t", text.trim());
            o.put("at", System.currentTimeMillis());
            a.put(o);
            while (a.length() > 300) a.remove(0);
            if ("eu".equals(who) || "ambiente".equals(who)) {
                JSONObject words = root.optJSONObject("words");
                for (String w : Text.norm(text).split(" ")) {
                    if (w.length() >= 5 && !STOP.contains(w)) words.put(w, words.optInt(w) + 1);
                }
                JSONObject st = root.optJSONObject("stats");
                st.put("heard", st.optInt("heard") + 1);
            }
        } catch (JSONException ignored) {}
        save();
    }

    /** Últimas falas no formato "Você: ..." / "Robô: ...". */
    public synchronized String recent(int n, String robotName) {
        JSONArray a = root.optJSONArray("log");
        StringBuilder sb = new StringBuilder();
        for (int i = Math.max(0, a.length() - n); i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            String who = o.optString("who");
            sb.append("robo".equals(who) ? robotName : ("ambiente".equals(who) ? "(ouvido no ambiente)" : "Criador"))
                    .append(": ").append(o.optString("t")).append('\n');
        }
        return sb.toString();
    }

    public synchronized List<String> favoriteTopics(int n) {
        final JSONObject words = root.optJSONObject("words");
        List<String> keys = new ArrayList<String>();
        Iterator<String> it = words.keys();
        while (it.hasNext()) keys.add(it.next());
        Collections.sort(keys, new Comparator<String>() {
            @Override
            public int compare(String a, String b) {
                return words.optInt(b) - words.optInt(a);
            }
        });
        List<String> out = new ArrayList<String>();
        for (String k : keys) {
            if (words.optInt(k) < 3) break;
            out.add(k);
            if (out.size() >= n) break;
        }
        return out;
    }

    // ---------------- aprendizado por reforço ----------------

    /** Ajusta a "vontade" de fazer algo (-1..1) depois de um elogio ou bronca. */
    public synchronized void reward(String kind, float amount) {
        if (kind == null) return;
        JSONObject rl = root.optJSONObject("rl");
        try {
            double v = rl.optDouble(kind, 0) + amount;
            rl.put(kind, Math.max(-1, Math.min(1, v)));
            JSONObject st = root.optJSONObject("stats");
            if (amount > 0) st.put("praised", st.optInt("praised") + 1);
            else st.put("scolded", st.optInt("scolded") + 1);
        } catch (JSONException ignored) {}
        save();
    }

    /** Multiplicador 0.2..1.8 para a frequência de um comportamento. */
    public synchronized float factor(String kind) {
        double v = root.optJSONObject("rl").optDouble(kind, 0);
        return (float) (1 + v * 0.8);
    }

    public synchronized double rl(String kind) {
        return root.optJSONObject("rl").optDouble(kind, 0);
    }

    public synchronized int stat(String k) {
        return root.optJSONObject("stats").optInt(k);
    }

    public synchronized void incStat(String k) {
        JSONObject st = root.optJSONObject("stats");
        try { st.put(k, st.optInt(k) + 1); } catch (JSONException ignored) {}
        save();
    }

    public synchronized long born() {
        return root.optJSONObject("stats").optLong("born", System.currentTimeMillis());
    }

    public synchronized int learnedCount() {
        return root.optJSONArray("facts").length() + root.optJSONArray("teach").length() + root.optJSONArray("macros").length();
    }

    /** Resumo da memória para mandar para a IA online. */
    public synchronized String summary() {
        StringBuilder sb = new StringBuilder();
        List<String> f = facts();
        if (!f.isEmpty()) {
            sb.append("Fatos que você aprendeu sobre o criador:\n");
            for (int i = Math.max(0, f.size() - 60); i < f.size(); i++) sb.append("- ").append(f.get(i)).append('\n');
        }
        List<String[]> t = pairs("teach");
        if (!t.isEmpty()) {
            sb.append("Respostas que o criador te ensinou (use quando fizer sentido):\n");
            for (int i = Math.max(0, t.size() - 40); i < t.size(); i++)
                sb.append("- \"").append(t.get(i)[0]).append("\" -> \"").append(t.get(i)[1]).append("\"\n");
        }
        List<String[]> apps = topApps(5);
        if (!apps.isEmpty()) {
            sb.append("Apps que o criador mais usa (minutos no total): ");
            for (String[] a : apps) sb.append(a[0]).append(" (").append(a[1]).append("), ");
            sb.append('\n');
        }
        List<String> topics = favoriteTopics(6);
        if (!topics.isEmpty()) sb.append("Assuntos que ele mais fala: ").append(topics.toString()).append('\n');
        Map<String, Double> rlv = new HashMap<String, Double>();
        for (String k : RL_KEYS) rlv.put(k, rl(k));
        sb.append("Reforço aprendido (-1 = ele não curte, +1 = ele adora): ").append(rlv.toString()).append('\n');
        return sb.toString();
    }
}
