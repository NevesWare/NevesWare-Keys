package com.flowlabs.me;

import android.Manifest;
import android.accessibilityservice.AccessibilityService;
import android.bluetooth.BluetoothAdapter;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.AlarmClock;
import android.provider.ContactsContract;
import android.provider.Settings;
import android.view.KeyEvent;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Todos os atalhos do celular que o robô já sabe usar, sem precisar de IA online.
 * A lista CATALOG aparece no app em Cérebro › Tudo que ele sabe fazer.
 */
public final class Skills {
    private Skills() {}

    public static final String[][] CATALOG = {
            {"Apps e pastas", "abre o WhatsApp · abre a câmera · abre a galeria · abre a pasta downloads · abre o site g1"},
            {"Ligações e mensagens", "liga pra mãe · manda mensagem pro João no zap dizendo tô chegando · manda sms pra Ana dizendo oi"},
            {"Mapas", "me leva pra praia de Copacabana · onde fica o Maracanã · rota para casa"},
            {"Música e vídeo", "toca Anitta · toca lo-fi no Spotify · procura no YouTube receita de bolo · pausa · próxima música"},
            {"Sistema", "liga o Bluetooth · abre o Wi-Fi · brilho no máximo · modo vibrar · trava a rotação · configurações rápidas · menu de desligar · tela dividida"},
            {"Configurações", "abre configurações de bateria · localização · armazenamento · tela · som · idioma · sobre o telefone · modo desenvolvedor"},
            {"Tela", "volta · tela inicial · notificações · recentes · tira um print · bloqueia a tela · rola pra baixo · clica em enviar · escreve bom dia · lê a tela"},
            {"Lanterna e câmera", "liga a lanterna · pisca a lanterna · tira uma foto · tira uma selfie · grava um vídeo"},
            {"Tempo e agenda", "que horas são · que dia é amanhã · quantos dias faltam pro natal · alarme pras 7 · timer de 5 minutos · me lembra de beber água em 20 minutos · mostra meus alarmes"},
            {"Informação", "quanto é 25 vezes 4 · 15% de 300 · como está o tempo em São Paulo · quem foi Santos Dumont · o que é buraco negro · quanto de bateria"},
            {"Notificações", "lê minhas notificações · o que chegou"},
            {"Sorte", "cara ou coroa · joga um dado · número entre 1 e 100 · escolhe entre pizza ou hambúrguer"},
            {"Aprender", "aprende que meu time é o Flamengo · quando eu falar bom dia responde salve · quando eu falar modo foco abre o Spotify · o que você sabe sobre mim · esquece isso"},
            {"Diversão", "conta uma piada · faz uma pegadinha · apaga a tela · gira · me assusta · imita"},
            {"Personalidade", "quem é você · quem te criou · tudo bem · você tá bravo · muito bem · não gostei · vai dormir"},
    };

    private static boolean has(String t, String re) { return Text.has(t, re); }

