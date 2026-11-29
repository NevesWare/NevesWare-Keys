package com.flowlabs.studio;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Pastas abertas de fora de /FlowLabs/projetos (ex.: projetos do AIDE em /sdcard/AppProjects). */
public class Recentes {

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("recentes", Context.MODE_PRIVATE); }

    public static List<File> lista(Context c) {
        List<File> l = new ArrayList<File>();
        try {
            JSONArray a = new JSONArray(prefs(c).getString("pastas", "[]"));
            for (int i = 0; i < a.length(); i++) {
                File f = new File(a.getString(i));
                if (f.isDirectory()) l.add(f);
            }
        } catch (Throwable t) { }
        return l;
    }

    public static void adicionar(Context c, File pasta) {
        if (Arq.dentro(Arq.projetos(c), pasta)) return; // projetos do Studio ja aparecem na lista
        List<File> l = lista(c);
        JSONArray a = new JSONArray();
        a.put(pasta.getAbsolutePath());
        int n = 1;
        for (File f : l) {
            if (f.getAbsolutePath().equals(pasta.getAbsolutePath())) continue;
            if (n++ >= 15) break;
            a.put(f.getAbsolutePath());
        }
        prefs(c).edit().putString("pastas", a.toString()).apply();
    }

    public static void remover(Context c, File pasta) {
        List<File> l = lista(c);
        JSONArray a = new JSONArray();
        for (File f : l) if (!f.getAbsolutePath().equals(pasta.getAbsolutePath())) a.put(f.getAbsolutePath());
        prefs(c).edit().putString("pastas", a.toString()).apply();
    }
}
