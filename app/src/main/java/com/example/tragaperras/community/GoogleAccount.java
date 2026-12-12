package com.example.tragaperras.community;

import android.app.Activity;
import android.content.Context;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.NoCredentialException;
import com.example.tragaperras.domain.CommunityException;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;
import java.util.concurrent.Executor;
import io.reactivex.rxjava3.core.Completable;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.Single;

/** Acceso con Google mediante Credential Manager y autenticación de la cuenta en Firebase. */
public final class GoogleAccount {
    private final Context context;
    private final FirebaseApp firebase;
    private final FirebaseAuth auth;
    private final String webClientId;
    private final Executor main = command -> new Handler(Looper.getMainLooper()).post(command);

    /**
     * Gradle genera los recursos de Firebase a partir de app/google-services.json.
     * Busco el cliente web por nombre porque la copia sin ese archivo también debe
     * poder compilar y abrir las partidas locales.
     */
    public GoogleAccount(Context context) {
        this.context = context.getApplicationContext();
        firebase = FirebaseApp.initializeApp(this.context);
        auth = firebase == null ? null : FirebaseAuth.getInstance(firebase);
        int resource = context.getResources().getIdentifier("default_web_client_id", "string", context.getPackageName());
        webClientId = resource == 0 ? "" : context.getString(resource);
    }
    /** Solo se ofrece el acceso cuando hay una aplicación Firebase y un cliente web de Google. */
    public boolean configured() { return firebase != null && !webClientId.isEmpty(); }
    /** Identificador del proyecto utilizado por el endpoint REST de Firestore. */
    public String projectId() { return firebase == null ? "" : firebase.getOptions().getProjectId(); }
    /** Entrega la instancia configurada a los adaptadores de datos. */
    FirebaseApp firebase() { return firebase; }
    /** Devuelve la cuenta activa o una cadena vacía. */
    public String uid() { return auth == null || auth.getCurrentUser() == null ? "" : auth.getCurrentUser().getUid(); }
    /** Permite que la pantalla se actualice al entrar, salir o recuperar una sesión. */
    public Observable<String> accounts() {
        if (auth == null) return Observable.just("");
        return Observable.<String>create(emitter -> {
            FirebaseAuth.AuthStateListener listener = value -> { if (!emitter.isDisposed()) emitter.onNext(uid()); };
            auth.addAuthStateListener(listener); emitter.setCancellable(() -> auth.removeAuthStateListener(listener));
        }).distinctUntilChanged();
    }
    /**
     * El selector de Android devuelve una credencial de Google. Con ella se abre
     * la sesión de Firebase y se entrega al juego únicamente el identificador de usuario.
     */
    public Single<String> signIn(Activity activity) {
        if (!configured()) return Single.error(new CommunityException(CommunityException.Reason.CONFIGURATION));
        Single<String> googleToken = Single.create(emitter -> {
            CancellationSignal cancellation = new CancellationSignal(); emitter.setCancellable(cancellation::cancel);
            // Google necesita el ID del cliente web para emitir el token que acepta Firebase.
            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(new GetSignInWithGoogleOption.Builder(webClientId).build()).build();
            CredentialManager.create(activity).getCredentialAsync(activity, request, cancellation, main,
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                        /** Extrae el token de Google únicamente del tipo de credencial esperado. */
                        @Override public void onResult(GetCredentialResponse result) {
                            if (emitter.isDisposed()) return;
                            try {
                                if (!(result.getCredential() instanceof CustomCredential))
                                    throw new IllegalArgumentException("Tipo de credencial inesperado");
                                CustomCredential credential = (CustomCredential) result.getCredential();
                                if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType()))
                                    throw new IllegalArgumentException("Credencial ajena a Google");
                                GoogleIdTokenCredential token = GoogleIdTokenCredential.createFrom(credential.getData());
                                emitter.onSuccess(token.getIdToken());
                            } catch (Exception error) { emitter.tryOnError(new CommunityException(CommunityException.Reason.SIGN_IN)); }
                        }
                        /** Distingue cancelar voluntariamente de un fallo de acceso. */
                        @Override public void onError(GetCredentialException error) {
                            emitter.tryOnError(new CommunityException(error instanceof GetCredentialCancellationException
                                    ? CommunityException.Reason.CANCELLED : error instanceof NoCredentialException
                                    ? CommunityException.Reason.NO_ACCOUNT : CommunityException.Reason.SIGN_IN));
                        }
                    });
        });
        return googleToken.flatMap(token -> FirebaseTasks.single(() -> auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null))))
                .map(result -> result.getUser().getUid());
    }
    /** Obtiene un token de Firebase vigente y comprueba que la cuenta no haya cambiado. */
    Single<String> token(String expectedUid, boolean refresh) {
        if (auth == null || expectedUid.isEmpty() || !expectedUid.equals(uid()))
            return Single.error(new CommunityException(CommunityException.Reason.SIGN_IN));
        return FirebaseTasks.single(() -> auth.getCurrentUser().getIdToken(refresh)).map(value -> {
            if (!expectedUid.equals(uid()) || value.getToken() == null)
                throw new CommunityException(CommunityException.Reason.SIGN_IN);
            return value.getToken();
        });
    }
    /** Cierra la sesión del juego y permite elegir otra cuenta sin borrar la cuenta del dispositivo. */
    public Completable signOut() {
        return Completable.create(emitter -> {
            if (auth != null) auth.signOut();
            CredentialManager.create(context).clearCredentialStateAsync(new ClearCredentialStateRequest(), null, main,
                    new CredentialManagerCallback<Void, ClearCredentialException>() {
                        /** La sesión ya está cerrada aunque no haya credenciales que limpiar. */
                        @Override public void onResult(Void result) { if (!emitter.isDisposed()) emitter.onComplete(); }
                        /** Firebase sigue cerrado si el proveedor no puede limpiar su selector. */
                        @Override public void onError(ClearCredentialException error) { if (!emitter.isDisposed()) emitter.onComplete(); }
                    });
        });
    }
}
