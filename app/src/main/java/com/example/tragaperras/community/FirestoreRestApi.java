package com.example.tragaperras.community;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;
import retrofit2.http.Path;

/** Llamada REST real a Firebase; el token viaja en la cabecera y nunca en la URL. */
interface FirestoreRestApi {
    /** La consulta pide a Firestore que ordene por récord y limite los resultados antes de enviarlos. */
    @POST("v1/projects/{project}/databases/(default)/documents:runQuery")
    Call<List<RankingJson.Response>> topTen(@Path("project") String project,
            @Header("Authorization") String bearer, @Body RankingJson.Request query);
}
