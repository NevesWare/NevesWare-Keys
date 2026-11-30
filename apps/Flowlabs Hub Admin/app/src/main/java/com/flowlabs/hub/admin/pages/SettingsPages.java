package com.flowlabs.hub.admin.pages;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.Brand;
import com.flowlabs.hub.admin.Flavor;
import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.AppConfig;
import com.flowlabs.hub.admin.core.Models.Txn;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.Avatar;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;
import java.util.Locale;

/** Subpáginas de Ajustes. */
public final class SettingsPages {
    private SettingsPages() {}

    /** Salva o usuário atual no backend e recarrega a página. */
    static void saveUser(final com.flowlabs.hub.admin.MainActivity host, final User u, final String okMsg) {
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().updateUser(u); return true; }
            @Override public void ok(Boolean v) { UI.toast(host, okMsg); host.refreshUser(host.reloader()); }
            @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); host.refreshUser(null); }
        });
    }

    // =================================================================== Perfil

    public static class Profile extends Page {
        private static final int PICK = 701;

        @Override public String title() { return "Perfil"; }

        @Override public View build() {
            User u = Hub.user();
            LinearLayout root = UI.vbox(host);
            View.OnClickListener pick = new View.OnClickListener() { @Override public void onClick(View v) { pick(); } };

            LinearLayout top = UI.card(host);
            top.setGravity(Gravity.CENTER_HORIZONTAL);
            Avatar av = new Avatar(host).set(u.nick, u.avatarPath);
            av.setLayoutParams(UI.lp(UI.dp(host, 104), UI.dp(host, 104)));
            av.setOnClickListener(pick);
            top.addView(av);
            UI.popIn(av);
            TextView n = UI.h2(host, u.nick);
            n.setPadding(0, UI.dp(host, 12), 0, 0);
            top.addView(n);
            top.addView(UI.caption(host, "Membro desde " + UI.date(u.createdAt).substring(0, 10)));
            LinearLayout br = UI.hbox(host);
            br.setPadding(0, UI.dp(host, 14), 0, 0);
            LinearLayout ch = UI.button(host, "Alterar foto", "image", 1, pick);
            ch.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            br.addView(ch);
            if (u.avatarPath != null && !u.avatarPath.isEmpty()) {
                LinearLayout rm = UI.button(host, "Remover", "trash", 2, new View.OnClickListener() {
                    @Override public void onClick(View v) { savePhoto(""); }
                });
                rm.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
                br.addView(rm);
            }
            top.addView(br);
            root.addView(top);

            LinearLayout form = UI.card(host);
            final EditText nick = UI.input(host, "Nick", false);
            nick.setText(u.nick);
            final EditText bio = UI.area(host, "Bio (opcional)", 3);
            bio.setText(u.bio);
            form.addView(UI.labeled(host, "Nick", nick));
            form.addView(UI.labeled(host, "Bio", bio));
            form.addView(UI.button(host, "Salvar perfil", "check", 0, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String nn = nick.getText().toString().trim();
                    if (nn.length() < 3) { UI.toast(host, "O nick precisa ter pelo menos 3 caracteres"); return; }
                    User c = Hub.user();
                    c.nick = nn;
                    c.bio = bio.getText().toString().trim();
                    saveUser(host, c, "Perfil salvo!");
                }
            }));
            root.addView(form);
            return root;
        }

        private void pick() {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            try { host.startActivityForResult(Intent.createChooser(i, "Escolha uma foto"), PICK); }
            catch (Exception e) { UI.toast(host, "Nenhum app de galeria encontrado"); }
        }

        @Override public void onResult(int req, int res, Intent data) {
            if (req != PICK || res != Activity.RESULT_OK || data == null || data.getData() == null) return;
            final Uri uri = data.getData();
            final Context c = host.getApplicationContext();
            final String uid = Hub.user().id;
            Async.run(new Async.Job<String>() {
                @Override public String run() throws Exception {
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inJustDecodeBounds = true;
                    InputStream in = c.getContentResolver().openInputStream(uri);
                    try { BitmapFactory.decodeStream(in, null, o); } finally { if (in != null) in.close(); }
                    int sample = 1;
                    while (Math.max(o.outWidth, o.outHeight) / (sample * 2) >= 512) sample *= 2;
                    BitmapFactory.Options o2 = new BitmapFactory.Options();
                    o2.inSampleSize = sample;
                    Bitmap b;
                    in = c.getContentResolver().openInputStream(uri);
                    try { b = BitmapFactory.decodeStream(in, null, o2); } finally { if (in != null) in.close(); }
                    if (b == null) throw new Exception("Imagem inválida");
                    int side = Math.min(b.getWidth(), b.getHeight());
                    Bitmap sq = Bitmap.createBitmap(b, (b.getWidth() - side) / 2, (b.getHeight() - side) / 2, side, side);
                    Bitmap out = Bitmap.createScaledBitmap(sq, 384, 384, true);
                    File dir = new File(c.getFilesDir(), "avatars");
                    if (!dir.exists() && !dir.mkdirs()) throw new Exception("Sem espaço para salvar a foto");
                    File f = new File(dir, uid + "_" + System.currentTimeMillis() + ".jpg");
                    FileOutputStream fo = new FileOutputStream(f);
                    try { out.compress(Bitmap.CompressFormat.JPEG, 88, fo); } finally { fo.close(); }
                    return f.getAbsolutePath();
                }
                @Override public void ok(String path) { savePhoto(path); }
                @Override public void err(Exception e) { UI.alert(host, "Não foi possível usar a foto", Async.msg(e)); }
            });
        }

        private void savePhoto(final String path) {
            final User u = Hub.user();
            final String old = u.avatarPath;
            u.avatarPath = path;
            Async.run(new Async.Job<Boolean>() {
                @Override public Boolean run() throws Exception {
                    Hub.api().updateUser(u);
                    if (old != null && !old.isEmpty() && !old.equals(path)) //noinspection ResultOfMethodCallIgnored
                        new File(old).delete();
                    return true;
                }
                @Override public void ok(Boolean v) {
                    UI.toast(host, path.isEmpty() ? "Foto removida" : "Foto atualizada!");
                    host.refreshUser(host.reloader());
                }
            });
        }
    }

    // =================================================================== Conta

    public static class Account extends Page {
        @Override public String title() { return "Conta e segurança"; }

        @Override public View build() {
            final User u = Hub.user();
            LinearLayout root = UI.vbox(host);
            LinearLayout info = UI.card(host);
            info.addView(infoRow("ID da conta", u.id));
            info.addView(infoRow("Nick", u.nick));
            info.addView(infoRow("E-mail", u.email == null || u.email.isEmpty() ? "—" : u.email));
            info.addView(infoRow("Cargo", UI.roleLabel(u.role)));
            if (u.vipUntil > 0) info.addView(infoRow("VIP até", UI.date(u.vipUntil)));
            info.addView(infoRow("Criada em", UI.date(u.createdAt)));
            root.addView(info);

            root.addView(UI.section(host, "Segurança"));
            LinearLayout sec = UI.card(host);
            sec.addView(UI.row(host, "globe", "Alterar e-mail", null, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.prompt(host, "Alterar e-mail", new String[]{"Novo e-mail"}, new String[]{u.email}, null, "Salvar", new UI.OnTexts() {
                        @Override public void on(String[] r) {
                            String em = r[0].trim();
                            if (!em.isEmpty() && !android.util.Patterns.EMAIL_ADDRESS.matcher(em).matches()) { UI.toast(host, "E-mail inválido"); return; }
                            User c = Hub.user();
                            c.email = em;
                            saveUser(host, c, "E-mail atualizado");
                        }
                    });
                }
            }));
            sec.addView(UI.row(host, "key", "Alterar senha", null, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.prompt(host, "Alterar senha", new String[]{"Senha atual", "Nova senha", "Confirmar nova senha"}, null, null, "Alterar", new UI.OnTexts() {
                        @Override public void on(final String[] r) {
                            if (!r[1].equals(r[2])) { UI.toast(host, "As senhas não conferem"); return; }
                            final String id = Hub.user().id;
                            Async.run(new Async.Job<Boolean>() {
                                @Override public Boolean run() throws Exception {
                                    if (!Hub.api().checkPassword(id, r[0])) throw new Exception("Senha atual incorreta");
                                    Hub.api().setPassword(id, r[1]);
                                    return true;
                                }
                                @Override public void ok(Boolean x) { UI.toast(host, "Senha alterada!"); }
                                @Override public void err(Exception e) { UI.alert(host, "Ops", Async.msg(e)); }
                            });
                        }
                    });
                }
            }));
            sec.addView(UI.toggleRow(host, "check", "Manter conectado", "Entrar automaticamente ao abrir o app", Prefs.remember(), new UI.OnBool() {
                @Override public void on(boolean on) {
                    Prefs.remember(on);
                    Prefs.sessionUserId(on ? Hub.user().id : null);
                }
            }));
            root.addView(sec);

            root.addView(UI.section(host, "Zona de perigo"));
            LinearLayout dz = UI.card(host);
            dz.addView(UI.row(host, "trash", "Excluir conta", "Em breve — fale com o suporte", new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.alert(host, "Excluir conta", "Em breve. Por enquanto, abra um ticket no Suporte pedindo a exclusão.");
                }
            }));
            root.addView(dz);
            return root;
        }

        private View infoRow(String k, String v) {
            LinearLayout r = UI.hbox(host);
            r.setPadding(UI.dp(host, 4), UI.dp(host, 7), UI.dp(host, 4), UI.dp(host, 7));
            TextView kt = UI.caption(host, k);
            kt.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            r.addView(kt);
            TextView vt = UI.text(host, v, 14, Theme.text, true);
            vt.setTextIsSelectable(true);
            r.addView(vt);
            return r;
        }
    }

    // =================================================================== Carteira

    public static class Wallet extends Page {
        @Override public String title() { return "Carteira"; }

        @Override public View build() {
            User u = Hub.user();
            LinearLayout root = UI.vbox(host);
            LinearLayout card = UI.card(host);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    new int[]{Theme.alpha(Theme.accent, 0.85f), Theme.alpha(Theme.accent2, 0.75f)});
            g.setCornerRadius(UI.dp(host, 24));
            card.setBackground(g);
            card.addView(UI.text(host, "Saldo disponível", 13.5f, 0xDDFFFFFF, true));
            LinearLayout b = UI.hbox(host);
            b.setPadding(0, UI.dp(host, 6), 0, UI.dp(host, 14));
            b.addView(UI.icon(host, "coin", 0xFFFFFFFF, 26));
            TextView v = UI.text(host, UI.coins(u.balance) + " FC", 30, 0xFFFFFFFF, true);
            v.setPadding(UI.dp(host, 10), 0, 0, 0);
            b.addView(v);
            card.addView(b);
            LinearLayout btns = UI.hbox(host);
            LinearLayout code = white(UI.button(host, "Resgatar código", "key", 1, new View.OnClickListener() {
                @Override public void onClick(View x) { Cards.redeem(host, host.reloader()); }
            }));
            code.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            LinearLayout daily = white(UI.button(host, "Diária", "sparkle", 1, new View.OnClickListener() {
                @Override public void onClick(View x) { Cards.daily(host, host.reloader()); }
            }));
            daily.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 0.8f), host, 10, 0, 0, 0));
            btns.addView(code);
            btns.addView(daily);
            card.addView(btns);
            card.addView(UI.space(host, 10));
            card.addView(white(UI.button(host, "Comprar Flow Coins (em breve)", "plus", 1, new View.OnClickListener() {
                @Override public void onClick(View x) { UI.alert(host, "Comprar moedas", "Os pacotes de Flow Coins chegam em breve!"); }
            })));
            root.addView(card);

            root.addView(UI.section(host, "Histórico"));
            final LinearLayout list = UI.card(host);
            root.addView(list);
            final String uid = u.id;
            Async.run(new Async.Job<List<Txn>>() {
                @Override public List<Txn> run() throws Exception { return Hub.api().transactions(uid); }
                @Override public void ok(List<Txn> ts) {
                    if (ts.isEmpty()) list.addView(UI.caption(host, "Nenhuma movimentação."));
                    for (Txn t : ts) list.addView(Cards.txn(host, t));
                }
            });
            return root;
        }

        private LinearLayout white(LinearLayout b) {
            b.setBackground(UI.ripple(host, UI.solid(host, 0x33FFFFFF, 16), 16));
            ((Icon) b.getChildAt(0)).setColor(0xFFFFFFFF);
            TextView t = (TextView) b.getChildAt(1);
            t.setTextColor(0xFFFFFFFF);
            t.setTextSize(13.5f);
            return b;
        }
    }

    // =================================================================== Aparência

    public static class Appearance extends Page {
        @Override public String title() { return "Aparência"; }

        @Override public View build() {
            LinearLayout root = UI.vbox(host);

            root.addView(UI.section(host, "Tema"));
            final String[] keys = {Prefs.THEME_DARK, Prefs.THEME_LIGHT, Prefs.THEME_AMOLED};
            int sel = 0;
            for (int i = 0; i < keys.length; i++) if (keys[i].equals(Prefs.theme())) sel = i;
            root.addView(UI.segmented(host, new String[]{"Escuro", "Claro", "AMOLED"}, sel, new UI.OnIndex() {
                @Override public void on(int i) { Prefs.theme(keys[i]); host.rebuild(); }
            }));

            root.addView(UI.section(host, "Cor de destaque"));
            LinearLayout sw = UI.card(host);
            LinearLayout row = null;
            int per = host.wide() ? 8 : 4;
            for (int i = 0; i < Theme.ACCENTS.length; i++) {
                if (i % per == 0) { row = UI.hbox(host); row.setPadding(0, UI.dp(host, 4), 0, UI.dp(host, 4)); sw.addView(row); }
                final int idx = i;
                LinearLayout cell = UI.vbox(host);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                cell.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                FrameLayout dot = new FrameLayout(host);
                GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                        new int[]{Theme.ACCENTS[i], Theme.shiftHue(Theme.ACCENTS[i], 38f)});
                d.setShape(GradientDrawable.OVAL);
                if (i == Prefs.accent()) d.setStroke(UI.dp(host, 3), Theme.text);
                dot.setBackground(d);
                if (i == Prefs.accent()) {
                    dot.addView(UI.icon(host, "check", 0xFFFFFFFF, 20), new FrameLayout.LayoutParams(UI.dp(host, 20), UI.dp(host, 20), Gravity.CENTER));
                }
                cell.addView(dot, UI.lp(UI.dp(host, 44), UI.dp(host, 44)));
                TextView l = UI.caption(host, Theme.ACCENT_NAMES[i]);
                l.setPadding(0, UI.dp(host, 4), 0, 0);
                cell.addView(l);
                cell.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { Prefs.accent(idx); host.rebuild(); }
                });
                row.addView(cell);
            }
            root.addView(sw);

            root.addView(UI.section(host, "Efeito vidro"));
            LinearLayout gl = UI.card(host);
            gl.addView(UI.sliderRow(host, "Intensidade do vidro", 0, 100, Prefs.glassLevel(), "%", new UI.OnIndex() {
                @Override public void on(int v) { Prefs.glassLevel(v); host.rebuild(); }
            }));
            boolean blurOk = Build.VERSION.SDK_INT >= 31;
            gl.addView(UI.toggleRow(host, "layers", "Desfoque do fundo", blurOk ? "Fundo mais suave (Android 12+)" : "Requer Android 12 ou superior",
                    Prefs.glassBlur() && blurOk, new UI.OnBool() {
                        @Override public void on(boolean on) { Prefs.glassBlur(on); host.rebuild(); }
                    }));
            gl.addView(UI.toggleRow(host, "sliders", "Modo compacto", "Menos espaço entre os elementos", Prefs.compactMode(), new UI.OnBool() {
                @Override public void on(boolean on) { Prefs.compactMode(on); host.rebuild(); }
            }));
            root.addView(gl);

            root.addView(UI.section(host, "Prévia"));
            LinearLayout pv = UI.card(host);
            pv.addView(UI.h3(host, Flavor.APP_NAME));
            pv.addView(UI.body(host, "É assim que os cartões e botões vão ficar."));
            pv.addView(UI.space(host, 12));
            pv.addView(UI.button(host, "Botão principal", "sparkle", 0, null));
            pv.addView(UI.space(host, 8));
            pv.addView(UI.button(host, "Botão vidro", null, 1, null));
            root.addView(pv);

            root.addView(UI.space(host, 4));
            root.addView(UI.button(host, "Restaurar aparência padrão", "refresh", 1, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Prefs.theme(Prefs.THEME_DARK); Prefs.accent(0); Prefs.glassLevel(55); Prefs.compactMode(false);
                    host.rebuild();
                }
            }));
            return root;
        }
    }

    // =================================================================== Animações

    public static class Animations extends Page {
        @Override public String title() { return "Animações"; }

        @Override public View build() {
            LinearLayout root = UI.vbox(host);
            LinearLayout c = UI.card(host);
            c.addView(UI.toggleRow(host, "sparkle", "Animações da interface", "Transições, entradas e toques", Prefs.animations(), new UI.OnBool() {
                @Override public void on(boolean on) { Prefs.animations(on); host.rebuild(); }
            }));
            c.addView(UI.toggleRow(host, "layers", "Fundo animado", "Bolhas de cor em movimento", Prefs.animatedBackground(), new UI.OnBool() {
                @Override public void on(boolean on) { Prefs.animatedBackground(on); host.rebuild(); }
            }));
            c.addView(UI.sliderRow(host, "Velocidade", 50, 200, Prefs.animSpeed(), "%", new UI.OnIndex() {
                @Override public void on(int v) { Prefs.animSpeed(v); host.reload(); }
            }));
            root.addView(c);

            root.addView(UI.section(host, "Testar"));
            LinearLayout t = UI.card(host);
            final View box = UI.iconTile(host, "bolt", Theme.accent, 64);
            LinearLayout center = UI.vbox(host);
            center.setGravity(Gravity.CENTER_HORIZONTAL);
            center.setPadding(0, UI.dp(host, 8), 0, UI.dp(host, 16));
            center.addView(box);
            t.addView(center);
            LinearLayout r = UI.hbox(host);
            LinearLayout a = UI.button(host, "Pulo", null, 1, new View.OnClickListener() {
                @Override public void onClick(View v) { UI.popIn(box); }
            });
            a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            LinearLayout b = UI.button(host, "Tremer", null, 1, new View.OnClickListener() {
                @Override public void onClick(View v) { UI.shake(box); }
            });
            b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
            LinearLayout d = UI.button(host, "Entrada", null, 1, new View.OnClickListener() {
                @Override public void onClick(View v) { UI.animateIn(box, 0); }
            });
            d.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 8, 0, 0, 0));
            r.addView(a); r.addView(b); r.addView(d);
            t.addView(r);
            if (!Prefs.animations()) t.addView(UI.caption(host, "As animações estão desativadas."));
            root.addView(t);
            return root;
        }
    }

    // =================================================================== Tela / área de trabalho

    public static class Display extends Page {
        @Override public String title() { return "Tela e área de trabalho"; }

        @Override public View build() {
            LinearLayout root = UI.vbox(host);
            root.addView(UI.section(host, "Orientação"));
            final String[] keys = {Prefs.ORIENT_AUTO, Prefs.ORIENT_PORTRAIT, Prefs.ORIENT_LANDSCAPE};
            int sel = 0;
            for (int i = 0; i < keys.length; i++) if (keys[i].equals(Prefs.orientation())) sel = i;
            View seg = UI.segmented(host, new String[]{"Automática", "Retrato", "Paisagem"}, sel, new UI.OnIndex() {
                @Override public void on(int i) {
                    Prefs.orientation(keys[i]);
                    host.applyOrientation();
                    host.reload();
                }
            });
            if (Prefs.desktopMode()) seg.setAlpha(0.5f);
            root.addView(seg);
            if (Prefs.desktopMode()) {
                TextView n = UI.caption(host, "No modo área de trabalho a tela fica sempre em paisagem.");
                n.setPadding(UI.dp(host, 4), UI.dp(host, 6), 0, 0);
                root.addView(n);
            }

            root.addView(UI.section(host, "Modo área de trabalho"));
            LinearLayout dm = UI.card(host);
            dm.addView(UI.toggleRow(host, "monitor", "Ativar modo área de trabalho",
                    "Menu lateral com nomes, layout em colunas e tela em paisagem — ideal para tablets, DeX e monitores",
                    Prefs.desktopMode(), new UI.OnBool() {
                        @Override public void on(boolean on) { Prefs.desktopMode(on); host.rebuild(); }
                    }));
            root.addView(dm);

            root.addView(UI.section(host, "Informações da tela"));
            android.content.res.Configuration cf = host.getResources().getConfiguration();
            LinearLayout info = UI.card(host);
            info.addView(UI.body(host, "Tamanho: " + cf.screenWidthDp + " × " + cf.screenHeightDp + " dp"));
            info.addView(UI.body(host, "Orientação atual: " + (cf.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE ? "paisagem" : "retrato")));
            info.addView(UI.body(host, "Layout em uso: " + (Prefs.desktopMode() ? "área de trabalho" : host.wide() ? "largo (menu lateral)" : "celular (barra inferior)")));
            root.addView(info);
            return root;
        }
    }

    // =================================================================== Compatibilidade

    public static class Compat extends Page {
        @Override public String title() { return "Compatibilidade"; }

        @Override public View build() {
            LinearLayout root = UI.vbox(host);
            DeviceInfo d = DeviceInfo.read(host);
            int score = d.score();

            LinearLayout sum = UI.card(host);
            LinearLayout sr = UI.hbox(host);
            int col = score >= 80 ? Theme.success : score >= 55 ? Theme.warn : Theme.danger;
            sr.addView(UI.iconTile(host, score >= 80 ? "check" : "info", col, 56));
            LinearLayout st = UI.vbox(host);
            st.setPadding(UI.dp(host, 14), 0, 0, 0);
            st.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            st.addView(UI.h2(host, score >= 80 ? "Totalmente compatível" : score >= 55 ? "Compatível com ajustes" : "Desempenho limitado"));
            st.addView(UI.caption(host, "Pontuação do aparelho: " + score + "/100"));
            sr.addView(st);
            sum.addView(sr);
            sum.addView(UI.space(host, 14));
            sum.addView(UI.button(host, "Otimizar automaticamente", "bolt", 0, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    String r = autoOptimize(host, true);
                    UI.toast(host, r == null ? "Seu aparelho já está com as melhores configurações" : r);
                    host.rebuild();
                }
            }));
            root.addView(sum);
            UI.animateIn(sum, 0);

            root.addView(UI.section(host, "Verificações"));
            LinearLayout chk = UI.card(host);
            chk.addView(check("Versão do Android", "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")", Build.VERSION.SDK_INT >= 28 ? 2 : 1));
            chk.addView(check("Memória RAM", String.format(Locale.ROOT, "%.1f GB", d.ramGb), d.ramGb >= 3.5 ? 2 : d.ramGb >= 2 ? 1 : 0));
            chk.addView(check("Desfoque (blur)", Build.VERSION.SDK_INT >= 31 ? "Suportado" : "Não suportado (Android 12+)", Build.VERSION.SDK_INT >= 31 ? 2 : 1));
            chk.addView(check("Arquitetura", d.abi + (d.is64 ? " • 64 bits" : " • 32 bits"), d.is64 ? 2 : 1));
            chk.addView(check("Tela", d.widthDp + "×" + d.heightDp + " dp • " + d.dpi + " dpi", d.widthDp >= 320 ? 2 : 1));
            chk.addView(check("Taxa de atualização", Math.round(d.refresh) + " Hz", d.refresh >= 59 ? 2 : 1));
            chk.addView(check("Animações do sistema", d.animScale == 0 ? "Desativadas no sistema" : d.animScale + "x", d.animScale == 0 ? 1 : 2));
            chk.addView(check("Memória do aparelho", d.lowRam ? "Aparelho de baixa memória" : "Normal", d.lowRam ? 0 : 2));
            chk.addView(check("Armazenamento livre", String.format(Locale.ROOT, "%.1f GB", d.freeGb), d.freeGb >= 1 ? 2 : d.freeGb >= 0.3 ? 1 : 0));
            root.addView(chk);

            root.addView(UI.section(host, "Aparelho"));
            LinearLayout dev = UI.card(host);
            dev.addView(UI.body(host, Build.MANUFACTURER + " " + Build.MODEL));
            dev.addView(UI.caption(host, "Build " + Build.DISPLAY));
            root.addView(dev);
            return root;
        }

        private View check(String title, String value, int level) {
            LinearLayout r = UI.hbox(host);
            r.setPadding(UI.dp(host, 4), UI.dp(host, 8), UI.dp(host, 4), UI.dp(host, 8));
            int col = level == 2 ? Theme.success : level == 1 ? Theme.warn : Theme.danger;
            r.addView(UI.icon(host, level == 2 ? "check" : "info", col, 20));
            LinearLayout t = UI.vbox(host);
            t.setPadding(UI.dp(host, 12), 0, 0, 0);
            t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            t.addView(UI.text(host, title, 14.5f, Theme.text, true));
            t.addView(UI.caption(host, value));
            r.addView(t);
            r.addView(UI.pill(host, level == 2 ? "OK" : level == 1 ? "PARCIAL" : "BAIXO", col));
            return r;
        }
    }

    /** Informações do aparelho usadas na compatibilidade. */
    public static class DeviceInfo {
        public double ramGb, freeGb; public boolean lowRam, is64; public String abi;
        public int widthDp, heightDp, dpi; public float refresh, animScale;

        public static DeviceInfo read(Activity a) {
            DeviceInfo d = new DeviceInfo();
            ActivityManager am = (ActivityManager) a.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) { am.getMemoryInfo(mi); d.lowRam = am.isLowRamDevice(); }
            d.ramGb = mi.totalMem / 1024.0 / 1024.0 / 1024.0;
            d.freeGb = a.getFilesDir().getUsableSpace() / 1024.0 / 1024.0 / 1024.0;
            d.abi = Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?";
            d.is64 = Build.SUPPORTED_64_BIT_ABIS.length > 0;
            DisplayMetrics dm = a.getResources().getDisplayMetrics();
            d.widthDp = Math.round(Math.min(dm.widthPixels, dm.heightPixels) / dm.density);
            d.heightDp = Math.round(Math.max(dm.widthPixels, dm.heightPixels) / dm.density);
            d.dpi = dm.densityDpi;
            d.refresh = a.getWindowManager().getDefaultDisplay().getRefreshRate();
            try { d.animScale = Settings.Global.getFloat(a.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f); }
            catch (Exception e) { d.animScale = 1f; }
            return d;
        }

        public int score() {
            int s = 100;
            if (Build.VERSION.SDK_INT < 28) s -= 15;
            if (ramGb < 2) s -= 35; else if (ramGb < 3.5) s -= 15;
            if (lowRam) s -= 20;
            if (Build.VERSION.SDK_INT < 31) s -= 10;
            if (!is64) s -= 10;
            return Math.max(0, s);
        }
    }

    /**
     * Ajusta as preferências ao aparelho. force=false (primeira abertura) só mexe se o aparelho for fraco.
     * Retorna uma mensagem do que mudou, ou null se nada mudou.
     */
    public static String autoOptimize(Activity a, boolean force) {
        DeviceInfo d = DeviceInfo.read(a);
        boolean weak = d.lowRam || d.ramGb < 3 || Build.VERSION.SDK_INT < 28;
        boolean changed = false;
        if (weak) {
            if (Prefs.animatedBackground()) { Prefs.animatedBackground(false); changed = true; }
            if (Prefs.glassBlur()) { Prefs.glassBlur(false); changed = true; }
            if (d.ramGb < 2 && Prefs.animations()) { Prefs.animations(false); changed = true; }
        } else if (force) {
            if (Build.VERSION.SDK_INT >= 31 && !Prefs.glassBlur()) { Prefs.glassBlur(true); changed = true; }
            if (!Prefs.animations()) { Prefs.animations(true); changed = true; }
            if (!Prefs.animatedBackground()) { Prefs.animatedBackground(true); changed = true; }
        }
        if (Build.VERSION.SDK_INT < 31 && Prefs.glassBlur()) { Prefs.glassBlur(false); changed = true; }
        if (!changed) return null;
        return weak ? "Ajustamos os efeitos para o seu aparelho rodar liso" : "Efeitos visuais ativados para o seu aparelho";
    }

    /** Apaga o cache e fotos de perfil que não estão mais em uso. */
    public static String clearCache(Activity a) {
        long freed = 0;
        freed += deleteTree(a.getCacheDir(), false);
        File av = new File(a.getFilesDir(), "avatars");
        String current = Hub.user() != null ? Hub.user().avatarPath : "";
        File[] files = av.listFiles();
        if (files != null) for (File f : files) {
            if (!f.getAbsolutePath().equals(current)) { long len = f.length(); if (f.delete()) freed += len; }
        }
        return freed > 0 ? "Liberados " + String.format(Locale.ROOT, "%.1f", freed / 1024.0 / 1024.0) + " MB" : "O cache já está limpo";
    }

    private static long deleteTree(File dir, boolean self) {
        long n = 0;
        File[] fs = dir.listFiles();
        if (fs != null) for (File f : fs) {
            if (f.isDirectory()) n += deleteTree(f, true);
            else { long len = f.length(); if (f.delete()) n += len; }
        }
        if (self) //noinspection ResultOfMethodCallIgnored
            dir.delete();
        return n;
    }

    // =================================================================== Sobre

    public static class About extends Page {
        @Override public String title() { return "Sobre"; }

        @Override public View build() {
            LinearLayout root = UI.vbox(host);
            LinearLayout top = UI.card(host);
            top.setGravity(Gravity.CENTER_HORIZONTAL);
            View logo = Brand.logo(host, 80);
            top.addView(logo);
            UI.popIn(logo);
            TextView n = UI.h2(host, Flavor.APP_NAME);
            n.setPadding(0, UI.dp(host, 12), 0, 0);
            top.addView(n);
            top.addView(UI.caption(host, "Versão " + Hub.versionName() + " (" + Hub.versionCode() + ")"));
            root.addView(top);

            final LinearLayout up = UI.card(host);
            final TextView st = UI.body(host, "Verificando atualizações…");
            up.addView(st);
            up.addView(UI.space(host, 12));
            final LinearLayout btn = UI.button(host, "Verificar novamente", "refresh", 1, new View.OnClickListener() {
                @Override public void onClick(View v) { host.reload(); }
            });
            up.addView(btn);
            root.addView(up);

            final LinearLayout links = UI.card(host);
            root.addView(links);

            Async.run(new Async.Job<AppConfig>() {
                @Override public AppConfig run() throws Exception { return Hub.api().getConfig(); }
                @Override public void ok(final AppConfig cfg) {
                    if (cfg.latestVersionCode > Hub.versionCode()) {
                        st.setText("Nova versão " + cfg.latestVersionName + " disponível!" + (cfg.changelog.isEmpty() ? "" : "\n\n" + cfg.changelog));
                        st.setTextColor(Theme.text);
                        up.removeView(btn);
                        up.addView(UI.button(host, "Baixar atualização", "download", 0, new View.OnClickListener() {
                            @Override public void onClick(View v) { UI.open(host, cfg.apkUrl); }
                        }));
                    } else st.setText("Você está na versão mais recente.");
                    links.addView(UI.row(host, "globe", "Site da Flowlabs", cfg.siteUrl.isEmpty() ? "Em breve" : cfg.siteUrl, new View.OnClickListener() {
                        @Override public void onClick(View v) { UI.open(host, cfg.siteUrl); }
                    }));
                    links.addView(UI.row(host, "discord", "Discord da Flowlabs", cfg.discordUrl.isEmpty() ? "Em breve" : cfg.discordUrl, new View.OnClickListener() {
                        @Override public void onClick(View v) { UI.open(host, cfg.discordUrl); }
                    }));
                }
            });

            TextView cr = UI.caption(host, "Feito com carinho pela Flowlabs.");
            cr.setGravity(Gravity.CENTER);
            cr.setPadding(0, UI.dp(host, 8), 0, 0);
            root.addView(cr);
            return root;
        }
    }

    /** Usado pelo admin para mostrar o nome do tipo. */
    public static String typeName(String t) { return Models.typeLabel(t); }
}
