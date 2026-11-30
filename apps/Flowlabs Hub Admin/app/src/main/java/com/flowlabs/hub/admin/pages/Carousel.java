package com.flowlabs.hub.admin.pages;

import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.flowlabs.hub.admin.MainActivity;
import com.flowlabs.hub.admin.core.Models;
import com.flowlabs.hub.admin.core.Models.StoreItem;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

import java.util.List;

/** Carrossel de destaques: troca sozinho a cada 4 s, aceita deslizar e mostra pontinhos. */
public class Carousel extends LinearLayout {
    private final MainActivity host;
    private final List<StoreItem> items;
    private final FrameLayout stage;
    private final LinearLayout dots;
    private int index;
    private float downX;
    private boolean running;

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            show(index + 1, true);
            postDelayed(this, 4000);
        }
    };

    public Carousel(MainActivity host, List<StoreItem> items) {
        super(host);
        this.host = host;
        this.items = items;
        setOrientation(VERTICAL);
        stage = new FrameLayout(host);
        addView(stage, UI.lp(UI.MATCH, UI.dp(host, 118)));
        dots = UI.hbox(host);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, UI.dp(host, 8), 0, 0);
        addView(dots, UI.lp(UI.MATCH, UI.WRAP));
        show(0, false);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (items.size() > 1) { running = true; postDelayed(tick, 4000); }
    }

    @Override protected void onDetachedFromWindow() {
        running = false;
        removeCallbacks(tick);
        super.onDetachedFromWindow();
    }

    private void show(int i, boolean animate) {
        if (items.isEmpty()) return;
        final int dir = i > index ? 1 : -1;
        index = (i % items.size() + items.size()) % items.size();
        final View old = stage.getChildCount() > 0 ? stage.getChildAt(0) : null;
        View nv = banner(items.get(index));
        stage.addView(nv, new FrameLayout.LayoutParams(UI.MATCH, UI.MATCH));
        long d = Theme.dur(420);
        if (animate && d > 0 && old != null) {
            float w = Math.max(1, stage.getWidth());
            nv.setTranslationX(dir * w * 0.25f);
            nv.setAlpha(0f);
            nv.animate().translationX(0).alpha(1f).setDuration(d).start();
            old.animate().translationX(-dir * w * 0.2f).alpha(0f).setDuration(d).withEndAction(new Runnable() {
                @Override public void run() { stage.removeView(old); }
            }).start();
        } else if (old != null) stage.removeView(old);
        paintDots();
    }

    private void paintDots() {
        dots.removeAllViews();
        if (items.size() < 2) return;
        for (int i = 0; i < items.size(); i++) {
            View d = new View(getContext());
            boolean sel = i == index;
            d.setBackground(UI.solid(getContext(), sel ? Theme.text : Theme.alpha(Theme.text, 0.25f), 99));
            LinearLayout.LayoutParams lp = UI.lp(UI.dp(getContext(), sel ? 18 : 6), UI.dp(getContext(), 6));
            lp.leftMargin = lp.rightMargin = UI.dp(getContext(), 3);
            dots.addView(d, lp);
        }
    }

    private View banner(final StoreItem it) {
        int tc = Cards.typeColor(it.type);
        LinearLayout b = UI.hbox(getContext());
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{
                Theme.alpha(tc, Theme.dark ? 0.30f : 0.22f), Theme.alpha(Theme.glow, Theme.dark ? 0.35f : 0.8f), Theme.glass});
        g.setCornerRadius(UI.dp(getContext(), 30));
        g.setStroke(Math.max(1, UI.dp(getContext(), 1)), Theme.stroke);
        b.setBackground(UI.ripple(getContext(), g, 30));
        int p = UI.dp(getContext(), 18);
        b.setPadding(p, p, p, p);
        LinearLayout t = UI.vbox(getContext());
        t.setLayoutParams(UI.lp(0, UI.WRAP, 1f));
        LinearLayout top = UI.hbox(getContext());
        top.addView(UI.text(getContext(), "DESTAQUE", 11, Theme.textDim, true));
        if (!it.badge.isEmpty()) {
            TextView bd = UI.pill(getContext(), it.badge.toUpperCase(), Theme.text);
            ((LinearLayout.LayoutParams) bd.getLayoutParams()).leftMargin = UI.dp(getContext(), 8);
            top.addView(bd);
        }
        t.addView(top);
        TextView n = UI.ellipsize(UI.text(getContext(), it.name, 20, Theme.text, true), 1);
        n.setPadding(0, UI.dp(getContext(), 6), 0, UI.dp(getContext(), 2));
        t.addView(n);
        t.addView(UI.ellipsize(UI.caption(getContext(), it.shortDesc), 1));
        LinearLayout pr = Cards.priceView(getContext(), it, 14);
        pr.setPadding(0, UI.dp(getContext(), 6), 0, 0);
        t.addView(pr);
        b.addView(t);
        b.addView(UI.iconTile(getContext(), Models.typeIcon(it.type), tc, 58));
        b.setOnClickListener(new OnClickListener() {
            @Override public void onClick(View v) { host.push(new ItemDetailPage(it.id)); }
        });
        return b;
    }

    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) downX = e.getX();
        if (e.getActionMasked() == MotionEvent.ACTION_MOVE && Math.abs(e.getX() - downX) > UI.dp(getContext(), 24)) return true;
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            float dx = e.getX() - downX;
            if (Math.abs(dx) > UI.dp(getContext(), 24)) {
                removeCallbacks(tick);
                show(index + (dx < 0 ? 1 : -1), true);
                if (running) postDelayed(tick, 6000);
            }
        }
        return true;
    }
}
