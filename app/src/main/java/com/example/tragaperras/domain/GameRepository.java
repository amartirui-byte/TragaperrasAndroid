package com.example.tragaperras.domain;

import java.util.List;
import io.reactivex.rxjava3.core.Single;

/** Define las operaciones de datos que pueden solicitar los presentadores. */
public interface GameRepository {
    /** Lee el saldo y las tres mejores jugadas. */
    Single<HomeData> loadHome();
    /** Recupera el estado de la partida activa. */
    Single<PlayerSnapshot> loadPlayer();
    /** Crea una partida con saldo inicial y conserva el histórico anterior. */
    Single<PlayerSnapshot> startNewSession();
    /** Sortea y guarda la jugada junto con su saldo en una sola transacción. */
    Single<SpinResult> playSpin();
    /** Lee todas las jugadas, ordenadas de la más reciente a la más antigua. */
    Single<List<SpinResult>> loadHistory();
}
