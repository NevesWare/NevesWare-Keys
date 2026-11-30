package com.flowlabs.me;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/** Mostra o rostinho por cima da tela de bloqueio (opção em Privacidade). */
public class LockFaceActivity extends Activity {

    private static LockFaceActivity open;

    public static void close() {
        if (open != null) open.finish();
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        open = this;
        Window w = getWindow();
        if (android.os.Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true);
        else w.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED);
        w.addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH);
        WindowManager.LayoutParams lp = w.getAttributes();
        lp.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        lp.width = Ui.dp(this, 170);
        lp.height = Ui.dp(this, 170);
        lp.y = Ui.dp(this, 70);
        w.setAttributes(lp);
        FaceView face = new FaceView(this);
        face.applyConfig(Store.get(this));
        face.setMood(MoodEngine.get(this).restingMood());
        face.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ((FaceView) v).boop(); }
        });
        setContentView(face);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_OUTSIDE) return false;
        return super.onTouchEvent(e);
    }

    @Override
    protected void onDestroy() {
        if (open == this) open = null;
        super.onDestroy();
    }
}
