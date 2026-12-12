package com.example.tragaperras.ui;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import com.example.tragaperras.R;
import com.example.tragaperras.domain.*;
import com.example.tragaperras.presentation.CommunityPresenter;
import java.util.List;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

/** Pantalla de acceso, perfil público, clasificación y bote de la comunidad. */
public final class CommunityActivity extends BaseActivity implements CommunityPresenter.View {
    private final CompositeDisposable actions = new CompositeDisposable();
    private CommunityPresenter presenter;
    private boolean configured, signedIn, loading, actionRunning;
    private CommunityPlayer profile;

    /** Conecta el diseño XML con el presentador y con el selector de cuentas de Android. */
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_community); configureScreen(R.string.community_title);
        presenter = new CommunityPresenter(app().community(), AndroidSchedulers.mainThread());
        findViewById(R.id.community_login).setOnClickListener(v -> login());
        findViewById(R.id.community_logout).setOnClickListener(v -> logout());
        findViewById(R.id.community_save).setOnClickListener(v -> presenter.saveAlias(((EditText) findViewById(R.id.community_alias)).getText().toString()));
        findViewById(R.id.community_refresh).setOnClickListener(v -> presenter.refresh());
        findViewById(R.id.community_play).setOnClickListener(v -> openGame());
        findViewById(R.id.community_reset).setOnClickListener(v -> confirmReset());
    }
    /** Recupera saldo y clasificación al volver del juego. */
    @Override protected void onStart() { super.onStart(); presenter.attach(this); }
    /** El selector de Google puede tapar la Activity: su acceso no se cancela aquí. */
    @Override protected void onStop() { presenter.detach(); super.onStop(); }
    /** Cancela acciones visuales si Android destruye esta pantalla. */
    @Override protected void onDestroy() { actions.clear(); super.onDestroy(); }
    /** Abre el selector y utiliza la sesión Firebase resultante. */
    private void login() {
        actionRunning = true; controls();
        actions.add(app().googleAccount().signIn(this).observeOn(AndroidSchedulers.mainThread())
                .subscribe(uid -> { actionRunning = false; controls(); }, this::actionFailed));
    }
    /** Cierra la cuenta y limpia cualquier dato que estuviera visible. */
    private void logout() {
        actionRunning = true; controls();
        actions.add(app().googleAccount().signOut().observeOn(AndroidSchedulers.mainThread())
                .subscribe(() -> { actionRunning = false; controls(); }, this::actionFailed));
    }
    /** Abre los mismos rodillos con el repositorio online. */
    private void openGame() { startActivity(new Intent(this, GameActivity.class).putExtra(GameActivity.EXTRA_COMMUNITY, true)); }
    /** Explica que el récord se conserva antes de reiniciar el saldo de la cuenta. */
    private void confirmReset() {
        new AlertDialog.Builder(this).setTitle(R.string.new_game).setMessage(R.string.community_reset_message)
                .setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.new_game, (dialog, which) -> {
                    actionRunning = true; controls();
                    actions.add(app().communityGame().startNewSession().observeOn(AndroidSchedulers.mainThread())
                            .subscribe(player -> { actionRunning = false; controls(); openGame(); }, this::actionFailed));
                }).show();
    }
    /** Recupera los controles tras cancelar Google o fallar una escritura. */
    private void actionFailed(Throwable error) {
        actionRunning = false; controls();
        if (!(error instanceof CommunityException) || ((CommunityException) error).reason != CommunityException.Reason.CANCELLED) showError(error);
    }
    /** Elimina perfil y ranking anteriores antes de mostrar otra sesión. */
    @Override public void session(String uid, boolean ready) {
        configured = ready; signedIn = !uid.isEmpty(); profile = null;
        ((EditText) findViewById(R.id.community_alias)).setText("");
        text(R.id.community_status, getString(!ready ? R.string.community_unconfigured : signedIn ? R.string.community_connected : R.string.community_intro));
        text(R.id.community_balance, getString(R.string.community_profile_needed));
        text(R.id.community_ranking, getString(R.string.community_loading));
        text(R.id.community_pot, getString(R.string.community_loading));
        findViewById(R.id.community_members).setVisibility(signedIn ? View.VISIBLE : View.GONE); controls();
    }
    /** Muestra el alias elegido por la persona y las monedas exclusivas de su cuenta. */
    @Override public void player(CommunityPlayer value) {
        profile = value;
        if (value != null) {
            ((EditText) findViewById(R.id.community_alias)).setText(value.name);
            text(R.id.community_balance, getString(R.string.community_balance, value.coins, value.bestCoins));
        }
        controls();
    }
    /** Representa las posiciones devueltas por el backend, también cuando hay menos de diez personas. */
    @Override public void ranking(List<RankingEntry> rows) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            RankingEntry entry = rows.get(i);
            if (i > 0) result.append('\n');
            result.append(getString(R.string.community_ranking_row, i + 1, entry.name, entry.bestCoins));
        }
        text(R.id.community_ranking, rows.isEmpty() ? getString(R.string.community_ranking_empty) : result.toString());
    }
    /** Distingue el bote en directo de un último valor guardado sin conexión. */
    @Override public void pot(SharedPot value) {
        text(R.id.community_pot, getString(R.string.community_pot_amount, value.coins)
                + "\n" + getString(value.fromCache ? R.string.community_cached : R.string.community_live)
                + (value.lastWinner.isEmpty() ? "" : "\n" + getString(R.string.community_last_winner, value.lastWinner, value.lastAward)));
    }
    /** Cambia el indicador de carga y las acciones disponibles. */
    @Override public void busy(boolean value) { loading = value; controls(); }
    /** Evita abrir dos selectores de cuenta o empezar una partida sin un perfil confirmado. */
    private void controls() {
        boolean idle = !loading && !actionRunning;
        findViewById(R.id.community_login).setVisibility(!signedIn ? View.VISIBLE : View.GONE);
        // Sin configuración de Firebase se muestra el aviso de Comunidad y sigue disponible el modo local.
        findViewById(R.id.community_login).setEnabled(configured && idle);
        findViewById(R.id.community_logout).setEnabled(idle);
        findViewById(R.id.community_save).setEnabled(signedIn && idle);
        findViewById(R.id.community_alias).setEnabled(idle);
        findViewById(R.id.community_refresh).setEnabled(signedIn && idle);
        findViewById(R.id.community_play).setEnabled(profile != null && idle);
        findViewById(R.id.community_reset).setEnabled(profile != null && idle);
        findViewById(R.id.community_progress).setVisibility(idle ? View.GONE : View.VISIBLE);
        enableNavigation(!actionRunning);
    }
    /** Escribe texto traducido en una vista del diseño. */
    private void text(int id, String value) { ((TextView) findViewById(id)).setText(value); }
}
