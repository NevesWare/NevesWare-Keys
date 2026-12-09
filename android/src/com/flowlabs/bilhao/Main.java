package com.flowlabs.bilhao;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.webkit.JavascriptInterface;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class Main extends Activity {
    private WebView web;

    // flags de tela cheia imersiva (constantes de View)
    private static final int IMMERSIVE_STICKY = 0x00001000;
    private static final int FULLSCREEN = 0x00000004;
    private static final int HIDE_NAV = 0x00000002;
    private static final int LAYOUT_FULLSCREEN = 0x00000400;
    private static final int LAYOUT_HIDE_NAV = 0x00000200;
    private static final int LAYOUT_STABLE = 0x00000100;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = getWindow();
        w.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            try {
                WindowManager.LayoutParams lp = w.getAttributes();
                WindowManager.LayoutParams.class.getField("layoutInDisplayCutoutMode").setInt(lp, 1);
                w.setAttributes(lp);
            } catch (Throwable t) { }
        }
        w.getDecorView().setBackgroundColor(Color.BLACK);

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#09090b"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setTextZoom(100);
        // deixa o jogo controlar a largura (modo compatibilidade: tablet e tela pequena)
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient());
        web.addJavascriptInterface(new Bridge(), "Android");
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        setContentView(web);
        keyboardFix();
        hideBars();
        web.loadUrl("file:///android_asset/www/index.html");
    }

    // tela cheia ignora o adjustResize: encolhe o WebView na mao quando o teclado abre
    private int lastH = -1;
    private void keyboardFix() {
        final View root = getWindow().getDecorView();
        root.getViewTreeObserver().addOnGlobalLayoutListener(new android.view.ViewTreeObserver.OnGlobalLayoutListener() {
            public void onGlobalLayout() {
                android.graphics.Rect r = new android.graphics.Rect();
                root.getWindowVisibleDisplayFrame(r);
                int full = root.getHeight();
                int vis = r.bottom;
                int h = (full - vis > full / 5) ? vis : android.view.ViewGroup.LayoutParams.MATCH_PARENT;
                if (h != lastH) {
                    lastH = h;
                    android.view.ViewGroup.LayoutParams lp = web.getLayoutParams();
                    if (lp != null) { lp.height = h; web.setLayoutParams(lp); }
                }
            }
        });
    }

    private void hideBars() {
        web.setSystemUiVisibility(IMMERSIVE_STICKY | FULLSCREEN | HIDE_NAV | LAYOUT_FULLSCREEN | LAYOUT_HIDE_NAV | LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f) hideBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideBars();
        web.onResume();
    }

    static final String[] ICONS = {"escuro", "claro", "ouro", "roxo", "verde", "azul", "rosa", "mono"};

    public class Bridge {
        @JavascriptInterface
        public void setIcon(String id) {
            boolean known = false;
            for (String i : ICONS) if (i.equals(id)) known = true;
            if (!known) return;
            PackageManager pm = getPackageManager();
            // primeiro liga o novo, depois desliga os outros (nunca fica sem icone)
            pm.setComponentEnabledSetting(new ComponentName(Main.this, "com.flowlabs.bilhao.I_" + id),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            for (String i : ICONS) {
                if (i.equals(id)) continue;
                pm.setComponentEnabledSetting(new ComponentName(Main.this, "com.flowlabs.bilhao.I_" + i),
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            }
        }

        @JavascriptInterface
        public void askNotif() {
            if (Build.VERSION.SDK_INT >= 33) {
                runOnUiThread(new Runnable() { public void run() {
                    try { requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 7); } catch (Throwable t) { }
                }});
            }
        }

        @JavascriptInterface
        public void notify(String title, String msg) {
            Notif.show(Main.this, title, msg);
        }

        @JavascriptInterface
        public void setReminder(boolean on, int minutes, String title, String msg) {
            prefs().edit().putBoolean("on", on).putInt("min", Math.max(15, minutes))
                .putString("t", title).putString("m", msg).apply();
        }

        @JavascriptInterface
        public void setBg(final String color) {
            runOnUiThread(new Runnable() { public void run() {
                try {
                    int c = Color.parseColor(color);
                    web.setBackgroundColor(c);
                    getWindow().getDecorView().setBackgroundColor(c);
                } catch (Throwable t) { }
            }});
        }

        /* copia de seguranca do save em arquivo do app (sobrevive a atualizacoes e a limpeza do WebView) */
        @JavascriptInterface
        public boolean backupWrite(String data) {
            try {
                java.io.File dir = getFilesDir(), tmp = new java.io.File(dir, "backup.tmp"), out = new java.io.File(dir, "backup.json");
                java.io.FileOutputStream fo = new java.io.FileOutputStream(tmp);
                fo.write(data.getBytes("UTF-8")); fo.getFD().sync(); fo.close();
                if (out.exists()) { java.io.File old = new java.io.File(dir, "backup.old"); old.delete(); out.renameTo(old); }
                return tmp.renameTo(out);
            } catch (Throwable t) { return false; }
        }

        @JavascriptInterface
        public String backupRead() {
            try {
                java.io.File f = new java.io.File(getFilesDir(), "backup.json");
                if (!f.exists()) f = new java.io.File(getFilesDir(), "backup.old");
                if (!f.exists()) return "";
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                byte[] b = new byte[(int) f.length()]; int n = 0;
                while (n < b.length) { int r = in.read(b, n, b.length - n); if (r < 0) break; n += r; }
                in.close();
                return new String(b, 0, n, "UTF-8");
            } catch (Throwable t) { return ""; }
        }
    }

    private SharedPreferences prefs() { return getSharedPreferences("lembrete", Context.MODE_PRIVATE); }

    private PendingIntent alarmIntent() {
        Intent i = new Intent(this, Notif.class);
        return PendingIntent.getBroadcast(this, 1, i, 0x04000000 | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    @Override
    protected void onStart() {
        super.onStart();
        try { ((AlarmManager) getSystemService(Context.ALARM_SERVICE)).cancel(alarmIntent()); } catch (Throwable t) { }
    }

    @Override
    protected void onStop() {
        super.onStop();
        try {
            SharedPreferences p = prefs();
            if (p.getBoolean("on", false)) {
                long at = System.currentTimeMillis() + p.getInt("min", 120) * 60000L;
                ((AlarmManager) getSystemService(Context.ALARM_SERVICE)).set(AlarmManager.RTC_WAKEUP, at, alarmIntent());
            }
        } catch (Throwable t) { }
    }

    @Override
    protected void onPause() {
        web.evaluateJavascript("try{G.save()}catch(e){}", null);
        web.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        web.evaluateJavascript("(window.androidBack&&window.androidBack())?'1':'0'", new ValueCallback<String>() {
            public void onReceiveValue(String v) {
                if (v == null || v.indexOf('1') < 0) finish();
            }
        });
    }
}