    private static Matcher m(String re, String t) {
        return Pattern.compile(re, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(t);
    }

    /** Assunto de uma pergunta de conhecimento ("quem foi Pelé" -> "Pelé"), ou null. */
    public static String knowledgeTopic(String t) {
        Matcher mm = Pattern.compile("^(?:o que (?:e|sao|significa|quer dizer)|quem (?:e|foi|sao|eram)|me (?:fala|conta|explica) (?:sobre|o que e)|"
                + "explica (?:o que e )?|voce sabe (?:o que e|quem e|quem foi)|qual (?:e )?(?:a|o) (?:capital|significado|historia) d[eoa]s?|"
                + "onde (?:e|fica) (?:o|a)? ?(?:pais|cidade)?|quando (?:foi|aconteceu|nasceu|morreu))\\s+(?:o |a |os |as |um |uma )?(.{2,60})$").matcher(t);
        if (!mm.find()) return null;
        String q = mm.group(1).trim();
        if (t.startsWith("qual") && t.contains("capital")) q = "capital " + q;
        return q;
    }

    public static Router.Reply handle(final Router r, final Context ctx, final String t, final String clean) {
        final Store store = Store.get(ctx);

        // ---------- contas, datas, sorteio ----------
        String calc = Knowledge.calc(Text.normMath(clean));
        if (calc != null) return Router.r(Text.pick("Dá ", "É ", "Resultado: ") + calc + ".", FaceView.Mood.SMUG);
        String d = Knowledge.dates(t);
        if (d != null) return Router.r(d, FaceView.Mood.NEUTRAL);
        String rnd = Knowledge.random(t);
        if (rnd != null) {
            Router.Reply rep = Router.r(rnd, FaceView.Mood.HAPPY);
            rep.kind = "piadas";
            return rep;
        }

        // ---------- clima ----------
        Matcher wm = m("\\b(?:como (?:esta|ta|vai estar|vai ficar) o (?:tempo|clima)|previsao do tempo|vai chover|esta (?:frio|calor)|ta (?:frio|calor)|qual a temperatura|temperatura)(?:\\s+(?:em|no|na|de|hoje em|amanha em))?\\s*(.*)$", t);
        if (wm.find()) {
            String city = wm.group(1).replaceAll("^(hoje|agora|amanha)\\s*", "").replaceAll("\\s*(hoje|agora|amanha)$", "").trim();
            if (city.length() < 2) city = homeCity(ctx);
            if (city == null) {
                return Router.r("De qual cidade? Fala \"como está o tempo em\" e o nome. Ou me ensina: \"aprende que eu moro em São Paulo\".", FaceView.Mood.THINKING);
            }
            final String c = city;
            Router.Reply rep = Router.r("", FaceView.Mood.THINKING);
            rep.work = new Router.Work() {
                @Override public String run() {
                    String w = Knowledge.weather(c);
                    return w != null ? w : "Não consegui ver o tempo agora. Tá com internet?";
                }
            };
            return rep;
        }

        // ---------- bateria ----------
        if (has(t, "\\b(quanto (de|tem de|ta a) bateria|nivel da bateria|como (ta|esta) a bateria|bateria (ta|esta) em quanto)\\b")) {
            BatteryManager bm = (BatteryManager) ctx.getSystemService(Context.BATTERY_SERVICE);
            int lvl = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            boolean charging = bm.isCharging();
            String extra = charging ? " e carregando." : (lvl < 20 ? ". Bota pra carregar, hein!" : ".");
            return Router.r("Sua bateria está em " + lvl + "%" + extra, lvl < 20 ? FaceView.Mood.SAD : FaceView.Mood.HAPPY);
        }

        // ---------- notificações ----------
        if (has(t, "\\b(le|leia|ler|quais sao) (as )?(minhas )?notificac|\\bo que chegou\\b|\\btem mensagem nova\\b")) {
            if (r.hands() == null) return r.needAcc();
            StringBuilder sb = new StringBuilder();
            synchronized (Hands.notifications) {
                int n = 0;
                for (String s : Hands.notifications) {
                    if (n++ >= 4) break;
                    sb.append(s).append(". ");
                }
            }
            return Router.r(sb.length() == 0 ? "Nenhuma notificação nova desde que eu liguei." : "Chegou: " + sb.toString().trim(), FaceView.Mood.NEUTRAL);
        }

        // ---------- mídia ----------
        if (has(t, "^(pausa|pause|para a musica|para o video|pausar|despausa|continua a musica|play|da play)$")) return media(ctx, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "");
        if (has(t, "\\b(proxima musica|pula (a )?musica|proxima faixa|passa a musica|proxima)\\b")) return media(ctx, KeyEvent.KEYCODE_MEDIA_NEXT, "");
        if (has(t, "\\b(musica anterior|volta a musica|faixa anterior)\\b")) return media(ctx, KeyEvent.KEYCODE_MEDIA_PREVIOUS, "");
        Matcher tm = m("^(?:toca|tocar|toque|coloca|bota|poe) (?:a musica |musica |um som de |som de |o som |as musicas d[eoa] |musicas d[eoa] )?(.+?)(?: no spotify| no youtube music| no deezer)?$", t);
        if (tm.find() && !has(t, "\\b(toca em|toca no|toca na)\\b") && !has(t, "alarme|timer")) {
            final String q = tm.group(1).trim();
            final boolean spotify = t.contains("spotify");
            if (t.endsWith("no youtube")) return youtube(r, q);
            return r.withAction(Router.r(Text.pick("Solta o som!", "Tocando " + q + ".", "Bora de " + q + "!")), new Runnable() {
                @Override public void run() { playMusic(ctx, q, spotify); }
            });
        }
        Matcher ym = m("^(?:procura|pesquisa|busca|abre|coloca|bota|mostra)\\s+(?:no |o )?youtube\\s+(.+)$|^(?:procura|pesquisa|busca|coloca|bota)\\s+(.+)\\s+no youtube$", t);
        if (ym.find()) return youtube(r, ym.group(1) != null ? ym.group(1) : ym.group(2));

        // ---------- mapas ----------
        Matcher nm = m("^(?:me leva|me levar|leva eu|navega|navegar|rota|tracar rota|traca uma rota|como (?:eu )?chego|quero ir)\\s+(?:pra|para|ate|ao|a|no|na|em)\\s+(.+)$", clean.trim().toLowerCase());
        if (nm.find()) {
            final String place = nm.group(1).replaceAll("[.!?]+$", "").trim();
            return r.withAction(Router.r("Bora! Traçando rota pra " + place + "."), r.start(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("google.navigation:q=" + Uri.encode(place)))));
        }
        Matcher om = m("^(?:onde fica|mostra no mapa|abre no mapa|procura no mapa|onde tem)\\s+(?:o |a |um |uma )?(.+)$", clean.trim().toLowerCase());
        if (om.find()) {
            final String place = om.group(1).replaceAll("[.!?]+$", "").trim();
            return r.withAction(Router.r("Achei no mapa: " + place + "."), r.start(new Intent(Intent.ACTION_VIEW,
                    Uri.parse("geo:0,0?q=" + Uri.encode(place)))));
        }

        // ---------- ligações e mensagens ----------
        Matcher cm = m("^(?:liga|ligar|ligue|telefona|chama|faz uma ligacao)\\s+(?:pra|para|pro|pa)\\s+(?:o |a )?(.+)$", t);
        if (cm.find() && !has(t, "lanterna|bluetooth|wifi|wi fi|dados")) return call(r, ctx, cm.group(1));
        Matcher mm = m("^(?:manda|mande|envia|envie|mandar)\\s+(?:uma\\s+)?(?:mensagem|msg|zap|whats|sms|recado)\\s+(?:pra|para|pro)\\s+(?:o |a )?(.+?)\\s+(?:no zap |no whatsapp |no whats |por sms |)(?:dizendo|falando|escrito|que|com)\\s+(.+)$", clean.trim());
        if (mm.find()) return message(r, ctx, mm.group(1), mm.group(2), Text.norm(clean).contains("sms"));

        // ---------- sites ----------
        Matcher sm = m("^(?:abre|abrir|entra|vai)\\s+(?:no |o )?site\\s+(?:do |da |de |o |a )?(.+)$", t);
        if (sm.find()) {
            String host = sm.group(1).replace(" ponto ", ".").replace(" ", "");
            if (!host.contains(".")) host = host + ".com";
            final String url = "https://" + host;
            return r.withAction(Router.r("Abrindo " + host + "."), r.start(new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
        }

        // ---------- sistema ----------
        if (has(t, "\\b(configuracoes rapidas|painel rapido|atalhos rapidos)\\b")) return r.global(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS, "");
        if (has(t, "\\b(menu de desligar|opcoes de energia|desligar o celular|reiniciar o celular|menu de energia)\\b"))
            return r.global(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG, "Aqui. Mas não me desliga, hein.");
        if (has(t, "\\b(tela dividida|divide a tela|duas telas|split)\\b")) return r.global(AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN, "");

        if (has(t, "\\b(liga|ligar|ativa|ativar|acende)\\b.*\\bbluetooth\\b")) return bluetooth(r, ctx, true);
        if (has(t, "\\b(desliga|desligar|desativa|desativar)\\b.*\\bbluetooth\\b")) return bluetooth(r, ctx, false);
        if (has(t, "\\b(liga|ligar|ativa|desliga|desligar|desativa)\\b.*\\b(wifi|wi fi|internet)\\b") && Build.VERSION.SDK_INT >= 29)
            return r.withAction(Router.r("O Android não deixa app ligar o Wi-Fi sozinho. Abri o atalho pra você tocar."), r.start(new Intent(Settings.Panel.ACTION_WIFI)));
        if (has(t, "\\b(liga|ligar|ativa|desliga|desligar|desativa)\\b.*\\b(dados moveis|4g|5g|dados)\\b") && Build.VERSION.SDK_INT >= 29)
            return r.withAction(Router.r("Abri o atalho da internet. É só tocar."), r.start(new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)));
        if (has(t, "\\b(liga|ligar|ativa|desliga|desligar|desativa)\\b.*\\bnfc\\b") && Build.VERSION.SDK_INT >= 29)
            return r.withAction(Router.r("Atalho do NFC aberto."), r.start(new Intent(Settings.Panel.ACTION_NFC)));

        if (has(t, "\\bbrilho\\b")) {
            Router.Reply b = brightness(r, ctx, t);
            if (b != null) return b;
        }
        if (has(t, "\\b(trava|travar|bloqueia) (a )?rotacao\\b|\\b(desliga|desativa) (a )?(rotacao|girar a tela)\\b")) return rotation(r, ctx, false);
        if (has(t, "\\b(destrava|destravar|libera) (a )?rotacao\\b|\\b(liga|ativa) (a )?(rotacao|girar a tela)\\b")) return rotation(r, ctx, true);
        if (has(t, "\\b(modo vibrar|modo vibracao|so vibrar|coloca no vibrar|bota no vibrar)\\b")) return ringer(r, ctx, AudioManager.RINGER_MODE_VIBRATE, "Modo vibrar.");
        if (has(t, "\\b(modo silencioso|silencia o celular|coloca no silencioso|bota no silencioso)\\b")) return ringer(r, ctx, AudioManager.RINGER_MODE_SILENT, "Silêncio total.");
        if (has(t, "\\b(modo normal|tira do silencioso|tira do vibrar|volta o som|ativa o som)\\b")) return ringer(r, ctx, AudioManager.RINGER_MODE_NORMAL, "Som de volta.");
        if (has(t, "\\bnao perturbe\\b")) return r.withAction(Router.r("Abrindo o não perturbe."), r.start(new Intent("android.settings.ZEN_MODE_SETTINGS")));
        if (has(t, "\\b(mostra|abre|ver) (os )?(meus )?alarmes\\b")) return r.withAction(Router.r("Seus alarmes."), r.start(new Intent(AlarmClock.ACTION_SHOW_ALARMS)));
        if (has(t, "\\b(pisca|piscar) (a )?lanterna\\b|\\bsos\\b")) return blinkTorch(r, ctx);
        if (has(t, "\\b(papel de parede|wallpaper)\\b")) {
            return r.withAction(Router.r("Escolhe um papel de parede novo."), r.start(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER), "Papel de parede")));
        }

