package com.flowlabs.me;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Aba "Conta": perfil, segurança, notificações, privacidade, aparência e sobre. */
public final class AccountPages {
    private AccountPages() {}

    public static View account(final MainActivity a) {
        final Accounts acc = Accounts.get(a);
        LinearLayout col = Ui.column(a);

        LinearLayout prof = Ui.card(a);
        LinearLayout pr = Ui.row(a);
        Avatar av = new Avatar(a);
        av.load(acc.photo(), acc.current());
        av.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { a.pickPhoto(); }
        });
        pr.addView(av, Ui.lp(Ui.dp(a, 72), Ui.dp(a, 72)));
        LinearLayout pc = Ui.column(a);
        pc.setPadding(Ui.dp(a, 16), 0, 0, 0);
        pc.addView(Ui.text(a, acc.current(), 22, Ui.WHITE, true));
        String email = acc.email();
        pc.addView(Ui.text(a, email.length() > 0 ? email : "Sem e-mail", 14, Ui.MUTED, false));
        pc.addView(Ui.text(a, "Criador desde " + new SimpleDateFormat("MMMM 'de' yyyy", new Locale("pt", "BR")).format(new Date(acc.createdAt())), 13, Ui.FAINT, false));
        pr.addView(pc, new LinearLayout.LayoutParams(0, -2, 1f));
        prof.addView(pr);
        TextView change = Ui.ghost(a, "Trocar foto", new View.OnClickListener() {
            @Override public void onClick(View v) { a.pickPhoto(); }
        });
        prof.addView(change, Ui.matchWrap(a, 16));
        col.addView(prof);

        col.addView(Ui.section(a, "Conta"));
        LinearLayout c1 = list(a);
        c1.addView(Ui.listRow(a, "user", Ui.WHITE, "Editar perfil", "Nick e e-mail", nav(a, "Editar perfil", null, new MainActivity.Builder() {
            @Override public View build() { return editProfile(a); }
        })));
        c1.addView(Ui.divider(a));
        c1.addView(Ui.listRow(a, "key", Ui.WHITE, "Alterar senha", null, nav(a, "Alterar senha", null, new MainActivity.Builder() {
            @Override public View build() { return changePassword(a); }
        })));
        c1.addView(Ui.divider(a));
        c1.addView(Ui.listRow(a, "google", Ui.WHITE, "Conectar Google", "Em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.toast(a, "Login com Google chega em breve!"); }
        }));
        col.addView(c1);

        col.addView(Ui.section(a, "Configurações"));
        LinearLayout c2 = list(a);
        c2.addView(Ui.listRow(a, "shield", Ui.WHITE, "Segurança", "PIN, digital e sessão", nav(a, "Segurança", "Proteja seu app", new MainActivity.Builder() {
            @Override public View build() { return security(a); }
        })));
        c2.addView(Ui.divider(a));
        c2.addView(Ui.listRow(a, "bell", Ui.WHITE, "Notificações", "Lembretes e avisos", nav(a, "Notificações", null, new MainActivity.Builder() {
            @Override public View build() { return notifications(a); }
        })));
        c2.addView(Ui.divider(a));
        c2.addView(Ui.listRow(a, "eye", Ui.WHITE, "Privacidade", "O que o robô vê e ouve", nav(a, "Privacidade", null, new MainActivity.Builder() {
            @Override public View build() { return privacy(a); }
        })));
        c2.addView(Ui.divider(a));
        c2.addView(Ui.listRow(a, "check", Ui.WHITE, "Permissões", "Tela, microfone, câmera, acessibilidade", nav(a, "Permissões", null, new MainActivity.Builder() {
            @Override public View build() { return a.permissionsCard(); }
        })));
        c2.addView(Ui.divider(a));
        c2.addView(Ui.listRow(a, "palette", Ui.WHITE, "Aparência do app", "Tema escuro ou AMOLED", nav(a, "Aparência do app", null, new MainActivity.Builder() {
            @Override public View build() { return appearance(a); }
        })));
        col.addView(c2);

        col.addView(Ui.section(a, "FlowLabs"));
        LinearLayout c3 = list(a);
        c3.addView(Ui.listRow(a, "discord", Ui.WHITE, "Comunidade no Discord", "Em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.toast(a, "Nosso Discord abre em breve!"); }
        }));
        c3.addView(Ui.divider(a));
        c3.addView(Ui.listRow(a, "globe", Ui.WHITE, "Site da FlowLabs", "Em breve", new View.OnClickListener() {
            @Override public void onClick(View v) { Ui.toast(a, "O site chega em breve!"); }
        }));
        c3.addView(Ui.divider(a));
        c3.addView(Ui.listRow(a, "info", Ui.WHITE, "Sobre", "Versão 2.0", nav(a, "Sobre", null, new MainActivity.Builder() {
            @Override public View build() { return about(a); }
        })));
        col.addView(c3);

        LinearLayout c4 = list(a);
        c4.addView(Ui.listRow(a, "logout", Ui.WHITE, "Sair da conta", null, new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.confirm(a, "Sair da conta?", "O robô será desligado até você entrar de novo.", "Sair", new Runnable() {
                    @Override public void run() { logout(a); }
                });
            }
        }));
        c4.addView(Ui.divider(a));
        c4.addView(Ui.listRow(a, "trash", Ui.DANGER, "Excluir conta", "Apaga a conta deste celular", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Confirme com sua senha", "Senha", "", true, 0, new Ui.OnText() {
                    @Override public void text(String pass) {
                        String err = Accounts.get(a).deleteAccount(pass);
                        if (err != null) { Ui.toast(a, err); return; }
                        logout(a);
                    }
                });
            }
        }));
        col.addView(c4, Ui.matchWrap(a, 22));
        TextView foot = Ui.footer(a);
        foot.setPadding(0, Ui.dp(a, 24), 0, 0);
        col.addView(foot);
        return col;
    }

    private static LinearLayout list(MainActivity a) {
        LinearLayout c = Ui.card(a);
        c.setPadding(Ui.dp(a, 12), Ui.dp(a, 4), Ui.dp(a, 12), Ui.dp(a, 4));
        return c;
    }

    private static View.OnClickListener nav(final MainActivity a, final String title, final String sub, final MainActivity.Builder b) {
        return new View.OnClickListener() {
            @Override public void onClick(View v) { a.push(title, sub, b); }
        };
    }

    private static void logout(MainActivity a) {
        Store.get(a).put("robot_enabled", false);
        RobotService.stop(a);
        Accounts.get(a).logout();
        LockActivity.unlocked = false;
        a.startActivity(new Intent(a, LoginActivity.class));
        a.finish();
    }

    // ---------------- subpáginas ----------------

    private static View editProfile(final MainActivity a) {
        final Accounts acc = Accounts.get(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.fieldLabel(a, "Nick"));
        final EditText nick = Ui.input(a, "Nick", false);
        nick.setText(acc.current());
        c.addView(nick);
        c.addView(Ui.fieldLabel(a, "E-mail"));
        final EditText email = Ui.input(a, "voce@email.com", false);
        email.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        email.setText(acc.email());
        c.addView(email);
        c.addView(Ui.primary(a, "Salvar", new View.OnClickListener() {
            @Override public void onClick(View v) {
                String err = acc.updateProfile(nick.getText().toString(), email.getText().toString());
                if (err != null) { Ui.toast(a, err); return; }
                Ui.toast(a, "Perfil salvo!");
                a.pop();
            }
        }), Ui.matchWrap(a, 22));
        return c;
    }

    private static View changePassword(final MainActivity a) {
        LinearLayout c = Ui.card(a);
        c.addView(Ui.fieldLabel(a, "Senha atual"));
        final EditText old = Ui.input(a, "Senha atual", true);
        c.addView(old);
        c.addView(Ui.fieldLabel(a, "Nova senha"));
        final EditText n1 = Ui.input(a, "Mínimo 6 caracteres", true);
        c.addView(n1);
        c.addView(Ui.fieldLabel(a, "Confirmar nova senha"));
        final EditText n2 = Ui.input(a, "Repita a nova senha", true);
        c.addView(n2);
        c.addView(Ui.primary(a, "Alterar senha", new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!n1.getText().toString().equals(n2.getText().toString())) { Ui.toast(a, "As senhas novas não são iguais."); return; }
                String err = Accounts.get(a).changePassword(old.getText().toString(), n1.getText().toString());
                if (err != null) { Ui.toast(a, err); return; }
                Ui.toast(a, "Senha alterada!");
                a.pop();
            }
        }), Ui.matchWrap(a, 22));
        return c;
    }

    private static View security(final MainActivity a) {
        final Store s = Store.get(a);
        final Accounts acc = Accounts.get(a);
        LinearLayout col = Ui.column(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.switchRow(a, "Bloquear o app com PIN", "Pede o PIN toda vez que abrir", s.flag("pin_on", false) && acc.hasPin(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) {
                if (on) {
                    askNewPin(a);
                } else {
                    s.put("pin_on", false);
                    s.put("bio_on", false);
                    acc.clearPin();
                    a.refresh();
                }
            }
        }));
        c.addView(Ui.switchRow(a, "Usar digital ou rosto", "Precisa do PIN ligado", s.flag("bio_on", false), new Ui.OnToggle() {
            @Override public void toggled(boolean on) {
                if (on && !acc.hasPin()) { Ui.toast(a, "Ative o PIN primeiro."); a.refresh(); return; }
                s.put("bio_on", on);
            }
        }));
        c.addView(Ui.switchRow(a, "Manter conectado", "Se desligar, pede login sempre que o app reabrir", acc.keepLogged(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) {
                a.getSharedPreferences("flow_accounts", Activity.MODE_PRIVATE).edit().putBoolean("keep", on).apply();
            }
        }));
        col.addView(c);
        LinearLayout c2 = list(a);
        if (acc.hasPin()) {
            c2.addView(Ui.listRow(a, "lock", Ui.WHITE, "Trocar PIN", null, new View.OnClickListener() {
                @Override public void onClick(View v) { askNewPin(a); }
            }));
            c2.addView(Ui.divider(a));
        }
        c2.addView(Ui.listRow(a, "key", Ui.WHITE, "Alterar senha", null, nav(a, "Alterar senha", null, new MainActivity.Builder() {
            @Override public View build() { return changePassword(a); }
        })));
        c2.addView(Ui.divider(a));
        c2.addView(Ui.listRow(a, "logout", Ui.WHITE, "Encerrar sessão", "Sai deste celular", new View.OnClickListener() {
            @Override public void onClick(View v) { logout(a); }
        }));
        col.addView(c2, Ui.matchWrap(a, 16));
        TextView info = Ui.text(a, "Proteções ativas:\n• Senhas guardadas com criptografia PBKDF2 (nunca em texto)\n"
                + "• Bloqueio de 30 s depois de " + Accounts.MAX_FAILS + " senhas erradas\n• Backup do app desligado (seus dados não saem do celular)\n"
                + "• O robô nunca age dentro de apps de banco e pagamento", 13, Ui.MUTED, false);
        info.setLineSpacing(0, 1.25f);
        info.setPadding(Ui.dp(a, 4), Ui.dp(a, 16), 0, 0);
        col.addView(info);
        return col;
    }

    private static void askNewPin(final MainActivity a) {
        Ui.prompt(a, "Novo PIN (4 a 6 números)", "PIN", "", true, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD, new Ui.OnText() {
            @Override public void text(final String p1) {
                if (!p1.matches("\\d{4,6}")) { Ui.toast(a, "Use de 4 a 6 números."); a.refresh(); return; }
                Ui.prompt(a, "Confirme o PIN", "PIN", "", true, InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD, new Ui.OnText() {
                    @Override public void text(String p2) {
                        if (!p1.equals(p2)) { Ui.toast(a, "Os PINs não são iguais."); a.refresh(); return; }
                        Accounts.get(a).setPin(p1);
                        Store.get(a).put("pin_on", true);
                        LockActivity.unlocked = true;
                        Ui.toast(a, "PIN ativado!");
                        a.refresh();
                    }
                });
            }
        });
    }

    private static View notifications(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout col = Ui.column(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.switchRow(a, "Notificações de lembrete", "\"Me lembra de beber água em 10 minutos\"", s.notifReminders(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("notif_reminders", on); }
        }));
        c.addView(Ui.switchRow(a, "Robô fala os lembretes", "Além da notificação, ele avisa em voz alta", s.speakReminders(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("speak_reminders", on); }
        }));
        c.addView(Ui.switchRow(a, "Aviso de robô ativo", "Notificação fixa (o Android exige uma). Desligado = discreta", s.notifRobot(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("notif_robot", on); }
        }));
        c.addView(Ui.switchRow(a, "Dicas e novidades", "Avisos da FlowLabs", s.notifTips(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("notif_tips", on); }
        }));
        col.addView(c);

        col.addView(Ui.section(a, "Próximos lembretes"));
        List<String[]> rems = ReminderReceiver.list(a);
        if (rems.isEmpty()) {
            col.addView(BrainPages.empty(a, "Nenhum lembrete. Fale: \"me lembra de ligar pra mãe às 18:30\"."));
        } else {
            LinearLayout rc = list(a);
            SimpleDateFormat f = new SimpleDateFormat("dd/MM HH:mm", Locale.ROOT);
            for (final String[] r : rems) {
                LinearLayout row = Ui.listRow(a, "bell", Ui.WHITE, Text.cap(r[1]), f.format(new Date(Long.parseLong(r[2]))), null);
                row.addView(Ui.iconButton(a, "trash", 40, new View.OnClickListener() {
                    @Override public void onClick(View v) { ReminderReceiver.cancel(a, Integer.parseInt(r[0])); a.refresh(); }
                }));
                rc.addView(row);
            }
            col.addView(rc);
        }
        LinearLayout sys = list(a);
        sys.addView(Ui.listRow(a, "gear", Ui.WHITE, "Configurações do sistema", "Sons e canais de notificação", new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName()));
            }
        }));
        col.addView(sys, Ui.matchWrap(a, 16));
        return col;
    }

    private static View privacy(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout col = Ui.column(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.switchRow(a, "Ver o que estou fazendo", "Ele sabe qual app está aberto, comenta e aprende seus hábitos", s.watchScreen(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("watch_screen", on); }
        }));
        c.addView(Ui.switchRow(a, "Aparecer na tela de bloqueio", "Mostra o rostinho quando você liga a tela (experimental)", s.lockScreenFace(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("lock_face", on); }
        }));
        c.addView(Ui.switchRow(a, "Ligar junto com o celular", "Volta sozinho depois de reiniciar", s.bootStart(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("boot_start", on); }
        }));
        c.addView(Ui.switchRow(a, "Sempre ouvindo (beta)", "Escuta o ambiente e aprende com o que ouve", s.alwaysListen(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("always_listen", on); MainActivity.notifyRobot(); }
        }));
        col.addView(c);

        col.addView(Ui.section(a, "Apps proibidos"));
        LinearLayout bc = list(a);
        bc.addView(Ui.listRow(a, "lock", Ui.WHITE, "Apps em que ele nunca mexe", s.blockedApps(), new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.prompt(a, "Apps proibidos (separe por vírgula)", "banco, nubank...", s.blockedApps(), false, 0, new Ui.OnText() {
                    @Override public void text(String t) { s.put("blocked_apps", t); a.refresh(); }
                });
            }
        }));
        col.addView(bc);

        TextView info = Ui.text(a, "Onde ficam seus dados: conta, memória, conversas e configurações ficam só neste celular. "
                + "Nada é enviado para a internet, a não ser que você ligue o Cérebro online: aí o que você pede, a tela ou a foto "
                + "e um resumo da memória vão para a Anthropic para gerar a resposta.", 13, Ui.MUTED, false);
        info.setLineSpacing(0, 1.25f);
        info.setPadding(Ui.dp(a, 4), Ui.dp(a, 16), 0, Ui.dp(a, 12));
        col.addView(info);
        col.addView(Ui.ghost(a, "Apagar conversas e memória", new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.confirm(a, "Apagar tudo?", "Conversas, fatos, atalhos e hábitos aprendidos serão apagados.", "Apagar", new Runnable() {
                    @Override public void run() { Brain.get(a).wipe(); Ui.toast(a, "Apagado."); }
                });
            }
        }));
        return col;
    }

    private static View appearance(final MainActivity a) {
        final Store s = Store.get(a);
        LinearLayout c = Ui.card(a);
        c.addView(Ui.switchRow(a, "Tema AMOLED", "Preto total, economiza bateria em telas OLED", s.amoled(), new Ui.OnToggle() {
            @Override public void toggled(boolean on) { s.put("amoled", on); Ui.setupWindow(a); a.refresh(); }
        }));
        c.addView(Ui.listRow(a, "globe", Ui.WHITE, "Idioma", "Português (Brasil)", null));
        return c;
    }

    private static View about(final MainActivity a) {
        LinearLayout col = Ui.column(a);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        ImageView logo = new ImageView(a);
        logo.setImageResource(R.drawable.logo);
        col.addView(logo, Ui.lp(Ui.dp(a, 96), Ui.dp(a, 96)));
        TextView n = Ui.text(a, "FlowLabs Me", 24, Ui.WHITE, true);
        n.setPadding(0, Ui.dp(a, 16), 0, 0);
        col.addView(n);
        col.addView(Ui.subtitle(a, "Versão 2.0 · feito pela FlowLabs Studio"));
        LinearLayout c = list(a);
        c.addView(Ui.listRow(a, "doc", Ui.WHITE, "Termos de uso e privacidade", null, new View.OnClickListener() {
            @Override public void onClick(View v) { showTerms(a); }
        }));
        c.addView(Ui.divider(a));
        c.addView(Ui.listRow(a, "info", Ui.WHITE, "Licenças", "Feito só com o Android, sem bibliotecas externas", null));
        c.addView(Ui.divider(a));
        c.addView(Ui.listRow(a, "gear", Ui.WHITE, "Informações do app no sistema", null, new View.OnClickListener() {
            @Override public void onClick(View v) {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.getPackageName())));
            }
        }));
        col.addView(c, Ui.matchWrap(a, 24));
        TextView foot = Ui.footer(a);
        foot.setPadding(0, Ui.dp(a, 24), 0, 0);
        col.addView(foot);
        return col;
    }

    public static void showTerms(Activity a) {
        Ui.dialog(a).setTitle("Termos de uso e privacidade")
                .setMessage("FlowLabs Me © 2026 FlowLabs Studio. Todos os direitos reservados.\n\n"
                        + "1. O robô age no celular só quando você pede ou dentro do que você permitir nas configurações.\n"
                        + "2. Sua conta e memória ficam guardadas neste aparelho.\n"
                        + "3. Ao usar o Cérebro online, os pedidos, imagens e um resumo da memória são enviados à Anthropic, "
                        + "sob a política de privacidade dela, e o uso da API é cobrado pela Anthropic.\n"
                        + "4. As pegadinhas são só visuais: nada é apagado ou alterado de verdade.\n"
                        + "5. Você pode apagar tudo a qualquer momento em Conta › Privacidade.")
                .setPositiveButton("Entendi", null).show();
    }
}
