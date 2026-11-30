package com.flowlabs.hub.admin;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.widget.FrameLayout;

import com.flowlabs.hub.admin.ui.Icon;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Logo da Flowlabs desenhada em código. */
public final class Brand {
    private Brand() {}

    public static FrameLayout logo(Context c, float sizeDp) {
        FrameLayout f = new FrameLayout(c);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Theme.accent, Theme.accent2});
        g.setCornerRadius(UI.dp(c, sizeDp * 0.3f));
        f.setBackground(g);
        f.setElevation(UI.dp(c, 10));
        f.setLayoutParams(UI.lp(UI.dp(c, sizeDp), UI.dp(c, sizeDp)));
        Icon i = new Icon(c, Flavor.ADMIN ? "shield" : "bolt", 0xFFFFFFFF);
        int s = UI.dp(c, sizeDp * 0.52f);
        f.addView(i, new FrameLayout.LayoutParams(s, s, Gravity.CENTER));
        return f;
    }
}
