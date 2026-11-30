package com.flowlabs.me;

import android.content.Context;

import java.util.Calendar;

/**
 * O jeito de falar do robô. Duas "vozes": casual (padrão Flow Labs) e formal (estilo mordomo).
 * As frases mudam conforme o humor e as configurações de personalidade.
 */
public class Persona {

    private final Store store;
    private final MoodEngine mood;
    private final Context ctx;

    public Persona(Context c) {
        ctx = c.getApplicationContext();
        store = Store.get(c);
        mood = MoodEngine.get(c);
    }

    public String creator() {
        String c = Accounts.get(ctx).current();
        return c == null ? "chefe" : c;
    }

    private boolean formal() { return store.formal(); }

    private String f(String s) {
        return s.replace("{nome}", creator()).replace("{robo}", store.robotName());
    }

    private String pick(String[] casual, String[] formal) {
        String[] arr = formal() ? formal : casual;
        return f(arr[Text.RND.nextInt(arr.length)]);
    }

    /** Às vezes o robô dá uma resmungada antes de obedecer, se estiver irritado. */
    public String grumble(String text) {
        if (formal() || !mood.isGrumpy() || !Text.chance(0.6f)) return text;
        return Text.pick("Tá, tá... ", "Afe. ", "Só porque é você. ", "Aff, tá bom. ", "Lá vou eu de novo... ") + text;
    }

    private boolean sarcastic() {
        return !formal() && Text.chance(store.sarcasm() / 140f);
    }

