package com.flowlabs.studio;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;

/**
 * ContentProvider proprio (sem AndroidX) para compartilhar arquivos de /FlowLabs
 * (zips, apks). O compilador remove este provider dos apps gerados.
 * content://com.flowlabs.studio.arquivos/<caminho relativo a /FlowLabs>
 */
public class ArquivoProvider extends ContentProvider {

    public static final String AUTORIDADE = "com.flowlabs.studio.arquivos";

    /** content://com.flowlabs.studio.arquivos/<caminho absoluto> (so /FlowLabs e o armazenamento). */
    public static Uri uri(Context c, File f) {
        return new Uri.Builder().scheme("content").authority(AUTORIDADE).path(f.getAbsolutePath()).build();
    }

    File arquivo(Uri u) throws FileNotFoundException {
        String cam = u.getPath();
        if (cam == null) throw new FileNotFoundException();
        File f = new File(cam);
        boolean ok = Arq.dentro(Arq.raiz(getContext()), f) || Arq.dentro(android.os.Environment.getExternalStorageDirectory(), f);
        if (!ok || !f.isFile()) throw new FileNotFoundException(cam);
        return f;
    }

    public static String tipo(String nome) {
        String e = Arq.extensao(nome);
        if (e.equals("apk")) return "application/vnd.android.package-archive";
        if (e.equals("zip")) return "application/zip";
        if (e.equals("png")) return "image/png";
        if (e.equals("jpg") || e.equals("jpeg")) return "image/jpeg";
        if (e.equals("json")) return "application/json";
        if (e.equals("js")) return "text/javascript";
        if (e.equals("html")) return "text/html";
        if (e.equals("txt") || e.equals("md") || e.equals("css")) return "text/plain";
        return "application/octet-stream";
    }

    @Override public boolean onCreate() { return true; }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        return ParcelFileDescriptor.open(arquivo(uri), ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override
    public Cursor query(Uri uri, String[] proj, String sel, String[] args, String ord) {
        try {
            File f = arquivo(uri);
            String[] cols = proj != null ? proj : new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            MatrixCursor c = new MatrixCursor(cols, 1);
            Object[] linha = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(cols[i])) linha[i] = f.getName();
                else if (OpenableColumns.SIZE.equals(cols[i])) linha[i] = f.length();
            }
            c.addRow(linha);
            return c;
        } catch (Throwable t) {
            return null;
        }
    }

    @Override
    public String getType(Uri uri) {
        String p = uri.getLastPathSegment();
        return p == null ? "application/octet-stream" : tipo(p);
    }

    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
