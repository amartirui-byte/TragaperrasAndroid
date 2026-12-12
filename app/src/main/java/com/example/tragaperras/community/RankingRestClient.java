package com.example.tragaperras.community;

import com.example.tragaperras.domain.CommunityException;
import com.example.tragaperras.domain.RankingEntry;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import io.reactivex.rxjava3.core.Single;

/** Recupera el top diez con Retrofit y Gson, usando la identidad de Firebase. */
final class RankingRestClient {
    private final GoogleAccount account;
    private final FirestoreRestApi api;
    /** Configura HTTPS y límites de espera; no registra cabeceras ni tokens. */
    RankingRestClient(GoogleAccount account) {
        this.account = account;
        api = new Retrofit.Builder().baseUrl("https://firestore.googleapis.com/")
                .client(new OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
                        .readTimeout(15, TimeUnit.SECONDS).callTimeout(20, TimeUnit.SECONDS).build())
                .addConverterFactory(GsonConverterFactory.create()).build().create(FirestoreRestApi.class);
    }
    /** Renueva la credencial una vez ante un 401 y descarta la respuesta si ya cambió la cuenta. */
    Single<List<RankingEntry>> load() {
        String uid = account.uid();
        return account.token(uid, false).flatMap(this::request)
                .onErrorResumeNext(error -> error instanceof ExpiredToken
                        ? account.token(uid, true).flatMap(this::request) : Single.error(error))
                .map(rows -> { if (!uid.equals(account.uid())) throw new CommunityException(CommunityException.Reason.SIGN_IN); return RankingJson.parse(rows); })
                .onErrorResumeNext(error -> Single.error(error instanceof ExpiredToken
                        ? new CommunityException(CommunityException.Reason.SIGN_IN) : FirebaseTasks.classify(error)));
    }
    /** Ejecuta la petición asíncrona y la cancela cuando la pantalla deja de observarla. */
    private Single<List<RankingJson.Response>> request(String token) {
        return Single.create(emitter -> {
            Call<List<RankingJson.Response>> call = api.topTen(account.projectId(), "Bearer " + token, new RankingJson.Request());
            emitter.setCancellable(call::cancel);
            call.enqueue(new Callback<List<RankingJson.Response>>() {
                /** Acepta únicamente respuestas correctas y clasifica los fallos HTTP. */
                @Override public void onResponse(Call<List<RankingJson.Response>> call, Response<List<RankingJson.Response>> response) {
                    if (response.errorBody() != null) response.errorBody().close();
                    if (emitter.isDisposed()) return;
                    if (response.isSuccessful() && response.body() != null) emitter.onSuccess(response.body());
                    else if (response.code() == 401) emitter.tryOnError(new ExpiredToken());
                    else emitter.tryOnError(new CommunityException(response.code() == 403 ? CommunityException.Reason.PERMISSION
                            : response.code() >= 500 ? CommunityException.Reason.NETWORK : CommunityException.Reason.DATA));
                }
                /** Comunica el fallo de red sin sustituir el ranking por datos de ejemplo. */
                @Override public void onFailure(Call<List<RankingJson.Response>> call, Throwable error) {
                    emitter.tryOnError(error instanceof IOException ? error : new CommunityException(CommunityException.Reason.DATA));
                }
            });
        });
    }
    /** Señal interna para limitar la renovación de credenciales a un solo reintento. */
    private static final class ExpiredToken extends RuntimeException { }
}
