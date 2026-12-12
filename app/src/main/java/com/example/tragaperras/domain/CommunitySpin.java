package com.example.tragaperras.domain;

/** Recibo de un giro confirmado en Firebase, preparado para guardarse también en SQLite. */
public final class CommunitySpin {
    public final String uid, operationId;
    public final int session, before, after, basePrize, bonus;
    public final long playedAt;
    private final int[] symbols;
    /** Conserva la identidad del recibo para que una repetición no duplique la jugada. */
    public CommunitySpin(String uid, String operationId, int session, long playedAt, int[] symbols,
                         int before, int after, int basePrize, int bonus) {
        this.uid = uid; this.operationId = operationId; this.session = session; this.playedAt = playedAt;
        this.symbols = symbols.clone(); this.before = before; this.after = after;
        this.basePrize = basePrize; this.bonus = bonus;
    }
    /** Devuelve una copia independiente de los tres símbolos. */
    public int[] getSymbols() { return symbols.clone(); }
}
