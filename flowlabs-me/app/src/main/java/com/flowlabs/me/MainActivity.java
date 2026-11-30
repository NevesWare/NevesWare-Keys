package com.flowlabs.me;

import android.Manifest;
import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** Tela principal com as abas Início, Visual, Cérebro e Conta. */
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

    /** Uma subpágina empilhada (com botão voltar). */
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
        FrameLayout root = new FrameLayout(this);
        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));

        nav = Ui.row(this);
        nav.setBackground(Ui.glass(this, 32));
        nav.getBackground().setTint(0xE61A1A1D);
        nav.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        nav.setElevation(Ui.dp(this, 8));
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        int m = Ui.dp(this, 16);
        np.setMargins(m, 0, m, Ui.dp(this, 14));
        root.addView(nav, np);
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
        if (stack.isEmpty() && tab == 0) show();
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
            LinearLayout item = Ui.column(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
            if (i == tab) {
                item.setBackground(Ui.glass(this, 24));
            }
            ImageView iv = new ImageView(this);
            iv.setImageDrawable(new Icon(TAB_ICONS[i], i == tab ? Ui.WHITE : Ui.MUTED, Ui.dp(this, 24)));
            item.addView(iv, Ui.lp(Ui.dp(this, 24), Ui.dp(this, 24)));
            TextView t = Ui.text(this, TAB_NAMES[i], 12, i == tab ? Ui.WHITE : Ui.MUTED, i == tab);
            t.setPadding(0, Ui.dp(this, 3), 0, 0);
            item.addView(t);
            item.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { setTab(idx); }
            });
            nav.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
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

    /** Reconstrói a tela atual mantendo a rolagem. */
    public void refresh() {
        int y = 0;
        if (content.getChildCount() > 0 && content.getChildAt(0) instanceof ScrollView) y = content.getChildAt(0).getScrollY();
        show();
        final int sy = y;
        if (content.getChildCount() > 0) {
            final View v = content.getChildAt(0);
            v.post(new Runnable() { @Override public void run() { v.scrollTo(0, sy); } });
        }
    }

    private void show() {
        content.removeAllViews();
        nav.setVisibility(stack.isEmpty() ? View.VISIBLE : View.GONE);
        LinearLayout col = Ui.column(this);
        int p = Ui.dp(this, 20);
        col.setPadding(p, Ui.dp(this, 44), p, Ui.dp(this, stack.isEmpty() ? 120 : 40));
        if (!stack.isEmpty()) {
            Page pg = stack.get(stack.size() - 1);
            col.addView(header(pg.title, pg.sub));
            col.addView(pg.builder.build());
        } else if (tab == 0) {
            home(col);
        } else if (tab == 1) {
            col.addView(header("Visual", "Olhos, boca, cores e acessórios"));
            col.addView(RobotPages.visual(this));
        } else if (tab == 2) {
            col.addView(header("Cérebro", "Personalidade, memória e IA"));
            col.addView(BrainPages.brain(this));
        } else {
            col.addView(header("Conta", "Seu perfil e configurações"));
            col.addView(AccountPages.account(this));
        }
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(col);
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));
    }

    private View header(String title, String sub) {
        LinearLayout r = Ui.row(this);
        r.setPadding(0, 0, 0, Ui.dp(this, 8));
        if (!stack.isEmpty()) {
            View back = Ui.iconButton(this, "back", 52, new View.OnClickListener() {
                @Override public void onClick(View v) { pop(); }
            });
            r.addView(back);
        }
        LinearLayout col = Ui.column(this);
        col.setPadding(stack.isEmpty() ? Ui.dp(this, 4) : Ui.dp(this, 16), 0, 0, 0);
        TextView t = Ui.text(this, title, stack.isEmpty() ? 30 : 24, Ui.WHITE, true);
        col.addView(t);
        if (sub != null) col.addView(Ui.subtitle(this, sub));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    // ---------------- aba Início ----------------

    private void home(LinearLayout col) {
        final Accounts acc = Accounts.get(this);
        final Store store = Store.get(this);
        LinearLayout head = Ui.row(this);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        head.addView(logo, Ui.lp(Ui.dp(this, 48), Ui.dp(this, 48)));
        LinearLayout hc = Ui.column(this);
        hc.setPadding(Ui.dp(this, 14), 0, 0, 0);
        hc.addView(Ui.text(this, "FlowLabs Me", 24, Ui.WHITE, true));
        hc.addView(Ui.subtitle(this, "Olá, " + acc.current()));
        head.addView(hc, new LinearLayout.LayoutParams(0, -2, 1f));
        Avatar av = new Avatar(this);
        av.load(acc.photo(), acc.current());
        av.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { setTab(3); }
        });
        head.addView(av, Ui.lp(Ui.dp(this, 50), Ui.dp(this, 50)));
        col.addView(head);

        // cartão do robô
        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        final FaceView face = new FaceView(this);
        face.applyConfig(store);
        face.autoSleep = false;
        face.setMood(MoodEngine.get(this).restingMood());
        face.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { face.boop(); }
        });
        hero.addView(face, new LinearLayout.LayoutParams(-1, Ui.dp(this, 210)));
        boolean on = RobotService.instance != null;
        TextView name = Ui.text(this, store.robotName(), 22, Ui.WHITE, true);
        name.setGravity(Gravity.CENTER);
        hero.addView(name);
        TextView status = Ui.text(this, (on ? "● Ativo na sua tela" : "○ Desligado") + "  ·  Humor: " + MoodEngine.get(this).describe(), 14,
                on ? Ui.OK : Ui.MUTED, false);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 16));
        hero.addView(status);
        hero.addView(Ui.primary(this, on ? "Desligar robô" : "Ligar robô", new View.OnClickListener() {
            @Override public void onClick(View v) { toggleRobot(); }
        }), Ui.matchWrap(this, 0));
        col.addView(hero, Ui.matchWrap(this, 22));

        // números
        Brain brain = Brain.get(this);
        long days = Math.max(1, (System.currentTimeMillis() - brain.born()) / 86400000L + 1);
        LinearLayout grid1 = Ui.row(this);
        grid1.addView(stat(String.valueOf(brain.learnedCount()), "coisas aprendidas"), new LinearLayout.LayoutParams(0, -2, 1f));
        View g1 = new View(this);
        grid1.addView(g1, Ui.lp(Ui.dp(this, 12), 1));
        grid1.addView(stat(String.valueOf(days), days == 1 ? "dia juntos" : "dias juntos"), new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(grid1, Ui.matchWrap(this, 12));
        LinearLayout grid2 = Ui.row(this);
        grid2.addView(stat(String.valueOf(brain.stat("heard")), "frases ouvidas"), new LinearLayout.LayoutParams(0, -2, 1f));
        View g2 = new View(this);
        grid2.addView(g2, Ui.lp(Ui.dp(this, 12), 1));
        grid2.addView(stat(String.valueOf(brain.stat("pranks")), "pegadinhas"), new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(grid2, Ui.matchWrap(this, 12));

        // conversar por texto
        col.addView(Ui.section(this, "Fale com ele"));
        LinearLayout chat = Ui.card(this);
        final TextView answer = Ui.text(this, on ? "Escreva aqui ou toque no robô na tela para falar." :
                "Escreva aqui para testar. Ligue o robô para ele responder falando.", 14, Ui.MUTED, false);
        LinearLayout cr = Ui.row(this);
        final EditText msg = Ui.input(this, "Ex.: abre o WhatsApp", false);
        msg.setImeOptions(EditorInfo.IME_ACTION_SEND);
        cr.addView(msg, new LinearLayout.LayoutParams(0, -2, 1f));
        final View.OnClickListener send = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String s = msg.getText().toString().trim();
                if (s.length() == 0) return;
                msg.setText("");
                if (RobotService.instance != null) {
                    RobotService.instance.handleTyped(s);
                    answer.setText("Você: " + s + "\n(" + store.robotName() + " está respondendo na tela)");
                } else {
                    Router.Reply r = new Router(MainActivity.this).handle(s);
                    String sp = r.ai != null ? "Ligue o robô para eu usar o cérebro online." :
                            (r.prank != null ? "Ligue o robô que eu faço a pegadinha!" : r.speech);
                    if (r.action != null && r.ai == null) {
                        try { r.action.run(); } catch (Exception ignored) {}
                    }
                    answer.setText("Você: " + s + "\n" + store.robotName() + ": " + (sp.length() == 0 ? "Feito!" : sp));
                    face.flash(r.mood, 1.5f);
                }
            }
        };
        msg.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int id, android.view.KeyEvent e) { send.onClick(v); return true; }
        });
        LinearLayout.LayoutParams sbp = Ui.lp(Ui.dp(this, 56), Ui.dp(this, 56));
        sbp.leftMargin = Ui.dp(this, 10);
        cr.addView(Ui.iconButton(this, "send", 56, send), sbp);
        chat.addView(cr);
        answer.setPadding(Ui.dp(this, 4), Ui.dp(this, 12), 0, 0);
        chat.addView(answer);
        col.addView(chat);

        col.addView(Ui.section(this, "Permissões"));
        col.addView(permissionsCard());
    }

    private View stat(String value, String label) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));
        c.addView(Ui.text(this, value, 26, Ui.WHITE, true));
        c.addView(Ui.text(this, label, 13, Ui.MUTED, false));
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

    public View permissionsCard() {
        LinearLayout card = Ui.card(this);
        card.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
        boolean overlay = Settings.canDrawOverlays(this);
        boolean mic = granted(Manifest.permission.RECORD_AUDIO);
        boolean cam = granted(Manifest.permission.CAMERA);
        boolean accOn = accessibilityOn();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean bat = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());

        card.addView(permRow("apps", "Aparecer sobre outros apps", "Para ele ficar na sua tela", overlay, new Runnable() {
            @Override public void run() {
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName())));
            }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("mic", "Microfone", "Para te ouvir", mic, new Runnable() {
            @Override public void run() { requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_PERMS); }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("camera", "Câmera", "Para enxergar e tirar fotos", cam, new Runnable() {
            @Override public void run() { requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_PERMS); }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("robot", "Acessibilidade", "Para ver a tela e tocar nos apps", accOn, new Runnable() {
            @Override public void run() { openAccessibility(); }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("power", "Rodar sempre em segundo plano", "Para o Android não fechar ele", bat, new Runnable() {
            @Override public void run() {
                try {
                    startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                }
            }
        }));
        card.addView(Ui.divider(this));
        card.addView(permRow("bell", "Notificações", "Para lembretes e avisos", true, new Runnable() {
            @Override public void run() {
                startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
            }
        }));
        return card;
    }

    private void openAccessibility() {
        Ui.dialog(this).setTitle("Ativar acessibilidade")
                .setMessage("Na próxima tela, abra \"FlowLabs Me\" e ative.\n\nSe aparecer bloqueado (Android 13+): vá em Configurações › Apps › "
                        + "FlowLabs Me › menu ⋮ › \"Permitir configurações restritas\" e tente de novo.\n\n"
                        + "O robô só age quando você pede, e nunca dentro dos apps bloqueados (como bancos).")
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
            chk.setImageDrawable(new Icon("check", Ui.OK, Ui.dp(this, 22)));
            r.addView(chk, Ui.lp(Ui.dp(this, 22), Ui.dp(this, 22)));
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
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA}, REQ_PERMS);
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

    public ViewGroup.LayoutParams full() {
        return new LinearLayout.LayoutParams(-1, -2);
    }
}
