package com.example.tragaperras.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Define las tablas de SQLite y las actualizaciones de su estructura. */
final class GameDatabase extends SQLiteOpenHelper {
    /** Configura el nombre y la versión de la base de datos. */
    GameDatabase(Context context) { super(context, "tragaperras.db", null, 3); }

    /** Activa las relaciones entre partidas, jugador y jugadas. */
    @Override public void onConfigure(SQLiteDatabase db) { db.setForeignKeyConstraintsEnabled(true); }

    /** Crea las tablas y el jugador inicial, que aún no tiene partida activa. */
    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE sessions (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "started_at INTEGER NOT NULL, closed_at INTEGER, initial_coins INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE player (id INTEGER PRIMARY KEY CHECK(id=1), "
                + "coins INTEGER NOT NULL CHECK(coins>=0), session_id INTEGER REFERENCES sessions(id))");
        db.execSQL("CREATE TABLE spins (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "session_id INTEGER NOT NULL REFERENCES sessions(id), played_at INTEGER NOT NULL, "
                + "s0 INTEGER NOT NULL, s1 INTEGER NOT NULL, s2 INTEGER NOT NULL, "
                + "cost INTEGER NOT NULL, prize INTEGER NOT NULL, balance_before INTEGER NOT NULL, "
                + "balance_after INTEGER NOT NULL CHECK(balance_after>=0))");
        db.execSQL("CREATE INDEX spins_session ON spins(session_id, id)");
        db.execSQL("INSERT INTO player(id,coins,session_id) VALUES(1,0,NULL)");
        addDeviceColumns(db);
        addCommunityColumns(db);
    }

    /** Desde la versión 1 se aplican los dos cambios; desde la 2 solo faltan los datos de Comunidad. */
    @Override public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) addDeviceColumns(db);
        if (oldVersion < 3) addCommunityColumns(db);
    }

    /** Los giros antiguos se conservan aunque no tuvieran duración, ubicación o evento de calendario. */
    private void addDeviceColumns(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE spins ADD COLUMN duration_ms INTEGER");
        db.execSQL("ALTER TABLE spins ADD COLUMN latitude REAL");
        db.execSQL("ALTER TABLE spins ADD COLUMN longitude REAL");
        db.execSQL("ALTER TABLE spins ADD COLUMN accuracy_m REAL");
        db.execSQL("ALTER TABLE spins ADD COLUMN location_at INTEGER");
        db.execSQL("ALTER TABLE spins ADD COLUMN calendar_event_id INTEGER");
        db.execSQL("ALTER TABLE spins ADD COLUMN notification_sent INTEGER NOT NULL DEFAULT 0");
    }

    /** El par cuenta y operación evita importar dos veces un giro sin limitar las partidas locales. */
    private void addCommunityColumns(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE spins ADD COLUMN community_uid TEXT");
        db.execSQL("ALTER TABLE spins ADD COLUMN community_operation TEXT");
        db.execSQL("ALTER TABLE spins ADD COLUMN community_bonus INTEGER NOT NULL DEFAULT 0");
        db.execSQL("CREATE UNIQUE INDEX spins_community_receipt ON spins(community_uid, community_operation)");
        db.execSQL("CREATE TABLE community_sessions (uid TEXT NOT NULL, remote_session INTEGER NOT NULL, "
                + "local_session INTEGER NOT NULL REFERENCES sessions(id), PRIMARY KEY(uid, remote_session))");
    }
}
