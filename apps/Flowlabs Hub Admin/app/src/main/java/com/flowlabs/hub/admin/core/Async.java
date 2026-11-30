package com.flowlabs.hub.admin.core;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Executa chamadas do backend fora da thread principal e devolve o resultado na UI. */
public final class Async {
    private Async() {}

    public interface Task<T> { T run() throws Exception; }
    public interface Ok<T> { void ok(T value); }
    public interface Err { void err(Exception e); }

    private static final ExecutorService POOL = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static Err defaultErr;

    public static void setDefaultError(Err e) { defaultErr = e; }

    public static <T> void call(Task<T> task, Ok<T> ok) { call(task, ok, null); }

    public static <T> void call(final Task<T> task, final Ok<T> ok, final Err err) {
        POOL.execute(() -> {
            try {
                final T v = task.run();
                MAIN.post(() -> { if (ok != null) ok.ok(v); });
            } catch (final Exception e) {
                MAIN.post(() -> {
                    if (err != null) err.err(e);
                    else if (defaultErr != null) defaultErr.err(e);
                });
            }
        });
    }

    public static void main(Runnable r) { MAIN.post(r); }
    public static void later(Runnable r, long ms) { MAIN.postDelayed(r, ms); }
    public static void cancel(Runnable r) { MAIN.removeCallbacks(r); }
}
