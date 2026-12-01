package com.example.tragaperras.domain;

import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;

/** Contrato de los datos del producto 2, separado de las reglas y de la interfaz. */
public interface GameExtrasRepository {
    /** Recupera una jugada concreta para el histórico y las notificaciones. */
    Single<SpinDetails> loadDetails(long spinId);
    /** Guarda la duración real de la animación una sola vez. */
    Single<SpinDetails> completeSpin(long spinId, long durationMs);
    /** Guarda una posición obtenida con permiso, sin modificar el premio. */
    Completable saveLocation(long spinId, GeoPoint location);
    /** Relaciona la jugada con el evento creado en el calendario. */
    Completable saveCalendarEvent(long spinId, long eventId);
    /** Evita volver a anunciar una victoria ya notificada. */
    Completable markNotificationSent(long spinId);
}
