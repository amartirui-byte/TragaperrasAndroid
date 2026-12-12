package com.example.tragaperras.community;

import com.example.tragaperras.domain.CommunityException;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.firestore.FirebaseFirestoreException;
import java.io.IOException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Adapta las tareas de Firebase a RxJava sin bloquear el hilo visual. */
final class FirebaseTasks {
    /** Solo hay métodos estáticos: el estado de cada operación pertenece a su propia tarea. */
    private FirebaseTasks() { }
    /** Espera en un hilo de datos; un recibo persistente permite recuperar una escritura tardía. */
    static <T> Single<T> single(Callable<Task<T>> start) {
        return Single.fromCallable(() -> Tasks.await(start.call(), 20, TimeUnit.SECONDS))
                .subscribeOn(Schedulers.io()).onErrorResumeNext(error -> Single.error(classify(error)));
    }
    /** Reduce los errores técnicos a motivos traducibles y evita enseñar información de autenticación. */
    static Throwable classify(Throwable error) {
        while (error instanceof ExecutionException && error.getCause() != null) error = error.getCause();
        if (error instanceof CommunityException) return error;
        CommunityException.Reason reason = CommunityException.Reason.DATA;
        if (error instanceof TimeoutException || error instanceof IOException || error instanceof FirebaseNetworkException)
            reason = CommunityException.Reason.NETWORK;
        if (error instanceof FirebaseAuthException) reason = CommunityException.Reason.SIGN_IN;
        if (error instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) error).getCode();
            if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED) reason = CommunityException.Reason.PERMISSION;
            else if (code == FirebaseFirestoreException.Code.UNAUTHENTICATED) reason = CommunityException.Reason.SIGN_IN;
            else if (code == FirebaseFirestoreException.Code.UNAVAILABLE || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED
                    || code == FirebaseFirestoreException.Code.ABORTED) reason = CommunityException.Reason.NETWORK;
        }
        return new CommunityException(reason);
    }
}
