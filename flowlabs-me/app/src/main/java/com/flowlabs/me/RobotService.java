package com.flowlabs.me;

import android.Manifest;
import android.app.KeyguardManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.speech.SpeechRecognizer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Mantém o robô vivo em segundo plano, desenhado por cima de todos os apps.
 *  - toque: ele escuta você      - arrastar: muda de lugar      - segurar: abre o app
 * Também cuida do humor, das falas espontâneas, das pegadinhas e do cérebro online.
 */
public class RobotService extends Service implements Voice.Listener, Pranks.Host, Hands.AppListener {

    public static volatile RobotService instance;
    private static final String CHANNEL = "robo";
    private static final int NOTIF_ID = 7;
    public static final String ACTION_STOP = "com.flowlabs.me.STOP";

    public static void start(Context c) {
        Intent i = new Intent(c, RobotService.class);
        c.startForegroundService(i);
    }

    public static void stop(Context c) {
        c.stopService(new Intent(c, RobotService.class));
    }

    private final Handler main = new Handler(Looper.getMainLooper());
    private Store store;
    private Brain brain;
    private MoodEngine mood;
    private WindowManager wm;
    private FaceView face;
    private WindowManager.LayoutParams lp;
    private Voice voice;
    private Router router;
    private Pranks pranks;

    private FaceView.Mood replyMood = FaceView.Mood.HAPPY;
    private boolean sleepAfter = false;
    private boolean aiBusy = false;
    private int aiToken = 0;
    private String lastHeard = "";
    private boolean screenOn = true;
    private long lastChat = System.currentTimeMillis();
    private long lastComment = 0;
    private long lastPrank = System.currentTimeMillis();
    private long lastReplyAt = 0;
    private int listenErrors = 0;
    private boolean continuous = false;

