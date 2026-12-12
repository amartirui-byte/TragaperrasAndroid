package com.example.tragaperras.presentation;

import com.example.tragaperras.domain.GameExtrasRepository;
import com.example.tragaperras.domain.SpinDetails;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

/** Recupera un resultado por su identificador, tanto desde el histórico como desde un aviso. */
public final class VictoryPresenter {
    /** Define cómo mostrar el detalle de una jugada y sus posibles errores. */
    public interface View {
        /** Muestra el resultado completo y los datos opcionales. */ void showDetails(SpinDetails details);
        /** Informa de que no se pudo consultar la jugada. */ void showError(Throwable error);
    }
    private final GameExtrasRepository repository;
    private final Scheduler ui;
    private final CompositeDisposable subscriptions = new CompositeDisposable();
    /** Recibe datos y planificador visual, sin depender de Android. */
    public VictoryPresenter(GameExtrasRepository repository, Scheduler ui) { this.repository = repository; this.ui = ui; }
    /** Carga la jugada indicada por su identificador, también al abrir un aviso antiguo. */
    public void load(long id, View view) {
        subscriptions.clear();
        subscriptions.add(repository.loadDetails(id).observeOn(ui).subscribe(view::showDetails, view::showError));
    }
    /** Cancela callbacks al cerrar la pantalla. */
    public void detach() { subscriptions.clear(); }
}
