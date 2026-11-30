package com.flowlabs.hub.admin;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;

import com.flowlabs.hub.admin.core.Async;
import com.flowlabs.hub.admin.core.Prefs;
import com.flowlabs.hub.admin.ui.GlassBackground;
import com.flowlabs.hub.admin.ui.Theme;
import com.flowlabs.hub.admin.ui.UI;

/** Base de todas as telas: tema, orientação, fundo animado. */
public abstract class BaseActivity extends Activity {

    protected FrameLayout root;
    protected GlassBackground background;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.load();
        applyOrientation();
        Async.setDefaultError(e -> UI.toast(this, e.getMessage() == null ? "Erro inesperado" : e.getMessage()));
        root = new FrameLayout(this);
        setContentView(root);
        setupChrome();
    }

    /** (Re)aplica cores do sistema e fundo. Chame depois de trocar o tema. */
    protected void setupChrome() {
        Theme.load();
        Window w = getWindow();
        w.setStatusBarColor(Theme.bg);
        w.setNavigationBarColor(Theme.bg);
        int flags = 0;
        if (!Theme.dark) {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            if (Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        w.getDecorView().setSystemUiVisibility(flags);
        root.removeAllViews();
        background = new GlassBackground(this);
        if (Build.VERSION.SDK_INT >= 31 && Prefs.glassBlur()) {
            background.setRenderEffect(RenderEffect.createBlurEffect(UI.dp(this, 28), UI.dp(this, 28), Shader.TileMode.CLAMP));
        }
        root.addView(background, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void applyOrientation() {
        if (Prefs.desktopMode()) { setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); return; }
        switch (Prefs.orientation()) {
            case Prefs.ORIENT_PORTRAIT: setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT); break;
            case Prefs.ORIENT_LANDSCAPE: setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE); break;
            default: setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_USER);
        }
    }

    /** Layout largo: modo área de trabalho, tablet ou paisagem. */
    public boolean isWide() {
        android.content.res.Configuration c = getResources().getConfiguration();
        return Prefs.desktopMode() || c.screenWidthDp >= 600 || c.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE;
    }

    protected void addContent(View v) {
        root.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }
}
