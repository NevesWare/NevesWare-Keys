package com.flowlabs.me;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tela de abertura com a logo da FlowLabs Studio. */
public class SplashActivity extends Activity {

    /** false até a primeira abertura do app neste processo (para "manter conectado"). */
    static boolean sessionChecked = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setupWindow(this);

        FrameLayout root = new FrameLayout(this);
        LinearLayout center = Ui.column(this);
        center.setGravity(Gravity.CENTER_HORIZONTAL);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.logo);
        logo.setAdjustViewBounds(true);
        center.addView(logo, Ui.lp(Ui.dp(this, 120), Ui.dp(this, 120)));

        TextView name = Ui.text(this, "FlowLabs Me", 30, Ui.WHITE, true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dp(this, 26), 0, 0);
        center.addView(name);
        TextView sub = Ui.subtitle(this, "Sua IA pessoal, viva na sua tela");
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, Ui.dp(this, 6), 0, 0);
        center.addView(sub);
        root.addView(center, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));

        LinearLayout bottom = Ui.column(this);
        bottom.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView ver = Ui.text(this, "versão 2.0 · FlowLabs Studio", 13, Ui.FAINT, false);
        ver.setGravity(Gravity.CENTER);
        bottom.addView(ver);
        TextView copy = Ui.footer(this);
        copy.setPadding(0, Ui.dp(this, 6), 0, 0);
        bottom.addView(copy);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        bp.bottomMargin = Ui.dp(this, 36);
        root.addView(bottom, bp);
        setContentView(root);

        center.setAlpha(0f);
        center.setScaleX(0.92f);
        center.setScaleY(0.92f);
        center.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(700).start();

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() { next(); }
        }, 1500);
    }

    private void next() {
        Accounts acc = Accounts.get(this);
        if (!sessionChecked) {
            sessionChecked = true;
            if (acc.current() != null && !acc.keepLogged()) acc.logout();
        }
        Intent i;
        if (acc.current() == null) i = new Intent(this, LoginActivity.class);
        else if (acc.hasPin() && Store.get(this).flag("pin_on", false) && !LockActivity.unlocked) i = new Intent(this, LockActivity.class);
        else i = new Intent(this, MainActivity.class);
        startActivity(i);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
