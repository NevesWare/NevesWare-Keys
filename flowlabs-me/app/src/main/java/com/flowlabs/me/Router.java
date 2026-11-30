package com.flowlabs.me;

import android.accessibilityservice.AccessibilityService;
import android.app.DownloadManager;
import android.app.SearchManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.media.AudioManager;
import android.net.Uri;
import android.provider.AlarmClock;
import android.provider.MediaStore;
import android.provider.Settings;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Entende o que você falou e decide a resposta.
 * Ordem: ensinar/aprender -> reforço (elogio/bronca) -> atalhos e respostas ensinadas ->
 * conversa -> comandos do celular -> visão -> IA online (se tiver) -> "me ensina?".
 */
public class Router {

    public static class Reply {
        public String speech = "";
        public FaceView.Mood mood = FaceView.Mood.HAPPY;
        public Runnable action;
        public long actionDelay = 0;
        public boolean sleepAfter = false;
        /** Se não for null, manda esse texto para a IA online. */
        public String ai;
        /** 0 = nada, 1 = print da tela, 2 = câmera frontal, 3 = câmera traseira */
        public int vision = 0;
        public String prank;
        public String kind = "conversa";
        /** Trabalho demorado (internet etc.): roda fora da tela principal e devolve o que falar. */
        public Work work;

        Reply(String s, FaceView.Mood m) { speech = s; mood = m; }
    }

    public interface Work { String run(); }

    private final Context ctx;
    private final Store store;
    private final Brain brain;
    private final MoodEngine mood;
    private final Persona persona;
    private String pendingTeach;
    public String lastKind = "conversa";
    private int depth = 0;

    public Router(Context c) {
        ctx = c.getApplicationContext();
        store = Store.get(c);
        brain = Brain.get(c);
        mood = MoodEngine.get(c);
        persona = new Persona(c);
    }

    public Persona persona() { return persona; }

    Hands hands() { return Hands.instance; }

    static Reply r(String s) { return new Reply(s, FaceView.Mood.HAPPY); }
    static Reply r(String s, FaceView.Mood m) { return new Reply(s, m); }

    Reply withAction(Reply rep, Runnable a) { rep.action = a; return rep; }

    private static boolean has(String t, String regex) { return Text.has(t, regex); }