    private final Runnable backToRest = new Runnable() {
        @Override
        public void run() {
            if (!voice.isSpeaking() && !voice.isListening() && !aiBusy && !face.isAsleep()) face.setMood(mood.restingMood());
        }
    };

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            try { onTick(); } catch (Exception ignored) {}
            main.postDelayed(this, 30000);
        }
    };

    private final Runnable relisten = new Runnable() {
        @Override
        public void run() {
            if (continuous && screenOn && !voice.isSpeaking() && !voice.isListening() && !aiBusy && !face.isAsleep() && hasMic()) {
                voice.listen();
            }
        }
    };

    private final BroadcastReceiver screenReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            String a = i.getAction();
            if (Intent.ACTION_SCREEN_OFF.equals(a)) {
                screenOn = false;
                voice.cancelListening();
            } else if (Intent.ACTION_SCREEN_ON.equals(a)) {
                screenOn = true;
                KeyguardManager km = (KeyguardManager) getSystemService(KEYGUARD_SERVICE);
                if (store.lockScreenFace() && km != null && km.isKeyguardLocked()) {
                    Intent li = new Intent(RobotService.this, LockFaceActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(li); } catch (Exception ignored) {}
                }
            } else if (Intent.ACTION_USER_PRESENT.equals(a)) {
                screenOn = true;
                LockFaceActivity.close();
                if (Text.chance(0.25f * store.chatty() / 100f)) {
                    main.postDelayed(new Runnable() {
                        @Override public void run() { say(Text.pick("Bem-vindo de volta!", "Opa, voltou!", "Tava com saudade."), FaceView.Mood.HAPPY); }
                    }, 1200);
                }
                main.postDelayed(relisten, 1500);
            }
        }
    };

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        store = Store.get(this);
        brain = Brain.get(this);
        mood = MoodEngine.get(this);
        store.put("robot_enabled", true);
        startAsForeground();

        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        face = new FaceView(this);
        face.applyConfig(store);
        int size = dp(store.robotSize());
        int w = getResources().getDisplayMetrics().widthPixels;
        lp = new WindowManager.LayoutParams(size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        int px = store.num("pos_x", -1);
        lp.x = px >= 0 ? px : w - size - dp(4);
        lp.y = store.num("pos_y", dp(120));
        setupTouch();
        wm.addView(face, lp);

        voice = new Voice(this, this);
        router = new Router(this);
        pranks = new Pranks(this, this);
        Hands.appListener = this;
        continuous = store.alwaysListen();

        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_SCREEN_OFF);
        f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screenReceiver, f);

        face.setMood(FaceView.Mood.HAPPY);
        main.postDelayed(new Runnable() {
            @Override public void run() { say(router.persona().greet(), FaceView.Mood.HAPPY); }
        }, 700);
        main.postDelayed(tick, 30000);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            store.put("robot_enabled", false);
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        instance = null;
        Hands.appListener = null;
        main.removeCallbacksAndMessages(null);
        try { unregisterReceiver(screenReceiver); } catch (Exception ignored) {}
        try { voice.release(); } catch (Exception ignored) {}
        try { pranks.release(); } catch (Exception ignored) {}
        try { wm.removeView(face); } catch (Exception ignored) {}
        super.onDestroy();
    }

    /** Chamado pelo app quando você muda a aparência ou a personalidade. */
    public void refreshLook() {
        face.applyConfig(store);
        int size = dp(store.robotSize());
        if (lp.width != size) {
            lp.width = size;
            lp.height = size;
            try { wm.updateViewLayout(face, lp); } catch (Exception ignored) {}
        }
        voice.applyVoice();
        continuous = store.alwaysListen();
        if (continuous) main.postDelayed(relisten, 500);
        else voice.cancelListening();
    }

    public void sayFromOutside(String text, FaceView.Mood m) {
        face.wakeUp();
        say(text, m);
    }

    /** Conversa por texto (campo "Fale com ele" do app). */
    public void handleTyped(String text) {
        process(text, true);
    }

    // ---------------- toque ----------------

    private void setupTouch() {
        final int slop = ViewConfiguration.get(this).getScaledTouchSlop();
        final float[] st = new float[6]; // downX, downY, startX, startY, lastX, lastY
        final long[] lastT = {0};
        final boolean[] flags = {false, false}; // dragging, longPressed
        final Runnable longPress = new Runnable() {
            @Override
            public void run() {
                if (!flags[0]) {
                    flags[1] = true;
                    face.flash(FaceView.Mood.SURPRISED, 0.6f);
                    Intent i = new Intent(RobotService.this, SplashActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                }
            }
        };
        face.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        st[0] = e.getRawX(); st[1] = e.getRawY();
                        st[2] = lp.x; st[3] = lp.y;
                        st[4] = e.getRawX(); st[5] = e.getRawY();
                        lastT[0] = SystemClock.uptimeMillis();
                        flags[0] = false; flags[1] = false;
                        main.postDelayed(longPress, 650);
                        break;
                    case MotionEvent.ACTION_MOVE: {
                        float dx = e.getRawX() - st[0], dy = e.getRawY() - st[1];
                        if (!flags[0] && Math.hypot(dx, dy) > slop) {
                            flags[0] = true;
                            main.removeCallbacks(longPress);
                        }
                        if (flags[0]) {
                            long now = SystemClock.uptimeMillis();
                            float dt = Math.max(1, now - lastT[0]) / 1000f;
                            face.onDrag((e.getRawX() - st[4]) / dt, (e.getRawY() - st[5]) / dt);
                            st[4] = e.getRawX(); st[5] = e.getRawY();
                            lastT[0] = now;
                            lp.x = (int) (st[2] + dx);
                            lp.y = (int) (st[3] + dy);
                            try { wm.updateViewLayout(face, lp); } catch (Exception ignored) {}
                        }
                        break;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        main.removeCallbacks(longPress);
                        if (flags[0]) {
                            keepOnScreen();
                            store.put("pos_x", lp.x);
                            store.put("pos_y", lp.y);
                        } else if (!flags[1] && e.getActionMasked() == MotionEvent.ACTION_UP) {
                            onTap();
                        }
                        break;
                    default:
                        break;
                }
                return true;
            }
        });
    }

    private void keepOnScreen() {
        int w = getResources().getDisplayMetrics().widthPixels;
        int h = getResources().getDisplayMetrics().heightPixels;
        int size = lp.width;
        lp.x = Math.max(-size / 4, Math.min(w - size * 3 / 4, lp.x));
        lp.y = Math.max(0, Math.min(h - size, lp.y));
        try { wm.updateViewLayout(face, lp); } catch (Exception ignored) {}
    }

    private void onTap() {
        if (aiBusy) {
            aiToken++;
            aiBusy = false;
            say("Tá bom, parei.", FaceView.Mood.NEUTRAL);
            return;
        }
        if (voice.isListening()) { voice.stopListening(); return; }
        if (voice.isSpeaking()) { voice.stopSpeaking(); return; }
        if (face.isAsleep()) {
            face.setMood(FaceView.Mood.NEUTRAL);
            face.wakeUp();
            say(router.persona().wake(), FaceView.Mood.SURPRISED);
            return;
        }
        boolean angry = mood.poked();
        face.boop();
        if (angry) {
            say(router.persona().poked(true), FaceView.Mood.ANGRY);
            face.shake();
            return;
        }
        if (!hasMic()) {
            say("Preciso de permissão do microfone pra te ouvir. Me segura pra abrir o app.", FaceView.Mood.SAD);
            return;
        }
        main.postDelayed(new Runnable() {
            @Override public void run() { voice.listen(); }
        }, 150);
    }

    private boolean hasMic() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    // ---------------- voz ----------------

    @Override
    public void onListeningStart() {
        main.removeCallbacks(backToRest);
        if (!continuous || !store.wakeWord()) face.setMood(FaceView.Mood.LISTENING);
    }

    @Override
    public void onAudioLevel(float level) {
        face.setAudioLevel(level);
    }

    @Override
    public void onHeard(String text) {
        process(text, false);
    }

    private void process(String text, boolean typed) {
        face.setAudioLevel(0f);
        listenErrors = 0;
        String n = Text.norm(text);
        boolean addressed = typed || !continuous || !store.wakeWord() || n.contains(Text.norm(store.robotName()))
                || System.currentTimeMillis() - lastReplyAt < 8000;
        if (!addressed) {
            // modo sempre ouvindo: aprende com o ambiente, mas só responde quando chamam pelo nome
            brain.log("ambiente", text);
            main.postDelayed(relisten, 400);
            return;
        }
        lastHeard = text;
        brain.log("eu", text);
        face.setMood(FaceView.Mood.THINKING);
        Router.Reply reply;
        try {
            reply = router.handle(text);
        } catch (Exception e) {
            reply = new Router.Reply("Ops, deu um curto-circuito aqui.", FaceView.Mood.SAD);
        }
        final Router.Reply rep = reply;
        main.postDelayed(new Runnable() {
            @Override public void run() { respond(rep); }
        }, 300);
    }

    @Override
    public void onHearError(int code) {
        face.setAudioLevel(0f);
        if (continuous) {
            listenErrors++;
            long wait = code == SpeechRecognizer.ERROR_RECOGNIZER_BUSY ? 1500 : (listenErrors > 5 ? 6000 : 500);
            if (!face.isAsleep()) face.setMood(mood.restingMood());
            main.postDelayed(relisten, wait);
            return;
        }
        face.setMood(mood.restingMood());
        if (code == SpeechRecognizer.ERROR_NO_MATCH || code == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) face.flash(FaceView.Mood.SAD, 1.2f);
        else if (code == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) say("Preciso de permissão do microfone.", FaceView.Mood.SAD);
        else if (code == Voice.ERROR_UNAVAILABLE) say("Seu celular não tem reconhecimento de voz. Instala o app do Google.", FaceView.Mood.SAD);
        else if (code != SpeechRecognizer.ERROR_CLIENT) face.flash(FaceView.Mood.SAD, 1f);
    }

    @Override
    public void onSpeakStart() {
        main.removeCallbacks(backToRest);
        face.setMood(replyMood);
        face.setTalking(true);
    }

    @Override
    public void onSpeakDone() {
        face.setTalking(false);
        lastReplyAt = System.currentTimeMillis();
        if (sleepAfter) {
            sleepAfter = false;
            face.setMood(FaceView.Mood.NEUTRAL);
            main.postDelayed(new Runnable() { @Override public void run() { face.sleep(); } }, 600);
            return;
        }
        main.postDelayed(backToRest, 1600);
        if (continuous) main.postDelayed(relisten, 500);
    }

    private void respond(final Router.Reply reply) {
        router.lastKind = reply.kind;
        if (reply.prank != null) {
            doPrank(reply.prank);
            return;
        }
        if (reply.ai != null) {
            askAi(reply.ai, reply.vision);
            return;
        }
        if (reply.work != null) {
            face.setMood(FaceView.Mood.THINKING);
            new Thread(new Runnable() {
                @Override public void run() {
                    String out;
                    try { out = reply.work.run(); } catch (Exception e) { out = "Deu erro aqui, tenta de novo."; }
                    final String text = out;
                    main.post(new Runnable() { @Override public void run() { say(text, FaceView.Mood.HAPPY); } });
                }
            }).start();
            return;
        }
        if (reply.action != null) {
            Runnable safe = new Runnable() {
                @Override
                public void run() {
                    try { reply.action.run(); } catch (Exception e) { say("Ops, não consegui fazer isso.", FaceView.Mood.SAD); }
                }
            };
            if (reply.actionDelay > 0) main.postDelayed(safe, reply.actionDelay); else safe.run();
        }
        sleepAfter = reply.sleepAfter;
        if (reply.speech == null || reply.speech.length() == 0) {
            face.setMood(mood.restingMood());
            face.flash(reply.mood, 1.2f);
            if (sleepAfter) { sleepAfter = false; face.sleep(); }
            if (continuous) main.postDelayed(relisten, 800);
        } else {
            say(reply.speech, reply.mood);
        }
    }

    @Override
    public void say(String text, FaceView.Mood m) {
        replyMood = m;
        face.setMood(m);
        brain.log("robo", text);
        voice.speak(text);
    }

    @Override
    public void sayPitched(String text, float pitch) {
        replyMood = FaceView.Mood.SMUG;
        voice.speak(text, pitch);
    }

    // ---------------- cérebro online ----------------

    private void askAi(final String text, int vision) {
        if (!store.aiOn()) {
            say(router.persona().needAi(), FaceView.Mood.SAD);
            return;
        }
        aiBusy = true;
        final int token = ++aiToken;
        face.setMood(FaceView.Mood.THINKING);
        final String screen = screenContext();
        final String system = router.systemPrompt(screen);
        if (vision == 1 && Hands.instance != null) {
            Hands.instance.screenshot(new Hands.ShotCallback() {
                @Override public void onShot(Bitmap b) { sendAi(token, system, text, b, 0); }
            });
        } else if ((vision == 2 || vision == 3)
                && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            CameraSnap.take(this, vision == 2, new CameraSnap.Callback() {
                @Override
                public void onPhoto(Bitmap b) {
                    if (b == null) say("Não consegui usar a câmera agora.", FaceView.Mood.SAD);
                    sendAi(token, system, text + (b != null ? "\n(Foto tirada agora pela câmera do celular)" : ""), b, 0);
                }
            });
        } else {
            if (vision >= 2) say("Preciso da permissão da câmera. Libera no app, em Permissões.", FaceView.Mood.SAD);
            sendAi(token, system, text, null, 0);
        }
    }

    private String screenContext() {
        Hands h = Hands.instance;
        if (h == null || !store.watchScreen()) return "";
        if (Hands.isBlocked(store, Hands.currentPkg, Hands.currentLabel)) return "(app bloqueado por segurança: " + Hands.currentLabel + ")";
        return "App aberto: " + Hands.currentLabel + " (" + Hands.currentPkg + ")\n" + h.describeScreen();
    }

    private void sendAi(final int token, final String system, String userText, Bitmap image, final int step) {
        final JSONArray messages = new JSONArray();
        try {
            JSONArray content = new JSONArray();
            if (image != null) content.put(AiClient.imageBlock(image));
            content.put(AiClient.textBlock(userText));
            messages.put(new JSONObject().put("role", "user").put("content", content));
        } catch (Exception ignored) {}
        callAi(token, system, messages, step);
    }

    private void callAi(final int token, final String system, final JSONArray messages, final int step) {
        final String key = store.apiKey(), model = store.model();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final AiClient.Reply r = AiClient.ask(key, model, system, messages);
                main.post(new Runnable() {
                    @Override public void run() { if (token == aiToken) onAi(token, system, messages, r, step); }
                });
            }
        }).start();
    }

    private void onAi(final int token, final String system, final JSONArray messages, AiClient.Reply r, final int step) {
        if (r.error != null) {
            aiBusy = false;
            say(r.error, FaceView.Mood.SAD);
            return;
        }
        for (String f : r.remember) brain.addFact(f);
        if (r.say != null && r.say.length() > 0) say(r.say, AiClient.toMood(r.mood));
        else face.flash(AiClient.toMood(r.mood), 1.2f);

        String result = "nenhuma ação";
        if (r.action != null && !"none".equals(r.action)) {
            result = router.runAiAction(r.action, r.target, pranks);
            if (result.startsWith("prank:")) {
                final String kind = result.substring(6);
                main.postDelayed(new Runnable() { @Override public void run() { doPrank(kind); } }, 1500);
                result = "pegadinha feita";
            }
        }
        if (r.cont && step < 8 && token == aiToken) {
            final String res = result;
            try {
                messages.put(new JSONObject().put("role", "assistant").put("content", r.rawJson));
            } catch (Exception ignored) {}
            main.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (token != aiToken) return;
                    String screen = screenContext();
                    try {
                        messages.put(new JSONObject().put("role", "user").put("content",
                                "Resultado da ação: " + res + ".\nTela agora:\n" + screen + "\nContinue a tarefa (ou termine com continue=false)."));
                    } catch (Exception ignored) {}
                    callAi(token, system, messages, step + 1);
                }
            }, 1800);
        } else {
            aiBusy = false;
        }
    }

    // ---------------- pegadinhas e vida própria ----------------

    private void doPrank(String kind) {
        lastPrank = System.currentTimeMillis();
        router.lastKind = "pegadinhas";
        brain.incStat("pranks");
        pranks.run(kind, router.persona());
    }

    @Override
    public FaceView face() { return face; }

    @Override
    public void moveRobot(int x, int y) {
        lp.x = x;
        lp.y = y;
        try { wm.updateViewLayout(face, lp); } catch (Exception ignored) {}
    }

    @Override
    public int[] robotPos() { return new int[]{lp.x, lp.y}; }

    @Override
    public String lastHeard() { return lastHeard; }

    @Override
    public void onAppChanged(String pkg, final String label) {
        if (!store.watchScreen() || !screenOn || voice.isSpeaking() || aiBusy || face.isAsleep()) return;
        long now = System.currentTimeMillis();
        if (Hands.isBlocked(store, pkg, label)) return;
        if (now - lastComment < 5 * 60000L) return;
        float p = store.chatty() / 100f * 0.25f * brain.factor("conversa");
        if (!Text.chance(p)) return;
        final String c = router.persona().appComment(label, 0);
        if (c == null) return;
        lastComment = now;
        main.postDelayed(new Runnable() {
            @Override public void run() { say(c, FaceView.Mood.SMUG); }
        }, 1500);
    }

    private void onTick() {
        mood.tick();
        if (!voice.isSpeaking() && !voice.isListening() && !aiBusy && !face.isAsleep()) {
            FaceView.Mood rest = mood.restingMood();
            if (face.getMood() != rest) face.setMood(rest);
        }
        long now = System.currentTimeMillis();
        if (!screenOn || voice.isSpeaking() || aiBusy || face.isAsleep()) return;
        if (Hands.isBlocked(store, Hands.currentPkg, Hands.currentLabel)) return;

        // muito tempo no mesmo app
        if (store.watchScreen() && Hands.instance != null && now - lastComment > 20 * 60000L) {
            long mins = Hands.minutesInCurrentApp();
            if (mins >= 45 && mins % 15 == 0) {
                String c = router.persona().appComment(Hands.currentLabel, mins);
                if (c != null) { lastComment = now; say(c, FaceView.Mood.BORED); return; }
            }
        }
        // pegadinha espontânea
        if (store.pranksOn() && now - lastPrank > 25 * 60000L) {
            float p = store.prankRate() / 100f * 0.08f * brain.factor("pegadinhas");
            if (Text.chance(p)) {
                doPrank(Pranks.randomKind());
                return;
            }
        }
        // falar sozinho
        float chatty = store.chatty() / 100f;
        long interval = (long) ((40 - 34 * chatty) * 60000L / Math.max(0.3f, brain.factor("conversa")));
        if (now - lastChat > interval && Text.chance(0.35f)) {
            lastChat = now;
            if (Text.chance(store.humor() / 100f * 0.5f * brain.factor("piadas"))) {
                router.lastKind = "piadas";
                say(router.persona().joke(), FaceView.Mood.SMUG);
            } else {
                router.lastKind = "conversa";
                say(router.persona().idle(), mood.restingMood());
            }
        }
    }

    // ---------------- notificação fixa ----------------

    private void startAsForeground() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Robô ativo",
                store.notifRobot() ? NotificationManager.IMPORTANCE_LOW : NotificationManager.IMPORTANCE_MIN);
        ch.setShowBadge(false);
        nm.createNotificationChannel(ch);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, SplashActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop = PendingIntent.getService(this, 1,
                new Intent(this, RobotService.class).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(store.robotName() + " está acordado")
                .setContentText("Toque no robô para falar com ele.")
                .setContentIntent(open)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Desligar", stop).build())
                .build();
        startForeground(NOTIF_ID, n);
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }
}
