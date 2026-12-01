package com.example.tragaperras;

import android.app.Application;
import com.example.tragaperras.data.SqliteGameRepository;
import com.example.tragaperras.domain.GameRepository;
import com.example.tragaperras.domain.GameExtrasRepository;
import com.example.tragaperras.audio.AudioController;
import com.example.tragaperras.device.*;
import com.example.tragaperras.settings.AppSettings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Mantiene un repositorio compartido durante la vida de la aplicación. */
public final class SlotApplication extends Application {
    private SqliteGameRepository repository;
    private AppSettings settings;
    private AudioController audio;
    private LocationGateway location;
    private CalendarGateway calendar;
    private ScreenshotStore screenshots;
    private VictoryNotifications notifications;
    private GameExtrasCoordinator extras;
    private Scheduler deviceIo;

    /** Construye las dependencias; todavía no abre ni consulta SQLite. */
    @Override public void onCreate() {
        super.onCreate(); repository = new SqliteGameRepository(this);
        // Dos trabajadores compartidos evitan crear un hilo por captura, calendario o ubicación.
        ExecutorService executor = Executors.newFixedThreadPool(2);
        deviceIo = Schedulers.from(executor); settings = new AppSettings(this);
        location = new LocationGateway(this, executor, deviceIo);
        calendar = new CalendarGateway(this, deviceIo); screenshots = new ScreenshotStore(this, deviceIo);
        notifications = new VictoryNotifications(this);
        extras = new GameExtrasCoordinator(repository, location, notifications, settings);
        audio = new AudioController(this);
    }

    /** Entrega el contrato de datos para inyectarlo en los presentadores. */
    public GameRepository repository() { return repository; }
    /** Acceso al contrato de datos adicionales del producto 2. */
    public GameExtrasRepository extrasRepository() { return repository; }
    /** Preferencias de audio, ubicación y notificaciones. */
    public AppSettings settings() { return settings; }
    /** Control compartido del servicio de sonido. */
    public AudioController audio() { return audio; }
    /** Acceso puntual a la ubicación del dispositivo. */
    public LocationGateway location() { return location; }
    /** Operaciones asíncronas con el calendario. */
    public CalendarGateway calendar() { return calendar; }
    /** Guardado de capturas de victoria. */
    public ScreenshotStore screenshots() { return screenshots; }
    /** Comprobación y envío de avisos de victoria. */
    public VictoryNotifications notifications() { return notifications; }
    /** Coordinación de datos opcionales de cada giro. */
    public GameExtrasCoordinator extras() { return extras; }
    /** Planificador de operaciones de documentos y del dispositivo. */
    public Scheduler deviceIo() { return deviceIo; }
}
