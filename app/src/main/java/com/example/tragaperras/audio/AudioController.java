package com.example.tragaperras.audio;

import android.app.Activity;
import android.app.Application;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/** Comparte un único servicio entre pantallas y lo libera cuando se deja la aplicación. */
public final class AudioController implements Application.ActivityLifecycleCallbacks, ServiceConnection {
    private final Application application;
    private final Handler main = new Handler(Looper.getMainLooper());
    private AudioService service;
    private int started, resumed;
    private boolean bound, rolling;
    private final Runnable pause = () -> { if (resumed == 0 && service != null) service.setActive(false); };
    private final Runnable disconnect = this::disconnectIfUnused;

    /** Desenlaza el servicio cuando ya no quedan pantallas, después del margen de navegación. */
    private void disconnectIfUnused() {
        if (started == 0 && bound) {
            if (service != null) service.setActive(false);
            application.unbindService(this); bound = false; service = null; rolling = false;
        }
    }

    /** Escucha el ciclo de vida sin guardar referencias a Activities concretas. */
    public AudioController(Application application) {
        this.application = application; application.registerActivityLifecycleCallbacks(this);
    }
    /** Notifica cambios de música y efectos al servicio actual. */
    public void refresh() { if (service != null) service.refresh(); }
    /** Conserva la petición si el enlace al servicio todavía está terminando. */
    public void startReels() { rolling = true; if (service != null) service.startReels(); }
    /** Comunica que una de las tres animaciones ha terminado. */
    public void stopOneReel() { if (service != null) service.stopOneReel(); }
    /** Cancela el sonido de movimiento y, si corresponde, reproduce el de victoria. */
    public void finishReels(boolean victory) { rolling = false; if (service != null) service.finishReels(victory); }
    /** Completa el enlace y sincroniza el estado visible de la app. */
    @Override public void onServiceConnected(ComponentName name, IBinder binder) {
        service = ((AudioService.LocalBinder) binder).service(); service.setActive(resumed > 0);
        if (rolling && resumed > 0) service.startReels();
    }
    /** Un cierre inesperado del servicio no impide seguir jugando. */
    @Override public void onServiceDisconnected(ComponentName name) { service = null; }
    /** Enlaza al abrir la primera pantalla y cancela una desconexión pendiente. */
    @Override public void onActivityStarted(Activity activity) {
        started++; main.removeCallbacks(disconnect);
        if (!bound) bound = application.bindService(new Intent(application, AudioService.class), this, Context.BIND_AUTO_CREATE);
    }
    /** Recupera el audio cuando una pantalla vuelve a primer plano. */
    @Override public void onActivityResumed(Activity activity) {
        resumed++; main.removeCallbacks(pause); if (service != null) service.setActive(true);
    }
    /** Un breve margen evita cortes al navegar entre pantallas de la propia app. */
    @Override public void onActivityPaused(Activity activity) {
        resumed = Math.max(0, resumed - 1); if (resumed == 0) main.postDelayed(pause, 100);
    }
    /** Libera el servicio al salir; no mantiene música ni hilos permanentes en segundo plano. */
    @Override public void onActivityStopped(Activity activity) {
        started = Math.max(0, started - 1); if (started == 0) main.postDelayed(disconnect, 250);
    }
    /** No se necesita trabajo adicional al crear una Activity. */
    @Override public void onActivityCreated(Activity activity, Bundle state) { }
    /** Las preferencias y los datos se guardan en sus componentes correspondientes. */
    @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { }
    /** El conteo de pantallas ya se actualizó en onActivityStopped. */
    @Override public void onActivityDestroyed(Activity activity) { }
}
