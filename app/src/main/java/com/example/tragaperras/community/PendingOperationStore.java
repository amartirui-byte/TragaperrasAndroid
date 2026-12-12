package com.example.tragaperras.community;

import android.content.Context;
import android.content.SharedPreferences;
import com.example.tragaperras.domain.CommunityException;
import com.example.tragaperras.domain.GameRules;
import com.google.gson.Gson;
import java.security.SecureRandom;
import java.util.UUID;

/** Conserva una operación por cuenta hasta confirmar Firebase y su copia local. */
final class PendingOperationStore {
    private final SharedPreferences preferences;
    private final Gson gson = new Gson();
    private final SecureRandom random = new SecureRandom();
    /** Utiliza almacenamiento privado, separado por UID y sin guardar tokens. */
    PendingOperationStore(Context context) { preferences = context.getSharedPreferences("community_pending", Context.MODE_PRIVATE); }
    /** Datos que se mantienen iguales durante todos los reintentos de una operación. */
    static final class Operation {
        String id, kind;
        int[] symbols;
    }
    /** Recupera lo pendiente; un fallo de lectura se informa en lugar de cobrar otra apuesta. */
    synchronized Operation peek(String uid) {
        String value = preferences.getString(uid, "");
        if (value.isEmpty()) return null;
        try {
            Operation op = gson.fromJson(value, Operation.class);
            if (op == null || op.id == null || !op.id.matches("[a-f0-9-]{36}") || !("spin".equals(op.kind) || "reset".equals(op.kind)))
                throw new IllegalArgumentException();
            if ("spin".equals(op.kind)) new GameRules().calculatePrize(op.symbols);
            return op;
        } catch (RuntimeException error) { throw new CommunityException(CommunityException.Reason.DATA); }
    }
    /** Guarda el identificador antes de escribir en red para recuperar respuestas perdidas. */
    synchronized Operation begin(String uid, String kind) {
        Operation existing = peek(uid);
        if (existing != null) {
            if (!existing.kind.equals(kind)) throw new CommunityException(CommunityException.Reason.PENDING);
            return existing;
        }
        Operation op = new Operation(); op.id = UUID.randomUUID().toString(); op.kind = kind;
        op.symbols = "spin".equals(kind) ? new GameRules().drawSymbols(random) : new int[]{0, 0, 0};
        if (!preferences.edit().putString(uid, gson.toJson(op)).commit()) throw new CommunityException(CommunityException.Reason.DATA);
        return op;
    }
    /** Retira solo la operación confirmada; nunca borra la de otra cuenta. */
    synchronized void complete(String uid, String id) {
        Operation current = peek(uid);
        if (current != null && current.id.equals(id) && !preferences.edit().remove(uid).commit())
            throw new CommunityException(CommunityException.Reason.DATA);
    }
}
