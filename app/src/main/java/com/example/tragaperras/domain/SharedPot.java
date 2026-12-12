package com.example.tragaperras.domain;

/** Último bote recibido y datos públicos de su último ganador. */
public final class SharedPot {
    public final int coins, lastAward;
    public final String lastWinner;
    public final boolean fromCache;
    /** Indica si el dato está confirmado por el servidor o procede de la caché. */
    public SharedPot(int coins, String lastWinner, int lastAward, boolean fromCache) {
        this.coins = coins; this.lastWinner = lastWinner; this.lastAward = lastAward; this.fromCache = fromCache;
    }
}
