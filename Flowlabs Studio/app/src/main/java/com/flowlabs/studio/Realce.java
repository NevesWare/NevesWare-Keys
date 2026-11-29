package com.flowlabs.studio;

import android.text.Editable;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Cores de sintaxe para HTML, CSS, JS e JSON (por expressoes regulares, rapido o bastante no celular). */
public class Realce {

    public static final int COR_PALAVRA = 0xFFC792EA;
    public static final int COR_TEXTO = 0xFFC3E88D;
    public static final int COR_NUMERO = 0xFFF78C6C;
    public static final int COR_COMENTARIO = 0xFF676E95;
    public static final int COR_TAG = 0xFFFF5370;
    public static final int COR_ATRIBUTO = 0xFFFFCB6B;
    public static final int COR_FUNCAO = 0xFF82AAFF;
    public static final int COR_PROPRIEDADE = 0xFF89DDFF;

    /** Span proprio, para remover so os nossos. */
    public static class Cor extends ForegroundColorSpan {
        public Cor(int c) { super(c); }
    }

    static final Pattern JS_PALAVRAS = Pattern.compile("\\b(var|let|const|function|return|if|else|for|while|do|break|continue|new|this|typeof|instanceof|in|of|switch|case|default|try|catch|finally|throw|class|extends|super|import|export|from|async|await|yield|delete|void|true|false|null|undefined|NaN)\\b");
    static final Pattern JAVA_PALAVRAS = Pattern.compile("\\b(package|import|public|private|protected|static|final|abstract|class|interface|enum|extends|implements|new|return|if|else|for|while|do|switch|case|default|break|continue|try|catch|finally|throw|throws|this|super|void|int|long|float|double|boolean|char|byte|short|true|false|null|instanceof|synchronized|volatile|transient|native|var|val|fun|override|object|when|is|as|in|apply|plugin|dependencies|android|defaultConfig|implementation)\\b");
    static final Pattern JAVA_TIPO = Pattern.compile("\\b([A-Z][A-Za-z0-9_]*)\\b");
    static final Pattern JAVA_ANOTACAO = Pattern.compile("@[A-Za-z_]\\w*");
    static final Pattern JS_FUNCAO = Pattern.compile("\\b([A-Za-z_$][\\w$]*)\\s*(?=\\()");
    static final Pattern JS_FLOW = Pattern.compile("\\b(Flow|FlowNative|document|window|console|Math|JSON)\\b");
    static final Pattern NUMERO = Pattern.compile("\\b(0x[0-9a-fA-F]+|\\d+\\.?\\d*([eE][-+]?\\d+)?)\\b");
    static final Pattern TEXTO_JS = Pattern.compile("\"(?:[^\"\\\\\\n]|\\\\.)*\"?|'(?:[^'\\\\\\n]|\\\\.)*'?|`(?:[^`\\\\]|\\\\.)*`?");
    static final Pattern COMENTARIO_JS = Pattern.compile("//[^\\n]*|/\\*[\\s\\S]*?(\\*/|$)");
    static final Pattern COMENTARIO_CSS = Pattern.compile("/\\*[\\s\\S]*?(\\*/|$)");
    static final Pattern CSS_PROP = Pattern.compile("([a-zA-Z-]+)\\s*(?=:[^{};]*[;}\\n])");
    static final Pattern CSS_SELETOR = Pattern.compile("([^{}\\n;]+)(?=\\{)");
    static final Pattern HTML_TAG = Pattern.compile("</?([a-zA-Z][\\w:-]*)|/?>");
    static final Pattern HTML_ATR = Pattern.compile("\\s([a-zA-Z_:][\\w:.-]*)(?==)");
    static final Pattern HTML_COMENTARIO = Pattern.compile("<!--[\\s\\S]*?(-->|$)");
    static final Pattern HTML_TEXTO = Pattern.compile("\"[^\"\\n]*\"|'[^'\\n]*'");
    static final Pattern JSON_CHAVE = Pattern.compile("\"(?:[^\"\\\\\\n]|\\\\.)*\"(?=\\s*:)");
    static final Pattern JSON_PALAVRA = Pattern.compile("\\b(true|false|null)\\b");
    static final Pattern SCRIPT_BLOCO = Pattern.compile("(<script[^>]*>)([\\s\\S]*?)(</script>|$)", Pattern.CASE_INSENSITIVE);
    static final Pattern STYLE_BLOCO = Pattern.compile("(<style[^>]*>)([\\s\\S]*?)(</style>|$)", Pattern.CASE_INSENSITIVE);