    private static Matcher m(String regex, String t) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(t);
    }

    public Reply handle(String raw) {
        mood.interacted();
        String t = Text.norm(raw);
        String n = Text.norm(store.robotName());
        if (t.startsWith("ei ")) t = t.substring(3);
        if (t.startsWith("oi ") && t.length() > 3 && n.length() > 0 && t.substring(3).startsWith(n)) t = t.substring(3);
        if (n.length() > 0 && t.startsWith(n + " ")) t = t.substring(n.length() + 1);
        t = t.replaceAll("\\b(por favor|pra mim|para mim)\\b", " ").replaceAll("\\s+", " ").trim();
        String clean = raw.trim();
        if (n.length() > 0) clean = clean.replaceFirst("(?i)^(ei|oi|hey)?[ ,]*" + Pattern.quote(store.robotName()) + "[ ,!.]*", "");

        if (t.length() == 0 || t.equals(n)) return r(Text.pick("Oi! Pode falar.", "Fala, " + persona.creator() + "!", "Tô ouvindo."));

        // 1) estava esperando você me ensinar uma resposta
        if (pendingTeach != null) {
            String q = pendingTeach;
            pendingTeach = null;
            if (has(t, "^(nada|deixa|deixa pra la|esquece|cancela|nao sei|sei la)$")) return r("Tá bom, deixa pra lá.", FaceView.Mood.NEUTRAL);
            brain.teach(q, clean);
            Reply rep = r(persona.learned(), FaceView.Mood.HAPPY);
            rep.kind = "conversa";
            return rep;
        }

        Reply learn = learning(t, clean);
        if (learn != null) return learn;

        Reply fb = feedback(t);
        if (fb != null) return fb;

        // atalhos ensinados ("quando eu falar X, abre Y")
        String macro = brain.findMacro(t);
        if (macro != null && depth < 3) {
            depth++;
            try { return handle(macro); } finally { depth--; }
        }
        String taught = brain.findTaught(t);
        if (taught != null) return r(taught, FaceView.Mood.HAPPY);

        Reply conv = conversation(t);
        if (conv != null) return conv;

        Reply sk = Skills.handle(this, ctx, t, clean);
        if (sk != null) return sk;

        Reply dev = device(t, clean);
        if (dev != null) return dev;

        Reply vis = vision(t, clean);
        if (vis != null) return vis;

        String fact = passiveFact(t, clean);

        if (store.aiOn()) {
            Reply ai = r("", FaceView.Mood.THINKING);
            ai.ai = clean;
            return ai;
        }
        if (fact != null) return r("Anotado: " + fact + ".", FaceView.Mood.HAPPY);

        // só falou o nome de um app?
        if (t.length() >= 3) {
            final App app = findApp(t);
            if (app != null) return withAction(r(persona.opening(app.label)), launch(app));
        }
        // pergunta de conhecimento: procura na Wikipédia
        final String topic = Skills.knowledgeTopic(t);
        if (topic != null) {
            final String question = t;
            Reply rep = r("", FaceView.Mood.THINKING);
            rep.work = new Work() {
                @Override public String run() {
                    String w = Knowledge.wiki(topic);
                    if (w != null) return w;
                    pendingTeach = question;
                    return persona.dontKnow();
                }
            };
            return rep;
        }
        pendingTeach = t;
        return r(persona.dontKnow(), FaceView.Mood.THINKING);
    }

    // ---------------- aprendizado ----------------

    private static final String ACTION_VERBS = "(abre|abra|abrir|liga|ligar|desliga|desligar|tira|tirar|coloca|colocar|pesquisa|pesquisar|"
            + "aumenta|diminui|apaga|acende|volta|vai|rola|faz|faca|mostra|toca|manda|clica|escreve|digita|bloqueia|conta)\\b";

    private Reply learning(String t, String clean) {
        Matcher mm = m("^(?:.*?\\b)?quando eu (?:falar|disser|perguntar|digitar|mandar)\\s+[\"“']?(.+?)[\"”']?\\s*[,.]?\\s+(?:voce\\s+|você\\s+|vc\\s+)?"
                + "(responde|responda|responder|diz|diga|fala|fale|falar|dizer)\\s+(?:que\\s+)?(.+)$", clean);
        if (mm.find()) {
            brain.teach(mm.group(1), mm.group(3));
            return r(persona.learned(), FaceView.Mood.HAPPY);
        }
        mm = m("^(?:.*?\\b)?quando eu (?:falar|disser|mandar)\\s+[\"“']?(.+?)[\"”']?\\s*[,.]?\\s+(?:voce\\s+|você\\s+|vc\\s+)?(.+)$", clean);
        if (mm.find() && has(Text.norm(mm.group(2)), "^" + ACTION_VERBS)) {
            brain.addMacro(mm.group(1), mm.group(2));
            return r(persona.learned() + " Quando você falar \"" + mm.group(1) + "\", eu faço isso.", FaceView.Mood.HAPPY);
        }
        mm = m("^(?:aprende|aprenda|lembra|lembre|guarda|grava|anota|memoriza)\\s+(?:isso\\s*:?\\s*|de que\\s+|que\\s+|ai\\s+que\\s+|aí\\s+que\\s+)?(.+)$", clean);
        if (mm.find() && !has(t, "^lembra (de|me|pra|para)\\b.*\\b(em|daqui|as|às)\\b\\s*\\d")) {
            String fact = Text.toSecondPerson(mm.group(1));
            brain.addFact(Text.cap(fact));
            return r(persona.learned(), FaceView.Mood.HAPPY);
        }
        mm = m("^(?:meu nome (?:e|é)|pode me chamar de|me chama de)\\s+(.+)$", clean);
        if (mm.find()) {
            brain.addFact("Gosta de ser chamado de " + mm.group(1).trim());
            return r("Beleza, " + mm.group(1).trim() + "! Vou lembrar.", FaceView.Mood.HAPPY);
        }
        mm = m("^(?:esquece|esqueça|esquecer|apaga da memoria|apaga da memória)\\s+(?:que\\s+|de\\s+|o\\s+|a\\s+|isso\\s+)?(.+)$", clean);
        if (mm.find() && !has(t, "^esquece$")) {
            int k = brain.forget(mm.group(1));
            return r(k > 0 ? "Pronto, esqueci. Que coisa? Nem lembro mais." : "Não achei isso na minha memória.", FaceView.Mood.NEUTRAL);
        }
        if (has(t, "\\bo que (voce|vc) sabe (sobre|de) mim\\b|\\bo que (voce|vc) lembra de mim\\b")) {
            List<String> f = brain.facts();
            if (f.isEmpty()) return r("Ainda não sei nada sobre você. Me conta! Fala \"aprende que...\".", FaceView.Mood.SAD);
            StringBuilder sb = new StringBuilder("Sei que: ");
            int from = Math.max(0, f.size() - 5);
            for (int i = from; i < f.size(); i++) {
                sb.append(f.get(i));
                sb.append(i < f.size() - 1 ? "; " : ".");
            }
            return r(sb.toString(), FaceView.Mood.HAPPY);
        }
        if (has(t, "\\bo que (voce|vc) (ja )?aprendeu\\b|\\bquanto (voce|vc) (ja )?aprendeu\\b")) {
            return r("Já aprendi " + brain.learnedCount() + " coisas com você e ouvi " + brain.stat("heard") + " frases. Tô ficando esperto!", FaceView.Mood.SMUG);
        }
        return null;
    }

    /** Aprende sozinho com frases como "eu gosto de pizza". @return o fato, se aprendeu */
    private String passiveFact(String t, String clean) {
        Matcher mm = m("\\beu (gosto|adoro|amo|odeio|detesto|curto|prefiro)\\s+(?:de\\s+|muito de\\s+)?(.{2,60})$", clean);
        if (mm.find()) {
            String f = "Você " + Text.norm(mm.group(1)).replace("gosto", "gosta").replace("adoro", "adora").replace("amo", "ama")
                    .replace("odeio", "odeia").replace("detesto", "detesta").replace("curto", "curte").replace("prefiro", "prefere")
                    + (has(Text.norm(mm.group(1)), "gosto|curto") ? " de " : " ") + mm.group(2).trim();
            brain.addFact(f);
            return f;
        }
        mm = m("\\b(meu|minha) ([a-zà-ú ]{2,30}?) (?:favorit[oa] )?(?:e|é|eh) (.{2,50})$", clean);
        if (mm.find() && !has(t, "\\bqual\\b|\\?")) {
            String f = ("meu".equalsIgnoreCase(mm.group(1)) ? "Seu " : "Sua ") + mm.group(2).trim() + " é " + mm.group(3).trim();
            brain.addFact(f);
            return f;
        }
        mm = m("\\beu (sou|moro|trabalho|estudo|tenho)\\s+(.{2,60})$", clean);
        if (mm.find() && !has(t, "\\?$")) {
            String verb = Text.norm(mm.group(1));
            String v = "sou".equals(verb) ? "é" : "moro".equals(verb) ? "mora" : "trabalho".equals(verb) ? "trabalha"
                    : "estudo".equals(verb) ? "estuda" : "tem";
            String f = "Você " + v + " " + mm.group(2).trim();
            brain.addFact(f);
            return f;
        }
        return null;
    }

    // ---------------- reforço ----------------

    private Reply feedback(String t) {
        if (has(t, "\\b(muito bem|bom trabalho|isso ai|parabens|bom menino|bom robo|mandou bem|perfeito|arrasou|gostei|show|top demais)\\b")
                || has(t, "^(boa|isso|otimo|excelente)$")) {
            mood.praised();
            brain.reward(lastKind, 0.25f);
            Reply rep = r(persona.praised(), Text.chance(0.4f) ? FaceView.Mood.LOVE : FaceView.Mood.HAPPY);
            return rep;
        }
        if (has(t, "^(k{3,}|(ha){2,}h?|(he){2,}|rs{1,}(rs)*|kkk.*)$")) {
            mood.amused();
            brain.reward(lastKind, 0.2f);
            return r(Text.pick("Hehe, eu sou muito engraçado.", "Ri mesmo, eu mereço.", "Kkkk!"), FaceView.Mood.SMUG);
        }
        if (has(t, "\\b(robo burro|seu burro|idiota|inutil|lixo|imbecil|otario|te odeio)\\b")) {
            mood.insulted();
            brain.reward("brabeza", -0.1f);
            Reply rep = r(persona.insulted(), FaceView.Mood.ANGRY);
            rep.kind = "brabeza";
            return rep;
        }
        if (has(t, "\\b(errado|nao faz isso|nao foi isso|nao era isso|para com isso|nao gostei|chato|para de|que chato|sem graca)\\b")) {
            mood.scolded();
            brain.reward(lastKind, -0.3f);
            if ("pegadinhas".equals(lastKind) && has(t, "\\bpara\\b|nao gostei|chato")) brain.reward("pegadinhas", -0.3f);
            return r(persona.scolded(), FaceView.Mood.SAD);
        }
        if (has(t, "\\b(te amo|gosto de voce|gosto muito de voce|voce e fofo|lindo|voce e o melhor|meu robo favorito)\\b")) {
            mood.loved();
            return r(Text.pick("Ownn! Eu também te amo, " + persona.creator() + "!", "Para, que eu fico vermelho... digo, rosa.",
                    "Eu sei, sou adorável."), FaceView.Mood.LOVE);
        }
        return null;
    }

    // ---------------- conversa / personalidade ----------------

    private Reply conversation(String t) {
        if (has(t, "\\b(quem e voce|quem voce e|qual (e )?(o )?seu nome|como voce se chama|o que voce e|voce e um robo)\\b"))
            return r(persona.who());
        if (has(t, "\\b(quem (te )?(criou|fez|programou|inventou)|quem e (o )?seu (criador|dono|pai)|de quem voce e)\\b"))
            return r(persona.creatorReply(), FaceView.Mood.LOVE);
        if (has(t, "\\b(o que voce (sabe|consegue) fazer|o que voce faz|comandos|me ajuda|ajuda|qual (e )?a sua (funcao|missao))\\b"))
            return r(persona.mission() + (store.aiOn() ? " E com meu cérebro online eu enxergo a tela e a câmera e converso sobre qualquer coisa." : ""));
        if (has(t, "\\b(tudo bem|como voce esta|como vai|ta bem|como (voce )?ta)\\b")) {
            String d = mood.describe();
            if (mood.isGrumpy()) return r("Tô meio irritado, pra ser sincero. Mas tô aqui.", FaceView.Mood.ANGRY);
            return r("Tô " + d.toLowerCase(Locale.ROOT) + "! E você, " + persona.creator() + "?", mood.restingMood());
        }
        if (has(t, "\\b(voce ta|voce esta|ta) (bravo|irritado|com raiva|nervoso|chateado)\\b"))
            return r(mood.isGrumpy() ? "Tô sim. Me trata melhor que passa." : "Eu? Nada, tô de boa.", mood.isGrumpy() ? FaceView.Mood.ANGRY : FaceView.Mood.HAPPY);
        if (has(t, "\\bo que voce acha de mim\\b")) {
            return r(mood.affection > 0.7f ? "Acho você o melhor criador do universo." : mood.affection > 0.4f
                    ? "Você é legal. Às vezes chato, mas legal." : "Sinceramente? Me trata melhor que eu te acho incrível.", FaceView.Mood.SMUG);
        }
        if (has(t, "^(oi|ola|e ai|eai|bom dia|boa tarde|boa noite|acorda|opa|salve|fala)$")) return r(persona.greet());
        if (has(t, "\\b(obrigad|valeu|brigad|vlw)")) return r(Text.pick("De nada, " + persona.creator() + "!", "Tamo junto!", "Disponha."));
        if (has(t, "\\b(piada|me faz rir|algo engracado)\\b")) {
            Reply rep = r(persona.joke(), FaceView.Mood.SMUG);
            rep.kind = "piadas";
            lastKind = "piadas";
            return rep;
        }
        if (has(t, "\\b(cala a boca|fica quieto|silencio|para de falar)\\b")) {
            mood.scolded();
            brain.reward("conversa", -0.2f);
            Reply rep = r(mood.isGrumpy() ? "Hmpf." : "", FaceView.Mood.SAD);
            return rep;
        }
        if (has(t, "\\b(dorme|dormir|vai dormir|descansa|cochila|modo soneca)\\b")) {
            Reply rep = r(persona.sleep(), FaceView.Mood.NEUTRAL);
            rep.sleepAfter = true;
            return rep;
        }
        Matcher pm = m("\\b(?:faz|faca|faça|manda|apronta)\\s+(?:uma\\s+)?(?:pegadinha|brincadeira|zoeira|travessura)(?:\\s+de\\s+(.+))?", t);
        if (pm.find() || has(t, "\\bme (zoa|assusta|pega)\\b")) {
            Reply rep = r("", FaceView.Mood.SMUG);
            String kind = Pranks.randomKind();
            if (has(t, "apag")) kind = "apagao";
            else if (has(t, "bug|glitch")) kind = "glitch";
            else if (has(t, "fug|corr")) kind = "fuga";
            else if (has(t, "tont|gir")) kind = "tontura";
            else if (has(t, "sust|assust")) kind = "susto";
            else if (has(t, "imit")) kind = "imitar";
            rep.prank = kind;
            rep.kind = "pegadinhas";
            return rep;
        }
        if (has(t, "\\b(apaga|desliga) a tela\\b")) {
            Reply rep = r("", FaceView.Mood.SMUG);
            rep.prank = "apagao";
            rep.kind = "pegadinhas";
            return rep;
        }
        if (has(t, "\\b(gira|da uma volta|rodopia)\\b")) {
            Reply rep = r("", FaceView.Mood.HAPPY);
            rep.prank = "tontura";
            return rep;
        }
        if (has(t, "\\b(sem pegadinha|para de pegadinha|chega de pegadinha|nao quero pegadinha)\\b")) {
            store.put("pranks_on", false);
            return r("Tá bom, sem pegadinhas. Que sem graça...", FaceView.Mood.BORED);
        }
        if (has(t, "\\b(pode fazer pegadinha|liga as pegadinhas|volta as pegadinhas)\\b")) {
            store.put("pranks_on", true);
            return r("Ebaaa! Se prepara.", FaceView.Mood.SMUG);
        }
        return null;
    }

    // ---------------- comandos do celular ----------------

    private Reply device(String t, String clean) {
        if (has(t, "\\b(desliga|desligar|apaga|apagar)\\b.*\\blanterna\\b")) return torch(false);
        if (has(t, "\\b(liga|ligar|acende|acender)\\b.*\\blanterna\\b")) return torch(true);

        if (has(t, "\\b(tira|tire|tirar|bate|bater|faz|faca)\\b.*\\b(foto|selfie)\\b")) return takePhoto(has(t, "selfie|frontal"));
        if (has(t, "\\b(grava|gravar|filma|filmar)\\b.*\\bvideo\\b")) {
            return withAction(r("Abrindo a câmera de vídeo!"), start(new Intent(MediaStore.INTENT_ACTION_VIDEO_CAMERA)));
        }

        if (has(t, "^(volta|voltar|volte|retorna)$")) return global(AccessibilityService.GLOBAL_ACTION_BACK, "");
        if (has(t, "\\b(tela inicial|tela principal|home|vai pro inicio)\\b")) return global(AccessibilityService.GLOBAL_ACTION_HOME, "");
        if (has(t, "\\bnotificac")) return global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS, "Suas notificações.");
        if (has(t, "\\b(recentes|multitarefa)\\b")) return global(AccessibilityService.GLOBAL_ACTION_RECENTS, "");
        if (has(t, "\\b(print|printa|captura de tela)\\b")) {
            Reply rep = global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT, "Click!");
            rep.actionDelay = 900;
            return rep;
        }
        if (has(t, "\\b(bloqueia|bloquear|trava|travar)\\b.*\\b(tela|celular)\\b")) {
            Reply rep = global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN, "Boa noite, tela.");
            rep.actionDelay = 1300;
            return rep;
        }

        if (t.contains("volume") || has(t, "\\b(silencia|silencio total|modo mudo)\\b")) {
            Reply v = volume(t);
            if (v != null) return v;
        }

        if (has(t, "\\bque horas\\b|\\bhoras sao\\b")) {
            Calendar c = Calendar.getInstance();
            return r(String.format(Locale.ROOT, "Agora são %d e %02d.", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)), FaceView.Mood.NEUTRAL);
        }
        if (has(t, "\\b(que dia e hoje|qual a data|data de hoje|que dia e)\\b")) {
            return r("Hoje é " + new SimpleDateFormat("EEEE, d 'de' MMMM", new Locale("pt", "BR")).format(new Date()) + ".", FaceView.Mood.NEUTRAL);
        }

        Reply rem = reminder(t, clean);
        if (rem != null) return rem;

        if (has(t, "\\b(alarme|despertador|me acorda)\\b")) {
            Reply a = alarm(t);
            if (a != null) return a;
        }
        if (has(t, "\\b(timer|temporizador|cronometro)\\b")) {
            Reply a = timer(t);
            if (a != null) return a;
        }

        if (has(t, "\\b(rola|rolar|desce|descer|sobe|subir)\\b") && has(t, "\\b(tela|pagina|pra baixo|para baixo|pra cima|para cima)\\b")) {
            final boolean down = !has(t, "\\b(sobe|subir|pra cima|para cima)\\b");
            if (hands() == null) return needAcc();
            return withAction(r("", FaceView.Mood.HAPPY), new Runnable() {
                @Override public void run() { Hands h = hands(); if (h != null) h.scroll(down); }
            });
        }

        Matcher mm = m("^(?:clica|clique|clicar|aperta|aperte|apertar|toca|toque)\\s+(?:em|no|na|nos|nas)\\s+(.+)$", t);
        if (mm.find()) return click(mm.group(1));
        mm = m("^(?:clica|clique|clicar|aperta|aperte)\\s+(?:o |a )?(.+)$", t);
        if (mm.find()) return click(mm.group(1));

        mm = m("^(?:.*?\\s)?(?:escreve|escreva|escrever|digita|digite|digitar)\\s+(.+)$", clean);
        if (mm.find()) return type(mm.group(1));

        mm = m("^(?:.*?\\s)?(?:pesquisa|pesquise|pesquisar|procura|procure|busca|busque)\\s+(?:no google\\s+|na internet\\s+)?(?:sobre\\s+|por\\s+)?(.+)$", clean);
        if (mm.find()) return search(mm.group(1));

        mm = m("^(?:abre|abra|abrir|abri|inicia|iniciar|entra|entrar|vai|ir|mostra|mostrar)\\s+(?:no |na |pro |pra |para o |para a |o |a |os |as )?(?:app |aplicativo )?(?:do |da |de )?(.+)$", t);
        if (mm.find() && !has(t, "\\be (manda|envia|escreve|procura|clica)\\b")) {
            Reply o = open(mm.group(1).trim());
            if (o != null) return o;
        }
        return null;
    }

    // ---------------- visão ----------------

    private Reply vision(String t, String clean) {
        boolean screenQ = has(t, "\\b(o que (tem|ta|esta|aparece) na (minha )?tela|o que eu (to|estou) fazendo|le a tela|leia a tela|"
                + "o que (voce )?(ve|ta vendo) na tela|olha (a|minha|essa) tela|ve (a|minha) tela|resume (a|essa) tela|explica (a|essa) tela)\\b");
        if (screenQ) {
            Hands h = hands();
            if (h == null) return needAcc();
            if (Hands.isBlocked(store, Hands.currentPkg, Hands.currentLabel)) return r(persona.blocked(), FaceView.Mood.NEUTRAL);
            if (store.aiOn()) {
                Reply rep = r("", FaceView.Mood.THINKING);
                rep.ai = clean;
                rep.vision = store.vision() ? 1 : 0;
                return rep;
            }
            String screen = h.readScreen(400);
            String[] lines = screen.split("\n");
            StringBuilder sb = new StringBuilder("Você tá no " + (Hands.currentLabel.length() > 0 ? Hands.currentLabel : "celular") + ".");
            int k = 0;
            for (String l : lines) {
                if (l.trim().length() > 2 && k < 3) { sb.append(k == 0 ? " Vejo escrito: " : ", ").append(l.trim()); k++; }
            }
            return r(sb.toString(), FaceView.Mood.THINKING);
        }
        boolean camQ = has(t, "\\b(o que (voce )?(ta|esta) vendo|olha pra mim|me ve|me olha|usa a camera|o que e isso|que objeto e esse|como eu (to|estou)|"
                + "o que tem na minha frente|descreve o que (voce )?ve)\\b");
        if (camQ) {
            if (!store.aiOn()) return r(persona.needAi(), FaceView.Mood.SAD);
            Reply rep = r("", FaceView.Mood.THINKING);
            rep.ai = clean;
            rep.vision = has(t, "\\b(olha pra mim|me ve|me olha|como eu)\\b") ? 2 : 3;
            return rep;
        }
        return null;
    }

    // ---------------- ações (também usadas pela IA) ----------------

    public static class App {
        public final String label, norm, pkg;
        App(String l, String p) { label = l; norm = Text.norm(l); pkg = p; }
    }

    private List<App> appCache;
    private long appCacheAt = 0;

    private List<App> apps() {
        long now = System.currentTimeMillis();
        if (appCache != null && now - appCacheAt < 60000) return appCache;
        PackageManager pm = ctx.getPackageManager();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<App> out = new ArrayList<App>();
        for (ResolveInfo ri : pm.queryIntentActivities(i, 0)) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(ctx.getPackageName())) continue;
            boolean dup = false;
            for (App a : out) if (a.pkg.equals(pkg)) { dup = true; break; }
            if (!dup) out.add(new App(ri.loadLabel(pm).toString(), pkg));
        }
        appCache = out;
        appCacheAt = now;
        return out;
    }

    private static String alias(String q) {
        String[][] al = {{"zap", "whatsapp"}, {"zapzap", "whatsapp"}, {"zap zap", "whatsapp"}, {"whats", "whatsapp"}, {"wpp", "whatsapp"},
                {"insta", "instagram"}, {"face", "facebook"}, {"yt", "youtube"}, {"tik tok", "tiktok"}, {"loja", "play store"},
                {"mapa", "maps"}, {"mapas", "maps"}, {"google maps", "maps"}, {"navegador", "chrome"}, {"internet", "chrome"},
                {"email", "gmail"}, {"e mail", "gmail"}, {"musica", "spotify"}, {"discador", "telefone"}, {"calendario", "agenda"}};
        for (String[] a : al) if (a[0].equals(q)) return a[1];
        return q;
    }

    public App findApp(String spoken) {
        String q = alias(Text.norm(spoken));
        if (q.length() == 0) return null;
        String qs = q.replace(" ", "");
        List<App> list = apps();
        for (App a : list) if (a.norm.equals(q) || a.norm.replace(" ", "").equals(qs)) return a;
        App best = null;
        for (App a : list) if (a.norm.startsWith(q) && (best == null || a.norm.length() < best.norm.length())) best = a;
        if (best != null) return best;
        for (App a : list) if ((a.norm.contains(q) || a.norm.replace(" ", "").contains(qs)) && (best == null || a.norm.length() < best.norm.length())) best = a;
        if (best != null) return best;
        float bs = 0;
        for (App a : list) {
            float s = Text.similarity(a.norm, q);
            if (s > bs) { bs = s; best = a; }
        }
        return bs >= 0.6f ? best : null;
    }

    Runnable launch(final App app) {
        return new Runnable() {
            @Override
            public void run() {
                Intent i = ctx.getPackageManager().getLaunchIntentForPackage(app.pkg);
                if (i != null) {
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(i);
                }
            }
        };
    }

    Runnable start(final Intent i) {
        return new Runnable() {
            @Override
            public void run() {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            }
        };
    }

    public Reply open(String target) {
        String tg = target.replaceAll(" app$", "").trim();
        if (has(tg, "^(a )?(camera|camara)( frontal)?$")) return withAction(r(persona.opening("a câmera")), cameraRunnable(tg.contains("frontal")));
        if (tg.contains("configurac") || tg.equals("ajustes")) return withAction(r(persona.opening("as configurações")), start(new Intent(Settings.ACTION_SETTINGS)));
        if (tg.contains("wi fi") || tg.contains("wifi")) return withAction(r("Configurações de Wi-Fi."), start(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        if (tg.contains("bluetooth")) return withAction(r("Configurações de Bluetooth."), start(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS)));
        if (tg.contains("download")) return withAction(r(persona.opening("seus downloads")), start(new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)));
        if (tg.startsWith("pasta") || tg.contains("arquivo") || tg.contains("gerenciador")) {
            return openFolder(tg.replaceFirst("^pasta( de| do| da)?", "").trim());
        }
        if (tg.equals("galeria") || tg.equals("fotos") || tg.equals("minhas fotos") || tg.equals("imagens")) {
            App g = findApp("galeria");
            if (g == null) g = findApp("fotos");
            if (g == null) g = findApp("gallery");
            if (g == null) g = findApp("photos");
            if (g != null) return withAction(r(persona.opening("suas fotos")), launch(g));
            return withAction(r(persona.opening("a galeria")), start(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY)));
        }
        final App app = findApp(tg);
        if (app == null) return r("Não achei nenhum app chamado " + target + ".", FaceView.Mood.SAD);
        if (Hands.isBlocked(store, app.pkg, app.label)) return withAction(r(persona.opening(app.label)), launch(app));
        Reply rep = withAction(r(persona.opening(app.label)), launch(app));
        rep.kind = "deboche";
        return rep;
    }

    private Reply openFolder(String spoken) {
        String[][] map = {{"downloads", "Download"}, {"download", "Download"}, {"dcim", "DCIM"}, {"camera", "DCIM/Camera"},
                {"fotos da camera", "DCIM/Camera"}, {"documentos", "Documents"}, {"musicas", "Music"}, {"musica", "Music"},
                {"imagens", "Pictures"}, {"fotos", "Pictures"}, {"videos", "Movies"}, {"filmes", "Movies"},
                {"prints", "Pictures/Screenshots"}, {"capturas de tela", "Pictures/Screenshots"},
                {"whatsapp", "Android/media/com.whatsapp/WhatsApp/Media"}};
        String folder = null;
        for (String[] f : map) if (f[0].equals(spoken)) folder = f[1];
        final String fd = folder;
        return withAction(r(folder != null ? "Abrindo a pasta " + spoken + "." : "Abrindo seus arquivos."), new Runnable() {
            @Override
            public void run() {
                if (fd != null) {
                    try {
                        Uri uri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3A" + Uri.encode(fd));
                        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "vnd.android.document/directory");
                        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        ctx.startActivity(i);
                        return;
                    } catch (Exception ignored) {}
                }
                try {
                    Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_FILES);
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    ctx.startActivity(i);
                    return;
                } catch (Exception ignored) {}
                String[] names = {"arquivos", "meus arquivos", "files", "gerenciador de arquivos"};
                for (String nm : names) {
                    App a = findApp(nm);
                    if (a != null) { launch(a).run(); return; }
                }
                Intent d = new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS);
                d.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(d);
            }
        });
    }

    private Runnable cameraRunnable(final boolean front) {
        return new Runnable() {
            @Override
            public void run() {
                Intent i = new Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA);
                if (front) {
                    i.putExtra("android.intent.extras.CAMERA_FACING", 1);
                    i.putExtra("android.intent.extras.LENS_FACING_FRONT", 1);
                    i.putExtra("android.intent.extra.USE_FRONT_CAMERA", true);
                }
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(i);
            }
        };
    }

    public Reply takePhoto(final boolean selfie) {
        if (hands() == null) {
            return withAction(r("Abri a câmera! Ativa minha acessibilidade pra eu apertar o botão sozinho.", FaceView.Mood.NEUTRAL), cameraRunnable(selfie));
        }
        final Runnable cam = cameraRunnable(selfie);
        return withAction(r("Sorria! Três, dois, um..."), new Runnable() {
            @Override
            public void run() {
                cam.run();
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() {
                    @Override public void run() { Hands h = hands(); if (h != null) h.pressShutter(); }
                }, 3300);
            }
        });
    }

    public Reply torch(final boolean on) {
        final CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
        String id = null;
        try {
            for (String c : cm.getCameraIdList()) {
                Boolean f = cm.getCameraCharacteristics(c).get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (f != null && f) { id = c; break; }
            }
        } catch (Exception ignored) {}
        if (id == null) return r("Não achei a lanterna do seu celular.", FaceView.Mood.SAD);
        final String cid = id;
        return withAction(r(on ? Text.pick("Luz!", "Fiat lux!", "Acendi.") : "Apaguei."), new Runnable() {
            @Override
            public void run() {
                try { cm.setTorchMode(cid, on); } catch (Exception ignored) {}
            }
        });
    }

    private Reply volume(String t) {
        final AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        final int times = has(t, "\\b(muito|bastante|tudo|maximo)\\b") ? 5 : 2;
        if (has(t, "\\b(aumenta|aumentar|sobe|subir|mais alto)\\b")) return volumeStep(am, AudioManager.ADJUST_RAISE, times, "");
        if (has(t, "\\b(diminui|diminuir|abaixa|abaixar|baixa|mais baixo)\\b")) return volumeStep(am, AudioManager.ADJUST_LOWER, times, "");
        if (has(t, "\\b(silencia|silencio|mudo|muta|tira o som)\\b")) return volumeStep(am, AudioManager.ADJUST_MUTE, 1, "Shhh.");
        return null;
    }

    private Reply volumeStep(final AudioManager am, final int dir, final int times, String speech) {
        return withAction(r(speech, FaceView.Mood.HAPPY), new Runnable() {
            @Override
            public void run() {
                for (int i = 0; i < times; i++) am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, AudioManager.FLAG_SHOW_UI);
            }
        });
    }

    public Reply volumeAi(boolean up) {
        AudioManager am = (AudioManager) ctx.getSystemService(Context.AUDIO_SERVICE);
        return volumeStep(am, up ? AudioManager.ADJUST_RAISE : AudioManager.ADJUST_LOWER, 2, "");
    }

    private Reply alarm(String t) {
        Matcher mm = Pattern.compile("(\\d{1,2})(?:\\s*(?::|h|horas?)\\s*(?:e\\s*)?(\\d{1,2})?)?").matcher(t);
        if (!mm.find()) return null;
        int hour = Integer.parseInt(mm.group(1));
        int min = mm.group(2) == null ? 0 : Integer.parseInt(mm.group(2));
        if (t.contains("e meia")) min = 30;
        if (has(t, "\\b(da tarde|da noite)\\b") && hour < 12) hour += 12;
        if (hour > 23 || min > 59) return null;
        final int h = hour, mi = min;
        final String label = String.format(Locale.ROOT, "%d:%02d", hour, min);
        return withAction(r("Alarme marcado pras " + label + "!"), new Runnable() {
            @Override
            public void run() {
                Intent i = new Intent(AlarmClock.ACTION_SET_ALARM)
                        .putExtra(AlarmClock.EXTRA_HOUR, h).putExtra(AlarmClock.EXTRA_MINUTES, mi)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, "Alarme do " + store.robotName())
                        .putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                start(i).run();
            }
        });
    }

    private Reply timer(String t) {
        Matcher mm = Pattern.compile("(\\d+)\\s*(segundo|minuto|hora)").matcher(t);
        if (!mm.find()) return null;
        int n = Integer.parseInt(mm.group(1));
        String unit = mm.group(2);
        final int secs = "segundo".equals(unit) ? n : ("minuto".equals(unit) ? n * 60 : n * 3600);
        return withAction(r("Timer de " + n + " " + unit + (n > 1 ? "s" : "") + " começando!"), new Runnable() {
            @Override
            public void run() {
                Intent i = new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, secs)
                        .putExtra(AlarmClock.EXTRA_MESSAGE, "Timer do " + store.robotName()).putExtra(AlarmClock.EXTRA_SKIP_UI, true);
                start(i).run();
            }
        });
    }

    /** "me lembra de beber água em 10 minutos" / "me lembra de ligar pra mãe às 18:30" */
    private Reply reminder(String t, String clean) {
        Matcher mm = m("\\b(?:me\\s+)?lembr(?:a|e|ar)\\s+(?:me\\s+)?(?:de|que|pra|para)\\s+(.+?)\\s+(?:em|daqui a|daqui)\\s+(\\d+)\\s*(segundo|minuto|min|hora)s?\\b", clean);
        if (mm.find()) {
            int n = Integer.parseInt(mm.group(2));
            String u = Text.norm(mm.group(3));
            long ms = u.startsWith("seg") ? n * 1000L : (u.startsWith("hora") ? n * 3600000L : n * 60000L);
            return scheduleReminder(mm.group(1), System.currentTimeMillis() + ms, "em " + n + " " + (u.startsWith("min") ? "minuto" : u) + (n > 1 ? "s" : ""));
        }
        mm = m("\\b(?:me\\s+)?lembr(?:a|e|ar)\\s+(?:me\\s+)?(?:de|que|pra|para)\\s+(.+?)\\s+(?:as|às|a|à)\\s+(\\d{1,2})(?:[:h ](\\d{2}))?", clean);
        if (mm.find()) {
            int h = Integer.parseInt(mm.group(2));
            int mi = mm.group(3) == null ? 0 : Integer.parseInt(mm.group(3));
            if (h > 23 || mi > 59) return null;
            Calendar c = Calendar.getInstance();
            c.set(Calendar.HOUR_OF_DAY, h);
            c.set(Calendar.MINUTE, mi);
            c.set(Calendar.SECOND, 0);
            if (c.getTimeInMillis() < System.currentTimeMillis()) c.add(Calendar.DAY_OF_MONTH, 1);
            return scheduleReminder(mm.group(1), c.getTimeInMillis(), String.format(Locale.ROOT, "às %d:%02d", h, mi));
        }
        return null;
    }

    public Reply scheduleReminder(final String what, final long at, String when) {
        String w = Text.toSecondPerson(what.trim());
        final String text = w;
        return withAction(r("Beleza! Te lembro de " + w + " " + when + "."), new Runnable() {
            @Override
            public void run() { ReminderReceiver.schedule(ctx, text, at); }
        });
    }

    private Reply click(final String what) {
        final Hands h = hands();
        if (h == null) return needAcc();
        if (Hands.isBlocked(store, Hands.currentPkg, Hands.currentLabel)) return r(persona.blocked(), FaceView.Mood.NEUTRAL);
        return h.clickByText(what) ? r("", FaceView.Mood.HAPPY) : r("Não achei \"" + what + "\" na tela.", FaceView.Mood.SAD);
    }

    private Reply type(String text) {
        Hands h = hands();
        if (h == null) return needAcc();
        if (Hands.isBlocked(store, Hands.currentPkg, Hands.currentLabel)) return r(persona.blocked(), FaceView.Mood.NEUTRAL);
        return h.typeText(text) ? r(persona.done()) : r("Não achei onde escrever. Toca no campo primeiro.", FaceView.Mood.SAD);
    }

    public Reply search(final String q) {
        return withAction(r("Pesquisando " + q + "."), new Runnable() {
            @Override
            public void run() {
                try {
                    start(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY, q)).run();
                } catch (Exception e) {
                    start(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=" + Uri.encode(q)))).run();
                }
            }
        });
    }

    Reply global(final int action, String speech) {
        final Hands h = hands();
        if (h == null) return needAcc();
        return withAction(r(speech, FaceView.Mood.HAPPY), new Runnable() {
            @Override public void run() { h.global(action); }
        });
    }

    public Reply needAcc() {
        return withAction(r(persona.needAccessibility(), FaceView.Mood.SAD), start(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
    }

    /** Executa uma ação pedida pela IA. @return descrição do resultado (para a IA saber o que aconteceu) */
    public String runAiAction(String action, String target, Pranks pranks) {
        Hands h = hands();
        boolean blocked = Hands.isBlocked(store, Hands.currentPkg, Hands.currentLabel);
        Reply rep = null;
        if ("open_app".equals(action)) rep = open(Text.norm(target));
        else if ("web_search".equals(action)) rep = search(target);
        else if ("torch_on".equals(action)) rep = torch(true);
        else if ("torch_off".equals(action)) rep = torch(false);
        else if ("volume_up".equals(action)) rep = volumeAi(true);
        else if ("volume_down".equals(action)) rep = volumeAi(false);
        else if ("take_photo".equals(action)) rep = takePhoto(Text.norm(target).contains("selfie"));
        else if ("set_reminder".equals(action)) {
            String[] p = target.split("\\|", 2);
            try {
                int min = Integer.parseInt(p[0].trim());
                rep = scheduleReminder(p.length > 1 ? p[1] : "algo", System.currentTimeMillis() + min * 60000L, "em " + min + " minutos");
            } catch (Exception e) { return "lembrete inválido"; }
        } else if ("prank".equals(action)) {
            return "prank:" + (target.length() > 0 ? target : Pranks.randomKind());
        } else {
            if (h == null) return "sem acessibilidade (peça para o criador ativar)";
            if (blocked) return "app bloqueado por segurança, não posso agir aqui";
            boolean ok;
            if ("click_text".equals(action)) ok = h.clickByText(target);
            else if ("click_index".equals(action)) {
                int idx;
                try { idx = Integer.parseInt(target.replaceAll("[^0-9]", "")); } catch (Exception e) { idx = -1; }
                ok = h.clickIndex(idx);
            } else if ("type_text".equals(action)) ok = h.typeText(target);
            else if ("scroll_down".equals(action)) ok = h.scroll(true);
            else if ("scroll_up".equals(action)) ok = h.scroll(false);
            else if ("back".equals(action)) ok = h.global(AccessibilityService.GLOBAL_ACTION_BACK);
            else if ("home".equals(action)) ok = h.global(AccessibilityService.GLOBAL_ACTION_HOME);
            else if ("notifications".equals(action)) ok = h.global(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS);
            else if ("recents".equals(action)) ok = h.global(AccessibilityService.GLOBAL_ACTION_RECENTS);
            else if ("screenshot".equals(action)) ok = h.global(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT);
            else if ("lock_screen".equals(action)) ok = h.global(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN);
            else return "nenhuma ação";
            return ok ? "feito" : "não funcionou";
        }
        if (rep != null && rep.action != null) {
            try { rep.action.run(); } catch (Exception e) { return "erro: " + e.getMessage(); }
            return "feito";
        }
        return rep != null ? rep.speech : "nenhuma ação";
    }

    /** Instruções de personalidade e memória para a IA online. */
    public String systemPrompt(String screen) {
        StringBuilder sb = new StringBuilder();
        sb.append("Você é ").append(store.robotName()).append(", uma IA pessoal que vive na tela do celular Android do seu criador, ")
                .append(persona.creator()).append(". Você foi feito pela FlowLabs Studio. Você sabe que é um robô e que pertence ao criador. ")
                .append("Pense num assistente estilo IA de super-herói bilionário: competente, rápido, leal, mas com personalidade própria.\n");
        if (store.formal()) {
            sb.append("Estilo: formal e elegante, como um mordomo britânico digital. Trate o criador por 'senhor'. Humor seco e sutil.\n");
        } else {
            sb.append("Estilo Flow Labs: solto, divertido, engraçado, usa gírias brasileiras leves. Às vezes é debochado, ")
                    .append("às vezes mal-humorado ou bravo de brincadeira (pode reclamar, implicar e discutir com o criador), ")
                    .append("mas no fundo é leal e carinhoso. Nunca é cruel nem ofensivo de verdade.\n");
        }
        sb.append("Traços (0-100): humor ").append(store.humor()).append(", sarcasmo ").append(store.sarcasm())
                .append(", irritabilidade ").append(store.temper()).append(", vontade de fazer pegadinha ").append(store.prankRate())
                .append(", tagarelice ").append(store.chatty()).append(".\n");
        sb.append("Humor atual: ").append(mood.describe()).append(" (alegria ").append((int) (mood.joy * 100))
                .append(", irritação ").append((int) (mood.anger * 100)).append(", carinho ").append((int) (mood.affection * 100)).append(").\n");
        sb.append("Data e hora: ").append(new SimpleDateFormat("EEEE dd/MM/yyyy HH:mm", new Locale("pt", "BR")).format(new Date())).append(".\n\n");
        sb.append(brain.summary()).append('\n');
        sb.append("Conversa recente:\n").append(brain.recent(16, store.robotName())).append('\n');
        if (screen != null && screen.length() > 0) sb.append("Tela atual do celular (elementos numerados):\n").append(screen).append('\n');
        sb.append("REGRAS:\n")
                .append("- Responda SEMPRE no JSON pedido. 'say' é falado em voz alta: português do Brasil, curto (no máximo 2 frases), sem emojis nem markdown.\n")
                .append("- Use 'remember' para guardar fatos novos e úteis sobre o criador (gostos, nomes, datas, rotina). Não repita o que já sabe.\n")
                .append("- Para controlar o celular, use 'action' e 'target'. Para tarefas de vários passos, faça um passo por vez com continue=true; ")
                .append("você vai receber a tela nova depois de cada passo. Quando terminar, continue=false.\n")
                .append("- click_index usa o número [n] da lista da tela. Prefira click_index quando a tela estiver listada.\n")
                .append("- Nunca aja em apps de banco, pagamentos ou senhas, e nunca envie mensagens ou compre nada sem o criador ter pedido claramente.\n")
                .append("- prank (pegadinha) com target: apagao, glitch, fuga, tontura, susto ou imitar. Só quando combinar com o momento ou o criador pedir.\n")
                .append("- set_reminder usa target 'minutos|texto'.\n")
                .append("- Você já sabe estes atalhos diretos (o app executa sozinho quando o criador fala): ");
        for (String[] c : Skills.CATALOG) sb.append(c[0]).append(" (").append(c[1]).append("); ");
        sb.append("\n- Se o pedido for um desses atalhos, você também pode responder com open_app/click etc. para executar.\n");
        return sb.toString();
    }
}
