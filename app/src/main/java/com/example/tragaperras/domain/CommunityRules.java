package com.example.tragaperras.domain;

/** Reglas del bote compartido; se prueban sin pantallas ni conexión a Firebase. */
public final class CommunityRules {
    public static final int INITIAL_POT = 100;
    public static final int CONTRIBUTION = 1;
    public static final int MAX_COINS = 1_000_000_000;
    private final GameRules game = new GameRules();

    /** Descuenta diez monedas una sola vez: de ese coste se destina una al bote. */
    public Outcome calculate(int coins, int pot, int[] symbols) {
        if (coins < GameRules.SPIN_COST || coins > MAX_COINS || pot < 0 || pot >= MAX_COINS)
            throw new IllegalArgumentException("Saldo o bote fuera de rango");
        int basePrize = game.calculatePrize(symbols);
        // El símbolo 4 es la gema. Su trío recibe el premio normal y el bote con la última aportación.
        boolean jackpot = symbols[0] == 4 && symbols[1] == 4 && symbols[2] == 4;
        int contributed = pot + CONTRIBUTION;
        int bonus = jackpot ? contributed : 0;
        long balance = (long) coins - GameRules.SPIN_COST + basePrize + bonus;
        if (balance > MAX_COINS) throw new IllegalArgumentException("Límite de monedas alcanzado");
        return new Outcome(basePrize, bonus, (int) balance, jackpot ? 0 : contributed);
    }

    /** Datos calculados antes de guardarlos en una transacción. */
    public static final class Outcome {
        public final int basePrize, bonus, coins, pot;
        /** Conserva el premio normal, el premio común y los dos saldos finales. */
        Outcome(int basePrize, int bonus, int coins, int pot) {
            this.basePrize = basePrize; this.bonus = bonus; this.coins = coins; this.pot = pot;
        }
    }

    /** Normaliza el alias público y limita su longitud y caracteres de control. */
    public static String alias(String value) {
        String result = value == null ? "" : value.trim();
        if (result.length() < 3 || result.length() > 24 || result.chars().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("El alias debe tener entre 3 y 24 caracteres");
        return result;
    }
}
