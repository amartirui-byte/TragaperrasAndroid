package com.example.tragaperras.presentation;

import com.example.tragaperras.domain.*;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import io.reactivex.rxjava3.subjects.SingleSubject;
import org.junit.Test;
import static org.junit.Assert.*;

/** Comprueba avisos antiguos y lecturas pendientes sin abrir una pantalla Android. */
public final class VictoryPresenterTest {
    /** Una notificación debe abrir su jugada concreta, aunque existan otras más recientes. */
    @Test public void notificationLoadsItsOwnSpinId() {
        FakeRepository repository = new FakeRepository(); RecordingView view = new RecordingView();
        new VictoryPresenter(repository, Schedulers.trampoline()).load(42, view);
        assertEquals(42, repository.requestedId);
        repository.pending.onSuccess(details(42, 100));
        assertEquals(42, view.details.spin.id); assertEquals(1750, view.details.durationMs);
    }
    /** Cerrar el detalle antes de terminar SQLite evita actualizar una pantalla destruida. */
    @Test public void detachedViewReceivesNoLateResult() {
        FakeRepository repository = new FakeRepository(); RecordingView view = new RecordingView();
        VictoryPresenter presenter = new VictoryPresenter(repository, Schedulers.trampoline());
        presenter.load(1, view); presenter.detach(); repository.pending.onSuccess(details(1, 100));
        assertNull(view.details);
    }
    /** Un identificador inexistente comunica el fallo sin mostrar una victoria inventada. */
    @Test public void missingSpinReportsFailure() {
        FakeRepository repository = new FakeRepository(); RecordingView view = new RecordingView();
        new VictoryPresenter(repository, Schedulers.trampoline()).load(99, view);
        repository.pending.onError(new IllegalArgumentException("Jugada inexistente"));
        assertEquals(1, view.errors); assertNull(view.details);
    }
    /** Recuperar la apuesta no debe activar notificaciones ni guardado de victorias. */
    @Test public void aPairIsNotAVictoryButATripleIs() {
        assertFalse(details(1, 0).isVictory()); assertFalse(details(2, 10).isVictory());
        assertTrue(details(3, 100).isVictory());
    }
    /** Crea resultados controlados con el coste real del juego. */
    private static SpinDetails details(long id, int prize) {
        return new SpinDetails(new SpinResult(id, 1, 1000, new int[]{2, 2, 2}, 10, prize, 100, 90 + prize),
                null, 1750, 0, false);
    }
    /** Repositorio de prueba que deja decidir cuándo termina una lectura. */
    private static final class FakeRepository implements GameExtrasRepository {
        long requestedId;
        final SingleSubject<SpinDetails> pending = SingleSubject.create();
        /** Registra el identificador pedido por el aviso. */
        @Override public Single<SpinDetails> loadDetails(long id) { requestedId = id; return pending; }
        /** Las escrituras no se utilizan en estas pruebas del presentador. */
        @Override public Single<SpinDetails> completeSpin(long id, long duration) { return Single.just(details(id, 100)); }
        /** Satisface el contrato sin utilizar GPS. */
        @Override public Completable saveLocation(long id, GeoPoint point) { return Completable.complete(); }
        /** Satisface el contrato sin utilizar el calendario. */
        @Override public Completable saveCalendarEvent(long id, long event) { return Completable.complete(); }
        /** Satisface el contrato sin publicar avisos del sistema. */
        @Override public Completable markNotificationSent(long id) { return Completable.complete(); }
    }
    /** Recoge únicamente los efectos visibles que interesa verificar. */
    private static final class RecordingView implements VictoryPresenter.View {
        SpinDetails details; int errors;
        /** Conserva el resultado entregado por el presentador. */
        @Override public void showDetails(SpinDetails value) { details = value; }
        /** Cuenta fallos comunicados a la vista. */
        @Override public void showError(Throwable error) { errors++; }
    }
}
