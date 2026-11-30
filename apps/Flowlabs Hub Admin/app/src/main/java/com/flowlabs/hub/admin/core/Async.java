package com.flowlabs.hub.admin.core;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Executa chamadas do backend fora da thread principal e devolve o resultado na UI.
 * Compatível com Java 7 (AIDE): use classes anônimas de {@link Job}.
 *
 * Exemplo:
 *   Async.run(new Async.Job<User>() {
 *       public User run() throws Exception { return Hub.api().getUser(id); }
 *       public void ok(User u) { ... }
 *   });
 */
public final class Async {
    private Async() {}

    public interface Err { void err(Exception e); }

    public static abstract class Job<T> {
        /** Roda em segundo plano. */
        public abstract T run() throws Exception;
        /** Roda na thread principal com o resultado. */
        public void ok(T value) {}
        /** Roda na thread principal se der erro. Padrão: mostra a mensagem. */
        public void err(Exception e) { if (defaultErr != null) defaultErr.err(e); }
    }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Err defaultErr;

    public static void setDefaultError(Err e) { defaultErr = e; }

    public static <T> void run(final Job<T> job) {
        POOL.execute(new Runnable() {
            @Override public void run() {
                try {
                    final T v = job.run();
                    MAIN.post(new Runnable() { @Override public void run() { job.ok(v); } });
                } catch (final Exception e) {
                    MAIN.post(new Runnable() { @Override public void run() { job.err(e); } });
                }
            }
        });
    }

    public static void main(Runnable r) { MAIN.post(r); }
    public static void later(Runnable r, long ms) { MAIN.postDelayed(r, ms); }
    public static void cancel(Runnable r) { MAIN.removeCallbacks(r); }

    public static String msg(Exception e) {
        return e.getMessage() == null || e.getMessage().isEmpty() ? "Erro inesperado" : e.getMessage();
    }
}
