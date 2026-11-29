package com.flowlabs.studio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.TextWatcher;
import android.view.Gravity;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.List;

/** EditText de codigo: numeros de linha, desfazer/refazer, indentacao automatica. */
public class CodigoEditText extends EditText {

    static class Edicao {
        int inicio;
        CharSequence antes, depois;
    }

    final Paint pNum = new Paint(Paint.ANTI_ALIAS_FLAG);
    final Paint pFundo = new Paint();
    final Paint pLinha = new Paint();
    int larguraMargem;
    final List<Edicao> desfazer = new ArrayList<Edicao>();
    final List<Edicao> refazer = new ArrayList<Edicao>();
    boolean gravando = true;
    Edicao pendente;
    long ultimaEdicao;
    public Runnable aoMudar;
    int indentar = -1;

    /** Indentacao da linha que termina em 'fim' (+2 espacos depois de { [ ( ). */
    static String indentacao(CharSequence t, int fim) {
        int ini = fim;
        while (ini > 0 && t.charAt(ini - 1) != '\n') ini--;
        StringBuilder ind = new StringBuilder();
        for (int i = ini; i < fim && (t.charAt(i) == ' ' || t.charAt(i) == '\t'); i++) ind.append(t.charAt(i));
        char ant = fim > 0 ? t.charAt(fim - 1) : 0;
        if (ant == '{' || ant == '[' || ant == '(') ind.append("  ");
        return ind.toString();
    }

    public CodigoEditText(Context c) {
        super(c);
        setTypeface(Typeface.MONOSPACE);
        setTextColor(0xFFE6E3FF);
        setHighlightColor(0x558B7CFF);
        setBackground(null);
        setGravity(Gravity.TOP | Gravity.START);
        setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        setHorizontallyScrolling(true);
        setImeOptions(0x10000000); // IME_FLAG_NO_EXTRACT_UI
        pNum.setTypeface(Typeface.MONOSPACE);
        pNum.setColor(0xFF5E5888);
        pNum.setTextAlign(Paint.Align.RIGHT);
        pFundo.setColor(0x14FFFFFF);
        pLinha.setColor(0x10FFFFFF);
        setTextSize(14);
        addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int st, int n, int d) {
                if (!gravando) return;
                pendente = new Edicao();
                pendente.inicio = st;
                pendente.antes = s.subSequence(st, st + n).toString();
            }

            public void onTextChanged(CharSequence s, int st, int a, int n) {
                if (gravando && n == 1 && a == 0 && s.charAt(st) == '\n') indentar = st + 1;
                if (!gravando || pendente == null) return;
                pendente.depois = s.subSequence(st, st + n).toString();
                juntarOuEmpilhar(pendente);
                pendente = null;
                refazer.clear();
            }