        String[][] settings = {
                {"\\b(modo aviao)\\b", Settings.ACTION_AIRPLANE_MODE_SETTINGS, "o modo avião"},
                {"\\b(wifi|wi fi)\\b", Settings.ACTION_WIFI_SETTINGS, "o Wi-Fi"},
                {"\\bbluetooth\\b", Settings.ACTION_BLUETOOTH_SETTINGS, "o Bluetooth"},
                {"\\b(localizacao|gps)\\b", Settings.ACTION_LOCATION_SOURCE_SETTINGS, "a localização"},
                {"\\b(bateria|economia de energia)\\b", Settings.ACTION_BATTERY_SAVER_SETTINGS, "a bateria"},
                {"\\b(armazenamento|memoria do celular|espaco)\\b", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, "o armazenamento"},
                {"\\b(tela|display|tamanho da fonte)\\b", Settings.ACTION_DISPLAY_SETTINGS, "a tela"},
                {"\\b(som|sons|toque|toques)\\b", Settings.ACTION_SOUND_SETTINGS, "o som"},
                {"\\b(idioma|linguagem)\\b", Settings.ACTION_LOCALE_SETTINGS, "o idioma"},
                {"\\b(teclado)\\b", Settings.ACTION_INPUT_METHOD_SETTINGS, "o teclado"},
                {"\\b(data e hora|data|horario)\\b", Settings.ACTION_DATE_SETTINGS, "a data e hora"},
                {"\\b(acessibilidade)\\b", Settings.ACTION_ACCESSIBILITY_SETTINGS, "a acessibilidade"},
                {"\\b(seguranca|senha da tela|bloqueio de tela|digital)\\b", Settings.ACTION_SECURITY_SETTINGS, "a segurança"},
                {"\\b(privacidade)\\b", Settings.ACTION_PRIVACY_SETTINGS, "a privacidade"},
                {"\\b(aplicativos|apps instalados|gerenciar apps)\\b", Settings.ACTION_APPLICATION_SETTINGS, "os aplicativos"},
                {"\\b(desenvolvedor|opcoes do desenvolvedor)\\b", Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "as opções do desenvolvedor"},
                {"\\b(sobre o (telefone|celular|aparelho)|informacoes do (celular|telefone))\\b", Settings.ACTION_DEVICE_INFO_SETTINGS, "as informações do celular"},
                {"\\b(uso de dados|consumo de dados)\\b", Settings.ACTION_DATA_USAGE_SETTINGS, "o uso de dados"},
                {"\\b(vpn)\\b", Settings.ACTION_VPN_SETTINGS, "a VPN"},
                {"\\b(nfc)\\b", Settings.ACTION_NFC_SETTINGS, "o NFC"},
                {"\\b(contas|sincronizacao)\\b", Settings.ACTION_SYNC_SETTINGS, "as contas"},
                {"\\b(espelhar|transmitir|cast|chromecast)\\b", Settings.ACTION_CAST_SETTINGS, "a transmissão de tela"},
                {"\\b(roteador|hotspot|ancoragem|rede movel)\\b", Settings.ACTION_WIRELESS_SETTINGS, "as redes"},
        };
        if (has(t, "\\b(abre|abrir|abra|vai|mostra|configuracao|configuracoes|ajuste|ajustes|configura)\\b")
                && !has(t, "\\b(tela inicial|tela principal|o que|bloqueia|print|rola|pasta|site|camera|galeria)\\b")) {
            for (String[] st : settings) {
                if (has(t, st[0])) return r.withAction(Router.r("Abrindo " + st[2] + "."), r.start(new Intent(st[1])));
            }
        }

