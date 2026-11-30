package com.flowlabs.hub.admin.panel;

import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.Code;
import com.flowlabs.hub.admin.core.Models.Redemption;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.ui.Fx;
import com.flowlabs.hub.admin.ui.Paged;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Criar/editar código em abas:
 *  Tipo   — saldo (FC/VIP), item (libera um item) ou promocional (desconto);
 *  Limites — usos no total, por conta, aparelhos, validade, idade da conta, quantidade (lote);
 *  Usos   — quem resgatou, de qual aparelho e quando (só ao editar).
 */
public class CodeEditorPage extends Page {
    private final Code c;
    private final boolean isNew;
    private int tab;
    private List<StoreItem> items = new ArrayList<StoreItem>();
    private int batch = 1;
    private String prefix = "FL";
    private long validDays;
    private EditText eCode, eCoins, eVip, ePct, eFixed, eNote, eMax, ePer, eDev, eDays, eAge, eBatch, ePrefix;

    public CodeEditorPage(Code existing) {
        isNew = existing == null;
        c = isNew ? new Code() : existing;
        if (isNew) c.code = random("FL");
        validDays = c.expiresAt > 0 ? Math.max(1, (c.expiresAt - System.currentTimeMillis() + 86399999L) / 86400000L) : 0;
    }

    /** Código já apontando para um item (usado pelo editor de item). */
    public static CodeEditorPage forItem(String itemId, String itemName) {
        CodeEditorPage p = new CodeEditorPage(null);
        p.c.kind = Code.ITEM;
        p.c.itemId = itemId;
        p.c.note = "Key de " + itemName;
        p.c.code = random("ITEM");
        p.prefix = "ITEM";
        return p;
    }

    /** Transforma em código promocional do mesmo item. */
    public void asPromo() {
        c.kind = Code.PROMO;
        c.discountPct = 20;
        c.code = random("PROMO");
        c.note = c.note.replace("Key de", "Promo de");
        prefix = "PROMO";
    }

    static String random(String prefix) {
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        SecureRandom r = new SecureRandom();
        StringBuilder sb = new StringBuilder(prefix).append('-');
        for (int i = 0; i < 8; i++) { if (i == 4) sb.append('-'); sb.append(abc.charAt(r.nextInt(abc.length()))); }
        return sb.toString();
    }

    @Override public String title() { return isNew ? "Novo código" : "Código " + c.code; }

    @Override public View build() {
        final LinearLayout root = UI.vbox(host);
        Async.run(new Async.Job<List<StoreItem>>() {
            @Override public List<StoreItem> run() throws Exception { return Hub.api().listItems(true); }
            @Override public void ok(List<StoreItem> r) { items = r; form(root); }
        });
        return root;
    }

    private void collect() {
        if (eCode != null && isNew) c.code = eCode.getText().toString();
        if (eCoins != null) c.coins = Math.max(0, UI.parseLong(eCoins.getText().toString(), 0));
        if (eVip != null) c.vipDays = (int) Math.max(0, UI.parseLong(eVip.getText().toString(), 0));
        if (ePct != null) c.discountPct = (int) Math.max(0, Math.min(100, UI.parseLong(ePct.getText().toString(), 0)));
        if (eFixed != null) c.discountFixed = Math.max(0, UI.parseLong(eFixed.getText().toString(), 0));
        if (eNote != null) c.note = eNote.getText().toString().trim();
        if (eMax != null) c.maxUses = (int) Math.max(0, UI.parseLong(eMax.getText().toString(), 1));
        if (ePer != null) c.perAccount = (int) Math.max(0, UI.parseLong(ePer.getText().toString(), 1));
        if (eDev != null) c.maxDevices = (int) Math.max(0, UI.parseLong(eDev.getText().toString(), 0));
        if (eDays != null) validDays = Math.max(0, UI.parseLong(eDays.getText().toString(), 0));
        if (eAge != null) c.minAccountAgeDays = Math.max(0, UI.parseLong(eAge.getText().toString(), 0));
        if (eBatch != null) batch = (int) Math.max(1, Math.min(500, UI.parseLong(eBatch.getText().toString(), 1)));
        if (ePrefix != null) prefix = ePrefix.getText().toString().trim().isEmpty() ? "FL" : ePrefix.getText().toString().trim();
    }

