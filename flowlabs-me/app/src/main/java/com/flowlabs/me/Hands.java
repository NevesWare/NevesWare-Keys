package com.flowlabs.me;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * As "mãos e os olhos" do robô (serviço de acessibilidade):
 * sabe qual app está aberto, lê a tela, toca, rola, digita e aperta botões do sistema.
 */
public class Hands extends AccessibilityService {

    public static volatile Hands instance;

    public interface AppListener {
        void onAppChanged(String pkg, String label);
    }

    public static AppListener appListener;

    public static String currentPkg = "";
    public static String currentLabel = "";
    private static long appSince = System.currentTimeMillis();

    /** Lista de elementos da última leitura da tela (para a IA escolher pelo número). */
    private final List<AccessibilityNodeInfo> lastNodes = new ArrayList<AccessibilityNodeInfo>();

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public boolean onUnbind(Intent intent) {
        instance = null;
        return super.onUnbind(intent);
    }

    @Override
    public void onDestroy() {
        instance = null;
        super.onDestroy();
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (e == null) return;
        CharSequence p = e.getPackageName();
        if (p == null) return;
        String pkg = p.toString();
        if (e.getEventType() == AccessibilityEvent.TYPE_NOTIFICATION_STATE_CHANGED) {
            rememberNotification(pkg, e);
            return;
        }
        if (e.getEventType() != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return;
        if (pkg.equals(currentPkg) || pkg.equals(getPackageName()) || pkg.equals("com.android.systemui")) return;
        // só conta como "trocou de app" se for um app de verdade (com ícone)
        PackageManager pm = getPackageManager();
        if (pm.getLaunchIntentForPackage(pkg) == null && !isLauncher(pkg)) return;
        long now = System.currentTimeMillis();
        if (currentPkg.length() > 0) Brain.get(this).trackApp(currentPkg, currentLabel, now - appSince);
        currentPkg = pkg;
        appSince = now;
        try {
            currentLabel = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (Exception ex) {
            currentLabel = pkg;
        }
        Brain.get(this).countOpen(pkg);
        if (appListener != null) appListener.onAppChanged(pkg, currentLabel);
    }

    /** Últimas notificações (app: texto), para "lê minhas notificações". */
    public static final java.util.LinkedList<String> notifications = new java.util.LinkedList<String>();

    private void rememberNotification(String pkg, AccessibilityEvent e) {
        if (pkg.equals(getPackageName()) || "android".equals(pkg)) return;
        StringBuilder sb = new StringBuilder();
        for (CharSequence cs : e.getText()) if (cs != null) sb.append(cs).append(' ');
        String text = sb.toString().trim();
        if (text.length() == 0) return;
        String label;
        try {
            label = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Exception ex) {
            label = pkg;
        }
        if (isBlocked(Store.get(this), pkg, label)) return;
        synchronized (notifications) {
            notifications.addFirst(label + ": " + (text.length() > 160 ? text.substring(0, 160) : text));
            while (notifications.size() > 15) notifications.removeLast();
        }
    }

    private boolean isLauncher(String pkg) {
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        android.content.pm.ResolveInfo ri = getPackageManager().resolveActivity(i, 0);
        return ri != null && ri.activityInfo != null && pkg.equals(ri.activityInfo.packageName);
    }

    public static boolean onHomeScreen() {
        Hands h = instance;
        return h != null && h.isLauncher(currentPkg);
    }

    public static long minutesInCurrentApp() {
        return (System.currentTimeMillis() - appSince) / 60000;
    }

    /** O app atual está na lista de bloqueados (bancos etc.)? */
    public static boolean isBlocked(Store s, String pkg, String label) {
        String all = Text.norm(pkg + " " + label);
        for (String b : s.blockedApps().split(",")) {
            String k = Text.norm(b);
            if (k.length() >= 2 && (" " + all + " ").contains(" " + k)) return true;
        }
        return false;
    }

    // ---------------- ações ----------------

    public boolean global(int action) {
        return performGlobalAction(action);
    }

    public boolean tap(float x, float y) {
        Path p = new Path();
        p.moveTo(x, y);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, 60)).build();
        return dispatchGesture(g, null, null);
    }

