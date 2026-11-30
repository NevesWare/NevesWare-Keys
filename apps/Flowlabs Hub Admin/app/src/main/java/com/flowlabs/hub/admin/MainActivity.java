package com.flowlabs.hub.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Hub;
import com.flowlabs.hub.admin.core.Models.User;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.pages.Page;
import com.flowlabs.hub.admin.pages.SettingsPages;
import com.flowlabs.hub.admin.ui.Avatar;
import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.ArrayList;
import java.util.List;

/**
 * Hub principal. Retrato: barra de navegação flutuante embaixo.
 * Paisagem / tablet / modo área de trabalho: menu lateral.
 */
public class MainActivity extends BaseActivity {

    private List<Page.Tab> tabs;
    private int current;
    private final ArrayList<Page> stack = new ArrayList<Page>();
    private Page visible;

    private FrameLayout content;
    private TextView titleView, subtitleView;
    private View backBtn, logoView;
    private LinearLayout badgeHolder;
    private Avatar avatar;
    private final List<View> navItems = new ArrayList<View>();
    private boolean wide;
    private int dir; // 1 = abrindo página, -1 = voltando, 0 = troca de aba
    private final java.util.Map<String, Integer> badges = new java.util.HashMap<String, Integer>();

    private final Runnable heartbeat = new Runnable() {
        @Override public void run() { checkStatus(); Async.later(this, 10000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Hub.user() == null) { // processo reiniciado: volta pela splash
            startActivity(new Intent(this, SplashActivity.class));
            finish();
            return;
        }
        tabs = Flavor.tabs();
        current = b != null ? b.getInt("tab", 0) : 0;
        stack.add(newRoot(current));
        rebuild();
        if (!Prefs.compatChecked()) {
            Prefs.compatChecked(true);
            String r = SettingsPages.autoOptimize(this, false);
            if (r != null) UI.toast(this, r);
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("tab", current);
    }

    @Override protected void onResume() {
        super.onResume();
        if (Hub.user() == null) return;
        Async.later(heartbeat, 0);
    }

    @Override protected void onPause() {
        super.onPause();
        Async.cancel(heartbeat);
        if (visible != null) visible.onHide();
    }

    /** Girou a tela / redimensionou (multi-janela, DeX): remonta mantendo a página atual. */
    @Override public void onConfigurationChanged(android.content.res.Configuration c) {
        super.onConfigurationChanged(c);
        if (content != null) rebuild();
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (!stack.isEmpty()) top().onResult(req, res, data);
    }

    @Override public void onBackPressed() {
        if (stack.size() > 1) pop();
        else if (current != 0) selectTab(0);
        else super.onBackPressed();
    }

    // ------------------------------------------------------------------ montagem

    private Page newRoot(int idx) {
        Page p = Flavor.create(tabs.get(idx).id);
        p.attach(this);
        return p;
    }

    /** Reconstrói toda a interface (usado após mudar tema, cor, modo área de trabalho…). */
    public void rebuild() {
        setupChrome();
        applyOrientation();
        wide = isWide();
        navItems.clear();

        LinearLayout column = UI.vbox(this);
        column.addView(buildTopBar());
        content = new FrameLayout(this);
        column.addView(content, UI.lp(UI.MATCH, 0, 1f));

        if (wide) {
            LinearLayout h = UI.hbox(this);
            h.setGravity(Gravity.TOP);
            h.addView(buildRail());
            column.setLayoutParams(UI.lp(0, UI.MATCH, 1f));
            h.addView(column);
            addContent(h);
        } else {
            FrameLayout f = new FrameLayout(this);
            f.addView(column, new FrameLayout.LayoutParams(UI.MATCH, UI.MATCH));
            View nav = buildBottomNav();
            FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(UI.MATCH, UI.WRAP, Gravity.BOTTOM);
            int m = UI.dp(this, 12);
            np.setMargins(m, 0, m, m);
            f.addView(nav, np);
            addContent(f);
        }
        render(false);
    }

    private View buildTopBar() {
        LinearLayout bar = UI.hbox(this);
        int p = UI.dp(this, 18);
        bar.setPadding(p, UI.dp(this, 14), p, UI.dp(this, 10));

        backBtn = UI.iconButton(this, "back", 46, new View.OnClickListener() {
            @Override public void onClick(View v) { pop(); }
        });
        LinearLayout.LayoutParams bp = UI.lp(UI.dp(this, 46), UI.dp(this, 46));
        bp.rightMargin = UI.dp(this, 14);
        backBtn.setLayoutParams(bp);
        bar.addView(backBtn);
        logoView = Brand.logo(this, 44);
        LinearLayout.LayoutParams lp2 = UI.lp(UI.dp(this, 44), UI.dp(this, 44));
        lp2.rightMargin = UI.dp(this, 14);
        logoView.setLayoutParams(lp2);
        bar.addView(logoView);

        LinearLayout titles = UI.vbox(this);
        titles.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        titleView = UI.text(this, "", 22, Theme.text, true);
        titleView.setSingleLine(true);
        subtitleView = UI.caption(this, "");
        titles.addView(titleView);
        titles.addView(subtitleView);
        bar.addView(titles);

        badgeHolder = UI.hbox(this);
        bar.addView(badgeHolder);

        avatar = new Avatar(this);
        LinearLayout.LayoutParams ap = UI.lp(UI.dp(this, 44), UI.dp(this, 44));
        ap.leftMargin = UI.dp(this, 10);
        avatar.setLayoutParams(ap);
        avatar.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { push(new SettingsPages.Profile()); }
        });
        bar.addView(avatar);
        refreshHeader();
        return bar;
    }

