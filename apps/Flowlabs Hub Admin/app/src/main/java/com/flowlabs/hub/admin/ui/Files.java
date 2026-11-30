package com.flowlabs.hub.admin.ui;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Environment;
import android.provider.OpenableColumns;
import android.widget.ImageView;

import com.flowlabs.hub.admin.core.Async;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

/** Escolher arquivos/imagens, copiar para o app, carregar imagens e baixar arquivos. */
public final class Files {
    private Files() {}

    public static final int PICK_IMAGE = 801, PICK_FILE = 802, PICK_APK = 803, PICK_COVER = 804;

    public static class Picked {
        public String path, name, mime;
        public long size;
    }

    public interface Progress { void on(long done, long total); }

    public static void pickImage(Activity a, int req) { pick(a, "image/*", req, "Escolha uma imagem"); }
    public static void pickAny(Activity a, int req) { pick(a, "*/*", req, "Escolha um arquivo"); }
    public static void pickApk(Activity a, int req) { pick(a, "application/vnd.android.package-archive", req, "Escolha o APK"); }

    private static void pick(Activity a, String mime, int req, String title) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType(mime);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { a.startActivityForResult(Intent.createChooser(i, title), req); }
        catch (Exception e) { UI.toast(a, "Nenhum gerenciador de arquivos encontrado"); }
    }

    /** Copia o arquivo escolhido para o cache do app (rode fora da thread principal). */
    public static Picked copyToCache(Context c, Uri uri) throws Exception {
        Picked p = new Picked();
        p.name = "arquivo";
        Cursor cur = c.getContentResolver().query(uri, null, null, null, null);
        if (cur != null) {
            try {
                if (cur.moveToFirst()) {
                    int ni = cur.getColumnIndex(OpenableColumns.DISPLAY_NAME), si = cur.getColumnIndex(OpenableColumns.SIZE);
                    if (ni >= 0 && cur.getString(ni) != null) p.name = cur.getString(ni);
                    if (si >= 0) p.size = cur.getLong(si);
                }
            } finally { cur.close(); }
        }
        p.mime = c.getContentResolver().getType(uri);
        if (p.mime == null) p.mime = "application/octet-stream";
        File dir = new File(c.getCacheDir(), "picked");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Sem espaço no aparelho");
        File out = new File(dir, System.currentTimeMillis() + "_" + p.name.replaceAll("[^A-Za-z0-9._-]", "_"));
        InputStream in = c.getContentResolver().openInputStream(uri);
        if (in == null) throw new Exception("Não foi possível ler o arquivo");
        OutputStream os = new FileOutputStream(out);
        try { copy(in, os, null, p.size); } finally { in.close(); os.close(); }
        p.path = out.getAbsolutePath();
        p.size = out.length();
        return p;
    }

    /** Reduz a imagem (lado máx. maxSide) e salva em JPEG no cache. */
    public static Picked compressImage(Context c, Uri uri, int maxSide) throws Exception {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        InputStream in = c.getContentResolver().openInputStream(uri);
        try { BitmapFactory.decodeStream(in, null, o); } finally { if (in != null) in.close(); }
        int sample = 1;
        while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= maxSide) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        in = c.getContentResolver().openInputStream(uri);
        Bitmap b;
        try { b = BitmapFactory.decodeStream(in, null, o2); } finally { if (in != null) in.close(); }
        if (b == null) throw new Exception("Imagem inválida");
        float scale = Math.min(1f, maxSide / (float) Math.max(b.getWidth(), b.getHeight()));
        if (scale < 1f) b = Bitmap.createScaledBitmap(b, Math.round(b.getWidth() * scale), Math.round(b.getHeight() * scale), true);
        File dir = new File(c.getCacheDir(), "picked");
        if (!dir.exists() && !dir.mkdirs()) throw new Exception("Sem espaço no aparelho");
        File out = new File(dir, "img_" + System.currentTimeMillis() + ".jpg");
        FileOutputStream fo = new FileOutputStream(out);
        try { b.compress(Bitmap.CompressFormat.JPEG, 85, fo); } finally { fo.close(); }
        Picked p = new Picked();
        p.path = out.getAbsolutePath(); p.name = out.getName(); p.mime = "image/jpeg"; p.size = out.length();
        return p;
    }

    public static void copy(InputStream in, OutputStream out, Progress pr, long total) throws Exception {
        byte[] buf = new byte[64 * 1024];
        long done = 0;
        int r;
        while ((r = in.read(buf)) > 0) {
            out.write(buf, 0, r);
            done += r;
            if (pr != null) pr.on(done, total);
        }
    }

    /** Baixa (http/https) ou copia (file://) para dest, avisando o progresso. */
    public static void fetch(String url, File dest, Progress pr) throws Exception {
        if (url == null || url.trim().isEmpty()) throw new Exception("Link não configurado");
        url = url.trim();
        if (url.startsWith("file://")) {
            File src = new File(url.substring(7));
            if (!src.exists()) throw new Exception("Arquivo local não encontrado neste aparelho (conecte o servidor)");
            InputStream in = new java.io.FileInputStream(src);
            OutputStream out = new FileOutputStream(dest);
            try { copy(in, out, pr, src.length()); } finally { in.close(); out.close(); }
            return;
        }
        HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
        con.setConnectTimeout(15000);
        con.setReadTimeout(30000);
        con.setInstanceFollowRedirects(true);
        int code = con.getResponseCode();
        if (code >= 400) throw new Exception("Falha no download (HTTP " + code + ")");
        long total = con.getContentLength();
        InputStream in = con.getInputStream();
        OutputStream out = new FileOutputStream(dest);
        try { copy(in, out, pr, total); } finally { in.close(); out.close(); con.disconnect(); }
    }

    /** Baixa o arquivo de um item para a pasta Downloads (links http) ou avisa se for local. */
    public static void download(Activity a, String url, String fileName) {
        if (url == null || url.trim().isEmpty()) { UI.toast(a, "Arquivo ainda não disponível"); return; }
        if (url.startsWith("file://")) { UI.toast(a, "Arquivo salvo só no aparelho da equipe — disponível ao conectar o servidor"); return; }
        try {
            DownloadManager dm = (DownloadManager) a.getSystemService(Context.DOWNLOAD_SERVICE);
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            String name = fileName == null || fileName.isEmpty() ? Uri.parse(url).getLastPathSegment() : fileName;
            r.setTitle(name);
            r.setDescription("FlowLabs");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "FlowLabs/" + name);
            dm.enqueue(r);
            UI.toast(a, "Baixando \"" + name + "\" para Downloads/FlowLabs");
        } catch (Exception e) {
            UI.open(a, url);
        }
    }

    // ------------------------------------------------------------ imagens

    private static final Map<String, Bitmap> cache = new HashMap<String, Bitmap>();

    /** Carrega uma imagem (file:// ou http) num ImageView, com cache simples. */
    public static void loadInto(final ImageView iv, final String url, final int maxSide) {
        if (url == null || url.isEmpty()) return;
        Bitmap hit = cache.get(url);
        if (hit != null) { iv.setImageBitmap(hit); return; }
        iv.setTag(url);
        final Context c = iv.getContext().getApplicationContext();
        Async.run(new Async.Job<Bitmap>() {
            @Override public Bitmap run() throws Exception {
                File f;
                if (url.startsWith("file://")) f = new File(url.substring(7));
                else {
                    f = new File(c.getCacheDir(), "img_" + Integer.toHexString(url.hashCode()));
                    if (!f.exists()) fetch(url, f, null);
                }
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(f.getAbsolutePath(), o);
                int s = 1;
                while (Math.max(o.outWidth, o.outHeight) / (s * 2) >= maxSide) s *= 2;
                BitmapFactory.Options o2 = new BitmapFactory.Options();
                o2.inSampleSize = s;
                return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
            }
            @Override public void ok(Bitmap b) {
                if (b == null) return;
                if (cache.size() > 40) cache.clear();
                cache.put(url, b);
                if (url.equals(iv.getTag())) iv.setImageBitmap(b);
            }
            @Override public void err(Exception e) {}
        });
    }

    /** Mostra a imagem em tela cheia num diálogo. */
    public static void viewImage(Activity a, String url) {
        ImageView iv = new ImageView(a);
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        loadInto(iv, url, 1600);
        android.widget.LinearLayout box = UI.vbox(a);
        box.addView(iv, UI.lp(UI.MATCH, Math.round(a.getResources().getDisplayMetrics().heightPixels * 0.6f)));
        UI.dialog(a, null, null, box, "Fechar", null, null, false);
    }
}
