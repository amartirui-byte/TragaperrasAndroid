package com.example.tragaperras.presentation;

import com.example.tragaperras.domain.*;
import java.util.List;
import java.util.Optional;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.SerialDisposable;

/** Coordina perfil, ranking REST y bote sin depender de vistas Android. */
public final class CommunityPresenter {
    /** Operaciones visuales de la pantalla de comunidad. */
    public interface View {
        /** Limpia datos al cambiar de cuenta o cerrar sesión. */ void session(String uid, boolean configured);
        /** Muestra el perfil o el formulario de alta si aún no existe. */ void player(CommunityPlayer value);
        /** Sustituye el ranking por los datos recibidos. */ void ranking(List<RankingEntry> rows);
        /** Actualiza el bote y el estado de su caché. */ void pot(SharedPot value);
        /** Desactiva las acciones mientras se consulta o guarda. */ void busy(boolean value);
        /** Presenta el fallo sin inventar resultados. */ void showError(Throwable error);
    }
    private final CommunityRepository repository;
    private final Scheduler ui;
    private final CompositeDisposable sessionSubscriptions = new CompositeDisposable();
    private final SerialDisposable accountSubscription = new SerialDisposable();
    private final SerialDisposable request = new SerialDisposable();
    private View view;
    private String owner = "";
    private boolean loading;

    /** Recibe el contrato de datos y el hilo en que debe dibujarse la pantalla. */
    public CommunityPresenter(CommunityRepository repository, Scheduler ui) { this.repository = repository; this.ui = ui; }
    /** Observa la cuenta mientras la pantalla está visible. */
    public void attach(View view) {
        detach(); this.view = view;
        view.session("", repository.configured());
        accountSubscription.set(repository.accounts().observeOn(ui).subscribe(this::changedAccount, this::failed));
    }
    /** Al cambiar de jugador se cancelan las consultas y el perfil anterior deja de ser visible. */
    private void changedAccount(String uid) {
        request.set(null); sessionSubscriptions.clear(); owner = uid; loading = false;
        if (view == null) return;
        view.session(uid, repository.configured()); view.busy(false);
        if (!uid.isEmpty()) { listenPot(); refresh(); }
    }
    /** Conserva una única suscripción al bote por cuenta. */
    private void listenPot() {
        sessionSubscriptions.clear();
        sessionSubscriptions.add(repository.pot().observeOn(ui).subscribe(value -> {
            if (view != null) view.pot(value);
        }, error -> { if (view != null) view.showError(error); }));
    }
    /** Consulta el saldo actual y la clasificación a la vez; el récord puede superar el saldo actual. */
    public void refresh() {
        if (view == null || owner.isEmpty() || loading) return;
        setBusy(true);
        CompositeDisposable current = new CompositeDisposable(); request.set(current);
        current.add(repository.player().map(Optional::of).defaultIfEmpty(Optional.empty())
                .zipWith(repository.ranking(), Data::new).observeOn(ui).subscribe(data -> {
                    if (view != null) { view.player(data.player.orElse(null)); view.ranking(data.ranking); }
                    setBusy(false); if (view != null) listenPot();
                }, this::failed));
    }
    /** Guarda el alias y recarga la clasificación para reflejar el cambio. */
    public void saveAlias(String alias) {
        if (view == null || owner.isEmpty() || loading) return;
        setBusy(true);
        CompositeDisposable current = new CompositeDisposable(); request.set(current);
        current.add(repository.saveAlias(alias).observeOn(ui).subscribe(player -> {
            if (view != null) view.player(player); setBusy(false); refresh();
        }, this::failed));
    }
    /** Desconecta las peticiones y las escuchas al salir de la pantalla. */
    public void detach() { view = null; request.set(null); accountSubscription.set(null); sessionSubscriptions.clear(); loading = false; }
    /** Mantiene sincronizado el estado de carga con los botones. */
    private void setBusy(boolean value) { loading = value; if (view != null) view.busy(value); }
    /** Permite volver a intentar una consulta que no se ha completado. */
    private void failed(Throwable error) { setBusy(false); if (view != null) view.showError(error); }
    /** Agrupa dos respuestas antes de mostrar una actualización completa. */
    private static final class Data {
        final Optional<CommunityPlayer> player; final List<RankingEntry> ranking;
        Data(Optional<CommunityPlayer> player, List<RankingEntry> ranking) { this.player = player; this.ranking = ranking; }
    }
}
