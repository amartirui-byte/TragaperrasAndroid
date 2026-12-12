package com.example.tragaperras.ui;

import android.Manifest;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import com.example.tragaperras.R;
import com.example.tragaperras.domain.SpinDetails;
import com.example.tragaperras.presentation.VictoryPresenter;
import com.example.tragaperras.settings.AppLanguages;
import java.io.File;
import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.Locale;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

/** Detalle de una jugada; las victorias ofrecen captura y calendario desde la misma pantalla. */
public final class VictoryActivity extends BaseActivity implements VictoryPresenter.View {
    public static final String EXTRA_SPIN_ID = "spin_id";
    private static final int SAVE_DOCUMENT = 20, CALENDAR_PERMISSION = 21, STORAGE_PERMISSION = 22;
    private final CompositeDisposable subscriptions = new CompositeDisposable();
    private VictoryPresenter presenter;
    private SpinDetails details;
    private long spinId;
    private boolean busy;

    /** El identificador procede del aviso, del botón de victoria o de una fila del histórico. */
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); setContentView(R.layout.activity_victory); configureScreen(R.string.spin_details_title);
        spinId = getIntent().getLongExtra(EXTRA_SPIN_ID, 0);
        presenter = new VictoryPresenter(app().extrasRepository(), AndroidSchedulers.mainThread());
        findViewById(R.id.capture_button).setOnClickListener(view -> chooseCaptureDestination());
        findViewById(R.id.calendar_button).setOnClickListener(view -> requestCalendar());
        findViewById(R.id.refresh_details).setOnClickListener(view -> presenter.load(spinId, this));
        findViewById(R.id.victory_back).setOnClickListener(view -> finish());
        updateControls();
    }
    /** Recarga datos que hayan terminado de guardarse mientras se abría esta pantalla. */
    @Override protected void onStart() { super.onStart(); presenter.load(spinId, this); }
    /** Desconecta el presentador cuando el detalle deja de estar visible. */
    @Override protected void onStop() { presenter.detach(); super.onStop(); }
    /** Muestra el resultado guardado, su duración y la ubicación disponible. */
    @Override public void showDetails(SpinDetails result) {
        details = result; Locale locale = AppLanguages.locale(this);
        setText(R.id.victory_heading, getString(result.isVictory() ? R.string.victory_heading : R.string.spin_details_title));
        DateFormat dates = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.MEDIUM, locale);
        setText(R.id.victory_date, getString(R.string.details_date, dates.format(new Date(result.spin.playedAt))));
        int[] views = {R.id.victory_symbol_0, R.id.victory_symbol_1, R.id.victory_symbol_2};
        int[] symbols = result.spin.getSymbols(); String[] names = getResources().getStringArray(R.array.symbol_names);
        for (int i = 0; i < views.length; i++) {
            ImageView image = findViewById(views[i]); image.setImageResource(SymbolArt.DRAWABLES[symbols[i]]);
            image.setContentDescription(names[symbols[i]]);
        }
        String net = result.spin.netChange() > 0 ? "+" + result.spin.netChange() : Integer.toString(result.spin.netChange());
        setText(R.id.victory_net, result.isVictory() ? getString(R.string.victory_net, result.spin.netChange())
                : getString(R.string.result_message, result.spin.prize, net));
        setText(R.id.victory_prize, getString(result.spin.isCommunity() ? R.string.community_origin : R.string.local_origin)
                + "\n" + getString(R.string.details_prize, result.spin.prize, result.spin.cost)
                + (result.spin.communityBonus > 0 ? "\n" + getString(R.string.community_bonus, result.spin.communityBonus) : ""));
        setText(R.id.victory_balance, getString(R.string.details_balance, result.spin.balanceAfter));
        NumberFormat number = NumberFormat.getNumberInstance(locale); number.setMaximumFractionDigits(2);
        setText(R.id.victory_duration, result.durationMs < 0 ? getString(R.string.duration_unknown)
                : getString(R.string.details_duration, number.format(result.durationMs / 1000.0)));
        if (result.location == null) setText(R.id.victory_location, getString(R.string.location_missing));
        else {
            number.setMaximumFractionDigits(5);
            setText(R.id.victory_location, getString(R.string.details_location,
                    number.format(result.location.latitude), number.format(result.location.longitude),
                    Math.round(result.location.accuracyMeters) + "", dates.format(new Date(result.location.measuredAt))));
        }
        ((Button) findViewById(R.id.calendar_button)).setText(result.calendarEventId > 0
                ? R.string.calendar_already_saved : R.string.save_calendar);
        updateControls();
    }
    /** Evita repetir conversiones de vistas en los campos de texto. */
    private void setText(int id, String value) { ((TextView) findViewById(id)).setText(value); }
    /** Deshabilita acciones repetidas durante una escritura, sin bloquear el hilo visual. */
    private void setBusy(boolean value) { busy = value; updateControls(); }
    /** Las capturas y eventos se ofrecen solamente si la jugada ganó monedas. */
    private void updateControls() {
        boolean victory = details != null && details.isVictory();
        findViewById(R.id.capture_button).setVisibility(victory ? View.VISIBLE : View.GONE);
        findViewById(R.id.calendar_button).setVisibility(victory ? View.VISIBLE : View.GONE);
        findViewById(R.id.capture_button).setEnabled(!busy);
        findViewById(R.id.calendar_button).setEnabled(!busy && details != null && details.calendarEventId == 0);
        findViewById(R.id.refresh_details).setEnabled(!busy);
        findViewById(R.id.victory_progress).setVisibility(busy ? View.VISIBLE : View.GONE);
        enableNavigation(!busy);
    }
    /** Permite guardar la captura en la galería o elegir su carpeta y nombre. */
    private void chooseCaptureDestination() {
        if (details == null || !details.isVictory() || busy) return;
        new AlertDialog.Builder(this).setTitle(R.string.capture_destination_title)
                .setItems(new String[]{getString(R.string.save_gallery), getString(R.string.save_choose_location)},
                        (dialog, which) -> {
                            if (which == 0 && Build.VERSION.SDK_INT <= 28
                                    && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                                requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, STORAGE_PERMISSION);
                            } else capture(which == 0);
                        }).show();
    }
    /** La vista se dibuja ahora; la compresión y el guardado se ejecutan en segundo plano. */
    private void capture(boolean gallery) {
        if (details == null || busy) return;
        setBusy(true);
        subscriptions.add(app().screenshots().prepare(findViewById(R.id.victory_capture), spinId)
                .observeOn(AndroidSchedulers.mainThread()).subscribe(file -> {
                    if (gallery) saveToGallery(file);
                    else {
                        setBusy(false);
                        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                                .setType("image/png").putExtra(Intent.EXTRA_TITLE, "Tragaperras-" + spinId + ".png");
                        try { startActivityForResult(intent, SAVE_DOCUMENT); }
                        catch (ActivityNotFoundException error) { toast(R.string.picker_unavailable); }
                    }
                }, this::operationFailed));
    }
    /** Publica el PNG en la colección de imágenes del dispositivo. */
    private void saveToGallery(File file) {
        subscriptions.add(app().screenshots().toGallery(file, spinId).observeOn(AndroidSchedulers.mainThread())
                .subscribe(uri -> { setBusy(false); toast(R.string.capture_saved_gallery); }, this::operationFailed));
    }
    /** Completa la escritura en la URI devuelta por el selector; cancelar no genera errores. */
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != SAVE_DOCUMENT || result != RESULT_OK || data == null || data.getData() == null) return;
        File file = app().screenshots().cachedFile(spinId);
        if (!file.isFile()) { toast(R.string.capture_missing); return; }
        setBusy(true);
        subscriptions.add(app().screenshots().toDocument(file, data.getData()).observeOn(AndroidSchedulers.mainThread())
                .subscribe(uri -> { setBusy(false); toast(R.string.capture_saved); }, this::operationFailed));
    }
    /** Explica los permisos en el momento de usar el calendario. */
    private void requestCalendar() {
        if (busy || details == null || !details.isVictory()) return;
        if (hasCalendarPermission()) { chooseCalendar(); return; }
        new AlertDialog.Builder(this).setMessage(R.string.calendar_permission).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.understood, (dialog, which) -> requestPermissions(new String[]{
                        Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR}, CALENDAR_PERMISSION)).show();
    }
    /** Comprueba lectura para elegir destino y escritura para insertar el evento. */
    private boolean hasCalendarPermission() {
        return checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED;
    }
    /** Carga en segundo plano los calendarios disponibles y muestra la lista. */
    private void chooseCalendar() {
        setBusy(true);
        subscriptions.add(app().calendar().calendars().observeOn(AndroidSchedulers.mainThread()).subscribe(calendars -> {
            setBusy(false);
            if (calendars.isEmpty()) {
                new AlertDialog.Builder(this).setMessage(R.string.calendar_missing).setPositiveButton(R.string.understood, null).show();
                return;
            }
            String[] names = new String[calendars.size()];
            for (int i = 0; i < calendars.size(); i++) names[i] = calendars.get(i).name;
            new AlertDialog.Builder(this).setTitle(R.string.calendar_choose).setItems(names,
                    (dialog, which) -> saveCalendar(calendars.get(which).id)).show();
        }, this::operationFailed));
    }
    /** Guarda el evento mediante ContentResolver y después su identificador en SQLite. */
    private void saveCalendar(long calendarId) {
        if (busy || details == null) return;
        setBusy(true);
        subscriptions.add(app().calendar().save(details, calendarId)
                .flatMapCompletable(id -> app().extrasRepository().saveCalendarEvent(spinId, id)).cache()
                .observeOn(AndroidSchedulers.mainThread()).subscribe(() -> {
                    setBusy(false); toast(R.string.calendar_saved); presenter.load(spinId, this);
                }, this::operationFailed));
    }
    /** Reanuda la acción si se ha concedido el permiso solicitado. */
    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] grants) {
        super.onRequestPermissionsResult(request, permissions, grants);
        if (request == CALENDAR_PERMISSION && hasCalendarPermission()) chooseCalendar();
        else if (request == STORAGE_PERMISSION && grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED) capture(true);
        else if (request == CALENDAR_PERMISSION || request == STORAGE_PERMISSION) toast(R.string.permission_denied);
    }
    /** Devuelve el control a la pantalla y muestra el fallo de una función adicional. */
    private void operationFailed(Throwable error) { setBusy(false); showError(error); }
    /** Muestra una confirmación breve usando el idioma de la aplicación. */
    private void toast(int text) { Toast.makeText(this, text, Toast.LENGTH_LONG).show(); }
    /** Libera observadores; las escrituras ya iniciadas terminan en sus componentes de datos. */
    @Override protected void onDestroy() { subscriptions.clear(); presenter.detach(); super.onDestroy(); }
}
