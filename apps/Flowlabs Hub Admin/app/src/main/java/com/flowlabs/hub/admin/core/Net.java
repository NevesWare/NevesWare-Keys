package com.flowlabs.hub.admin.core;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.Map;

/** HTTP + JSON simples (Java 7 / AIDE), usado pelo SupabaseBackend. */
public final class Net {
    private Net() {}

    public static class Resp {
        public int code;
        public String body;
        public boolean ok() { return code >= 200 && code < 300; }
        public JSONObject obj() { try { return new JSONObject(body); } catch (Exception e) { return new JSONObject(); } }
        public JSONArray arr() { try { return new JSONArray(body); } catch (Exception e) { return new JSONArray(); } }
    }

    public static String enc(String s) {
        try { return URLEncoder.encode(s, "UTF-8"); } catch (Exception e) { return s; }
    }

    public static Resp request(String method, String url, Map<String, String> headers, String body) throws Exception {
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(30000);
        con.setRequestMethod(method);
        con.setInstanceFollowRedirects(true);
        if (headers != null) for (Map.Entry<String, String> h : headers.entrySet()) con.setRequestProperty(h.getKey(), h.getValue());
        if (body != null) {
            con.setDoOutput(true);
            if (con.getRequestProperty("Content-Type") == null) con.setRequestProperty("Content-Type", "application/json");
            OutputStream os = con.getOutputStream();
            try { os.write(body.getBytes("UTF-8")); } finally { os.close(); }
        }
        Resp r = new Resp();
        r.code = con.getResponseCode();
        InputStream in = r.ok() ? con.getInputStream() : con.getErrorStream();
        r.body = in == null ? "" : read(in);
        con.disconnect();
        return r;
    }

    private static String read(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        try { while ((n = in.read(buf)) > 0) bo.write(buf, 0, n); } finally { in.close(); }
        return new String(bo.toByteArray(), "UTF-8");
    }

    /** Mensagem de erro amigável a partir de um corpo de erro do Supabase. */
    public static String error(Resp r) {
        try {
            JSONObject o = new JSONObject(r.body);
            String m = o.optString("message", o.optString("error_description", o.optString("msg", o.optString("hint", ""))));
            if (!m.isEmpty()) return m;
        } catch (Exception ignored) {}
        return r.body.isEmpty() ? ("Erro " + r.code) : r.body;
    }
}
