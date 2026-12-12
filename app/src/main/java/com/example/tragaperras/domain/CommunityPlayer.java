package com.example.tragaperras.domain;

/** Estado de una cuenta en la comunidad; no contiene correo ni ubicación. */
public final class CommunityPlayer {
    public final String uid, name, lastSpinId;
    public final int coins, bestCoins, session, totalSpins;
    /** Copia el perfil leído del backend para que las vistas no puedan modificarlo. */
    public CommunityPlayer(String uid, String name, int coins, int bestCoins, int session,
                           int totalSpins, String lastSpinId) {
        this.uid = uid; this.name = name; this.coins = coins; this.bestCoins = bestCoins;
        this.session = session; this.totalSpins = totalSpins; this.lastSpinId = lastSpinId;
    }
}
