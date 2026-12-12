package com.example.tragaperras.domain;

import org.junit.Test;
import static org.junit.Assert.*;

/** Comprueba los saldos y premios de las 125 combinaciones posibles del juego. */
public final class CommunityRulesTest {
    private final CommunityRules rules = new CommunityRules();
    /** Una pareja devuelve el coste pero sigue aportando al bote. */
    @Test public void pairKeepsBalanceAndContributes() {
        CommunityRules.Outcome result = rules.calculate(100, 100, new int[]{0, 1, 0});
        assertEquals(100, result.coins); assertEquals(101, result.pot); assertEquals(0, result.bonus);
    }
    /** Las tres gemas incluyen la aportación actual y el premio normal de cien. */
    @Test public void gemsPayBaseAndWholePot() {
        CommunityRules.Outcome result = rules.calculate(100, 100, new int[]{4, 4, 4});
        assertEquals(291, result.coins); assertEquals(100, result.basePrize); assertEquals(101, result.bonus); assertEquals(0, result.pot);
    }
    /** Incluso un bote vacío recibe la moneda del giro ganador. */
    @Test public void emptyPotStillPaysCurrentContribution() {
        assertEquals(1, rules.calculate(10, 0, new int[]{4, 4, 4}).bonus);
    }
    /** Todas las combinaciones conservan la relación entre coste, premios y saldo final. */
    @Test public void allCombinationsHaveConsistentArithmetic() {
        int jackpots = 0, pairs = 0, triples = 0, losses = 0;
        for (int a = 0; a < 5; a++) for (int b = 0; b < 5; b++) for (int c = 0; c < 5; c++) {
            CommunityRules.Outcome result = rules.calculate(100, 327, new int[]{a, b, c});
            assertEquals(90 + result.basePrize + result.bonus, result.coins);
            assertEquals(328, result.pot + result.bonus);
            if (result.bonus > 0) jackpots++;
            if (result.basePrize == 100) triples++; else if (result.basePrize == 10) pairs++; else losses++;
        }
        assertEquals(1, jackpots); assertEquals(5, triples); assertEquals(60, pairs); assertEquals(60, losses);
    }
    /** No permite apostar con menos de diez monedas. */
    @Test(expected = IllegalArgumentException.class) public void rejectsInsufficientCoins() { rules.calculate(9, 100, new int[]{0, 1, 2}); }
    /** Un premio grande nunca desborda el entero utilizado para el saldo. */
    @Test(expected = IllegalArgumentException.class) public void rejectsBalanceOverflow() { rules.calculate(1_000_000_000, 10, new int[]{4, 4, 4}); }
    /** El bote tiene un límite explícito que coincide con las reglas del servidor. */
    @Test(expected = IllegalArgumentException.class) public void rejectsPotOverflow() { rules.calculate(100, 1_000_000_000, new int[]{0, 1, 2}); }
    /** Los símbolos solo pueden pertenecer a los cinco dibujos del juego. */
    @Test(expected = IllegalArgumentException.class) public void rejectsInvalidSymbols() { rules.calculate(100, 100, new int[]{0, 1, 5}); }
    /** El alias permite nombres con acentos y retira espacios exteriores. */
    @Test public void normalisesPublicName() { assertEquals("María", CommunityRules.alias("  María  ")); }
    /** No se publican alias que incluyan controles o saltos de línea. */
    @Test(expected = IllegalArgumentException.class) public void rejectsControlCharacters() { CommunityRules.alias("Ali\ncia"); }
}
