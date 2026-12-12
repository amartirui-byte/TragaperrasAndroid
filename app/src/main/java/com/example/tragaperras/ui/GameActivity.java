package com.example.tragaperras.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import com.example.tragaperras.R;
import com.example.tragaperras.domain.*;
import com.example.tragaperras.presentation.GamePresenter;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;

/** Conecta la pantalla de juego con el presentador, las animaciones y las funciones del dispositivo. */
public final class GameActivity extends BaseActivity implements GamePresenter.View {
    public static final String EXTRA_COMMUNITY = "community_game";
    private GamePresenter presenter;
    private final ReelView[] reels = new ReelView[3];
    private final Handler animationClock = new Handler(Looper.getMainLooper());
    private Button spinButton, stopButton, leaveButton;
    private TextView balance, message;
    private int stoppedReels;
    private long spinStartedAt, lastVictoryId;
    private static final int NOTIFICATION_PERMISSION = 41;

    /** Localiza las vistas del XML y conecta los botones a su comportamiento. */
    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState); setContentView(R.layout.activity_game); configureScreen(R.string.app_name);
        boolean online = getIntent().getBooleanExtra(EXTRA_COMMUNITY, false);
        if (online) setTitle(R.string.community_game_title);
        presenter = new GamePresenter(online ? app().communityGame() : repository(), AndroidSchedulers.mainThread());
        reels[0] = findViewById(R.id.reel_one); reels[1] = findViewById(R.id.reel_two); reels[2] = findViewById(R.id.reel_three);
        balance = findViewById(R.id.game_coins); message = findViewById(R.id.result_message);
        spinButton = findViewById(R.id.spin_button); stopButton = findViewById(R.id.stop_button); leaveButton = findViewById(R.id.leave_button);
        ((TextView) findViewById(R.id.spin_cost)).setText(getString(R.string.spin_cost, GameRules.SPIN_COST));
        spinButton.setOnClickListener(view -> presenter.spin());
        stopButton.setOnClickListener(view -> presenter.stop());
        leaveButton.setOnClickListener(view -> finish());
        findViewById(R.id.victory_button).setOnClickListener(view -> startActivity(new Intent(this, VictoryActivity.class)
                .putExtra(VictoryActivity.EXTRA_SPIN_ID, lastVictoryId)));
        findViewById(R.id.music_toggle).setOnClickListener(view -> {
            app().settings().setMusicEnabled(!app().settings().musicEnabled()); app().audio().refresh(); updateMusicButton();
        });
        if (savedInstanceState != null) lastVictoryId = savedInstanceState.getLong("last_victory", 0);
    }

    /** Recupera el estado guardado al abrir la pantalla o volver desde segundo plano. */
    @Override protected void onStart() { super.onStart(); presenter.attach(this); updateMusicButton(); }

    /** Cancela animaciones visuales; el resultado ya confirmado permanece en SQLite. */
    @Override protected void onStop() {
        animationClock.removeCallbacksAndMessages(null);
        for (ReelView reel : reels) reel.cancelAnimation();
        app().audio().finishReels(false);
        presenter.detach(); super.onStop();
    }

    /** Aplica las acciones permitidas sin decidir las reglas del juego. */
    @Override public void controls(boolean canSpin, boolean canStop, boolean canLeave) {
        spinButton.setEnabled(canSpin); stopButton.setEnabled(canStop); leaveButton.setEnabled(canLeave);
        enableNavigation(canLeave);
        findViewById(R.id.victory_button).setEnabled(canLeave);
    }

    /** Restaura saldo y última combinación después de una reapertura o rotación. */
    @Override public void showPlayer(PlayerSnapshot player) {
        if (!player.hasSession()) { finish(); return; }
        balance.setText(getString(R.string.coins_amount, player.coins));
        int[] symbols = player.lastSpin == null ? new int[]{0, 3, 4} : player.lastSpin.getSymbols();
        for (int i = 0; i < reels.length; i++) reels[i].setSymbol(symbols[i]);
        message.setText(player.coins < GameRules.SPIN_COST ? R.string.no_coins : R.string.ready_message);
        lastVictoryId = player.lastSpin != null && player.lastSpin.netChange() > 0 ? player.lastSpin.id : 0;
        findViewById(R.id.victory_button).setVisibility(lastVictoryId > 0 ? View.VISIBLE : View.GONE);
    }

    /** Desplaza los tres rodillos y programa la detención automática si no se pulsa Parar. */
    @Override public void startReels(SpinResult result) {
        balance.setText(getString(R.string.coins_amount, result.balanceAfterCost()));
        message.setText(R.string.spinning_message);
        findViewById(R.id.victory_button).setVisibility(View.GONE);
        spinStartedAt = SystemClock.elapsedRealtime(); app().audio().startReels(); app().extras().captureLocation(result.id);
        for (ReelView reel : reels) reel.startSpinning();
        animationClock.postDelayed(() -> presenter.stop(), 2400);
    }

    /** Frena cada rodillo con distinta duración para que se detengan uno tras otro. */
    @Override public void stopReels(int[] symbols) {
        animationClock.removeCallbacksAndMessages(null); stoppedReels = 0;
        for (int i = 0; i < reels.length; i++) reels[i].stopAt(symbols[i], 650 + i * 250L, this::oneReelStopped);
    }

    /** Notifica al presentador únicamente cuando los tres rodillos están detenidos. */
    private void oneReelStopped() {
        app().audio().stopOneReel();
        stoppedReels++;
        if (stoppedReels == reels.length) presenter.animationFinished();
    }

    /** Muestra el premio y el cambio neto, que ya se calcularon fuera de la vista. */
    @Override public void showResult(SpinResult result) {
        balance.setText(getString(R.string.coins_amount, result.balanceAfter));
        String net = result.netChange() > 0 ? "+" + result.netChange() : Integer.toString(result.netChange());
        message.setText(getString(R.string.result_message, result.prize, net)
                + (result.communityBonus > 0 ? "\n" + getString(R.string.community_bonus, result.communityBonus) : "")
                + (result.balanceAfter < GameRules.SPIN_COST ? "\n" + getString(R.string.no_coins) : ""));
        boolean victory = result.netChange() > 0;
        app().audio().finishReels(victory);
        app().extras().complete(result.id, Math.max(0, SystemClock.elapsedRealtime() - spinStartedAt));
        lastVictoryId = victory ? result.id : 0;
        findViewById(R.id.victory_button).setVisibility(victory ? View.VISIBLE : View.GONE);
        if (victory) askNotificationPermission();
    }

    /** Solicita permiso para notificar la primera victoria y recuerda la respuesta. */
    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33 || app().settings().notificationAsked() || !app().settings().notificationsEnabled()
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return;
        app().settings().setNotificationAsked();
        new AlertDialog.Builder(this).setTitle(R.string.victory_title).setMessage(R.string.notifications_permission_explanation)
                .setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.allow_notifications,
                        (dialog, which) -> requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION)).show();
    }

    /** Publica la victoria pendiente únicamente si se concedió el permiso. */
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants);
        if (request == NOTIFICATION_PERMISSION && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED && lastVictoryId > 0) {
            app().extras().notifyVictory(lastVictoryId);
        }
    }

    /** Mantiene un botón de música accesible directamente en la pantalla de juego. */
    private void updateMusicButton() {
        ((Button) findViewById(R.id.music_toggle)).setText(app().settings().musicEnabled() ? R.string.mute_music : R.string.enable_music);
    }

    /** Conserva la victoria pendiente si Android recrea la pantalla durante una petición de permiso. */
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putLong("last_victory", lastVictoryId); super.onSaveInstanceState(out);
    }

    /** Evita interrumpir la navegación interna antes de terminar la representación de la jugada. */
    @Override public void onBackPressed() {
        if (presenter.canLeave()) super.onBackPressed();
        else Toast.makeText(this, R.string.wait_for_reels, Toast.LENGTH_SHORT).show();
    }
}
