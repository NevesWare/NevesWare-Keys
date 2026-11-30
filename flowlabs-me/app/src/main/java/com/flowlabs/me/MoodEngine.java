package com.flowlabs.me;

import android.content.Context;

import java.util.Calendar;

/**
 * Emoções do robô. Quatro "medidores" de 0 a 1 que mudam com o que acontece
 * e voltam devagar para o normal da personalidade.
 */
public class MoodEngine {

    private static MoodEngine instance;
    private final Store store;

    public float joy = 0.6f;       // alegria
    public float anger = 0.1f;     // irritação
    public float energy = 0.8f;    // energia
    public float affection = 0.6f; // carinho por você
    public long lastInteraction = System.currentTimeMillis();
    private long[] pokes = new long[8];
    private int pokeIdx = 0;

    private MoodEngine(Context c) {
        store = Store.get(c);
        joy = store.num("m_joy", 60) / 100f;
        anger = store.num("m_anger", 10) / 100f;
        energy = store.num("m_energy", 80) / 100f;
        affection = store.num("m_aff", 60) / 100f;
    }

    public static synchronized MoodEngine get(Context c) {
        if (instance == null) instance = new MoodEngine(c);
        return instance;
    }

    private static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    private float temper() { return store.temper() / 100f; }

    public void interacted() {
        lastInteraction = System.currentTimeMillis();
        energy = clamp(energy + 0.05f);
    }

    public void praised() {
        interacted();
        joy = clamp(joy + 0.2f);
        affection = clamp(affection + 0.1f);
        anger = clamp(anger - 0.25f);
        persist();
    }

    public void scolded() {
        interacted();
        joy = clamp(joy - 0.2f);
        anger = clamp(anger + 0.1f + 0.25f * temper());
        persist();
    }

    public void insulted() {
        interacted();
        joy = clamp(joy - 0.25f);
        anger = clamp(anger + 0.3f + 0.4f * temper());
        persist();
    }

    public void loved() {
        interacted();
        affection = clamp(affection + 0.15f);
        joy = clamp(joy + 0.15f);
        anger = clamp(anger - 0.3f);
        persist();
    }

    /** Cutucada. Muitas seguidas irritam. @return true se ficou irritado com isso */
    public boolean poked() {
        interacted();
        long now = System.currentTimeMillis();
        pokes[pokeIdx++ % pokes.length] = now;
        int recent = 0;
        for (long p : pokes) if (now - p < 12000) recent++;
        if (recent >= 5) {
            anger = clamp(anger + 0.12f + 0.2f * temper());
            return anger > 0.45f;
        }
        joy = clamp(joy + 0.03f);
        return false;
    }

    public void amused() {
        joy = clamp(joy + 0.12f);
        anger = clamp(anger - 0.05f);
    }

    /** Chamado a cada ~30 s: volta aos poucos para o "normal". */
    public void tick() {
        float baseJoy = 0.45f + store.humor() / 250f;
        float baseAnger = 0.05f + temper() * 0.15f;
        joy += (baseJoy - joy) * 0.04f;
        anger += (baseAnger - anger) * 0.08f;
        affection += (0.6f - affection) * 0.01f;
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        float baseEnergy = (h >= 0 && h < 6) ? 0.2f : (h >= 22 ? 0.45f : 0.85f);
        energy += (baseEnergy - energy) * 0.05f;
        // muito tempo sem atenção: fica entediado e um pouco ranzinza
        long idleMin = (System.currentTimeMillis() - lastInteraction) / 60000;
        if (idleMin > 45) {
            joy = clamp(joy - 0.01f);
            anger = clamp(anger + 0.004f * (1 + temper()));
        }
        persist();
    }

    private void persist() {
        store.put("m_joy", (int) (joy * 100));
        store.put("m_anger", (int) (anger * 100));
        store.put("m_energy", (int) (energy * 100));
        store.put("m_aff", (int) (affection * 100));
    }

    public boolean isGrumpy() { return anger > 0.55f; }
    public boolean isBored() { return (System.currentTimeMillis() - lastInteraction) > 30 * 60000L && joy < 0.6f; }

    /** Expressão "de descanso" do rosto agora. */
    public FaceView.Mood restingMood() {
        if (anger > 0.65f) return FaceView.Mood.ANGRY;
        if (energy < 0.25f) return FaceView.Mood.BORED;
        if (isBored()) return FaceView.Mood.BORED;
        if (joy > 0.82f && affection > 0.8f) return FaceView.Mood.LOVE;
        if (joy > 0.8f) return FaceView.Mood.HAPPY;
        if (joy < 0.25f) return FaceView.Mood.SAD;
        return FaceView.Mood.NEUTRAL;
    }

    public String describe() {
        FaceView.Mood m = restingMood();
        switch (m) {
            case ANGRY: return "Irritado";
            case BORED: return energy < 0.25f ? "Com sono" : "Entediado";
            case LOVE: return "Apaixonado";
            case HAPPY: return "Feliz";
            case SAD: return "Tristinho";
            default: return "De boa";
        }
    }
}
