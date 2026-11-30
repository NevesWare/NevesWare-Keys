package com.flowlabs.me;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Tela principal: Início, Visual, Cérebro e Conta. Tudo cabe numa tela só, sem rolar. */
public class MainActivity extends Activity {

    public static final int REQ_PHOTO = 41;
    public static final int REQ_PERMS = 42;

    private static final String[] TAB_ICONS = {"home", "robot", "brain", "user"};
    private static final String[] TAB_NAMES = {"Início", "Visual", "Cérebro", "Conta"};

    private FrameLayout content;
    private LinearLayout nav;
    private int tab = 0;
    private final List<Page> stack = new ArrayList<Page>();
    private final Handler handler = new Handler();

    public interface Builder { View build(); }

    private static class Page {
        final String title, sub;
        final Builder builder;
        Page(String t, String s, Builder b) { title = t; sub = s; builder = b; }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Accounts.get(this).current() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        Ui.setupWindow(this);
        LinearLayout root = Ui.column(this);
        content = new FrameLayout(this);
        root.addView(content, Ui.fill(1f));

        View line = new View(this);
        line.setBackgroundColor(0x1FFFFFFF);
        root.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
        nav = Ui.row(this);
        nav.setBackgroundColor(Ui.NAV_BG);
        nav.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        root.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
        buildNav();
        show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (Accounts.get(this).current() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        if (content != null && stack.isEmpty()) show();
    }

    @Override
    public void onBackPressed() {
        if (!stack.isEmpty()) {
            stack.remove(stack.size() - 1);
            show();
        } else if (tab != 0) {
            setTab(0);
        } else {
            super.onBackPressed();
        }
    }

    // ---------------- navegação ----------------

