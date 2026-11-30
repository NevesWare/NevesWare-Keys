package com.flowlabs.me;

import android.graphics.Bitmap;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * Cérebro online: conversa com a API do Claude (Anthropic) por HTTP puro,
 * porque o AIDE não usa o SDK oficial. A resposta vem sempre num JSON fixo
 * (structured outputs), com o que falar, o humor, o que lembrar e uma ação.
 */
public class AiClient {

    public static final String[] MODELS = {"claude-opus-5-5", "claude-sonnet-5-5", "claude-haiku-5-5"};
    public static final String[] MODEL_NAMES = {"Opus 5.5 (mais inteligente)", "Sonnet 5.5 (equilibrado)", "Haiku 5.5 (mais rápido e barato)"};

    public static final String[] ACTIONS = {"none", "open_app", "click_text", "click_index", "type_text", "scroll_down",
            "scroll_up", "back", "home", "notifications", "recents", "screenshot", "lock_screen", "torch_on", "torch_off",
            "volume_up", "volume_down", "web_search", "prank", "set_reminder", "take_photo"};
    public static final String[] MOODS = {"neutral", "happy", "sad", "angry", "surprised", "love", "smug", "bored", "thinking"};

    public static class Reply {
        public String say = "";
        public String mood = "neutral";
        public List<String> remember = new ArrayList<String>();
        public String action = "none";
        public String target = "";
        public boolean cont = false;
        public String error;
        public String rawJson;
    }

    private static JSONObject schema() throws JSONException {
        JSONObject props = new JSONObject();
        props.put("say", new JSONObject().put("type", "string")
                .put("description", "O que o robô fala em voz alta, em português do Brasil. Curto (1 a 2 frases)."));
        props.put("mood", new JSONObject().put("type", "string").put("enum", new JSONArray(java.util.Arrays.asList(MOODS))));
        props.put("remember", new JSONObject().put("type", "array").put("items", new JSONObject().put("type", "string"))
                .put("description", "Fatos novos e úteis sobre o criador para guardar na memória (pode ser vazio)."));
        props.put("action", new JSONObject().put("type", "string").put("enum", new JSONArray(java.util.Arrays.asList(ACTIONS))));
        props.put("target", new JSONObject().put("type", "string")
                .put("description", "Parâmetro da ação: nome do app, texto a clicar, número do elemento, texto a digitar, busca, tipo de pegadinha, ou 'minutos|texto' para lembrete. Vazio se não houver."));
        props.put("continue", new JSONObject().put("type", "boolean")
                .put("description", "true se a tarefa precisa de mais passos depois de ver a tela de novo."));
        JSONArray req = new JSONArray();
        req.put("say").put("mood").put("remember").put("action").put("target").put("continue");
        return new JSONObject().put("type", "object").put("properties", props).put("required", req)
                .put("additionalProperties", false);
    }