    public static void aplicar(Editable e, String extensao) {
        Cor[] velhos = e.getSpans(0, e.length(), Cor.class);
        for (Cor c : velhos) e.removeSpan(c);
        if (e.length() > 120000) return; // arquivo grande demais: sem cores
        String s = e.toString();
        String x = extensao;
        if (x.equals("js")) js(e, s, 0, s.length());
        else if (x.equals("json")) json(e, s);
        else if (x.equals("css")) css(e, s, 0, s.length());
        else if (x.equals("html") || x.equals("htm") || x.equals("xml") || x.equals("svg")) html(e, s);
        else if (x.equals("md")) md(e, s);
        else if (x.equals("java") || x.equals("kt") || x.equals("gradle") || x.equals("kts")) java(e, s);
        else if (x.equals("properties") || x.equals("pro")) pintar(e, Pattern.compile("(?m)#.*$"), s, 0, s.length(), COR_COMENTARIO, 0);
    }

    static void pintar(Editable e, Pattern p, String s, int ini, int fim, int cor, int grupo) {
        Matcher m = p.matcher(s);
        m.region(ini, fim);
        while (m.find()) {
            int a = grupo == 0 ? m.start() : m.start(grupo), b = grupo == 0 ? m.end() : m.end(grupo);
            if (a < 0 || b <= a) continue;
            e.setSpan(new Cor(cor), a, b, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    static void js(Editable e, String s, int ini, int fim) {
        pintar(e, NUMERO, s, ini, fim, COR_NUMERO, 0);
        pintar(e, JS_FUNCAO, s, ini, fim, COR_FUNCAO, 1);
        pintar(e, JS_FLOW, s, ini, fim, COR_PROPRIEDADE, 0);
        pintar(e, JS_PALAVRAS, s, ini, fim, COR_PALAVRA, 0);
        pintar(e, TEXTO_JS, s, ini, fim, COR_TEXTO, 0);
        pintar(e, COMENTARIO_JS, s, ini, fim, COR_COMENTARIO, 0);
    }

    static void java(Editable e, String s) {
        int n = s.length();
        pintar(e, JAVA_TIPO, s, 0, n, COR_ATRIBUTO, 1);
        pintar(e, NUMERO, s, 0, n, COR_NUMERO, 0);
        pintar(e, JS_FUNCAO, s, 0, n, COR_FUNCAO, 1);
        pintar(e, JAVA_PALAVRAS, s, 0, n, COR_PALAVRA, 0);
        pintar(e, JAVA_ANOTACAO, s, 0, n, COR_TAG, 0);
        pintar(e, TEXTO_JS, s, 0, n, COR_TEXTO, 0);
        pintar(e, COMENTARIO_JS, s, 0, n, COR_COMENTARIO, 0);
    }

    static void css(Editable e, String s, int ini, int fim) {
        pintar(e, CSS_SELETOR, s, ini, fim, COR_ATRIBUTO, 1);
        pintar(e, CSS_PROP, s, ini, fim, COR_PROPRIEDADE, 1);
        pintar(e, NUMERO, s, ini, fim, COR_NUMERO, 0);
        pintar(e, HTML_TEXTO, s, ini, fim, COR_TEXTO, 0);
        pintar(e, COMENTARIO_CSS, s, ini, fim, COR_COMENTARIO, 0);
    }

    static void json(Editable e, String s) {
        int n = s.length();
        pintar(e, NUMERO, s, 0, n, COR_NUMERO, 0);
        pintar(e, JSON_PALAVRA, s, 0, n, COR_PALAVRA, 0);
        pintar(e, TEXTO_JS, s, 0, n, COR_TEXTO, 0);
        pintar(e, JSON_CHAVE, s, 0, n, COR_PROPRIEDADE, 0);
    }

    static void html(Editable e, String s) {
        int n = s.length();
        pintar(e, HTML_TAG, s, 0, n, COR_TAG, 0);
        pintar(e, HTML_ATR, s, 0, n, COR_ATRIBUTO, 1);
        pintar(e, HTML_TEXTO, s, 0, n, COR_TEXTO, 0);
        Matcher m = SCRIPT_BLOCO.matcher(s);
        while (m.find()) {
            limpar(e, m.start(2), m.end(2));
            js(e, s, m.start(2), m.end(2));
        }
        m = STYLE_BLOCO.matcher(s);
        while (m.find()) {
            limpar(e, m.start(2), m.end(2));
            css(e, s, m.start(2), m.end(2));
        }
        pintar(e, HTML_COMENTARIO, s, 0, n, COR_COMENTARIO, 0);
    }

    static final Pattern MD_TITULO = Pattern.compile("(?m)^#{1,6} .*$");
    static final Pattern MD_CODIGO = Pattern.compile("`[^`\\n]+`|```[\\s\\S]*?(```|$)");

    static void md(Editable e, String s) {
        pintar(e, MD_TITULO, s, 0, s.length(), COR_FUNCAO, 0);
        pintar(e, MD_CODIGO, s, 0, s.length(), COR_TEXTO, 0);
    }

    static void limpar(Editable e, int a, int b) {
        Cor[] cs = e.getSpans(a, b, Cor.class);
        for (Cor c : cs) {
            if (e.getSpanStart(c) >= a && e.getSpanEnd(c) <= b) e.removeSpan(c);
        }
    }
}
