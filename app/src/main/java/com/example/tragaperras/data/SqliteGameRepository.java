package com.example.tragaperras.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import com.example.tragaperras.domain.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Implementa el contrato de datos con SQLite y ejecuta todas las llamadas mediante RxJava. */
public final class SqliteGameRepository implements GameRepository, GameExtrasRepository {
    private final GameDatabase helper;
    private final GameRules rules = new GameRules();
    private final Random random = new Random();
    // Las lecturas y escrituras se realizan por orden en un único hilo.
    private final Scheduler databaseScheduler = Schedulers.from(Executors.newSingleThreadExecutor());

    /** Recibe solo el contexto de aplicación para no retener ninguna pantalla. */
    public SqliteGameRepository(Context context) { helper = new GameDatabase(context.getApplicationContext()); }

    /** Ejecuta una operación de datos en segundo plano mediante RxJava. */
    private <T> Single<T> inBackground(Callable<T> operation) {
        return Single.fromCallable(operation).subscribeOn(databaseScheduler);
    }

    /** Recupera el saldo y ordena las mejores jugadas por ganancia neta y fecha. */
    @Override public Single<HomeData> loadHome() {
        return inBackground(() -> {
            SQLiteDatabase db = helper.getReadableDatabase();
            return new HomeData(readPlayer(db), readSpins(db,
                    "SELECT * FROM spins WHERE community_uid IS NULL ORDER BY (prize-cost) DESC, id DESC LIMIT 3", null));
        });
    }

    /** Abre SQLite en segundo plano y devuelve la partida activa. */
    @Override public Single<PlayerSnapshot> loadPlayer() {
        return inBackground(() -> readPlayer(helper.getReadableDatabase()));
    }