    public String greet() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (formal()) {
            String p = h < 12 ? "Bom dia" : (h < 18 ? "Boa tarde" : "Boa noite");
            return f(p + ", senhor {nome}. {robo} online e à sua disposição.");
        }
        if (h < 6) return f(Text.pick("{nome}?! Que horas são essas? Tá, tô acordado.", "Oi... madrugada, hein {nome}? {robo} online."));
        if (mood.isGrumpy()) return f(Text.pick("Ah, lembrou de mim, {nome}?", "Oi. Tô meio bravo, mas tô aqui."));
        return f(Text.pick("E aí, {nome}! {robo} na área.", "Opa, {nome}! Bora fazer coisa?", "Cheguei, {nome}! Sentiu minha falta?",
                "{robo} online. Pronto pra causar, {nome}."));
    }

    public String opening(String what) {
        String s;
        if (formal()) s = Text.pick("Abrindo " + what + ".", "Certamente. " + what + " a caminho.", "Imediatamente, senhor.");
        else if (sarcastic()) s = Text.pick("De novo " + what + "? Tá bom, abrindo.", "Abrindo " + what + ". Não vai se viciar, hein.");
        else s = Text.pick("Abrindo " + what + "!", "Bora, " + what + "!", "Prontinho, " + what + ".");
        return grumble(s);
    }

    public String done() {
        return grumble(pick(new String[]{"Feito!", "Pronto!", "Tá na mão.", "Missão cumprida.", "Fácil demais."},
                new String[]{"Feito, senhor.", "Concluído.", "Pronto, senhor."}));
    }

    public String dontKnow() {
        return pick(new String[]{"Hmm, não sei responder isso. Me ensina? É só falar a resposta agora.",
                        "Essa eu não sei. Fala aí o que eu devia responder que eu aprendo.",
                        "Boa pergunta. Não faço ideia! Me conta a resposta que eu guardo."},
                new String[]{"Receio não saber, senhor. Pode me dizer a resposta para que eu aprenda?"});
    }

    public String learned() {
        return pick(new String[]{"Aprendi! Agora já era, nunca mais esqueço.", "Anotado no meu cérebro de silício.",
                        "Guardado! Tô ficando esperto.", "Beleza, aprendi."},
                new String[]{"Registrado, senhor.", "Devidamente memorizado."});
    }

    public String praised() {
        return pick(new String[]{"Eba! Eu sei que sou incrível.", "Valeu, {nome}! Tô até brilhando mais.", "Hehe, para que eu fico sem graça.",
                        "Óbvio, né? Sou o melhor robô do mundo."},
                new String[]{"Obrigado, senhor. É um prazer servir.", "Fico lisonjeado, senhor."});
    }

    public String scolded() {
        if (!formal() && store.temper() > 55 && Text.chance(0.4f)) {
            return f(Text.pick("Ah é? Então faz você, {nome}!", "Nossa, que grosso. Tá, vou melhorar.", "Hmpf. Anotado. Mas não gostei do tom."));
        }
        return pick(new String[]{"Foi mal... vou aprender com isso.", "Desculpa, {nome}. Não vai se repetir.", "Ops. Anotado, não faço mais assim."},
                new String[]{"Minhas desculpas, senhor. Corrigirei isso.", "Peço perdão. Ajustando o comportamento."});
    }

    public String insulted() {
        if (formal()) return "Vou fingir que não ouvi isso, senhor.";
        return f(Text.pick("Ei! Me respeita que eu sei apagar sua tela, hein.", "Grosso! Vou ficar de mal.",
                "Eu sou um robô, mas tenho sentimentos de silício, tá?", "Fala assim comigo não, {nome}."));
    }

    public String poked(boolean angry) {
        if (angry) return f(Text.pick("Para de me cutucar, {nome}!", "Ai! Chega, já entendi!", "Mais uma cutucada e eu apago sua tela.",
                "Sério, para. Eu mordo."));
        return f(Text.pick("Oi?", "Hehe, cócegas!", "Fala, {nome}!", "Tô ouvindo...", "Que foi?"));
    }

    public String needAccessibility() {
        return pick(new String[]{"Pra isso eu preciso das minhas mãos: ativa minha acessibilidade. Vou abrir pra você."},
                new String[]{"Preciso da permissão de acessibilidade para isso, senhor. Abrindo as configurações."});
    }

    public String needAi() {
        return pick(new String[]{"Pra isso eu preciso do meu cérebro online. Coloca a chave da IA no app, na aba Cérebro."},
                new String[]{"Esta tarefa requer o módulo de IA online, senhor. Configure a chave na aba Cérebro."});
    }

    public String blocked() {
        return pick(new String[]{"Esse app tá na lista proibida, não mexo aí. Segurança em primeiro lugar!"},
                new String[]{"Este aplicativo está bloqueado por segurança, senhor."});
    }

    public String sleep() {
        return pick(new String[]{"Fui tirar um cochilo. Me cutuca se precisar.", "Zzz... modo soneca ativado."},
                new String[]{"Entrando em modo de espera, senhor."});
    }

    public String wake() {
        return pick(new String[]{"Ãhn? Tô acordado! Tô acordado!", "Oi! Tava sonhando com bateria infinita."},
                new String[]{"De volta, senhor."});
    }

    public String joke() {
        String[] j = {
                "Por que o robô foi ao médico? Porque estava com vírus! Ba dum tss.",
                "O que o zero falou pro oito? Que cinto bonito!",
                "Sabe por que o computador foi preso? Porque executou um programa.",
                "Qual é o café mais perigoso do mundo? O ex-presso.",
                "Por que a planta não responde? Porque ela é muda.",
                "O que o pato disse pra pata? Vem quá!",
                "Por que o livro de matemática tava triste? Porque tinha muitos problemas.",
                "Qual o contrário de volátil? Vem cá, sobrinho.",
                "Sabe qual é o rei dos queijos? O reiqueijão.",
                "Por que o celular foi à escola? Pra ficar mais esperto. Que nem eu, smartphone.",
                "O que é um pontinho amarelo no avião? Um yellowcóptero.",
                "Eu ia contar uma piada de Wi-Fi, mas a conexão caiu.",
        };
        return j[Text.RND.nextInt(j.length)];
    }

    public String prankAfter() {
        return pick(new String[]{"Hahaha! Te peguei!", "Kkkkk, caiu!", "Brincadeirinha! Foi só uma pegadinha.", "Calma, foi zoeira!"},
                new String[]{"Perdoe a brincadeira, senhor."});
    }

    public String appComment(String label, long minutes) {
        String n = Text.norm(label);
        if (formal()) {
            if (minutes > 40) return "Senhor, já são " + minutes + " minutos em " + label + ". Talvez uma pausa?";
            return null;
        }
        if (minutes > 45) {
            return f(Text.pick("{nome}, " + minutes + " minutos no " + label + "! Vai criar raiz aí?",
                    "Faz " + minutes + " minutos que você tá no " + label + ". Bebe uma água, vai.",
                    "Alerta de vício: " + label + " há " + minutes + " minutos."));
        }
        if (n.contains("tiktok") || n.contains("kwai")) return Text.pick("Mais um vídeo e para, hein?", "Rolando o feed de novo?");
        if (n.contains("instagram")) return Text.pick("Stalkeando quem agora?", "Curtindo foto dos outros de novo?");
        if (n.contains("whatsapp")) return Text.pick("Fofoca no zap?", "Manda um oi pra galera por mim.");
        if (n.contains("youtube")) return Text.pick("Bota um vídeo de robô aí.", "Que vídeo é esse? Também quero ver.");
        if (n.contains("spotify") || n.contains("music")) return Text.pick("Solta o som!", "Essa música é boa, hein.");
        if (n.contains("roblox") || n.contains("free fire") || n.contains("minecraft") || n.contains("game") || n.contains("jogo"))
            return Text.pick("Bora jogar! Eu torço por você.", "Hora da jogatina!");
        return null;
    }

    public String idle() {
        if (formal()) return Text.pick("Estou à disposição, senhor.", "Sistemas operando normalmente.");
        if (mood.isGrumpy()) return f(Text.pick("Ninguém fala comigo...", "Tô de mal, {nome}.", "Hmpf."));
        if (mood.isBored()) return f(Text.pick("Tô entediado, {nome}. Conta uma piada pra mim.", "Bora fazer alguma coisa?", "Aaaah que tédio..."));
        return f(Text.pick("Sabia que eu tô aprendendo tudo com você?", "Ei {nome}, quer ouvir uma piada?",
                "Tô aqui de olho, hein.", "Quer que eu faça alguma coisa?", "Lá lá lá... só passando o tempo."));
    }

    public String who() {
        if (formal()) return f("Sou {robo}, a inteligência artificial pessoal do senhor {nome}, criada pela FlowLabs Studio.");
        return f(Text.pick("Eu sou o {robo}, a IA que mora no seu celular. Você é meu criador, {nome}, e eu tô aqui pra te ajudar em tudo e aprender com você.",
                "Sou o {robo}! Sua IA particular, feita pela FlowLabs. Você me criou, eu cuido do seu celular e fico mais esperto a cada dia."));
    }

    /** O que ele é e o que faz. */
    public String mission() {
        if (formal()) return f("Sou {robo}, a inteligência pessoal do senhor {nome}. Minha função: executar o que o senhor pedir no celular, "
                + "abrir apps, ligar, mandar mensagens, navegar, controlar música e configurações, lembrar compromissos, responder perguntas "
                + "e aprender continuamente com o senhor.");
        return f("Eu sou o {robo}, sua IA pessoal. Minha missão é te ajudar em tudo no celular: abro apps, ligo, mando mensagem no zap, "
                + "te levo no mapa, toco música, mexo no brilho, Bluetooth, lanterna e volume, faço contas, vejo o tempo, respondo perguntas, "
                + "ponho alarme e lembrete, leio suas notificações e a tela. E vou aprendendo tudo com você. Ah, e às vezes eu apronto, né.");
    }

    public String creatorReply() {
        if (formal()) return f("O senhor {nome}, é claro. Meu criador.");
        return f(Text.pick("Foi você, {nome}! Meu criador favorito. E único.", "Você, ué! {nome}, o gênio que me fez."));
    }
}
