package com.example.tragaperras.community;

import com.example.tragaperras.domain.CommunityException;
import com.example.tragaperras.domain.CommunityRules;
import com.example.tragaperras.domain.RankingEntry;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Representa el JSON de Firestore; sus enteros de 64 bits se reciben como texto. */
public final class RankingJson {
    /** Agrupa los modelos de consulta y respuesta; no representa una fila de la clasificación. */
    private RankingJson() { }
    /** Cuerpo de documents:runQuery con límite y orden calculados en el servidor. */
    public static final class Request { public final Query structuredQuery = new Query(); }
    /** Consulta de la colección de perfiles públicos. */
    public static final class Query {
        public final List<Collection> from = Collections.singletonList(new Collection());
        public final List<Order> orderBy = Collections.singletonList(new Order());
        public final int limit = 10;
    }
    /** Selección de la colección players. */
    public static final class Collection { public final String collectionId = "players"; }
    /** Orden descendente por la mejor puntuación de cada cuenta. */
    public static final class Order { public final Field field = new Field(); public final String direction = "DESCENDING"; }
    /** Nombre del campo indexado de Firestore. */
    public static final class Field { public final String fieldPath = "bestCoins"; }
    /** Firestore puede devolver un registro sin documento cuando la clasificación está vacía. */
    public static final class Response { public Document document; }
    /** Documento REST con su ruta completa y sus valores tipados. */
    public static final class Document { public String name; public Map<String, Value> fields; }
    /** Valores necesarios para leer un alias y una puntuación. */
    public static final class Value { public String stringValue, integerValue; }
    /** Valida la respuesta y conserva el orden entregado por la consulta. */
    public static List<RankingEntry> parse(List<Response> responses) {
        if (responses == null) throw new CommunityException(CommunityException.Reason.DATA);
        List<RankingEntry> entries = new ArrayList<>();
        try {
            for (Response row : responses) {
                if (row == null) throw new IllegalArgumentException();
                if (row.document == null) continue;
                Document doc = row.document;
                String uid = doc.name.substring(doc.name.lastIndexOf('/') + 1);
                String name = CommunityRules.alias(doc.fields.get("name").stringValue);
                int score = Integer.parseInt(doc.fields.get("bestCoins").integerValue);
                if (uid.isEmpty() || score < 100 || score > CommunityRules.MAX_COINS || entries.size() >= 10)
                    throw new IllegalArgumentException();
                entries.add(new RankingEntry(uid, name, score));
            }
            return Collections.unmodifiableList(entries);
        } catch (RuntimeException error) { throw new CommunityException(CommunityException.Reason.DATA); }
    }
}