    private View buildRail() {
        boolean labels = Prefs.desktopMode() || getResources().getConfiguration().screenWidthDp >= 900;
        LinearLayout rail = UI.vbox(this);
        rail.setBackground(UI.glass(this, 32, true));
        int p = UI.dp(this, 10);
        rail.setPadding(p, UI.dp(this, 16), p, UI.dp(this, 16));
        LinearLayout.LayoutParams rp = UI.lp(labels ? UI.dp(this, 210) : UI.dp(this, 76), UI.MATCH);
        rp.setMargins(UI.dp(this, 12), UI.dp(this, 12), 0, UI.dp(this, 12));
        rail.setLayoutParams(rp);

        LinearLayout brand = UI.hbox(this);
        brand.setGravity(labels ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        brand.addView(Brand.logo(this, 44));
        if (labels) {
            LinearLayout bt = UI.vbox(this);
            bt.setPadding(UI.dp(this, 10), 0, 0, 0);
            bt.addView(UI.text(this, "FlowLabs", 16, Theme.text, true));
            bt.addView(UI.caption(this, Flavor.ADMIN ? "Admin" : "Hub"));
            brand.addView(bt);
        }
        brand.setPadding(labels ? UI.dp(this, 6) : 0, 0, 0, UI.dp(this, 18));
        rail.addView(brand);

        LinearLayout items = UI.vbox(this);
        for (int i = 0; i < tabs.size(); i++) items.addView(navItem(i, labels, true));
        ScrollView sv = UI.scroll(this, items);
        rail.addView(sv, UI.lp(UI.MATCH, 0, 1f));

        if (labels) {
            TextView ver = UI.caption(this, (Prefs.desktopMode() ? "Área de trabalho • " : "") + "v" + Hub.versionName());
            ver.setPadding(UI.dp(this, 8), UI.dp(this, 8), 0, 0);
            rail.addView(ver);
        }
        return rail;
    }

    private View buildBottomNav() {
        LinearLayout bar = UI.hbox(this);
        bar.setBackground(UI.glass(this, 36, true));
        bar.setElevation(UI.dp(this, 10));
        int p = UI.dp(this, 7);
        bar.setPadding(p, p, p, p);
        boolean scroll = tabs.size() > 6;
        for (int i = 0; i < tabs.size(); i++) {
            View it = navItem(i, false, false);
            it.setLayoutParams(scroll ? UI.lp(UI.dp(this, 70), UI.WRAP) : UI.lp(0, UI.WRAP, 1f));
            bar.addView(it);
        }
        if (!scroll) return bar;
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setBackground(bar.getBackground());
        bar.setBackground(null);
        hs.setElevation(UI.dp(this, 8));
        hs.addView(bar);
        return hs;
    }

    private View navItem(final int idx, boolean labels, boolean rail) {
        Page.Tab t = tabs.get(idx);
        LinearLayout it = rail && labels ? UI.hbox(this) : UI.vbox(this);
        it.setGravity(rail && labels ? Gravity.CENTER_VERTICAL : Gravity.CENTER);
        int p = UI.dp(this, rail ? 11 : 8);
        it.setPadding(rail && labels ? UI.dp(this, 14) : UI.dp(this, 2), p, UI.dp(this, 2), p);
        Icon ic = UI.icon(this, t.icon, Theme.textDim, rail ? 23 : 24);
        FrameLayout icBox = new FrameLayout(this);
        int is = UI.dp(this, rail ? 23 : 24);
        icBox.addView(ic, new FrameLayout.LayoutParams(is, is, Gravity.CENTER));
        TextView badge = UI.text(this, "", 9.5f, 0xFF0C0C0D, true);
        badge.setGravity(Gravity.CENTER);
        badge.setMinWidth(UI.dp(this, 16));
        badge.setPadding(UI.dp(this, 4), 0, UI.dp(this, 4), 0);
        badge.setBackground(UI.solid(this, Theme.success, 99));
        FrameLayout.LayoutParams bl = new FrameLayout.LayoutParams(UI.WRAP, UI.dp(this, 16), Gravity.TOP | Gravity.END);
        icBox.addView(badge, bl);
        badge.setVisibility(View.GONE);
        LinearLayout.LayoutParams ibl = UI.lp(is + UI.dp(this, 16), is + UI.dp(this, 4));
        icBox.setLayoutParams(ibl);
        it.addView(icBox);
        TextView lb = UI.text(this, t.label, rail && labels ? 15f : 12f, Theme.textDim, false);
        lb.setSingleLine(true);
        if (rail && labels) lb.setPadding(UI.dp(this, 14), 0, 0, 0);
        else lb.setPadding(0, UI.dp(this, 3), 0, 0);
        if (rail && !labels) lb.setVisibility(View.GONE);
        it.addView(lb);
        it.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { UI.press(v); selectTab(idx); }
        });
        if (rail) it.setLayoutParams(UI.margins(UI.lp(UI.MATCH, UI.WRAP), this, 0, 0, 0, 4));
        it.setTag(new Object[]{ic, lb, badge, t.id});
        navItems.add(it);
        return it;
    }

    private void paintNav() {
        for (int i = 0; i < navItems.size(); i++) {
            View it = navItems.get(i);
            Object[] parts = (Object[]) it.getTag();
            boolean sel = (i % tabs.size()) == current;
            int col = sel ? Theme.text : Theme.textDim;
            ((Icon) parts[0]).setColor(sel && !Theme.mono ? Theme.accent : col);
            ((TextView) parts[1]).setTextColor(col);
            it.setBackground(sel ? UI.solid(this, Theme.dark ? 0x1FFFFFFF : 0x14000000, 28) : null);
            TextView badge = (TextView) parts[2];
            Integer n = badges.get((String) parts[3]);
            badge.setVisibility(n != null && n > 0 ? View.VISIBLE : View.GONE);
            if (n != null && n > 0) badge.setText(n > 9 ? "9+" : String.valueOf(n));
        }
    }

    // ------------------------------------------------------------------ navegação

    private Page top() { return stack.get(stack.size() - 1); }

    public void selectTab(int idx) {
        if (idx == current && stack.size() == 1) { render(true); return; }
        current = idx;
        stack.clear();
        stack.add(newRoot(idx));
        dir = 0;
        render(true);
    }

    public void selectTab(String id) {
        for (int i = 0; i < tabs.size(); i++) if (tabs.get(i).id.equals(id)) { selectTab(i); return; }
    }

    public void push(Page p) {
        p.attach(this);
        stack.add(p);
        dir = 1;
        render(true);
    }

    public void pop() {
        if (stack.size() <= 1) return;
        stack.remove(stack.size() - 1);
        dir = -1;
        render(true);
    }

    /** Recarrega a página atual. */
    public void reload() { render(false); }

    private void render(boolean animate) {
        if (visible != null) visible.onHide();
        Page p = top();
        visible = p;
        content.removeAllViews();
        View v = p.build();
        View shown;
        int side = UI.dp(this, Prefs.compactMode() ? 10 : 16);
        if (p.scrollable()) {
            LinearLayout pad = UI.vbox(this);
            pad.setPadding(side, UI.dp(this, 4), side, wide ? UI.dp(this, 24) : navSpace());
            pad.addView(v, UI.lp(UI.MATCH, UI.WRAP));
            shown = UI.scroll(this, pad);
        } else {
            FrameLayout f = new FrameLayout(this);
            f.setPadding(side, UI.dp(this, 4), side, wide ? UI.dp(this, 12) : navSpace());
            f.addView(v, new FrameLayout.LayoutParams(UI.MATCH, UI.MATCH));
            shown = f;
        }
        content.addView(shown, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        titleView.setText(p.title());
        subtitleView.setText(stack.size() == 1 && current == 0 ? greeting() : "");
        subtitleView.setVisibility(subtitleView.getText().length() == 0 ? View.GONE : View.VISIBLE);
        backBtn.setVisibility(stack.size() > 1 ? View.VISIBLE : View.GONE);
        logoView.setVisibility(stack.size() > 1 || wide ? View.GONE : View.VISIBLE);
        paintNav();
        if (animate) {
            long d = Theme.dur(300);
            if (dir != 0 && d > 0) {
                shown.setAlpha(0f);
                shown.setTranslationX(dir * UI.dp(this, 48));
                shown.animate().alpha(1f).translationX(0).setDuration(d)
                        .setInterpolator(new android.view.animation.DecelerateInterpolator(2f)).start();
            } else UI.animateIn(shown, 0);
        }
        dir = 0;
    }

    private String greeting() {
        int h = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY);
        String g = h < 12 ? "Bom dia" : h < 18 ? "Boa tarde" : "Boa noite";
        return g + ", " + Hub.user().nick;
    }

    // ------------------------------------------------------------------ utilidades para as páginas

    public boolean wide() { return wide; }

    /** Espaço reservado para a barra de navegação flutuante. */
    public int navSpace() { return UI.dp(this, 104); }

    /** Altura útil (dp) da área de conteúdo, para as páginas caberem sem rolar. */
    public int contentHeightDp() {
        int h = getResources().getConfiguration().screenHeightDp;
        return h - 76 - (wide ? 16 : 104) - 8;
    }

    /** Quantas linhas de altura rowDp cabem, descontando reservedDp já usados na página. */
    public int rowsFit(int rowDp, int reservedDp) {
        return Math.max(1, (contentHeightDp() - reservedDp) / rowDp);
    }

    /** Quantas colunas cabem para cartões com largura mínima minDp. */
    public int cols(int minDp) {
        int w = getResources().getConfiguration().screenWidthDp - (wide ? (Prefs.desktopMode() ? 240 : 100) : 0) - 32;
        return Math.max(1, Math.min(4, w / minDp));
    }

    public void refreshHeader() {
        User u = Hub.user();
        if (u == null || avatar == null) return;
        avatar.set(u.nick, u.avatarPath);
        avatar.ring("user".equals(u.role) ? 0 : UI.roleColor(u.role));
        badgeHolder.removeAllViews();
        if (Flavor.ADMIN) badgeHolder.addView(UI.pill(this, UI.roleLabel(u.role), UI.roleColor(u.role)));
        else {
            LinearLayout coins = UI.coinPill(this, u.balance);
            coins.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { push(new SettingsPages.Wallet()); }
            });
            badgeHolder.addView(coins);
        }
    }

    /** Busca a conta atualizada (saldo, cargo…) e atualiza o topo. */
    public void refreshUser(final Runnable after) {
        if (Hub.user() == null) return;
        final String id = Hub.user().id;
        Async.run(new Async.Job<User>() {
            @Override public User run() throws Exception { return Hub.api().getUser(id); }
            @Override public void ok(User u) {
                Hub.user(u);
                refreshHeader();
                if (after != null) after.run();
            }
            @Override public void err(Exception e) {}
        });
    }

    /** Atalho: recarrega a página atual depois de atualizar o usuário. */
    public Runnable reloader() {
        return new Runnable() { @Override public void run() { reload(); } };
    }

    /** Verifica manutenção, banimento e atualização obrigatória. */
    private void checkStatus() {
        if (Hub.user() == null) return;
        final String id = Hub.user().id;
        Async.run(new Async.Job<Object[]>() {
            @Override public Object[] run() throws Exception {
                return new Object[]{Hub.api().getConfig(), Hub.api().getUser(id), Hub.api().tickets(Flavor.ADMIN ? null : id)};
            }
            @Override public void err(Exception e) {}
            @Override public void ok(Object[] r) {
            com.flowlabs.hub.admin.core.Models.AppConfig cfg = (com.flowlabs.hub.admin.core.Models.AppConfig) r[0];
            User u = (User) r[1];
            int unread = 0;
            @SuppressWarnings("unchecked") java.util.List<com.flowlabs.hub.admin.core.Models.Ticket> ts = (java.util.List<com.flowlabs.hub.admin.core.Models.Ticket>) r[2];
            for (com.flowlabs.hub.admin.core.Models.Ticket t : ts)
                if (!com.flowlabs.hub.admin.core.Models.Ticket.CLOSED.equals(t.status) && com.flowlabs.hub.admin.pages.SupportPage.unread(t, Flavor.ADMIN) > 0) unread++;
            badges.put("support", unread);
            paintNav();
            Hub.user(u);
            refreshHeader();
            boolean blocked = u.banned
                    || (Flavor.ADMIN && !u.isStaff())
                    || (!Flavor.ADMIN && !u.isStaff() && (cfg.maintenance || (cfg.forceUpdate && cfg.latestVersionCode > Hub.versionCode())));
            if (blocked) {
                if (u.banned || (Flavor.ADMIN && !u.isStaff())) Hub.logout();
                startActivity(new Intent(MainActivity.this, SplashActivity.class));
                finish();
            }
            }
        });
    }

    public void logout() {
        Hub.logout();
        startActivity(new Intent(this, LoginActivity.class));
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
