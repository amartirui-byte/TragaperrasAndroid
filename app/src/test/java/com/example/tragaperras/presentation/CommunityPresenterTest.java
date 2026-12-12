package com.example.tragaperras.presentation;

import com.example.tragaperras.domain.*;
import io.reactivex.rxjava3.core.*;
import io.reactivex.rxjava3.subjects.*;
import io.reactivex.rxjava3.schedulers.TestScheduler;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

/** Verifica cambios de cuenta, cancelación de observadores y recuperación tras errores. */
public final class CommunityPresenterTest {
    private final FakeRepository repository = new FakeRepository();
    private final TestScheduler scheduler = new TestScheduler();
    private final Screen screen = new Screen();
    private final CommunityPresenter presenter = new CommunityPresenter(repository, scheduler);
    /** Inicia una cuenta y ejecuta las tareas pendientes del hilo visual. */
    private void enter() { repository.account.onNext("alice"); presenter.attach(screen); scheduler.triggerActions(); }
    /** Una respuesta de la cuenta anterior no vuelve a aparecer después del cierre. */
    @Test public void logoutCancelsOldRequestsAndClearsSession() {
        enter(); repository.account.onNext(""); scheduler.triggerActions();
        repository.profile.onSuccess(new CommunityPlayer("alice", "Alicia", 100, 100, 1, 0, ""));
        repository.rows.onSuccess(Collections.singletonList(new RankingEntry("alice", "Alicia", 100))); scheduler.triggerActions();
        assertEquals("", screen.uid); assertNull(screen.player); assertEquals(0, screen.rows.size()); assertFalse(screen.busy);
    }
    /** El top vacío se presenta sin filas inventadas y sin exigir un perfil previo. */
    @Test public void emptyProfileAndRankingAllowRegistration() {
        enter(); repository.profile.onComplete(); repository.rows.onSuccess(Collections.emptyList()); scheduler.triggerActions();
        assertNull(screen.player); assertTrue(screen.rows.isEmpty()); assertFalse(screen.busy);
    }
    /** Un fallo de red libera los controles y permite otra consulta. */
    @Test public void failedRequestCanBeRetried() {
        enter(); repository.rows.onError(new CommunityException(CommunityException.Reason.NETWORK)); scheduler.triggerActions();
        assertNotNull(screen.error); assertFalse(screen.busy);
        repository.profile = MaybeSubject.create(); repository.rows = SingleSubject.create(); presenter.refresh();
        assertTrue(screen.busy); repository.profile.onComplete(); repository.rows.onSuccess(Collections.emptyList()); scheduler.triggerActions();
        assertFalse(screen.busy);
    }
    /** Al cerrar la pantalla se retiran tanto el listener del bote como el de la cuenta. */
    @Test public void detachReleasesObservers() {
        enter(); assertTrue(repository.pot.hasObservers()); presenter.detach();
        assertFalse(repository.pot.hasObservers()); assertFalse(repository.account.hasObservers()); assertFalse(repository.rows.hasObservers());
    }
    /** Evita peticiones duplicadas mientras sigue pendiente la anterior. */
    @Test public void repeatedRefreshDoesNotLaunchDuplicateRequests() { enter(); presenter.refresh(); presenter.refresh(); assertEquals(1, repository.rankingCalls); }

    /** Una respuesta inmediata al guardar no cancela la recarga que ella misma inicia. */
    @Test public void immediateAliasSaveKeepsFollowupRequest() {
        repository.account.onNext("alice");
        CommunityPresenter immediate = new CommunityPresenter(repository, io.reactivex.rxjava3.schedulers.Schedulers.trampoline());
        immediate.attach(screen); repository.profile.onComplete(); repository.rows.onSuccess(Collections.emptyList());
        repository.profile = MaybeSubject.create(); repository.rows = SingleSubject.create();
        repository.saved = Single.just(new CommunityPlayer("alice", "Alicia", 100, 100, 1, 0, ""));
        immediate.saveAlias("Alicia"); assertTrue(repository.rows.hasObservers()); assertTrue(screen.busy);
        immediate.detach();
    }

    /** Sustituye la red por respuestas controlables para probar carreras entre eventos. */
    private static final class FakeRepository implements CommunityRepository {
        final BehaviorSubject<String> account = BehaviorSubject.createDefault("");
        final PublishSubject<SharedPot> pot = PublishSubject.create();
        MaybeSubject<CommunityPlayer> profile = MaybeSubject.create();
        SingleSubject<List<RankingEntry>> rows = SingleSubject.create();
        Single<CommunityPlayer> saved = Single.error(new UnsupportedOperationException());
        int rankingCalls;
        /** Simula una instalación configurada para entrar en Comunidad. */
        public boolean configured() { return true; }
        /** Identifica al jugador seleccionado en la última emisión. */
        public String uid() { return account.getValue(); }
        /** Permite cambiar de cuenta mientras llega la clasificación. */
        public io.reactivex.rxjava3.core.Observable<String> accounts() { return account; }
        /** Cada caso decide si el perfil existe y cuándo termina la lectura. */
        public Maybe<CommunityPlayer> player() { return profile; }
        /** Simula el guardado del alias con una respuesta inmediata o aplazada. */
        public Single<CommunityPlayer> saveAlias(String alias) { return saved; }
        /** Cuenta peticiones para detectar recargas duplicadas. */
        public Single<List<RankingEntry>> ranking() { rankingCalls++; return rows; }
        /** Emite cambios del bote sin conectarse a Firestore. */
        public io.reactivex.rxjava3.core.Observable<SharedPot> pot() { return pot; }
    }
    /** Guarda el estado que recibiría la Activity para poder comprobarlo. */
    private static final class Screen implements CommunityPresenter.View {
        String uid; CommunityPlayer player; List<RankingEntry> rows = Collections.emptyList(); boolean busy; Throwable error;
        /** Descarta el perfil y las filas de la sesión anterior. */
        public void session(String uid, boolean configured) { this.uid = uid; player = null; rows = Collections.emptyList(); }
        /** Conserva el último perfil que habría recibido la pantalla. */
        public void player(CommunityPlayer value) { player = value; }
        /** Guarda las posiciones mostradas tras la recarga. */
        public void ranking(List<RankingEntry> rows) { this.rows = rows; }
        /** Aquí se comprueba la suscripción al bote, no el formato de su importe. */
        public void pot(SharedPot value) { }
        /** Permite verificar que los controles vuelven a estar disponibles. */
        public void busy(boolean value) { busy = value; }
        /** Recoge el último error sin abrir un diálogo de Android. */
        public void showError(Throwable error) { this.error = error; }
    }
}