    /** Reinicia el saldo en una nueva sesión, sin borrar las jugadas anteriores. */
    @Override public Single<PlayerSnapshot> startNewSession() {
        return inBackground(() -> {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                PlayerSnapshot old = readPlayer(db);
                long now = System.currentTimeMillis();
                if (old.hasSession()) {
                    ContentValues ended = new ContentValues(); ended.put("closed_at", now);
                    db.update("sessions", ended, "id=?", new String[]{Long.toString(old.sessionId)});
                }
                ContentValues session = new ContentValues();
                session.put("started_at", now); session.put("initial_coins", GameRules.INITIAL_COINS);
                long sessionId = db.insertOrThrow("sessions", null, session);
                updatePlayer(db, GameRules.INITIAL_COINS, sessionId);
                db.setTransactionSuccessful();
                return new PlayerSnapshot(GameRules.INITIAL_COINS, sessionId, null);
            } finally { db.endTransaction(); }
        });
    }

    /** Guarda el resultado y el saldo en la misma transacción antes de iniciar la animación. */
    @Override public Single<SpinResult> playSpin() {
        return inBackground(() -> {
            SQLiteDatabase db = helper.getWritableDatabase();
            db.beginTransaction();
            try {
                PlayerSnapshot player = readPlayer(db);
                if (!player.hasSession()) throw new IllegalStateException("No hay partida activa");
                int[] symbols = rules.drawSymbols(random);
                int prize = rules.calculatePrize(symbols);
                int after = rules.calculateFinalBalance(player.coins, symbols);
                long now = System.currentTimeMillis();
                ContentValues values = new ContentValues();
                values.put("session_id", player.sessionId); values.put("played_at", now);
                values.put("s0", symbols[0]); values.put("s1", symbols[1]); values.put("s2", symbols[2]);
                values.put("cost", GameRules.SPIN_COST); values.put("prize", prize);
                values.put("balance_before", player.coins); values.put("balance_after", after);
                long id = db.insertOrThrow("spins", null, values);
                updatePlayer(db, after, player.sessionId);
                db.setTransactionSuccessful();
                return new SpinResult(id, player.sessionId, now, symbols, GameRules.SPIN_COST,
                        prize, player.coins, after);
            } finally { db.endTransaction(); }
        });
    }

    /** Lee todas las jugadas del histórico en segundo plano. */
    @Override public Single<List<SpinResult>> loadHistory() {
        return inBackground(() -> readSpins(helper.getReadableDatabase(),
                "SELECT * FROM spins ORDER BY id DESC", null));
    }

    /** Importa el recibo una sola vez; una respuesta repetida no duplica el histórico ni los premios. */
    public Single<SpinResult> importCommunitySpin(CommunitySpin spin) {
        return inBackground(() -> {
            SQLiteDatabase db = helper.getWritableDatabase(); db.beginTransaction();
            try {
                String[] identity = {spin.uid, spin.operationId};
                List<SpinResult> existing = readSpins(db,
                        "SELECT * FROM spins WHERE community_uid=? AND community_operation=?", identity);
                if (!existing.isEmpty()) { db.setTransactionSuccessful(); return existing.get(0); }
                long session = communitySession(db, spin.uid, spin.session);
                int[] symbols = spin.getSymbols(); ContentValues values = new ContentValues();
                values.put("session_id", session); values.put("played_at", spin.playedAt);
                values.put("s0", symbols[0]); values.put("s1", symbols[1]); values.put("s2", symbols[2]);
                values.put("cost", GameRules.SPIN_COST); values.put("prize", spin.basePrize + spin.bonus);
                values.put("balance_before", spin.before); values.put("balance_after", spin.after);
                values.put("community_uid", spin.uid); values.put("community_operation", spin.operationId);
                values.put("community_bonus", spin.bonus); long id = db.insertOrThrow("spins", null, values);
                db.setTransactionSuccessful();
                return new SpinResult(id, session, spin.playedAt, symbols, GameRules.SPIN_COST,
                        spin.basePrize + spin.bonus, spin.before, spin.after, spin.uid, spin.bonus);
            } finally { db.endTransaction(); }
        });
    }

    /** Usa el saldo confirmado de Firebase y mantiene separadas ambas modalidades. */
    public Single<PlayerSnapshot> communitySnapshot(CommunityPlayer player) {
        return inBackground(() -> {
            SQLiteDatabase db = helper.getWritableDatabase(); db.beginTransaction();
            try {
                long session = communitySession(db, player.uid, player.session);
                List<SpinResult> last = readSpins(db,
                        "SELECT * FROM spins WHERE community_uid=? AND community_operation=?",
                        new String[]{player.uid, player.lastSpinId});
                db.setTransactionSuccessful();
                return new PlayerSnapshot(player.coins, session, last.isEmpty() ? null : last.get(0));
            } finally { db.endTransaction(); }
        });
    }

    /** Crea la correspondencia entre una sesión remota y su identificador local dentro de una transacción. */
    private long communitySession(SQLiteDatabase db, String uid, int remoteSession) {
        try (Cursor cursor = db.rawQuery("SELECT local_session FROM community_sessions WHERE uid=? AND remote_session=?",
                new String[]{uid, Integer.toString(remoteSession)})) { if (cursor.moveToFirst()) return cursor.getLong(0); }
        ContentValues session = new ContentValues(); session.put("started_at", System.currentTimeMillis());
        session.put("initial_coins", GameRules.INITIAL_COINS); long id = db.insertOrThrow("sessions", null, session);
        ContentValues mapping = new ContentValues(); mapping.put("uid", uid); mapping.put("remote_session", remoteSession);
        mapping.put("local_session", id); db.insertOrThrow("community_sessions", null, mapping); return id;
    }

    /** Consulta el detalle en el mismo hilo que el resto de operaciones SQLite. */
    @Override public Single<SpinDetails> loadDetails(long spinId) {
        return inBackground(() -> readDetails(helper.getReadableDatabase(), spinId));
    }

    /** Conserva la primera duración guardada aunque se confirme el giro más de una vez. */
    @Override public Single<SpinDetails> completeSpin(long spinId, long durationMs) {
        return inBackground(() -> {
            if (durationMs < 0) throw new IllegalArgumentException("Duración no válida");
            SQLiteDatabase db = helper.getWritableDatabase();
            db.execSQL("UPDATE spins SET duration_ms=COALESCE(duration_ms,?) WHERE id=?",
                    new Object[]{durationMs, spinId});
            return readDetails(db, spinId);
        });
    }

    /** Guarda las coordenadas, la precisión y el momento en que se obtuvo la ubicación. */
    @Override public Completable saveLocation(long spinId, GeoPoint point) {
        return inBackground(() -> {
            ContentValues values = new ContentValues();
            values.put("latitude", point.latitude); values.put("longitude", point.longitude);
            values.put("accuracy_m", point.accuracyMeters); values.put("location_at", point.measuredAt);
            updateExtras(spinId, values); return true;
        }).ignoreElement();
    }

    /** Guarda la referencia del evento para mostrar que la victoria ya se añadió. */
    @Override public Completable saveCalendarEvent(long spinId, long eventId) {
        return inBackground(() -> {
            ContentValues values = new ContentValues(); values.put("calendar_event_id", eventId);
            updateExtras(spinId, values); return true;
        }).ignoreElement();
    }

    /** Recuerda el envío después de que Android acepte la notificación. */
    @Override public Completable markNotificationSent(long spinId) {
        return inBackground(() -> {
            ContentValues values = new ContentValues(); values.put("notification_sent", 1);
            updateExtras(spinId, values); return true;
        }).ignoreElement();
    }

    /** Actualiza una jugada existente con parámetros SQL, siempre en el hilo de datos. */
    private void updateExtras(long spinId, ContentValues values) {
        if (helper.getWritableDatabase().update("spins", values, "id=?",
                new String[]{Long.toString(spinId)}) != 1) {
            throw new IllegalArgumentException("La jugada no existe");
        }
    }

    /** Lee los datos de una jugada y comprueba qué campos opcionales están disponibles. */
    private SpinDetails readDetails(SQLiteDatabase db, long spinId) {
        try (Cursor c = db.rawQuery("SELECT * FROM spins WHERE id=?", new String[]{Long.toString(spinId)})) {
            if (!c.moveToFirst()) throw new IllegalArgumentException("La jugada no existe");
            int lat = c.getColumnIndexOrThrow("latitude");
            GeoPoint point = c.isNull(lat) ? null : new GeoPoint(c.getDouble(lat),
                    c.getDouble(c.getColumnIndexOrThrow("longitude")),
                    c.getFloat(c.getColumnIndexOrThrow("accuracy_m")),
                    c.getLong(c.getColumnIndexOrThrow("location_at")));
            int duration = c.getColumnIndexOrThrow("duration_ms");
            int event = c.getColumnIndexOrThrow("calendar_event_id");
            return new SpinDetails(readSpin(c), point, c.isNull(duration) ? -1 : c.getLong(duration),
                    c.isNull(event) ? 0 : c.getLong(event), c.getInt(c.getColumnIndexOrThrow("notification_sent")) != 0);
        }
    }

    /** Actualiza el único jugador; se llama dentro de la transacción de su operación. */
    private void updatePlayer(SQLiteDatabase db, int coins, long sessionId) {
        ContentValues values = new ContentValues();
        values.put("coins", coins); values.put("session_id", sessionId);
        if (db.update("player", values, "id=1", null) != 1) {
            throw new IllegalStateException("No se encontró el jugador");
        }
    }

    /** Traduce el registro del jugador y recupera su última jugada, si existe. */
    private PlayerSnapshot readPlayer(SQLiteDatabase db) {
        try (Cursor cursor = db.rawQuery("SELECT coins, session_id FROM player WHERE id=1", null)) {
            if (!cursor.moveToFirst()) throw new IllegalStateException("Falta el jugador");
            int coins = cursor.getInt(0);
            long sessionId = cursor.isNull(1) ? 0 : cursor.getLong(1);
            List<SpinResult> last = readSpins(db,
                    "SELECT * FROM spins WHERE session_id=? ORDER BY id DESC LIMIT 1",
                    new String[]{Long.toString(sessionId)});
            return new PlayerSnapshot(coins, sessionId, last.isEmpty() ? null : last.get(0));
        }
    }

    /** Ejecuta una consulta de jugadas y cierra siempre su cursor. */
    private List<SpinResult> readSpins(SQLiteDatabase db, String sql, String[] arguments) {
        List<SpinResult> results = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, arguments)) {
            while (cursor.moveToNext()) results.add(readSpin(cursor));
        }
        return results;
    }

    /** Convierte una fila de SQLite en un resultado de jugada. */
    private SpinResult readSpin(Cursor cursor) {
        return new SpinResult(cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("session_id")),
                cursor.getLong(cursor.getColumnIndexOrThrow("played_at")),
                new int[]{cursor.getInt(cursor.getColumnIndexOrThrow("s0")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("s1")),
                        cursor.getInt(cursor.getColumnIndexOrThrow("s2"))},
                cursor.getInt(cursor.getColumnIndexOrThrow("cost")),
                cursor.getInt(cursor.getColumnIndexOrThrow("prize")),
                cursor.getInt(cursor.getColumnIndexOrThrow("balance_before")),
                cursor.getInt(cursor.getColumnIndexOrThrow("balance_after")),
                cursor.getString(cursor.getColumnIndexOrThrow("community_uid")),
                cursor.getInt(cursor.getColumnIndexOrThrow("community_bonus")));
    }
}