    /** Bloco de imagem (JPEG base64) para mandar junto com a mensagem. */
    public static JSONObject imageBlock(Bitmap bmp) throws JSONException {
        Bitmap b = bmp;
        int max = Math.max(b.getWidth(), b.getHeight());
        if (max > 1280) {
            float f = 1280f / max;
            b = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * f), Math.round(bmp.getHeight() * f), true);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        b.compress(Bitmap.CompressFormat.JPEG, 72, out);
        String data = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
        JSONObject src = new JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", data);
        return new JSONObject().put("type", "image").put("source", src);
    }

    public static JSONObject textBlock(String t) throws JSONException {
        return new JSONObject().put("type", "text").put("text", t);
    }

    /** Chamada bloqueante: use fora da thread principal. */
    public static Reply ask(String apiKey, String model, String system, JSONArray messages) {
        Reply r = new Reply();
        for (int attempt = 0; attempt < 2; attempt++) {
            HttpURLConnection con = null;
            try {
                JSONObject body = new JSONObject();
                body.put("model", model);
                body.put("max_tokens", 4000);
                body.put("system", system);
                body.put("messages", messages);
                JSONObject oc = new JSONObject();
                oc.put("effort", "low");
                oc.put("format", new JSONObject().put("type", "json_schema").put("schema", schema()));
                body.put("output_config", oc);
                boolean fallback = !model.startsWith("claude-haiku");
                if (fallback) body.put("fallbacks", "default");

                con = (HttpURLConnection) new URL("https://api.anthropic.com/v1/messages").openConnection();
                con.setRequestMethod("POST");
                con.setConnectTimeout(15000);
                con.setReadTimeout(90000);
                con.setDoOutput(true);
                con.setRequestProperty("content-type", "application/json");
                con.setRequestProperty("x-api-key", apiKey);
                con.setRequestProperty("anthropic-version", "2026-10-21");
                if (fallback) con.setRequestProperty("anthropic-beta", "server-side-fallback-2026-07-01");
                OutputStream os = con.getOutputStream();
                os.write(body.toString().getBytes("UTF-8"));
                os.close();

                int code = con.getResponseCode();
                String resp = readAll(code >= 400 ? con.getErrorStream() : con.getInputStream());
                if (code == 429 || code == 529 || code >= 500) {
                    if (attempt == 0) { Thread.sleep(1500); continue; }
                    r.error = code == 429 ? "Muitas perguntas seguidas. Espera um pouquinho." : "O servidor da IA está ocupado. Tenta de novo.";
                    return r;
                }
                if (code == 401 || code == 403) { r.error = "A chave da IA não funcionou. Confere na aba Cérebro."; return r; }
                if (code >= 400) {
                    String msg = "";
                    try { msg = new JSONObject(resp).getJSONObject("error").optString("message"); } catch (Exception ignored) {}
                    r.error = "A IA recusou o pedido (" + code + "). " + msg;
                    return r;
                }
                JSONObject j = new JSONObject(resp);
                if ("refusal".equals(j.optString("stop_reason"))) {
                    r.say = "Isso eu não posso fazer.";
                    r.mood = "sad";
                    return r;
                }
                JSONArray content = j.optJSONArray("content");
                String txt = null;
                if (content != null) {
                    for (int i = 0; i < content.length(); i++) {
                        JSONObject b = content.optJSONObject(i);
                        if (b != null && "text".equals(b.optString("type"))) txt = b.optString("text");
                    }
                }
                if (txt == null) { r.error = "A IA não respondeu nada."; return r; }
                r.rawJson = txt;
                JSONObject o = new JSONObject(txt);
                r.say = o.optString("say");
                r.mood = o.optString("mood", "neutral");
                JSONArray rem = o.optJSONArray("remember");
                if (rem != null) for (int i = 0; i < rem.length(); i++) r.remember.add(rem.optString(i));
                r.action = o.optString("action", "none");
                r.target = o.optString("target", "");
                r.cont = o.optBoolean("continue", false);
                return r;
            } catch (java.net.UnknownHostException e) {
                r.error = "Tô sem internet pro meu cérebro online.";
                return r;
            } catch (java.net.SocketTimeoutException e) {
                r.error = "A IA demorou demais pra responder.";
                return r;
            } catch (Exception e) {
                r.error = "Deu um erro no meu cérebro online: " + e.getClass().getSimpleName();
                return r;
            } finally {
                if (con != null) con.disconnect();
            }
        }
        return r;
    }

    private static String readAll(InputStream in) throws java.io.IOException {
        if (in == null) return "";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        in.close();
        return out.toString("UTF-8");
    }

    public static FaceView.Mood toMood(String m) {
        if ("happy".equals(m)) return FaceView.Mood.HAPPY;
        if ("sad".equals(m)) return FaceView.Mood.SAD;
        if ("angry".equals(m)) return FaceView.Mood.ANGRY;
        if ("surprised".equals(m)) return FaceView.Mood.SURPRISED;
        if ("love".equals(m)) return FaceView.Mood.LOVE;
        if ("smug".equals(m)) return FaceView.Mood.SMUG;
        if ("bored".equals(m)) return FaceView.Mood.BORED;
        if ("thinking".equals(m)) return FaceView.Mood.THINKING;
        return FaceView.Mood.NEUTRAL;
    }
}
