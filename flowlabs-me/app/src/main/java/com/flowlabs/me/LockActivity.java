package com.flowlabs.me;

import android.app.Activity;
import android.content.Intent;
import android.hardware.biometrics.BiometricPrompt;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Tela de bloqueio do app (PIN e, se ativado, digital/rosto). */
public class LockActivity extends Activity {

    static boolean unlocked = false;
    private final StringBuilder pin = new StringBuilder();
    private TextView dots;
    private TextView msg;
    private int fails = 0;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setupWindow(this);
        LinearLayout col = Ui.column(this);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(this, 24);
        col.setPadding(p, Ui.dp(this, 40), p, p);

        ImageView lock = new ImageView(this);
        lock.setImageDrawable(new Icon("lock", Ui.WHITE, Ui.dp(this, 40)));
        col.addView(lock, Ui.lp(Ui.dp(this, 40), Ui.dp(this, 40)));
        TextView t = Ui.title(this, "App bloqueado");
        t.setPadding(0, Ui.dp(this, 18), 0, 0);
        col.addView(t);
        msg = Ui.subtitle(this, "Digite seu PIN para entrar");
        msg.setPadding(0, Ui.dp(this, 6), 0, 0);
        col.addView(msg);
        dots = Ui.text(this, "", 30, Ui.WHITE, true);
        dots.setLetterSpacing(0.4f);
        dots.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 26));
        col.addView(dots);

        GridLayout grid = new GridLayout(this);
        grid.setColumnCount(3);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del"};
        for (final String k : keys) {
            View v;
            if ("bio".equals(k)) {
                v = Ui.iconButton(this, "eye", 72, new View.OnClickListener() {
                    @Override public void onClick(View view) { biometric(); }
                });
                if (!Store.get(this).flag("bio_on", false) || Build.VERSION.SDK_INT < 28) v.setVisibility(View.INVISIBLE);
            } else if ("del".equals(k)) {
                v = Ui.iconButton(this, "back", 72, new View.OnClickListener() {
                    @Override public void onClick(View view) { if (pin.length() > 0) pin.deleteCharAt(pin.length() - 1); render(); }
                });
            } else {
                FrameLayout f = Ui.iconButton(this, "none", 72, new View.OnClickListener() {
                    @Override public void onClick(View view) { press(k); }
                });
                f.removeAllViews();
                TextView n = Ui.text(this, k, 26, Ui.WHITE, false);
                n.setGravity(Gravity.CENTER);
                f.addView(n, new FrameLayout.LayoutParams(-1, -1));
                v = f;
            }
            GridLayout.LayoutParams gp = new GridLayout.LayoutParams();
            gp.width = Ui.dp(this, 72);
            gp.height = Ui.dp(this, 72);
            gp.setMargins(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            grid.addView(v, gp);
        }
        col.addView(grid);
        setContentView(col);
        render();
        if (Store.get(this).flag("bio_on", false)) biometric();
    }

    private void press(String k) {
        if (pin.length() >= 6) return;
        pin.append(k);
        render();
        if (pin.length() >= 4 && Accounts.get(this).checkPin(pin.toString())) ok();
        else if (pin.length() == 6) {
            fails++;
            msg.setText(fails >= 5 ? "Muitas tentativas. Saia e entre com a senha." : "PIN incorreto");
            msg.setTextColor(Ui.DANGER);
            pin.setLength(0);
            render();
            if (fails >= 5) {
                Accounts.get(this).logout();
                startActivity(new Intent(this, LoginActivity.class));
                finish();
            }
        }
    }

    private void render() {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < Math.max(4, pin.length()); i++) s.append(i < pin.length() ? "●" : "○");
        dots.setText(s.toString());
    }

    private void ok() {
        unlocked = true;
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void biometric() {
        if (Build.VERSION.SDK_INT < 28) return;
        try {
            BiometricPrompt bp = new BiometricPrompt.Builder(this)
                    .setTitle("Entrar no FlowLabs Me")
                    .setSubtitle("Use sua digital ou rosto")
                    .setNegativeButton("Usar PIN", getMainExecutor(), new android.content.DialogInterface.OnClickListener() {
                        @Override public void onClick(android.content.DialogInterface d, int w) {}
                    })
                    .build();
            bp.authenticate(new CancellationSignal(), getMainExecutor(), new BiometricPrompt.AuthenticationCallback() {
                @Override
                public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) { ok(); }
            });
        } catch (Exception ignored) {}
    }
}
