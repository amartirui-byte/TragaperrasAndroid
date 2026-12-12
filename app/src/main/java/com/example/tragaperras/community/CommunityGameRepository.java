package com.example.tragaperras.community;

import com.example.tragaperras.data.SqliteGameRepository;
import com.example.tragaperras.domain.*;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.Collections;
import java.util.List;
import io.reactivex.rxjava3.core.*;

/** Adapta el juego de comunidad al mismo contrato que usa la pantalla del juego local. */
public final class CommunityGameRepository implements GameRepository {
    private final FirebaseCommunityRepository remote;
    private final SqliteGameRepository local;
    private final String owner;
    /** Fija la cuenta de esta pantalla para impedir que una jugada pase a otra cuenta. */
    public CommunityGameRepository(FirebaseCommunityRepository remote, SqliteGameRepository local) {
        this.remote = remote; this.local = local; owner = remote.uid();
    }
    /** Recupera cualquier recibo pendiente antes de consultar el saldo confirmado. */
    @Override public Single<PlayerSnapshot> loadPlayer() {
        return remote.recover(owner).flatMapCompletable(this::importAndConfirm).andThen(snapshot());
    }
    /** El inicio local mantiene sus propias estadísticas; este adaptador expone solo el saldo online. */
    @Override public Single<HomeData> loadHome() { return loadPlayer().map(player -> new HomeData(player, Collections.emptyList())); }
    /** Reinicia cien monedas en otra sesión sin borrar el récord ni el histórico. */
    @Override public Single<PlayerSnapshot> startNewSession() {
        return remote.recover(owner).flatMapSingle(doc -> importAndConfirm(doc)
                        .andThen(Single.just("reset".equals(doc.getString("kind")))))
                .defaultIfEmpty(false).flatMap(alreadyReset -> alreadyReset ? snapshot()
                        : remote.operate(owner, "reset").flatMapCompletable(this::importAndConfirm).andThen(snapshot()));
    }
    /** Confirma un giro online y guarda una copia local antes de animar las ruedas. */
    @Override public Single<SpinResult> playSpin() {
        return remote.operate(owner, "spin").flatMap(doc -> local.importCommunitySpin(FirebaseCommunityRepository.readSpin(owner, doc))
                .doOnSuccess(result -> remote.acknowledge(owner, doc.getId())));
    }
    /** El histórico de la pantalla comunitaria se limita a su cuenta. */
    @Override public Single<List<SpinResult>> loadHistory() {
        return local.loadHistory().map(rows -> { rows.removeIf(row -> !owner.equals(row.communityUid)); return rows; });
    }
    /** Copia un giro una sola vez y después retira su identificador pendiente. */
    private Completable importAndConfirm(DocumentSnapshot doc) {
        Completable save = "spin".equals(doc.getString("kind"))
                ? local.importCommunitySpin(FirebaseCommunityRepository.readSpin(owner, doc)).ignoreElement()
                : Completable.complete();
        return save.andThen(Completable.fromAction(() -> remote.acknowledge(owner, doc.getId())));
    }
    /** Lee el estado actual y copia el último recibo, incluso al cambiar de dispositivo. */
    private Single<PlayerSnapshot> snapshot() {
        return Single.defer(() -> {
            remote.requireAccount(owner);
            return remote.player().switchIfEmpty(Single.error(new CommunityException(CommunityException.Reason.PROFILE)))
                    .flatMap(player -> {
                        remote.requireAccount(owner);
                        Completable last = player.lastSpinId.isEmpty() ? Completable.complete()
                                : remote.readReceipt(owner, player.lastSpinId)
                                  .flatMap(doc -> local.importCommunitySpin(FirebaseCommunityRepository.readSpin(owner, doc))).ignoreElement();
                        return last.andThen(local.communitySnapshot(player));
                    });
        });
    }
}
