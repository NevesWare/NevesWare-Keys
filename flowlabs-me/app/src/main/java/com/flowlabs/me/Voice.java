package com.flowlabs.me;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.ArrayList;
import java.util.Locale;

/** Ouvido (reconhecimento de fala) e voz (TTS) do robô, em português. */
public class Voice implements RecognitionListener, TextToSpeech.OnInitListener {

    public static final int ERROR_UNAVAILABLE = -1;

    public interface Listener {
        void onListeningStart();
        void onAudioLevel(float level);
        void onHeard(String text);
        void onHearError(int code);
        void onSpeakStart();
        void onSpeakDone();
    }

    private final Context ctx;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    private SpeechRecognizer recognizer;
    private final TextToSpeech tts;
    private boolean ttsReady = false;
    private String pending;
    private int uid = 0;
    private boolean listening = false;
    private boolean speaking = false;

    public Voice(Context c, Listener l) {
        ctx = c;
        listener = l;
        tts = new TextToSpeech(c, this);
    }

    public boolean isListening() { return listening; }
    public boolean isSpeaking() { return speaking; }

    @Override
    public void onInit(int status) {
        if (status != TextToSpeech.SUCCESS) return;
        tts.setLanguage(new Locale("pt", "BR"));
        applyVoice();
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override
            public void onStart(String id) {
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        speaking = true;
                        listener.onSpeakStart();
                    }
                });
            }

            @Override
            public void onDone(String id) {
                finished();
            }

            @Override
            public void onError(String id) {
                finished();
            }
        });
        ttsReady = true;
        if (pending != null) {
            String p = pending;
            pending = null;
            speak(p);
        }
    }

    private void finished() {
        main.post(new Runnable() {
            @Override
            public void run() {
                speaking = false;
                listener.onSpeakDone();
            }
        });
    }

    public void applyVoice() {
        Store s = Store.get(ctx);
        tts.setPitch(s.voicePitch() / 100f);
        tts.setSpeechRate(s.voiceRate() / 100f);
    }

    public void speak(String text) {
        speak(text, 0f);
    }

    /** @param pitchOverride 0 = voz normal; outro valor = voz especial (ex.: imitação). */
    public void speak(String text, float pitchOverride) {
        if (text == null || text.trim().length() == 0) return;
        if (!ttsReady) {
            pending = text;
            return;
        }
        if (pitchOverride > 0) tts.setPitch(pitchOverride); else applyVoice();
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "flow-" + (uid++));
    }

    public void stopSpeaking() {
        if (ttsReady) tts.stop();
        if (speaking) {
            speaking = false;
            listener.onSpeakDone();
        }
    }

    public void listen() {
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            listener.onHearError(ERROR_UNAVAILABLE);
            return;
        }
        if (speaking) stopSpeaking();
        if (recognizer == null) {
            recognizer = SpeechRecognizer.createSpeechRecognizer(ctx);
            recognizer.setRecognitionListener(this);
        }
        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
        i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true);
        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3);
        i.putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.getPackageName());
        listening = true;
        try {
            recognizer.startListening(i);
            listener.onListeningStart();
        } catch (Exception e) {
            listening = false;
            listener.onHearError(SpeechRecognizer.ERROR_CLIENT);
        }
    }

    public void stopListening() {
        if (recognizer != null) recognizer.stopListening();
    }

    public void cancelListening() {
        if (recognizer != null) recognizer.cancel();
        listening = false;
    }

    public void release() {
        if (recognizer != null) {
            recognizer.destroy();
            recognizer = null;
        }
        tts.stop();
        tts.shutdown();
    }

    // ---- RecognitionListener ----
    @Override public void onReadyForSpeech(Bundle params) {}
    @Override public void onBeginningOfSpeech() {}

    @Override
    public void onRmsChanged(float rmsdB) {
        listener.onAudioLevel(Math.max(0f, Math.min(1f, (rmsdB + 2f) / 12f)));
    }

    @Override public void onBufferReceived(byte[] buffer) {}
    @Override public void onEndOfSpeech() {}

    @Override
    public void onError(int error) {
        listening = false;
        listener.onHearError(error);
    }

    @Override
    public void onResults(Bundle results) {
        listening = false;
        ArrayList<String> list = results == null ? null : results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        String text = list == null || list.isEmpty() ? null : list.get(0);
        if (text == null || text.trim().length() == 0) listener.onHearError(SpeechRecognizer.ERROR_NO_MATCH);
        else listener.onHeard(text);
    }

    @Override public void onPartialResults(Bundle partialResults) {}
    @Override public void onEvent(int eventType, Bundle params) {}
}
