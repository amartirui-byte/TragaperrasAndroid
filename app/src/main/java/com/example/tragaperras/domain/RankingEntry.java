package com.example.tragaperras.domain;

/** Una fila del top diez: cuenta, alias público y mejor saldo alcanzado. */
public final class RankingEntry {
    public final String uid, name;
    public final int bestCoins;
    /** Conserva únicamente los datos necesarios para dibujar la clasificación. */
    public RankingEntry(String uid, String name, int bestCoins) {
        this.uid = uid; this.name = name; this.bestCoins = bestCoins;
    }
}
