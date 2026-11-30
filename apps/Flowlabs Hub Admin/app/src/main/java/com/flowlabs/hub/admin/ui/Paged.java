package com.flowlabs.hub.admin.ui;

import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/**
 * Lista/grade paginada: em vez de rolar a tela, mostra N itens por página com
 * botões ‹ › e deslize para o lado. Mantém cada tela "cabendo numa tela só".
 */
public class Paged extends LinearLayout {
    private final List<View> items;
    private final int cols, perPage;
    private int page;
    private final LinearLayout gridBox;
    private final LinearLayout controls;
    private final TextView label;
    private final float gapDp;
    private float downX, downY;
    private boolean swiping;
    private final int slop;

    public Paged(Context c, List<View> items, int cols, int perPage, float gapDp) {
        super(c);
        setOrientation(VERTICAL);
        this.items = items;
        this.cols = Math.max(1, cols);
        this.perPage = Math.max(1, perPage);
        this.gapDp = gapDp;
        slop = ViewConfiguration.get(c).getScaledTouchSlop();
        gridBox = UI.vbox(c);
        addView(gridBox, UI.lp(UI.MATCH, UI.WRAP));

        controls = UI.hbox(c);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0, UI.dp(c, 2), 0, 0);
        controls.addView(UI.iconButton(c, "back", 38, new OnClickListener() {
            @Override public void onClick(View v) { go(page - 1); }
        }));
        label = UI.text(c, "", 13.5f, Theme.textDim, true);
        label.setGravity(Gravity.CENTER);
        label.setMinWidth(UI.dp(c, 72));
        controls.addView(label);
        controls.addView(UI.iconButton(c, "next", 38, new OnClickListener() {
            @Override public void onClick(View v) { go(page + 1); }
        }));
        addView(controls, UI.lp(UI.MATCH, UI.WRAP));
        render(false);
    }

    public int pages() { return Math.max(1, (items.size() + perPage - 1) / perPage); }

    public void go(int p) {
        if (p < 0 || p >= pages() || p == page) return;
        page = p;
        render(true);
    }

    private void render(boolean animate) {
        gridBox.removeAllViews();
        int from = page * perPage, to = Math.min(items.size(), from + perPage);
        gridBox.addView(UI.grid(getContext(), items.subList(from, to), cols, gapDp));
        label.setText((page + 1) + " / " + pages());
        controls.setVisibility(pages() > 1 ? VISIBLE : GONE);
        if (animate) UI.animateIn(gridBox, 0);
    }

    // ---- deslize horizontal para trocar de página
    @Override public boolean onInterceptTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: downX = e.getX(); downY = e.getY(); swiping = false; break;
            case MotionEvent.ACTION_MOVE:
                float dx = e.getX() - downX, dy = e.getY() - downY;
                if (Math.abs(dx) > slop * 2 && Math.abs(dx) > Math.abs(dy) * 1.5f && pages() > 1) { swiping = true; return true; }
                break;
            default: break;
        }
        return false;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_UP && swiping) {
            float dx = e.getX() - downX;
            if (dx < 0) go(page + 1); else go(page - 1);
            swiping = false;
            return true;
        }
        return swiping || super.onTouchEvent(e);
    }
}