            public void afterTextChanged(Editable e) {
                if (indentar >= 0) {
                    int p = indentar;
                    indentar = -1;
                    String ind = indentacao(e, p - 1);
                    if (ind.length() > 0 && p <= e.length()) e.insert(p, ind);
                }
                if (aoMudar != null) aoMudar.run();
                ajustarMargem();
            }
        });
    }

    /** Junta digitacao seguida (mesma palavra) numa unica acao de desfazer. */
    void juntarOuEmpilhar(Edicao e) {
        long agora = System.currentTimeMillis();
        if (!desfazer.isEmpty() && agora - ultimaEdicao < 900) {
            Edicao u = desfazer.get(desfazer.size() - 1);
            if (u.antes.length() == 0 && e.antes.length() == 0 && e.inicio == u.inicio + u.depois.length()
                    && e.depois.length() == 1 && e.depois.charAt(0) != '\n' && e.depois.charAt(0) != ' ') {
                u.depois = u.depois.toString() + e.depois;
                ultimaEdicao = agora;
                return;
            }
        }
        desfazer.add(e);
        if (desfazer.size() > 300) desfazer.remove(0);
        ultimaEdicao = agora;
    }

    public boolean desfazer() {
        if (desfazer.isEmpty()) return false;
        Edicao e = desfazer.remove(desfazer.size() - 1);
        gravando = false;
        Editable t = getText();
        int fim = Math.min(t.length(), e.inicio + e.depois.length());
        t.replace(e.inicio, fim, e.antes);
        setSelection(Math.min(t.length(), e.inicio + e.antes.length()));
        gravando = true;
        refazer.add(e);
        return true;
    }

    public boolean refazer() {
        if (refazer.isEmpty()) return false;
        Edicao e = refazer.remove(refazer.size() - 1);
        gravando = false;
        Editable t = getText();
        int fim = Math.min(t.length(), e.inicio + e.antes.length());
        t.replace(e.inicio, fim, e.depois);
        setSelection(Math.min(t.length(), e.inicio + e.depois.length()));
        gravando = true;
        desfazer.add(e);
        return true;
    }

    public void limparHistorico() { desfazer.clear(); refazer.clear(); }

    /** Troca o texto sem entrar no historico (ex.: arquivo mudou por fora). */
    public void definirSemHistorico(String s) {
        gravando = false;
        setText(s);
        gravando = true;
        limparHistorico();
    }

    @Override
    public void setTextSize(float sp) {
        super.setTextSize(sp);
        pNum.setTextSize(getTextSize() * 0.85f);
        ajustarMargem();
    }

    void ajustarMargem() {
        if (pNum == null) return;
        int linhas = Math.max(1, getLineCount());
        int dig = Math.max(2, String.valueOf(linhas).length());
        int w = (int) (pNum.measureText("0") * dig + Ui.dp(getContext(), 18));
        if (w != larguraMargem) {
            larguraMargem = w;
            setPadding(w + Ui.dp(getContext(), 8), getPaddingTop(), Ui.dp(getContext(), 16), getPaddingBottom());
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        Layout l = getLayout();
        if (l != null) {
            int sx = getScrollX();
            int topo = getScrollY(), base = topo + getHeight();
            c.drawRect(sx, topo, sx + larguraMargem, base, pFundo);
            int pri = l.getLineForVertical(Math.max(0, topo - getPaddingTop()));
            int ult = l.getLineForVertical(Math.max(0, base - getPaddingTop()));
            CharSequence t = getText();
            int numero = 1;
            // conta linhas logicas ate a primeira visivel
            int iniPri = l.getLineStart(pri);
            for (int i = 0; i < iniPri && i < t.length(); i++) if (t.charAt(i) == '\n') numero++;
            int linhaCursor = l.getLineForOffset(Math.max(0, getSelectionStart()));
            for (int i = pri; i <= ult; i++) {
                int ini = l.getLineStart(i);
                boolean inicioLogico = ini == 0 || (ini - 1 < t.length() && t.charAt(ini - 1) == '\n');
                float y = l.getLineBaseline(i) + getPaddingTop();
                if (i == linhaCursor) {
                    c.drawRect(sx + larguraMargem, l.getLineTop(i) + getPaddingTop(), sx + getWidth(), l.getLineBottom(i) + getPaddingTop(), pLinha);
                }
                if (inicioLogico) {
                    pNum.setColor(i == linhaCursor ? 0xFFB9B2FF : 0xFF5E5888);
                    c.drawText(String.valueOf(numero), sx + larguraMargem - Ui.dp(getContext(), 8), y, pNum);
                    numero++;
                }
            }
        }
        super.onDraw(c);
    }

    /** Insere texto no cursor (barra de simbolos). */
    public void inserir(String s) {
        int a = Math.max(0, getSelectionStart()), b = Math.max(0, getSelectionEnd());
        getText().replace(Math.min(a, b), Math.max(a, b), s);
    }

    /** Enter com indentacao automatica. */
    public void novaLinha() {
        Editable t = getText();
        int p = Math.max(0, getSelectionStart());
        int ini = p;
        while (ini > 0 && t.charAt(ini - 1) != '\n') ini--;
        StringBuilder ind = new StringBuilder();
        for (int i = ini; i < p && (t.charAt(i) == ' ' || t.charAt(i) == '\t'); i++) ind.append(t.charAt(i));
        char ant = p > 0 ? t.charAt(p - 1) : 0;
        if (ant == '{' || ant == '[' || ant == '(' || ant == '>') ind.append("  ");
        inserir("\n" + ind);
    }

    public void irParaLinha(int linha) {
        if (linha <= 1) { setSelection(0); return; }
        CharSequence t = getText();
        int n = 1;
        for (int i = 0; i < t.length(); i++) {
            if (t.charAt(i) == '\n') {
                n++;
                if (n == linha) { setSelection(i + 1); return; }
            }
        }
        setSelection(t.length());
    }

    public int linhaAtual() {
        CharSequence t = getText();
        int p = Math.max(0, getSelectionStart()), n = 1;
        for (int i = 0; i < p && i < t.length(); i++) if (t.charAt(i) == '\n') n++;
        return n;
    }
}