    private void buildNav() {
        nav.removeAllViews();
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            boolean sel = i == tab;
            LinearLayout item = Ui.column(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
            FrameLayout pill = new FrameLayout(this);
            if (sel) {
                GradientDrawable g = new GradientDrawable();
                g.setColor(Ui.WHITE);
                g.setCornerRadius(Ui.dp(this, 100));
                pill.setBackground(g);
            }
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(new Icon(TAB_ICONS[i], sel ? 0xFF0E0E10 : Ui.MUTED, Ui.dp(this, 22)));
            pill.addView(iv, new FrameLayout.LayoutParams(Ui.dp(this, 22), Ui.dp(this, 22), Gravity.CENTER));
            item.addView(pill, Ui.lp(Ui.dp(this, 58), Ui.dp(this, 32)));
            TextView t = Ui.text(this, TAB_NAMES[i], 11, sel ? Ui.WHITE : Ui.MUTED, sel);
            t.setPadding(0, Ui.dp(this, 4), 0, 0);
            item.addView(t);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setTab(idx); }
            });
            nav.addView(item, Ui.weight(1f));
        }
    }

    public void setTab(int t) {
        tab = t;
        stack.clear();
        buildNav();
        show();
    }

    public void push(String title, String sub, Builder b) {
        stack.add(new Page(title, sub, b));
        show();
    }

    public void pop() {
        if (!stack.isEmpty()) stack.remove(stack.size() - 1);
        show();
    }

    public void refresh() {
        show();
    }

    private void show() {
        content.removeAllViews();
        nav.setVisibility(stack.isEmpty() ? View.VISIBLE : View.GONE);
        LinearLayout col = Ui.column(this);
        int p = Ui.dp(this, 18);
        col.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 12));
        View body;
        if (!stack.isEmpty()) {
            Page pg = stack.get(stack.size() - 1);
            col.addView(header(pg.title, pg.sub));
            body = pg.builder.build();
        } else if (tab == 0) {
            body = home();
        } else if (tab == 1) {
            col.addView(header("Visual", null));
            body = RobotPages.visual(this);
        } else if (tab == 2) {
            col.addView(header("Cérebro", null));
            body = BrainPages.brain(this);
        } else {
            col.addView(header("Conta", null));
            body = AccountPages.account(this);
        }
        if (body.getParent() != null) ((android.view.ViewGroup) body.getParent()).removeView(body);
        LinearLayout.LayoutParams bl = Ui.fill(1f);
        bl.topMargin = Ui.dp(this, 8);
        col.addView(body, bl);
        content.addView(col, new FrameLayout.LayoutParams(-1, -1));
    }

    private View header(String title, String sub) {
        LinearLayout r = Ui.row(this);
        if (!stack.isEmpty()) {
            r.addView(Ui.iconButton(this, "back", 44, new View.OnClickListener() {
                @Override public void onClick(View v) { pop(); }
            }));
        }
        LinearLayout col = Ui.column(this);
        col.setPadding(stack.isEmpty() ? Ui.dp(this, 2) : Ui.dp(this, 14), 0, 0, 0);
        col.addView(Ui.text(this, title, stack.isEmpty() ? 26 : 21, Ui.WHITE, true));
        if (sub != null) {
            TextView st = Ui.subtitle(this, sub);
            st.setSingleLine(true);
            st.setEllipsize(TextUtils.TruncateAt.END);
            st.setPadding(0, Ui.dp(this, 3), 0, 0);
            col.addView(st);
        }
        r.addView(col, Ui.weight(1f));
        return r;
    }

    // ---------------- aba Início ----------------

    private View home() {
        final Accounts acc = Accounts.get(this);
        final Store store = Store.get(this);
        LinearLayout col = Ui.column(this);

        LinearLayout head = Ui.row(this);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        head.addView(logo, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        LinearLayout hc = Ui.column(this);
        hc.setPadding(Ui.dp(this, 12), 0, 0, 0);
        hc.addView(Ui.text(this, "FlowLabs Me", 20, Ui.WHITE, true));
        TextView hi = Ui.subtitle(this, "Olá, " + acc.current());
        hi.setPadding(0, Ui.dp(this, 3), 0, 0);
        hc.addView(hi);
        head.addView(hc, Ui.weight(1f));
        Avatar av = new Avatar(this);
        av.load(acc.photo(), acc.current());
        av.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setTab(3); }
        });
        head.addView(av, Ui.lp(Ui.dp(this, 42), Ui.dp(this, 42)));
        col.addView(head);

        // robô
        boolean on = RobotService.instance != null;
        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 16));
        final FaceView face = new FaceView(this);
        face.applyConfig(store);
        face.autoSleep = false;
        face.setMood(MoodEngine.get(this).restingMood());
        face.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { face.boop(); }
        });
        hero.addView(face, Ui.fill(1f));
        TextView name = Ui.text(this, store.robotName(), 20, Ui.WHITE, true);
        name.setGravity(Gravity.CENTER);
        hero.addView(name);
        TextView status = Ui.text(this, (on ? "● Ativo na tela" : "○ Desligado") + "  ·  " + MoodEngine.get(this).describe(), 13,
                on ? Ui.OK : Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 12));
        hero.addView(status);
        hero.addView(Ui.primary(this, on ? "Desligar" : "Ligar " + store.robotName(), new View.OnClickListener() {
            @Override public void onClick(View v) { toggleRobot(); }
        }), new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams hl = Ui.fill(1f);
        hl.topMargin = Ui.dp(this, 14);
        col.addView(hero, hl);

        // números
        Brain brain = Brain.get(this);
        long days = Math.max(1, (System.currentTimeMillis() - brain.born()) / 86400000L + 1);
        LinearLayout stats = Ui.row(this);
        stats.setBackground(Ui.glass(this, 20));
        stats.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        stats.addView(stat(String.valueOf(brain.learnedCount()), "aprendeu"), Ui.weight(1f));
        stats.addView(stat(String.valueOf(days), days == 1 ? "dia" : "dias"), Ui.weight(1f));
        stats.addView(stat(String.valueOf(brain.stat("heard")), "ouviu"), Ui.weight(1f));
        stats.addView(stat(String.valueOf(brain.stat("pranks")), "pegadinhas"), Ui.weight(1f));
        col.addView(stats, Ui.matchWrap(this, 10));

        // conversar
        LinearLayout cr = Ui.row(this);
        final EditText msg = Ui.input(this, "Fale com " + store.robotName() + "…", false);
        msg.setImeOptions(EditorInfo.IME_ACTION_SEND);
        cr.addView(msg, Ui.weight(1f));
        final TextView answer = Ui.text(this, "", 13, Ui.MUTED, false);
        answer.setMaxLines(2);
        answer.setEllipsize(TextUtils.TruncateAt.END);
        final View.OnClickListener send = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = msg.getText().toString().trim();
                if (s.length() == 0) return;
                msg.setText("");
                answer.setVisibility(View.VISIBLE);
                if (RobotService.instance != null) {
                    RobotService.instance.handleTyped(s);
                    answer.setText(store.robotName() + " está respondendo na tela.");
                    return;
                }
                final Router.Reply r = new Router(MainActivity.this).handle(s);
                face.flash(r.mood, 1.5f);
                if (r.work != null) {
                    answer.setText("Pensando…");
                    new Thread(new Runnable() {
                        @Override public void run() {
                            final String out = r.work.run();
                            handler.post(new Runnable() { @Override public void run() { answer.setText(out); } });
                        }
                    }).start();
                    return;
                }
                String sp = r.ai != null ? "Ligue o robô para eu usar o cérebro online." :
                        (r.prank != null ? "Ligue o robô que eu faço a pegadinha!" : r.speech);
                if (r.action != null && r.ai == null) {
                    try { r.action.run(); } catch (Exception ignored) {}
                }
                answer.setText(sp.length() == 0 ? "Feito!" : sp);
            }
        };
        msg.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) { send.onClick(v); return true; }
        });
        LinearLayout.LayoutParams sbp = Ui.lp(Ui.dp(this, 50), Ui.dp(this, 50));
        sbp.leftMargin = Ui.dp(this, 10);
        cr.addView(Ui.iconButton(this, "send", 50, send), sbp);
        col.addView(cr, Ui.matchWrap(this, 10));
        answer.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), 0, 0);
        answer.setVisibility(View.GONE);
        col.addView(answer);

        // permissões pendentes
        int missing = missingPermissions();
        if (missing > 0) {
            LinearLayout pr = Ui.listRow(this, "shield", 0xFFFFE08A, missing == 1 ? "Falta 1 permissão" : "Faltam " + missing + " permissões",
                    "Toque para liberar e ele funcionar 100%", new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            push("Permissões", "Libere para ele funcionar 100%", new Builder() {
                                @Override public View build() { return permissionsCard(); }
                            });
                        }
                    });
            pr.setBackground(Ui.ripple(Ui.glass(this, 20)));
            pr.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8));
            col.addView(pr, Ui.matchWrap(this, 10));
        }
        return col;
    }

    private View stat(String value, String label) {
        LinearLayout c = Ui.column(this);
        c.setGravity(Gravity.CENTER);
        c.addView(Ui.text(this, value, 20, Ui.WHITE, true));
        TextView l = Ui.text(this, label, 11, Ui.MUTED, false);
        l.setPadding(0, Ui.dp(this, 3), 0, 0);
        c.addView(l);
        return c;
    }

    // ---------------- permissões ----------------

    public boolean accessibilityOn() {
        String en = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (en == null) return false;
        ComponentName cn = new ComponentName(this, Hands.class);
        for (String s : en.split(":")) {
            if (s.equalsIgnoreCase(cn.flattenToString()) || s.equalsIgnoreCase(cn.flattenToShortString())) return true;
        }
        return false;
    }

    private boolean granted(String perm) {
        return checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED;
    }

    private boolean batteryOk() {
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        return pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
    }

    private int missingPermissions() {
        int n = 0;
        if (!Settings.canDrawOverlays(this)) n++;
        if (!granted(Manifest.permission.RECORD_AUDIO)) n++;
        if (!granted(Manifest.permission.CAMERA)) n++;
        if (!granted(Manifest.permission.READ_CONTACTS)) n++;
        if (!accessibilityOn()) n++;
        if (!Settings.System.canWrite(this)) n++;
        if (!batteryOk()) n++;
        return n;
    }

    public View permissionsCard() {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 2), Ui.dp(this, 12), Ui.dp(this, 2));
        card.addView(permRow("apps", "Aparecer sobre outros apps", "Para ele ficar na sua tela", Settings.canDrawOverlays(this), new Runnable() {
            @Override public void run() {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("mic", "Microfone", "Para te ouvir", granted(Manifest.permission.RECORD_AUDIO), new Runnable() {
            @Override public void run() { requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_PERMS); }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("camera", "Câmera", "Para enxergar e tirar fotos", granted(Manifest.permission.CAMERA), new Runnable() {
            @Override public void run() { requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERMS); }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("user", "Contatos e ligações", "Para ligar e mandar mensagem", granted(Manifest.permission.READ_CONTACTS), new Runnable() {
            @Override public void run() {
                requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE}, REQ_PERMS);
            }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("robot", "Acessibilidade", "Para ver a tela e tocar nos apps", accessibilityOn(), new Runnable() {
            @Override public void run() { openAccessibility(); }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("gear", "Alterar configurações", "Para brilho e rotação", Settings.System.canWrite(this), new Runnable() {
            @Override public void run() {
                startActivity(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("power", "Rodar sempre", "Para o Android não fechar ele", batteryOk(), new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                }
            }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("bell", "Notificações", "Lembretes e avisos", true, new Runnable() {
            @Override public void run() {
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
        }));
        LinearLayout wrap = Ui.column(this);
        wrap.addView(card);
        return wrap;
    }

    private void openAccessibility() {
        Ui.dialog(this).setTitle("Ativar acessibilidade")
                .setMessage("Na próxima tela, abra \"FlowLabs Me\" e ative.\n\nSe aparecer bloqueado (Android 13+): Configurações › Apps › "
                        + "FlowLabs Me › menu ⋮ › \"Permitir configurações restritas\".\n\n"
                        + "Ele só age quando você pede e nunca dentro dos apps bloqueados (como bancos).")
                .setPositiveButton("Abrir", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) {
                        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                    }
                }).setNegativeButton("Agora não", null).show();
    }

    private View permRow(String icon, String title, String sub, boolean ok, final Runnable fix) {
        LinearLayout r = Ui.listRow(this, icon, Ui.WHITE, title, sub, ok ? null : new View.OnClickListener() {
            @Override public void onClick(View v) { fix.run(); }
        });
        if (ok) {
            ImageView chk = new ImageView(this);
            chk.setImageDrawable(new Icon("check", Ui.OK, Ui.dp(this, 20)));
            r.addView(chk, Ui.lp(Ui.dp(this, 20), Ui.dp(this, 20)));
        }
        return r;
    }

    private void toggleRobot() {
        if (RobotService.instance != null) {
            Store.get(this).put("robot_enabled", false);
            RobotService.stop(this);
            handler.postDelayed(new Runnable() { @Override public void run() { refresh(); } }, 300);
            return;
        }
        if (!Settings.canDrawOverlays(this)) {
            Ui.toast(this, "Primeiro permita aparecer sobre outros apps.");
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            return;
        }
        if (!granted(Manifest.permission.RECORD_AUDIO)) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA,
                    Manifest.permission.READ_CONTACTS, Manifest.permission.CALL_PHONE}, REQ_PERMS);
            return;
        }
        RobotService.start(this);
        handler.postDelayed(new Runnable() { @Override public void run() { refresh(); } }, 400);
        moveTaskToBack(true);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        refresh();
    }

    // ---------------- foto de perfil ----------------

    public void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(Intent.createChooser(i, "Escolha sua foto"), REQ_PHOTO);
        } catch (Exception e) {
            Ui.toast(this, "Não achei um app de galeria.");
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_PHOTO || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            InputStream in = getContentResolver().openInputStream(data.getData());
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeStream(in, null, o);
            in.close();
            int sample = 1;
            while (Math.min(o.outWidth, o.outHeight) / (sample * 2) >= 400) sample *= 2;
            o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            in = getContentResolver().openInputStream(data.getData());
            Bitmap b = BitmapFactory.decodeStream(in, null, o);
            in.close();
            if (b == null) throw new Exception("foto inválida");
            int s = Math.min(b.getWidth(), b.getHeight());
            Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - s) / 2, (b.getHeight() - s) / 2, s, s);
            Bitmap out = Bitmap.createScaledBitmap(sq, 360, 360, true);
            FileOutputStream fo = new FileOutputStream(Accounts.get(this).photo());
            out.compress(Bitmap.CompressFormat.PNG, 100, fo);
            fo.close();
            Ui.toast(this, "Foto atualizada!");
            refresh();
        } catch (Exception e) {
            Ui.toast(this, "Não consegui usar essa foto.");
        }
    }

    public static void notifyRobot() {
        if (RobotService.instance != null) RobotService.instance.refreshLook();
    }
}