    public boolean swipe(float x1, float y1, float x2, float y2, long ms) {
        Path p = new Path();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        GestureDescription g = new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(p, 0, ms)).build();
        return dispatchGesture(g, null, null);
    }

    public boolean scroll(boolean down) {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        float x = w / 2f;
        return down ? swipe(x, h * 0.72f, x, h * 0.28f, 320) : swipe(x, h * 0.28f, x, h * 0.72f, 320);
    }

    public boolean clickByText(String query) {
        String q = Text.norm(query);
        if (q.length() == 0) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo best = null;
        int bestScore = 99;
        for (AccessibilityNodeInfo n : walk(root)) {
            if (!n.isVisibleToUser()) continue;
            String label = Text.norm(str(n.getText()) + " " + str(n.getContentDescription()));
            if (label.length() == 0) continue;
            int score = -1;
            if (label.equals(q)) score = 0;
            else if (label.startsWith(q)) score = 1;
            else if (label.contains(q)) score = 2;
            else if (Text.similarity(label, q) > 0.75f) score = 3;
            if (score >= 0 && score < bestScore) {
                bestScore = score;
                best = n;
            }
        }
        return best != null && clickNode(best);
    }

    public boolean clickIndex(int index) {
        if (index < 0 || index >= lastNodes.size()) return false;
        return clickNode(lastNodes.get(index));
    }

    public boolean typeText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (field == null || !field.isEditable()) {
            field = null;
            for (AccessibilityNodeInfo n : walk(root)) {
                if (n.isEditable() && n.isVisibleToUser()) { field = n; break; }
            }
        }
        if (field == null) return false;
        field.performAction(AccessibilityNodeInfo.ACTION_FOCUS);
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    /** Tenta achar o botão de tirar foto; se não achar, toca onde ele costuma ficar. */
    public boolean pressShutter() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null) {
            String[] keys = {"obturador", "shutter", "tirar foto", "take photo", "capturar", "capture", "botao da camera"};
            for (AccessibilityNodeInfo n : walk(root)) {
                String label = Text.norm(str(n.getContentDescription()) + " " + str(n.getText()) + " " + str(n.getViewIdResourceName()));
                for (String k : keys) {
                    if (label.contains(k) && clickNode(n)) return true;
                }
            }
        }
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        return tap(w / 2f, h * 0.86f);
    }

    /** Texto visível na tela, para o robô "ler". */
    public String readScreen(int maxChars) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "";
        StringBuilder sb = new StringBuilder();
        for (AccessibilityNodeInfo n : walk(root)) {
            if (!n.isVisibleToUser()) continue;
            String t = str(n.getText());
            if (t.length() == 0) t = str(n.getContentDescription());
            if (t.length() > 0) {
                sb.append(t.replace('\n', ' ')).append('\n');
                if (sb.length() > maxChars) break;
            }
        }
        return sb.toString();
    }

    /** Lista numerada de elementos da tela (para a IA decidir onde tocar). */
    public String describeScreen() {
        lastNodes.clear();
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "(não consegui ler a tela)";
        StringBuilder sb = new StringBuilder();
        Rect r = new Rect();
        for (AccessibilityNodeInfo n : walk(root)) {
            if (!n.isVisibleToUser()) continue;
            String t = str(n.getText());
            String d = str(n.getContentDescription());
            boolean act = n.isClickable() || n.isEditable() || n.isCheckable() || n.isScrollable();
            if (t.length() == 0 && d.length() == 0 && !n.isEditable()) continue;
            n.getBoundsInScreen(r);
            int idx = lastNodes.size();
            lastNodes.add(n);
            sb.append('[').append(idx).append("] ");
            if (n.isEditable()) sb.append("(campo de texto) ");
            else if (act) sb.append("(tocável) ");
            if (t.length() > 0) sb.append('"').append(cut(t, 80)).append("\" ");
            if (d.length() > 0 && !d.equals(t)) sb.append("desc=\"").append(cut(d, 60)).append("\" ");
            sb.append('@').append(r.centerX()).append(',').append(r.centerY()).append('\n');
            if (lastNodes.size() >= 120) break;
        }
        return sb.toString();
    }

    public interface ShotCallback {
        void onShot(Bitmap bitmap);
    }

    /**
     * Print da tela (Android 11+). Chamado por reflexão para compilar com o SDK 29 do AIDE.
     * Devolve null se não der.
     */
    public void screenshot(final ShotCallback cb) {
        final Handler main = new Handler(Looper.getMainLooper());
        if (Build.VERSION.SDK_INT < 30) {
            cb.onShot(null);
            return;
        }
        try {
            final Class<?> cbClass = Class.forName("android.accessibilityservice.AccessibilityService$TakeScreenshotCallback");
            Object proxy = Proxy.newProxyInstance(cbClass.getClassLoader(), new Class<?>[]{cbClass}, new InvocationHandler() {
                @Override
                public Object invoke(Object o, Method m, Object[] args) {
                    if (m.getDeclaringClass() == Object.class) {
                        if ("equals".equals(m.getName())) return o == args[0];
                        if ("hashCode".equals(m.getName())) return System.identityHashCode(o);
                        return "ShotCallback";
                    }
                    if ("onSuccess".equals(m.getName()) && args != null && args.length == 1) {
                        Bitmap bmp = null;
                        try {
                            Object res = args[0];
                            Object hb = res.getClass().getMethod("getHardwareBuffer").invoke(res);
                            Object cs = res.getClass().getMethod("getColorSpace").invoke(res);
                            Method wrap = Bitmap.class.getMethod("wrapHardwareBuffer",
                                    Class.forName("android.hardware.HardwareBuffer"), android.graphics.ColorSpace.class);
                            Bitmap hw = (Bitmap) wrap.invoke(null, hb, cs);
                            if (hw != null) bmp = hw.copy(Bitmap.Config.ARGB_8888, false);
                            hb.getClass().getMethod("close").invoke(hb);
                        } catch (Throwable ignored) {}
                        final Bitmap out = bmp;
                        main.post(new Runnable() { @Override public void run() { cb.onShot(out); } });
                    } else if ("onFailure".equals(m.getName())) {
                        main.post(new Runnable() { @Override public void run() { cb.onShot(null); } });
                    }
                    return null;
                }
            });
            Executor ex = new Executor() {
                @Override
                public void execute(Runnable r) { new Thread(r).start(); }
            };
            Method take = AccessibilityService.class.getMethod("takeScreenshot", int.class, Executor.class, cbClass);
            take.invoke(this, Display.DEFAULT_DISPLAY, ex, proxy);
        } catch (Throwable t) {
            cb.onShot(null);
        }
    }

    // ---------------- interno ----------------

    private boolean clickNode(AccessibilityNodeInfo node) {
        AccessibilityNodeInfo n = node;
        while (n != null && !n.isClickable()) n = n.getParent();
        if (n != null && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
        Rect r = new Rect();
        node.getBoundsInScreen(r);
        return !r.isEmpty() && tap(r.exactCenterX(), r.exactCenterY());
    }

    private static List<AccessibilityNodeInfo> walk(AccessibilityNodeInfo root) {
        List<AccessibilityNodeInfo> out = new ArrayList<AccessibilityNodeInfo>();
        ArrayDeque<AccessibilityNodeInfo> stack = new ArrayDeque<AccessibilityNodeInfo>();
        stack.push(root);
        while (!stack.isEmpty() && out.size() < 3000) {
            AccessibilityNodeInfo n = stack.pop();
            out.add(n);
            for (int i = n.getChildCount() - 1; i >= 0; i--) {
                AccessibilityNodeInfo ch = n.getChild(i);
                if (ch != null) stack.push(ch);
            }
        }
        return out;
    }

    private static String str(CharSequence cs) {
        return cs == null ? "" : cs.toString().trim();
    }

    private static String cut(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }
}
