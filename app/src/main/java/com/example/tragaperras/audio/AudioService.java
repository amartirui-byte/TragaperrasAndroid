package com.example.tragaperras.audio;

import android.app.Service;
import android.content.Intent;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.net.Uri;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;
import com.example.tragaperras.R;
import com.example.tragaperras.settings.AppLanguages;
import com.example.tragaperras.settings.AppSettings;
import java.util.HashSet;
import java.util.Set;

/** Servicio enlazado: prepara y controla el audio en un único hilo, separado de las pantallas. */
public final class AudioService extends Service {
    private final LocalBinder binder = new LocalBinder();
    private final Handler main = new Handler(Looper.getMainLooper());
    private HandlerThread thread;
    private Handler worker;
    private AppSettings settings;
    private AudioManager manager;
    private AudioAttributes attributes;
    private AudioFocusRequest focusRequest;
    private MediaPlayer player;
    private SoundPool sounds;
    private final Set<Integer> loadedSounds = new HashSet<>();
    private int rollSound, stopSound, winSound, rollingStream;
    private final int[] effectStreams = new int[4];
    private int nextEffect;
    private boolean active, focused, focusRequested, prepared, rolling, music, effects;
    private String loadedUri;
    // Todas estas variables se leen y escriben solamente desde el hilo de audio.
    private final AudioManager.OnAudioFocusChangeListener focusListener = change -> {
        if (worker != null) worker.post(() -> focusChanged(change));
    };

    /** Entrega el servicio únicamente a componentes de esta misma aplicación. */
    public final class LocalBinder extends Binder {
        /** Acceso local, sin comunicación entre procesos ni datos de la Activity. */
        public AudioService service() { return AudioService.this; }
    }

    /** Abre un hilo con Looper para MediaPlayer y carga los efectos una sola vez. */
    @Override public void onCreate() {
        super.onCreate(); settings = new AppSettings(this); manager = getSystemService(AudioManager.class);
        thread = new HandlerThread("game-audio", android.os.Process.THREAD_PRIORITY_AUDIO);
        thread.start(); worker = new Handler(thread.getLooper()); worker.post(this::initialise);
    }

