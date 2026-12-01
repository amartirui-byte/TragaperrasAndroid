package com.example.tragaperras.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import com.example.tragaperras.R;
import com.example.tragaperras.settings.AppLanguages;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

/** Presenta preferencias y solicitudes de permisos; el audio se ejecuta en su servicio. */
public final class SettingsActivity extends BaseActivity {
    private static final int PICK_MUSIC = 10, LOCATION_PERMISSION = 11, NOTIFICATION_PERMISSION = 12;
    private final CompositeDisposable subscriptions = new CompositeDisposable();
    private Switch music, effects, location, notifications;
    private boolean rendering;

    /** Relaciona los controles XML con preferencias y acciones nativas. */
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_settings); configureScreen(R.string.settings_title);
        music = findViewById(R.id.music_switch); effects = findViewById(R.id.effects_switch);
        location = findViewById(R.id.location_switch); notifications = findViewById(R.id.notification_switch);
        music.setOnCheckedChangeListener((button, checked) -> {
            if (!rendering) { app().settings().setMusicEnabled(checked); app().audio().refresh(); }
        });
        effects.setOnCheckedChangeListener((button, checked) -> {
            if (!rendering) { app().settings().setEffectsEnabled(checked); app().audio().refresh(); }
        });
        location.setOnCheckedChangeListener((button, checked) -> {
            if (rendering) return;
            if (checked && !app().location().hasPermission()) requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, LOCATION_PERMISSION);
            else app().settings().setLocationEnabled(checked);
        });
        notifications.setOnCheckedChangeListener((button, checked) -> {
            if (rendering) return;
            app().settings().setNotificationsEnabled(checked);
            if (checked && Build.VERSION.SDK_INT >= 33
                    && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                app().settings().setNotificationAsked();
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, NOTIFICATION_PERMISSION);
            } else if (checked && !app().notifications().allowed()) openSystemSettings();
        });
        findViewById(R.id.choose_music).setOnClickListener(view -> chooseMusic());
        findViewById(R.id.official_music).setOnClickListener(view -> changeMusic("", ""));
        findViewById(R.id.language_button).setOnClickListener(view -> chooseLanguage());
        findViewById(R.id.system_settings).setOnClickListener(view -> openSystemSettings());
        findViewById(R.id.settings_back).setOnClickListener(view -> finish());
        render();
    }
    /** Refleja cambios de permisos realizados en los ajustes de Android. */
    @Override protected void onResume() { super.onResume(); render(); }
    /** Actualiza los controles sin volver a disparar sus acciones. */
    private void render() {
        if (music == null) return;
        rendering = true;
        music.setChecked(app().settings().musicEnabled()); effects.setChecked(app().settings().effectsEnabled());
        location.setChecked(app().settings().locationEnabled() && app().location().hasPermission());
        notifications.setChecked(app().settings().notificationsEnabled() && app().notifications().allowed());
        String title = app().settings().musicUri().isEmpty() ? getString(R.string.music_official) : app().settings().musicName();
        ((TextView) findViewById(R.id.music_name)).setText(getString(R.string.music_track, title));
        String language = AppLanguages.selected(this);
        ((Button) findViewById(R.id.language_button)).setText(language.equals("es") ? R.string.language_spanish
                : language.equals("en") ? R.string.language_english : R.string.language_system);
        rendering = false;
    }
    /** El selector entrega acceso solamente al audio elegido, sin leer toda la biblioteca. */
    private void chooseMusic() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*").addCategory(Intent.CATEGORY_OPENABLE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(intent, PICK_MUSIC); }
        catch (ActivityNotFoundException error) { Toast.makeText(this, R.string.picker_unavailable, Toast.LENGTH_LONG).show(); }
    }
    /** Conserva el permiso persistente y consulta el nombre del archivo en un hilo de trabajo. */
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK_MUSIC || result != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try { getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION); }
        catch (SecurityException error) { Toast.makeText(this, R.string.music_access_error, Toast.LENGTH_LONG).show(); return; }
        subscriptions.add(Single.fromCallable(() -> {
            try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
                return cursor != null && cursor.moveToFirst() ? cursor.getString(0) : getString(R.string.music_official);
            }
        }).subscribeOn(app().deviceIo()).observeOn(AndroidSchedulers.mainThread())
                .subscribe(name -> changeMusic(uri.toString(), name), this::showError));
    }
    /** Actualiza el audio y libera el permiso del documento anterior, si se sustituyó. */
    private void changeMusic(String uri, String name) {
        String previous = app().settings().musicUri(); app().settings().setMusic(uri, name);
        app().audio().refresh(); render();
        if (!previous.isEmpty() && !previous.equals(uri)) {
            try { getContentResolver().releasePersistableUriPermission(Uri.parse(previous), Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch (SecurityException ignored) { /* El proveedor pudo revocar el permiso anteriormente. */ }
        }
    }
    /** Permite español, inglés o selección automática según el dispositivo. */
    private void chooseLanguage() {
        String[] tags = {"", "es", "en"}; String selection = AppLanguages.selected(this);
        int checked = selection.equals("es") ? 1 : selection.equals("en") ? 2 : 0;
        new AlertDialog.Builder(this).setTitle(R.string.language_label).setSingleChoiceItems(new String[]{
                getString(R.string.language_system), getString(R.string.language_spanish), getString(R.string.language_english)},
                checked, (dialog, which) -> {
                    dialog.dismiss(); AppLanguages.select(this, tags[which]);
                    if (Build.VERSION.SDK_INT < 33) recreate();
                }).setNegativeButton(R.string.cancel, null).show();
    }
    /** Abre la ficha propia de la app para recuperar permisos denegados de forma permanente. */
    private void openSystemSettings() {
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
    }
    /** Mantiene apagada una función cuyo permiso no se haya concedido. */
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants);
        boolean allowed;
        if (request == LOCATION_PERMISSION) {
            allowed = app().location().hasPermission(); app().settings().setLocationEnabled(allowed);
        } else if (request == NOTIFICATION_PERMISSION) {
            allowed = app().notifications().allowed(); app().settings().setNotificationsEnabled(allowed);
        } else return;
        if (!allowed) Toast.makeText(this, R.string.permission_denied, Toast.LENGTH_LONG).show();
        render();
    }
    /** Evita entregar consultas pendientes a una pantalla destruida. */
    @Override protected void onDestroy() { subscriptions.clear(); super.onDestroy(); }
}
