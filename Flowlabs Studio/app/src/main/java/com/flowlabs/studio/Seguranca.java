package com.flowlabs.studio;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Seguranca local do Studio: PIN ao abrir o app e confirmacao com PIN antes de apagar projetos.
 * O PIN fica salvo (com hash) so neste celular.
 */
public class Seguranca {

    public interface Resultado { void ok(String pin); }

    static String hash(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("flowlabs:" + s).getBytes("UTF-8"));
            StringBuilder b = new StringBuilder();
            for (byte x : d) b.append(String.format("%02x", x & 0xff));
            return b.toString();
        } catch (Throwable t) { return s; }
    }

    public static boolean temPin(Context c) { return Ui.prefs(c).getString("pin", "").length() > 0; }
    public static boolean pinAoAbrir(Context c) { return temPin(c) && Ui.prefs(c).getBoolean("pinAoAbrir", true); }
    public static boolean pinAoApagar(Context c) { return temPin(c) && Ui.prefs(c).getBoolean("pinApagar", false); }
    public static boolean confere(Context c, String pin) { return hash(pin).equals(Ui.prefs(c).getString("pin", "")); }
    public static void salvarPin(Context c, String pin) { Ui.prefs(c).edit().putString("pin", pin == null ? "" : hash(pin)).apply(); }

    /** Pede o PIN antes de uma acao (ex.: apagar). Sem PIN configurado, roda direto. */
    public static void confirmar(final Activity a, String motivo, final Runnable ok) {
        if (!pinAoApagar(a)) { ok.run(); return; }
        teclado(a, "Digite o PIN", motivo, false, new Resultado() {
            public void ok(String pin) {
                if (confere(a, pin)) ok.run(); else Ui.aviso(a, "PIN errado");
            }
        });
    }

    /** Cria um PIN novo (pede duas vezes). */
    public static void definir(final Activity a, final Runnable depois) {
        teclado(a, "Novo PIN", "4 a 8 numeros", false, new Resultado() {
            public void ok(final String p1) {
                if (p1.length() < 4) { Ui.aviso(a, "Use pelo menos 4 numeros"); return; }
                teclado(a, "Repita o PIN", null, false, new Resultado() {
                    public void ok(String p2) {
                        if (!p1.equals(p2)) { Ui.aviso(a, "Os PINs nao conferem"); return; }
                        salvarPin(a, p1);
                        Ui.aviso(a, "PIN definido");
                        if (depois != null) depois.run();
                    }
                });
            }
        });
    }

    /** Tela de PIN com teclado numerico (tela cheia). obrigatorio = nao fecha tocando fora/voltar. */
    public static Dialog teclado(final Activity a, String titulo, String sub, final boolean obrigatorio, final Resultado ok) {
        final Dialog d = new Dialog(a, android.R.style.Theme_Material_NoActionBar_Fullscreen);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout raiz = new FrameLayout(a);
        raiz.setBackgroundColor(Ui.FUNDO_1);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.addView(new Logo(a, Ui.TEXTO), new LinearLayout.LayoutParams(Ui.dp(a, 56), Ui.dp(a, 56)));
        Ui.espaco(col, 16);
        col.addView(Ui.centro(Ui.titulo(a, titulo, 20)));
        if (sub != null) col.addView(Ui.centro(Ui.texto(a, sub, 13, Ui.TEXTO_2)));
        Ui.espaco(col, 22);
        final TextView pontos = Ui.centro(Ui.titulo(a, "", 26));
        pontos.setLetterSpacing(0.4f);
        pontos.setMinHeight(Ui.dp(a, 40));
        col.addView(pontos);
        Ui.espaco(col, 18);
        final StringBuilder dig = new StringBuilder();
        final Runnable pintar = new Runnable() {
            public void run() {
                StringBuilder b = new StringBuilder();
                for (int i = 0; i < dig.length(); i++) b.append('●');
                if (dig.length() == 0) b.append("· · · ·");
                pontos.setText(b.toString());
            }
        };
        pintar.run();
        String[] teclas = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "<", "0", "OK"};
        LinearLayout linha = null;
        for (int i = 0; i < teclas.length; i++) {
            if (i % 3 == 0) {
                linha = new LinearLayout(a);
                linha.setGravity(Gravity.CENTER);
                col.addView(linha);
            }
            final String k = teclas[i];
            TextView t = Ui.titulo(a, k.equals("<") ? "⌫" : k, k.equals("OK") ? 16 : 24);
            t.setGravity(Gravity.CENTER);
            t.setTextColor(k.equals("OK") ? Ui.TEXTO_BOTAO : Ui.TEXTO);
            t.setBackground(k.equals("OK") ? Ui.gradiente(a, 36, Ui.DESTAQUE, Ui.DESTAQUE_2) : Ui.toque(a, Ui.vidro(a, 36), 36));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 72), Ui.dp(a, 72));
            lp.setMargins(Ui.dp(a, 9), Ui.dp(a, 7), Ui.dp(a, 9), Ui.dp(a, 7));
            t.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) {
                    if (k.equals("<")) { if (dig.length() > 0) dig.setLength(dig.length() - 1); }
                    else if (k.equals("OK")) { if (dig.length() > 0) { String s = dig.toString(); d.dismiss(); ok.ok(s); return; } }
                    else if (dig.length() < 8) dig.append(k);
                    pintar.run();
                }
            });
            Ui.pressionar(t);
            linha.addView(t, lp);
        }
        if (!obrigatorio) {
            Ui.espaco(col, 10);
            TextView canc = Ui.texto(a, "Cancelar", 14, Ui.TEXTO_2);
            canc.setPadding(Ui.dp(a, 20), Ui.dp(a, 12), Ui.dp(a, 20), Ui.dp(a, 12));
            canc.setOnClickListener(new View.OnClickListener() {
                public void onClick(View v) { d.dismiss(); }
            });
            col.addView(canc);
        }
        raiz.addView(col, new FrameLayout.LayoutParams(-1, -1));
        d.setContentView(raiz);
        d.setCancelable(!obrigatorio);
        if (obrigatorio) d.setOnKeyListener(new android.content.DialogInterface.OnKeyListener() {
            public boolean onKey(android.content.DialogInterface di, int code, android.view.KeyEvent e) {
                if (code == android.view.KeyEvent.KEYCODE_BACK) { a.finish(); return true; }
                return false;
            }
        });
        d.show();
        return d;
    }
}