    /** Crea las herramientas multimedia fuera del hilo principal. */
    private void initialise() {
        attributes = new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        sounds = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(attributes).build();
        sounds.setOnLoadCompleteListener((pool, id, status) -> worker.post(() -> {
            if (status == 0) loadedSounds.add(id); updatePlayback();
        }));
        rollSound = sounds.load(this, R.raw.reels_loop, 1);
        stopSound = sounds.load(this, R.raw.reel_stop, 1);
        winSound = sounds.load(this, R.raw.victory, 1);
        if (Build.VERSION.SDK_INT >= 26) {
            focusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attributes).setWillPauseWhenDucked(true)
                    .setOnAudioFocusChangeListener(focusListener, worker).build();
        }
        readPreferences();
    }

    /** Mantiene el servicio vivo mientras la aplicación tenga una pantalla abierta. */
    @Override public IBinder onBind(Intent intent) { return binder; }

    /** La música se detiene al ir a otra app; no necesita un servicio permanente en segundo plano. */
    public void setActive(boolean visible) {
        worker.post(() -> {
            active = visible;
            if (visible) requestFocus();
            else { rolling = false; abandonFocus(); }
            updatePlayback();
        });
    }

    /** Recarga los interruptores y la canción después de cambiarlos en Ajustes. */
    public void refresh() { worker.post(() -> { readPreferences(); if (active) requestFocus(); updatePlayback(); }); }

    /** Reproduce un bucle corto durante el movimiento del Canvas. */
    public void startReels() { worker.post(() -> { rolling = true; if (active) requestFocus(); updatePlayback(); }); }

    /** Cada rodillo emite un sonido breve al detenerse. */
    public void stopOneReel() { worker.post(() -> playEffect(stopSound)); }

    /** Detiene el bucle y celebra solamente una ganancia neta positiva. */
    public void finishReels(boolean victory) {
        worker.post(() -> { rolling = false; updatePlayback(); if (victory) playEffect(winSound); });
    }

    /** Lee preferencias y prepara otra melodía si cambió su URI. */
    private void readPreferences() {
        music = settings.musicEnabled(); effects = settings.effectsEnabled();
        String uri = settings.musicUri();
        if (loadedUri == null || !loadedUri.equals(uri)) prepareMusic(uri);
        if (!music && !effects) abandonFocus();
    }

    /** Usa prepareAsync para cargar audio del dispositivo sin bloquear ni el servicio ni la interfaz. */
    private void prepareMusic(String uri) {
        releasePlayer(); loadedUri = uri;
        MediaPlayer candidate = new MediaPlayer(); player = candidate;
        candidate.setAudioAttributes(attributes); candidate.setLooping(true); candidate.setVolume(0.28f, 0.28f);
        candidate.setOnPreparedListener(media -> {
            if (player == media) { prepared = true; updatePlayback(); }
        });
        candidate.setOnErrorListener((media, what, extra) -> {
            if (player == media) musicFailed(uri, new IllegalStateException("Audio " + what + "/" + extra));
            return true;
        });
        try {
            if (uri.isEmpty()) {
                try (AssetFileDescriptor file = getResources().openRawResourceFd(R.raw.official_theme)) {
                    candidate.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
                }
            } else candidate.setDataSource(this, Uri.parse(uri));
            candidate.prepareAsync();
        } catch (Exception error) { musicFailed(uri, error); }
    }

    /** Si el documento ya no existe, vuelve a la melodía incluida y avisa de forma comprensible. */
    private void musicFailed(String uri, Exception error) {
        Log.w("TragaperrasAudio", "No se pudo cargar la melodía", error); releasePlayer();
        if (!uri.isEmpty()) {
            settings.setMusic("", ""); prepareMusic("");
            main.post(() -> Toast.makeText(AppLanguages.wrap(this), R.string.music_fallback, Toast.LENGTH_LONG).show());
        }
    }

    /** Solicita audio solamente con la aplicación en primer plano, también en Android 15. */
    @SuppressWarnings("deprecation")
    private void requestFocus() {
        if (!active || (!music && !effects) || focusRequested) return;
        int result = Build.VERSION.SDK_INT >= 26 ? manager.requestAudioFocus(focusRequest)
                : manager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN);
        focused = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        focusRequested = focused;
    }

    /** Una llamada o alarma pausa; una pérdida definitiva espera a una nueva interacción o regreso. */
    private void focusChanged(int change) {
        focused = change == AudioManager.AUDIOFOCUS_GAIN;
        if (change == AudioManager.AUDIOFOCUS_LOSS) abandonFocus();
        updatePlayback();
    }

    /** Devuelve el foco para que otra aplicación pueda continuar con su audio. */
    @SuppressWarnings("deprecation")
    private void abandonFocus() {
        if (focusRequested) {
            if (Build.VERSION.SDK_INT >= 26) manager.abandonAudioFocusRequest(focusRequest);
            else manager.abandonAudioFocus(focusListener);
        }
        focusRequested = false; focused = false;
    }

    /** Centraliza la condición que permite sonar, evitando reproducir durante una interrupción. */
    private void updatePlayback() {
        boolean allowed = active && focused;
        if (player != null && prepared) {
            if (allowed && music && !player.isPlaying()) player.start();
            else if ((!allowed || !music) && player.isPlaying()) player.pause();
        }
        if (sounds == null) return;
        // Los efectos breves se cancelan, para no reanudar un premio antiguo tras una llamada.
        if (!allowed || !effects) {
            for (int i = 0; i < effectStreams.length; i++) {
                if (effectStreams[i] != 0) sounds.stop(effectStreams[i]);
                effectStreams[i] = 0;
            }
        }
        if ((!allowed || !effects || !rolling) && rollingStream != 0) {
            sounds.stop(rollingStream); rollingStream = 0;
        }
        if (allowed && effects && rolling && rollingStream == 0 && loadedSounds.contains(rollSound)) {
            rollingStream = sounds.play(rollSound, 0.32f, 0.32f, 1, -1, 1f);
        }
    }

    /** SoundPool reutiliza muestras cargadas para que los sonidos breves tengan poca latencia. */
    private void playEffect(int id) {
        if (active && focused && effects && loadedSounds.contains(id)) {
            effectStreams[nextEffect] = sounds.play(id, 0.6f, 0.6f, 2, 0, 1f);
            nextEffect = (nextEffect + 1) % effectStreams.length;
        }
    }

    /** Libera el reproductor antes de abrir otro documento o cerrar el servicio. */
    private void releasePlayer() {
        prepared = false;
        if (player != null) { player.release(); player = null; }
    }

    /** Cierra recursos en su propio hilo y deja terminar los mensajes ya encolados. */
    @Override public void onDestroy() {
        worker.post(() -> {
            active = false; rolling = false; abandonFocus(); releasePlayer();
            if (sounds != null) { sounds.release(); sounds = null; }
            thread.quitSafely();
        });
        super.onDestroy();
    }
}
