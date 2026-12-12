package com.example.tragaperras.community;

import com.example.tragaperras.domain.*;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

/** Prueba el formato de la consulta y las respuestas tipadas de Firestore REST. */
public final class RankingJsonTest {
    private final Gson gson = new Gson();
    /** Deserializa el mismo JSON que entrega el endpoint documents:runQuery. */
    private List<RankingEntry> parse(String json) {
        return RankingJson.parse(gson.fromJson(json, new TypeToken<List<RankingJson.Response>>(){}.getType()));
    }
    /** La consulta pide solo diez documentos y ordena por el mejor saldo. */
    @Test public void requestLimitsAndOrdersOnServer() {
        String query = gson.toJson(new RankingJson.Request());
        assertTrue(query.contains("\"limit\":10")); assertTrue(query.contains("DESCENDING")); assertTrue(query.contains("bestCoins"));
    }
    /** Convierte los enteros enviados como cadenas de texto, conservando el alias. */
    @Test public void parsesFirestoreTypedValues() {
        List<RankingEntry> rows = parse("[{\"document\":{\"name\":\"projects/p/databases/(default)/documents/players/abc\",\"fields\":{\"name\":{\"stringValue\":\"María\"},\"bestCoins\":{\"integerValue\":\"291\"}}}}]");
        assertEquals(1, rows.size()); assertEquals("abc", rows.get(0).uid); assertEquals("María", rows.get(0).name); assertEquals(291, rows.get(0).bestCoins);
    }
    /** Una consulta vacía puede incluir únicamente metadatos de lectura. */
    @Test public void emptyRankingDoesNotCreateFakePlayers() { assertTrue(parse("[{\"readTime\":\"2020-01-01T00:00:00Z\"}]").isEmpty()); }
    /** Los campos ausentes generan un error controlado. */
    @Test(expected = CommunityException.class) public void malformedDataIsRejected() { parse("[{\"document\":{\"name\":\"players/a\",\"fields\":{}}}]"); }
    /** Una puntuación de 64 bits que no cabe en el modelo se rechaza. */
    @Test(expected = CommunityException.class) public void overflowingIntegerIsRejected() {
        parse("[{\"document\":{\"name\":\"players/a\",\"fields\":{\"name\":{\"stringValue\":\"Alias\"},\"bestCoins\":{\"integerValue\":\"9223372036854775807\"}}}}]");
    }
}
