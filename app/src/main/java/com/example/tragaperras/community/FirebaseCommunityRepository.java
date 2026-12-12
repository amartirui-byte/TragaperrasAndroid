package com.example.tragaperras.community;

import android.content.Context;
import com.example.tragaperras.domain.*;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import io.reactivex.rxjava3.core.*;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Guarda perfiles, recibos y bote en Firestore; Retrofit se ocupa del top diez. */
public final class FirebaseCommunityRepository implements CommunityRepository {
    private final GoogleAccount account;
    private final FirebaseFirestore database;
    private final PendingOperationStore pending;
    private final RankingRestClient rest;
    private final CommunityRules rules = new CommunityRules();

    /** Comparte la sesión de Google entre la consulta REST y las transacciones de Firestore. */
    public FirebaseCommunityRepository(Context context, GoogleAccount account) {
        this.account = account;
        database = account.configured() ? FirebaseFirestore.getInstance(account.firebase()) : null;
        pending = new PendingOperationStore(context); rest = new RankingRestClient(account);
    }
    /** Informa de si se puede conectar esta instalación. */
    @Override public boolean configured() { return database != null; }
    /** Identifica la cuenta activa, nunca su correo. */
    @Override public String uid() { return account.uid(); }
    /** Publica los cambios de sesión de Firebase Auth. */
    @Override public Observable<String> accounts() { return account.accounts(); }
    /** Impide utilizar datos de una cuenta anterior después de cerrar sesión. */
    void requireAccount(String expected) {
        if (!configured()) throw failure(CommunityException.Reason.CONFIGURATION);
        if (expected.isEmpty() || !expected.equals(uid())) throw failure(CommunityException.Reason.SIGN_IN);
    }
    /** El UID identifica la cuenta aunque el jugador cambie de alias. */
    private DocumentReference profile(String uid) { return database.collection("players").document(uid); }
    /** Ubicación del recibo privado e inmutable de una operación. */
    private DocumentReference receipt(String uid, String id) { return profile(uid).collection("operations").document(id); }
    /** Todas las cuentas leen el mismo documento del bote, fuera del perfil de cada jugador. */
    private DocumentReference potRef() { return database.document("shared/pot"); }
    /** Consulta el perfil en el servidor; una cuenta nueva aún no tiene alias. */
    @Override public Maybe<CommunityPlayer> player() {
        String owner = uid();
        return FirebaseTasks.single(() -> { requireAccount(owner); return profile(owner).get(Source.SERVER); })
                .flatMapMaybe(doc -> { requireAccount(owner); return doc.exists() ? Maybe.just(readPlayer(doc)) : Maybe.empty(); });
    }
    /** Crea el perfil con cien monedas o cambia solo el alias de uno existente. */
    @Override public Single<CommunityPlayer> saveAlias(String proposed) {
        String owner = uid();
        return Single.fromCallable(() -> {
            try { return CommunityRules.alias(proposed); }
            catch (IllegalArgumentException error) { throw failure(CommunityException.Reason.ALIAS); }
        }).flatMap(alias -> FirebaseTasks.single(() -> {
            requireAccount(owner);
            return database.runTransaction(tx -> {
                requireAccount(owner);
                DocumentSnapshot current = tx.get(profile(owner));
                DocumentSnapshot pot = tx.get(potRef());
                if (!current.exists()) {
                    Map<String, Object> initial = new HashMap<>();
                    initial.put("name", alias); initial.put("coins", 100); initial.put("bestCoins", 100);
                    initial.put("session", 1); initial.put("totalSpins", 0);
                    initial.put("lastOperationId", ""); initial.put("lastSpinId", "");
                    initial.put("updatedAt", FieldValue.serverTimestamp()); tx.set(profile(owner), initial);
                } else tx.update(profile(owner), "name", alias, "updatedAt", FieldValue.serverTimestamp());
                // Dar de alta un segundo jugador no debe reiniciar el bote de la primera cuenta.
                if (!pot.exists()) tx.set(potRef(), initialPot());
                return true;
            });
        })).flatMap(ignored -> player().switchIfEmpty(Single.error(failure(CommunityException.Reason.PROFILE))));
    }
    /** Retrofit pide los diez mejores saldos históricos con la sesión activa en ese momento. */
    @Override public Single<List<RankingEntry>> ranking() { return Single.defer(() -> { requireAccount(uid()); return rest.load(); }); }
    /** Escucha el bote y avisa si el valor procede de la caché del dispositivo. */
    @Override public Observable<SharedPot> pot() {
        return Observable.create(emitter -> {
            String owner = uid();
            try {
                requireAccount(owner);
                ListenerRegistration listener = potRef().addSnapshotListener(MetadataChanges.INCLUDE, (doc, error) -> {
                    if (emitter.isDisposed()) return;
                    if (error != null) { emitter.tryOnError(FirebaseTasks.classify(error)); return; }
                    try {
                        requireAccount(owner);
                        if (doc != null && doc.exists()) emitter.onNext(new SharedPot(number(doc, "coins"),
                                text(doc, "lastWinnerName"), number(doc, "lastAward"), doc.getMetadata().isFromCache()));
                    } catch (RuntimeException invalid) { emitter.tryOnError(FirebaseTasks.classify(invalid)); }
                });
                emitter.setCancellable(listener::remove);
            } catch (RuntimeException error) { emitter.tryOnError(error); }
        });
    }
    /** Reintenta la misma operación pendiente; nunca sortea un segundo resultado por un corte de red. */
    Single<DocumentSnapshot> operate(String owner, String kind) {
        return Single.fromCallable(() -> { requireAccount(owner); return pending.begin(owner, kind); })
                .subscribeOn(Schedulers.io()).flatMap(op -> execute(owner, op));
    }
    /** Recupera una escritura interrumpida antes de permitir nuevas apuestas. */
    Maybe<DocumentSnapshot> recover(String owner) {
        return Maybe.fromCallable(() -> { requireAccount(owner); return pending.peek(owner); })
                .subscribeOn(Schedulers.io()).flatMapSingle(op -> execute(owner, op));
    }
    /** Elimina lo pendiente únicamente después de importar el recibo en SQLite. */
    void acknowledge(String owner, String id) { pending.complete(owner, id); }
    /** Lee el recibo original para restaurar el último giro al abrir el juego en otro dispositivo. */
    Single<DocumentSnapshot> readReceipt(String owner, String id) {
        return FirebaseTasks.single(() -> { requireAccount(owner); return receipt(owner, id).get(Source.SERVER); });
    }
    /** Actualiza saldo, bote y recibo juntos; Firestore repite la transacción si cambia el bote. */
    private Single<DocumentSnapshot> execute(String owner, PendingOperationStore.Operation op) {
        return execute(owner, op, 2);
    }
    /** Repite una validación solo si se confirma que otra operación cambió los datos leídos. */
    private Single<DocumentSnapshot> execute(String owner, PendingOperationStore.Operation op, int retries) {
        AtomicReference<String> observedPlayer = new AtomicReference<>();
        AtomicReference<String> observedPot = new AtomicReference<>();
        return FirebaseTasks.single(() -> {
            requireAccount(owner);
            return database.runTransaction(tx -> {
                requireAccount(owner);
                DocumentSnapshot existing = tx.get(receipt(owner, op.id));
                if (existing.exists()) return op.id;
                DocumentSnapshot p = tx.get(profile(owner));
                DocumentSnapshot pot = tx.get(potRef());
                if (!p.exists() || !pot.exists()) throw failure(CommunityException.Reason.PROFILE);
                observedPlayer.set(text(p, "lastOperationId")); observedPot.set(text(pot, "lastOperationId"));
                CommunityPlayer player = readPlayer(p);
                boolean spin = "spin".equals(op.kind);
                int session = player.session, beforePot = 0, afterPot = 0, base = 0, bonus = 0, after = 100;
                if (spin) {
                    if (player.coins < GameRules.SPIN_COST) throw failure(CommunityException.Reason.COINS);
                    beforePot = number(pot, "coins");
                    CommunityRules.Outcome result;
                    try { result = rules.calculate(player.coins, beforePot, op.symbols); }
                    catch (IllegalArgumentException limit) { throw failure(CommunityException.Reason.LIMIT); }
                    base = result.basePrize; bonus = result.bonus; after = result.coins; afterPot = result.pot;
                    Map<String, Object> change = new HashMap<>();
                    change.put("coins", afterPot); change.put("lastOperationId", op.id); change.put("lastUid", owner);
                    change.put("updatedAt", FieldValue.serverTimestamp());
                    if (bonus > 0) {
                        change.put("awards", number(pot, "awards") + 1);
                        change.put("lastWinnerUid", owner); change.put("lastWinnerName", player.name);
                        change.put("lastAward", bonus);
                    }
                    tx.update(potRef(), change);
                } else {
                    if (session >= CommunityRules.MAX_COINS) throw failure(CommunityException.Reason.LIMIT);
                    session++;
                }
                Map<String, Object> log = new HashMap<>();
                log.put("kind", op.kind); log.put("session", session);
                log.put("before", player.coins); log.put("after", after); log.put("basePrize", base); log.put("bonus", bonus);
                log.put("cost", spin ? 10 : 0); log.put("potBefore", beforePot); log.put("potAfter", afterPot);
                log.put("s0", op.symbols[0]); log.put("s1", op.symbols[1]); log.put("s2", op.symbols[2]);
                log.put("playedAt", FieldValue.serverTimestamp()); tx.set(receipt(owner, op.id), log);
                Map<String, Object> update = new HashMap<>();
                update.put("coins", after); update.put("bestCoins", Math.max(player.bestCoins, after));
                update.put("session", session); update.put("totalSpins", player.totalSpins + (spin ? 1 : 0));
                update.put("lastOperationId", op.id); update.put("lastSpinId", spin ? op.id : "");
                update.put("updatedAt", FieldValue.serverTimestamp()); tx.update(profile(owner), update);
                return op.id;
            });
        }).flatMap(id -> readReceipt(owner, id)).onErrorResumeNext(error -> {
            // Una validación contra un bote más reciente puede producir PERMISSION_DENIED en lugar de ABORTED.
            // Solo se reintenta si otra escritura cambió el perfil o el bote, con un máximo de dos intentos extra.
            if (retries == 0 || observedPlayer.get() == null || !(error instanceof CommunityException)
                    || ((CommunityException) error).reason != CommunityException.Reason.PERMISSION) return Single.error(error);
            return FirebaseTasks.single(() -> { requireAccount(owner); return profile(owner).get(Source.SERVER); })
                    .zipWith(FirebaseTasks.single(() -> potRef().get(Source.SERVER)), (p, pot) ->
                            p.exists() && pot.exists() && (!observedPlayer.get().equals(text(p, "lastOperationId"))
                                    || !observedPot.get().equals(text(pot, "lastOperationId"))))
                    .flatMap(changed -> changed ? execute(owner, op, retries - 1) : Single.error(error));
        }).doOnError(error -> {
            // Estos errores confirman que no hubo escritura; los errores de red conservan el recibo pendiente.
            if (error instanceof CommunityException) {
                CommunityException.Reason reason = ((CommunityException) error).reason;
                if (reason == CommunityException.Reason.COINS || reason == CommunityException.Reason.LIMIT)
                    pending.complete(owner, op.id);
            }
        });
    }
    /** Define el bote inicial una sola vez; los clientes no pueden reiniciarlo después. */
    private Map<String, Object> initialPot() {
        Map<String, Object> data = new HashMap<>();
        data.put("coins", CommunityRules.INITIAL_POT); data.put("awards", 0); data.put("lastAward", 0);
        data.put("lastWinnerUid", ""); data.put("lastWinnerName", ""); data.put("lastUid", ""); data.put("lastOperationId", "");
        data.put("updatedAt", FieldValue.serverTimestamp()); return data;
    }
    /** Traduce los datos de Firestore al modelo independiente de Android. */
    static CommunityPlayer readPlayer(DocumentSnapshot doc) {
        return new CommunityPlayer(doc.getId(), text(doc, "name"), number(doc, "coins"), number(doc, "bestCoins"),
                number(doc, "session"), number(doc, "totalSpins"), text(doc, "lastSpinId"));
    }
    /** Convierte un recibo confirmado en una jugada; exige una fecha asignada por el servidor. */
    static CommunitySpin readSpin(String owner, DocumentSnapshot doc) {
        Timestamp when = doc.getTimestamp("playedAt");
        if (!doc.exists() || !"spin".equals(doc.getString("kind")) || when == null)
            throw failure(CommunityException.Reason.DATA);
        return new CommunitySpin(owner, doc.getId(), number(doc, "session"), when.toDate().getTime(),
                new int[]{number(doc, "s0"), number(doc, "s1"), number(doc, "s2")}, number(doc, "before"),
                number(doc, "after"), number(doc, "basePrize"), number(doc, "bonus"));
    }
    /** Rechaza campos ausentes o saldos fuera del rango que admite la aplicación. */
    private static int number(DocumentSnapshot doc, String key) {
        Object value = doc.get(key);
        if (!(value instanceof Long) || (Long) value < 0 || (Long) value > CommunityRules.MAX_COINS)
            throw failure(CommunityException.Reason.DATA);
        return ((Long) value).intValue();
    }
    /** Exige texto válido antes de mostrarlo en las pantallas. */
    private static String text(DocumentSnapshot doc, String key) {
        String value = doc.getString(key); if (value == null) throw failure(CommunityException.Reason.DATA); return value;
    }
    /** Construye un error de dominio que puede traducirse a ambos idiomas. */
    private static CommunityException failure(CommunityException.Reason reason) { return new CommunityException(reason); }
}
