package com.example.tragaperras.device;

import android.util.Log;
import com.example.tragaperras.domain.GameExtrasRepository;
import com.example.tragaperras.settings.AppSettings;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.CompletableObserver;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;

/** Coordina tareas breves que deben terminar aunque la pantalla rote o deje de estar visible. */
public final class GameExtrasCoordinator {
    private final GameExtrasRepository repository;
    private final LocationGateway location;
    private final VictoryNotifications notifications;
    private final AppSettings settings;
    private final CompositeDisposable pending = new CompositeDisposable();
    /** Recibe las dependencias, sin conocer botones, vistas ni Activities. */
    public GameExtrasCoordinator(GameExtrasRepository repository, LocationGateway location,
                                 VictoryNotifications notifications, AppSettings settings) {
        this.repository = repository; this.location = location; this.notifications = notifications; this.settings = settings;
    }
    /** Captura la ubicación al comenzar el giro; una denegación no interrumpe la partida. */
    public void captureLocation(long id) {
        if (settings.locationEnabled()) execute(location.current().flatMapCompletable(point -> repository.saveLocation(id, point)));
    }
    /** Guarda el tiempo observado y publica el aviso después de conocer el resultado. */
    public void complete(long id, long duration) {
        execute(repository.completeSpin(id, duration).flatMapCompletable(details ->
                settings.notificationsEnabled() && notifications.show(details)
                        ? repository.markNotificationSent(id) : Completable.complete()));
    }
    /** Permite avisar de la primera victoria después de conceder el permiso. */
    public void notifyVictory(long id) {
        execute(repository.loadDetails(id).flatMapCompletable(details ->
                settings.notificationsEnabled() && notifications.show(details)
                        ? repository.markNotificationSent(id) : Completable.complete()));
    }
    /** Conserva cada tarea mientras trabaja y retira su observador cuando termina. */
    private void execute(Completable task) {
        task.subscribe(new CompletableObserver() {
            private Disposable subscription;
            /** Registra una tarea breve con alcance de aplicación, independiente de la pantalla. */
            @Override public void onSubscribe(Disposable value) { subscription = value; pending.add(value); }
            /** Elimina la referencia a una tarea completada para no acumular observadores. */
            @Override public void onComplete() { pending.delete(subscription); }
            /** Libera la referencia y registra el fallo de la operación adicional. */
            @Override public void onError(Throwable error) { pending.delete(subscription); logError(error); }
        });
    }
    /** Una tarea accesoria fallida queda registrada sin alterar monedas ni premios. */
    private void logError(Throwable error) { Log.w("TragaperrasExtras", "No se pudo completar un dato adicional", error); }
}