    private void form(final LinearLayout root) {
        root.removeAllViews();
        eCode = eCoins = eVip = ePct = eFixed = eNote = eMax = ePer = eDev = eDays = eAge = eBatch = ePrefix = null;
        String[] tabs = isNew ? new String[]{"Tipo", "Limites"} : new String[]{"Tipo", "Limites", "Usos (" + c.uses + ")"};
        root.addView(UI.segmented(host, tabs, tab, new UI.OnIndex() {
            @Override public void on(int i) { collect(); tab = i; form(root); }
        }));
        root.addView(UI.space(host, 10));
        LinearLayout card = UI.card(host);
        root.addView(card);
        if (tab == 0) typeTab(card, root);
        else if (tab == 1) limitsTab(card);
        else { usesTab(card); return; }

        LinearLayout btns = UI.hbox(host);
        LinearLayout save = UI.button(host, isNew && batch > 1 ? "Gerar " + batch + " códigos" : "Salvar código", "check", 0, new View.OnClickListener() {
            @Override public void onClick(View v) { collect(); save(); }
        });
        save.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        btns.addView(save);
        if (!isNew) {
            LinearLayout del = UI.button(host, null, "trash", 2, new View.OnClickListener() {
                @Override public void onClick(View v) {
                    UI.confirm(host, "Apagar código", "Apagar " + c.code + "?", "Apagar", true, new Runnable() {
                        @Override public void run() {
                            Async.run(new Async.Job<Boolean>() {
                                @Override public Boolean run() throws Exception { Hub.api().deleteCode(c.code); return true; }
                                @Override public void ok(Boolean x) { UI.toast(host, "Código apagado"); host.pop(); }
                            });
                        }
                    });
                }
            });
            del.setLayoutParams(UI.margins(UI.lp(UI.dp(host, 64), UI.WRAP), host, 10, 0, 0, 0));
            btns.addView(del);
        }
        root.addView(btns);
    }

    private void typeTab(LinearLayout card, final LinearLayout root) {
        final String[] kinds = {Code.SALDO, Code.ITEM, Code.PROMO};
        int sel = 0;
        for (int i = 0; i < kinds.length; i++) if (kinds[i].equals(c.kind)) sel = i;
        card.addView(UI.segmented(host, new String[]{"Saldo / VIP", "Item", "Promocional"}, sel, new UI.OnIndex() {
            @Override public void on(int i) { collect(); c.kind = kinds[i]; form(root); }
        }));
        card.addView(UI.space(host, 10));
        if (isNew) {
            eCode = UI.input(host, "Código", false);
            eCode.setText(c.code);
            eCode.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            card.addView(UI.labeled(host, "Código (edite ou use o aleatório)", eCode));
        } else {
            TextView code = UI.centered(UI.mono(host, c.code));
            code.setTextSize(18);
            code.setPadding(0, 0, 0, UI.dp(host, 10));
            card.addView(code);
        }
        if (Code.SALDO.equals(c.kind)) {
            LinearLayout r = UI.hbox(host);
            eCoins = UI.number(host, "0", false); eCoins.setText(String.valueOf(c.coins));
            View a = UI.labeled(host, "Flow Coins", eCoins); a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            eVip = UI.number(host, "0", false); eVip.setText(String.valueOf(c.vipDays));
            View b = UI.labeled(host, "Dias de VIP", eVip); b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            r.addView(a); r.addView(b);
            card.addView(r);
        } else {
            if (!(Code.PROMO.equals(c.kind) && !"itens".equals(c.appliesTo))) {
                String itemName = c.itemId.isEmpty() ? (Code.PROMO.equals(c.kind) ? "Toda a loja" : "Escolher item…") : nameOf(c.itemId);
                card.addView(UI.row(host, "store", Code.PROMO.equals(c.kind) ? "Item" : "Item liberado", itemName, new View.OnClickListener() {
                    @Override public void onClick(View v) { chooseItem(root); }
                }));
            }
            if (Code.PROMO.equals(c.kind)) {
                final String[] ap = {"itens", "packs", "tudo"};
                int as = 0;
                for (int i = 0; i < ap.length; i++) if (ap[i].equals(c.appliesTo)) as = i;
                card.addView(UI.labeled(host, "Vale em", UI.segmented(host, new String[]{"Itens", "Packs de saldo", "Tudo"}, as, new UI.OnIndex() {
                    @Override public void on(int i) { collect(); c.appliesTo = ap[i]; if (!"itens".equals(ap[i])) c.itemId = ""; form(root); }
                })));
                card.addView(UI.space(host, 8));
                LinearLayout r = UI.hbox(host);
                ePct = UI.number(host, "0", false); ePct.setText(String.valueOf(c.discountPct));
                View a = UI.labeled(host, "Desconto %", ePct); a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
                eFixed = UI.number(host, "0", false); eFixed.setText(String.valueOf(c.discountFixed));
                View b = UI.labeled(host, "packs".equals(c.appliesTo) ? "ou desconto em R$ (inteiro)" : "ou desconto em FC", eFixed); b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
                r.addView(a); r.addView(b);
                card.addView(r);
            }
        }
        eNote = UI.input(host, "Ex.: sorteio do Discord", false);
        eNote.setText(c.note);
        card.addView(UI.labeled(host, "Anotação (só a equipe vê)", eNote));
        card.addView(UI.toggleRow(host, "check", "Código ativo", null, c.active, new UI.OnBool() {
            @Override public void on(boolean on) { c.active = on; }
        }));
    }