        // ---------- apps por categoria ----------
        String[][] cats = {
                {"^(abre )?(a )?calculadora$", Intent.CATEGORY_APP_CALCULATOR, "a calculadora"},
                {"^(abre )?(os |meus )?contatos$", Intent.CATEGORY_APP_CONTACTS, "seus contatos"},
                {"^(abre )?(a )?(agenda|calendario)$", Intent.CATEGORY_APP_CALENDAR, "a agenda"},
                {"^(abre )?(as )?(minhas )?mensagens$", Intent.CATEGORY_APP_MESSAGING, "as mensagens"},
                {"^(abre )?(o )?(meu )?e ?mail$", Intent.CATEGORY_APP_EMAIL, "o e-mail"},
                {"^(abre )?(o )?navegador$", Intent.CATEGORY_APP_BROWSER, "o navegador"},
                {"^(abre )?(o )?(app de )?musica$", Intent.CATEGORY_APP_MUSIC, "a música"},
        };
        for (final String[] c : cats) {
            if (has(t, c[0])) {
                return r.withAction(Router.r(r.persona().opening(c[2])), new Runnable() {
                    @Override public void run() {
                        Intent i = Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, c[1]);
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        ctx.startActivity(i);
                    }
                });
            }
        }
        if (has(t, "^(abre )?(o )?(telefone|discador)$")) return r.withAction(Router.r("Abrindo o telefone."), r.start(new Intent(Intent.ACTION_DIAL)));
        return null;
    }

    // ---------------- ajudantes ----------------

    private static String homeCity(Context ctx) {
        List<String> facts = Brain.get(ctx).facts();
        for (int i = facts.size() - 1; i >= 0; i--) {
            Matcher mm = Pattern.compile("(?i)voc[eê] mora (?:em|no|na)\\s+(.+)$").matcher(facts.get(i));
            if (mm.find()) return mm.group(1).replaceAll("[.!]+$", "").trim();
        }
        return null;
    }

    private static Router.Reply media(final Context ctx, final int key, String speech) {
        Router.Reply rep = Router.r(speech, FaceView.Mood.HAPPY);
        rep.action = new Runnable() {
            @Override public void run() {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                long now = SystemClock.uptimeMillis();
                am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_DOWN, key, 0));
                am.dispatchMediaKeyEvent(new KeyEvent(now, now, KeyEvent.ACTION_UP, key, 0));
            }
        };
        return rep;
    }

    private static void playMusic(Context ctx, String q, boolean spotify) {
        PackageManager pm = ctx.getPackageManager();
        if (spotify || pm.getLaunchIntentForPackage("com.spotify.music") != null) {
            try {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("spotify:search:" + Uri.encode(q)));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                return;
            } catch (Exception ignored) {}
        }
        try {
            Intent i = new Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH);
            i.putExtra(android.app.SearchManager.QUERY, q);
            i.putExtra(android.provider.MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*");
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        } catch (Exception e) {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q)));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            ctx.startActivity(i);
        }
    }

    private static Router.Reply youtube(Router r, final String q) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/results?search_query=" + Uri.encode(q)));
        return r.withAction(Router.r("Procurando " + q + " no YouTube."), r.start(i));
    }

    /** Procura um contato pelo nome. @return {nome, número} ou null */
    public static String[] findContact(Context ctx, String name) {
        if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null;
        String q = Text.norm(name);
        String[] alias = {"mae", "mamae", "pai", "papai", "vo", "voa", "avo", "amor", "vida"};
        ContentResolver cr = ctx.getContentResolver();
        Cursor c = cr.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME, ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
        if (c == null) return null;
        String[] best = null;
        float bestScore = 0;
        try {
            while (c.moveToNext()) {
                String n = c.getString(0), num = c.getString(1);
                if (n == null || num == null) continue;
                String nn = Text.norm(n);
                float s;
                if (nn.equals(q)) s = 1f;
                else if (nn.startsWith(q + " ") || (" " + nn + " ").contains(" " + q + " ")) s = 0.9f;
                else s = Text.similarity(nn, q);
                for (String a : alias) if (q.equals(a) && nn.contains(a)) s = Math.max(s, 0.95f);
                if (s > bestScore) { bestScore = s; best = new String[]{n, num}; }
            }
        } finally {
            c.close();
        }
        return bestScore >= 0.7f ? best : null;
    }

    private static Router.Reply call(Router r, final Context ctx, String who) {
        String digits = who.replaceAll("[^0-9+]", "");
        String number;
        String name;
        if (digits.length() >= 8) {
            number = digits;
            name = digits;
        } else {
            if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                return Router.r("Preciso da permissão de contatos. Libera no app, em Permissões.", FaceView.Mood.SAD);
            }
            String[] c = findContact(ctx, who);
            if (c == null) return Router.r("Não achei ninguém chamado " + who + " nos seus contatos.", FaceView.Mood.SAD);
            name = c[0];
            number = c[1];
        }
        final boolean canCall = ctx.checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED;
        final Intent i = new Intent(canCall ? Intent.ACTION_CALL : Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(number)));
        return r.withAction(Router.r("Ligando pra " + name + "."), r.start(i));
    }

    private static Router.Reply message(final Router r, final Context ctx, String who, final String text, boolean sms) {
        String digits = who.replaceAll("[^0-9+]", "");
        String number, name;
        if (digits.length() >= 8) {
            number = digits;
            name = digits;
        } else {
            if (ctx.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                return Router.r("Preciso da permissão de contatos. Libera no app, em Permissões.", FaceView.Mood.SAD);
            }
            String[] c = findContact(ctx, who);
            if (c == null) return Router.r("Não achei ninguém chamado " + who + " nos seus contatos.", FaceView.Mood.SAD);
            name = c[0];
            number = c[1];
        }
        String wa = number.replaceAll("[^0-9]", "");
        if (wa.length() <= 11) wa = "55" + wa; // sem código do país: assume Brasil
        PackageManager pm = ctx.getPackageManager();
        boolean hasWa = pm.getLaunchIntentForPackage("com.whatsapp") != null || pm.getLaunchIntentForPackage("com.whatsapp.w4b") != null;
        if (sms || !hasWa) {
            Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + Uri.encode(number))).putExtra("sms_body", text);
            return r.withAction(Router.r("Mensagem pronta pra " + name + ". É só tocar em enviar."), r.start(i));
        }
        final Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + wa + "?text=" + Uri.encode(text)));
        if (pm.getLaunchIntentForPackage("com.whatsapp") != null) i.setPackage("com.whatsapp");
        final String nm = name;
        return r.withAction(Router.r("Mandando pro " + nm + ": " + text), new Runnable() {
            @Override public void run() {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
                new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override public void run() {
                        Hands h = Hands.instance;
                        if (h != null && !h.clickByText("enviar")) h.clickByText("send");
                    }
                }, 3500);
            }
        });
    }

    private static Router.Reply bluetooth(Router r, Context ctx, final boolean on) {
        final BluetoothAdapter bt = BluetoothAdapter.getDefaultAdapter();
        if (bt == null) return Router.r("Seu celular não tem Bluetooth.", FaceView.Mood.SAD);
        return r.withAction(Router.r(on ? "Bluetooth ligado." : "Bluetooth desligado."), new Runnable() {
            @Override public void run() {
                boolean ok;
                try { ok = on ? bt.enable() : bt.disable(); } catch (Exception e) { ok = false; }
                if (!ok) {
                    Intent i = new Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    Hands h = Hands.instance;
                    if (h != null) h.startActivity(i);
                }
            }
        });
    }

    private static Router.Reply needWriteSettings(Router r, Context ctx) {
        return r.withAction(Router.r("Pra mexer nisso eu preciso da permissão de alterar configurações. Vou abrir pra você liberar.", FaceView.Mood.SAD),
                r.start(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.getPackageName()))));
    }

    private static Router.Reply brightness(Router r, final Context ctx, String t) {
        if (!Settings.System.canWrite(ctx)) return needWriteSettings(r, ctx);
        final ContentResolver cr = ctx.getContentResolver();
        int cur;
        try { cur = Settings.System.getInt(cr, Settings.System.SCREEN_BRIGHTNESS); } catch (Exception e) { cur = 128; }
        int target;
        Matcher pm = Pattern.compile("(\\d{1,3})\\s*(?:%|por cento)?").matcher(t);
        if (has(t, "\\b(maximo|tudo|cem)\\b")) target = 255;
        else if (has(t, "\\b(minimo|baixinho)\\b")) target = 5;
        else if (has(t, "\\b(automatico|auto)\\b")) {
            return r.withAction(Router.r("Brilho automático ligado."), new Runnable() {
                @Override public void run() {
                    Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC);
                }
            });
        } else if (pm.find()) target = Math.max(5, Math.min(255, Integer.parseInt(pm.group(1)) * 255 / 100));
        else if (has(t, "\\b(aumenta|sobe|mais)\\b")) target = Math.min(255, cur + 60);
        else if (has(t, "\\b(diminui|abaixa|baixa|menos)\\b")) target = Math.max(5, cur - 60);
        else return null;
        final int v = target;
        return r.withAction(Router.r("Brilho em " + (v * 100 / 255) + "%."), new Runnable() {
            @Override public void run() {
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL);
                Settings.System.putInt(cr, Settings.System.SCREEN_BRIGHTNESS, v);
            }
        });
    }

    private static Router.Reply rotation(Router r, final Context ctx, final boolean auto) {
        if (!Settings.System.canWrite(ctx)) return needWriteSettings(r, ctx);
        return r.withAction(Router.r(auto ? "Rotação automática ligada." : "Rotação travada."), new Runnable() {
            @Override public void run() {
                Settings.System.putInt(ctx.getContentResolver(), Settings.System.ACCELEROMETER_ROTATION, auto ? 1 : 0);
            }
        });
    }

    private static Router.Reply ringer(final Router r, final Context ctx, final int mode, String speech) {
        return r.withAction(Router.r(speech), new Runnable() {
            @Override public void run() {
                AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
                try {
                    am.setRingerMode(mode);
                } catch (SecurityException e) {
                    Intent i = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(i);
                }
            }
        });
    }

    private static Router.Reply blinkTorch(Router r, Context ctx) {
        final CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        String id = null;
        try {
            for (String c : cm.getCameraIdList()) {
                Boolean f = cm.getCameraCharacteristics(c).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (f != null && f) { id = c; break; }
            }
        } catch (Exception ignored) {}
        if (id == null) return Router.r("Não achei a lanterna.", FaceView.Mood.SAD);
        final String cid = id;
        return r.withAction(Router.r("Pisca-pisca!"), new Runnable() {
            @Override public void run() {
                Handler h = new Handler(Looper.getMainLooper());
                for (int i = 0; i < 12; i++) {
                    final boolean on = i % 2 == 0;
                    h.postDelayed(new Runnable() {
                        @Override public void run() { try { cm.setTorchMode(cid, on); } catch (Exception ignored) {} }
                    }, i * 220L);
                }
            }
        });
    }
}
