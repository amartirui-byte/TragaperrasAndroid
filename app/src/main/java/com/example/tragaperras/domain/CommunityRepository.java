package com.example.tragaperras.domain;

import java.util.List;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;

/** Contrato de comunidad independiente de Activities y de clases de Firebase. */
public interface CommunityRepository {
    /** Indica si esta instalación tiene la configuración necesaria. */ boolean configured();
    /** Cuenta de la sesión actual o cadena vacía cuando no se ha iniciado sesión. */ String uid();
    /** Notifica accesos y cierres de sesión. */ Observable<String> accounts();
    /** Consulta el perfil confirmado por el servidor; puede no haberse creado todavía. */ Maybe<CommunityPlayer> player();
    /** Crea el perfil o cambia exclusivamente su alias público. */ Single<CommunityPlayer> saveAlias(String alias);
    /** Lee el top diez mediante la API REST de Firebase. */ Single<List<RankingEntry>> ranking();
    /** Escucha las actualizaciones del bote común. */ Observable<SharedPot> pot();
}