    private void limitsTab(LinearLayout card) {
        LinearLayout r1 = UI.hbox(host);
        eMax = UI.number(host, "1", false); eMax.setText(String.valueOf(c.maxUses));
        View a = UI.labeled(host, "Usos no total (0 = ∞)", eMax); a.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        ePer = UI.number(host, "1", false); ePer.setText(String.valueOf(c.perAccount));
        View b = UI.labeled(host, "Por conta (0 = ∞)", ePer); b.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        r1.addView(a); r1.addView(b);
        card.addView(r1);
        LinearLayout r2 = UI.hbox(host);
        eDev = UI.number(host, "0", false); eDev.setText(String.valueOf(c.maxDevices));
        View d = UI.labeled(host, "Aparelhos (0 = ∞)", eDev); d.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        eDays = UI.number(host, "0", false); eDays.setText(String.valueOf(validDays));
        View e = UI.labeled(host, "Vence em dias (0 = nunca)", eDays); e.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
        r2.addView(d); r2.addView(e);
        card.addView(r2);
        eAge = UI.number(host, "0", false); eAge.setText(String.valueOf(c.minAccountAgeDays));
        card.addView(UI.labeled(host, "Conta com pelo menos N dias (0 = qualquer)", eAge));
        card.addView(UI.toggleRow(host, "user", "Só contas novas", "Contas criadas há até 7 dias", c.newAccountsOnly, new UI.OnBool() {
            @Override public void on(boolean on) { c.newAccountsOnly = on; }
        }));
        if (isNew) {
            LinearLayout r3 = UI.hbox(host);
            eBatch = UI.number(host, "1", false); eBatch.setText(String.valueOf(batch));
            View f = UI.labeled(host, "Quantidade (lote)", eBatch); f.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
            ePrefix = UI.input(host, "FL", false); ePrefix.setText(prefix);
            View g = UI.labeled(host, "Prefixo do lote", ePrefix); g.setLayoutParams(UI.margins(UI.lp(0, UI.WRAP, 1f), host, 10, 0, 0, 0));
            r3.addView(f); r3.addView(g);
            card.addView(r3);
        }
    }

    private void usesTab(LinearLayout card) {
        card.addView(UI.caption(host, c.uses + " usos · " + c.devices() + " aparelhos" + (c.maxUses > 0 ? " · limite " + c.maxUses : "")));
        if (c.redemptions.isEmpty()) { card.addView(UI.empty(host, "key", "Ninguém usou ainda", null)); return; }
        List<View> rows = new ArrayList<View>();
        for (int i = c.redemptions.size() - 1; i >= 0; i--) {
            Redemption r = c.redemptions.get(i);
            String dev = r.deviceId == null || r.deviceId.isEmpty() ? "aparelho ?" : "aparelho " + r.deviceId.substring(0, Math.min(6, r.deviceId.length()));
            rows.add(UI.row(host, "user", r.nick == null || r.nick.isEmpty() ? r.userId : r.nick, UI.date(r.at) + " · " + dev, null));
        }
        card.addView(new Paged(host, rows, 1, host.rowsFit(62, 160), 0));
    }

    private String nameOf(String id) {
        for (StoreItem it : items) if (it.id.equals(id)) return it.name;
        return id;
    }

    private void chooseItem(final LinearLayout root) {
        final boolean promo = Code.PROMO.equals(c.kind);
        final String[] names = new String[items.size() + (promo ? 1 : 0)];
        int k = 0;
        if (promo) names[k++] = "Toda a loja";
        for (StoreItem it : items) names[k++] = it.name + (it.active ? "" : " (oculto)");
        UI.choose(host, "Escolha o item", names, new UI.OnIndex() {
            @Override public void on(int i) {
                collect();
                if (promo && i == 0) c.itemId = "";
                else c.itemId = items.get(promo ? i - 1 : i).id;
                form(root);
            }
        });
    }

    private void save() {
        c.expiresAt = validDays > 0 ? System.currentTimeMillis() + validDays * 86400000L : 0;
        if (isNew && batch > 1) {
            Async.run(new Async.Job<List<Code>>() {
                @Override public List<Code> run() throws Exception { return Hub.api().generateCodes(c, batch, prefix); }
                @Override public void ok(List<Code> out) {
                    StringBuilder sb = new StringBuilder();
                    for (Code x : out) sb.append(x.code).append('\n');
                    UI.copy(host, "Códigos", sb.toString().trim());
                    host.pop();
                    Fx.success(host, out.size() + " códigos gerados", "Todos foram copiados — cole no Discord, planilha ou onde quiser.");
                }
                @Override public void err(Exception e) { UI.alert(host, "Não foi possível gerar", Async.msg(e)); }
            });
            return;
        }
        Async.run(new Async.Job<Boolean>() {
            @Override public Boolean run() throws Exception { Hub.api().saveCode(c); return true; }
            @Override public void ok(Boolean v) {
                host.pop();
                if (isNew) {
                    UI.copy(host, "Código", c.code);
                    Fx.success(host, "Código criado!", c.code + " já foi copiado.");
                } else UI.toast(host, "Código salvo");
            }
            @Override public void err(Exception e) { UI.alert(host, "Não foi possível salvar", Async.msg(e)); }
        });
    }

    /** Cor do selo por tipo (usado na lista). */
    static int kindColor(String kind) {
        if (Code.ITEM.equals(kind)) return Theme.info;
        if (Code.PROMO.equals(kind)) return Theme.warn;
        return Theme.success;
    }
}
