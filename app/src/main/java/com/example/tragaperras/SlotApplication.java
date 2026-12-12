package com.example.tragaperras;

import android.app.Application;
import com.example.tragaperras.data.SqliteGameRepository;
import com.example.tragaperras.domain.GameRepository;
import com.example.tragaperras.domain.GameExtrasRepository;
import com.example.tragaperras.audio.AudioController;
import com.example.tragaperras.device.*;
import com.example.tragaperras.community.*;
import com.example.tragaperras.settings.AppSettings;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Crea y comparte el repositorio, los ajustes y los servicios que utilizan las pantallas. */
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
    private GoogleAccount googleAccount;
    private FirebaseCommunityRepository community;

    /** Prepara los componentes compartidos al iniciar la aplicación. */
    @Override public void onCreate() {
        super.onCreate(); repository = new SqliteGameRepository(this);
        // Las tareas del dispositivo comparten dos hilos de trabajo.
        ExecutorService executor = Executors.newFixedThreadPool(2);
        deviceIo = Schedulers.from(executor); settings = new AppSettings(this);
        location = new LocationGateway(this, executor, deviceIo);
        calendar = new CalendarGateway(this, deviceIo); screenshots = new ScreenshotStore(this, deviceIo);
        notifications = new VictoryNotifications(this);
        extras = new GameExtrasCoordinator(repository, location, notifications, settings);
        audio = new AudioController(this);
        googleAccount = new GoogleAccount(this);
        community = new FirebaseCommunityRepository(this, googleAccount);
    }

    /** Devuelve el repositorio que utilizan los presentadores. */
    public GameRepository repository() { return repository; }
    /** Devuelve el repositorio de duración, ubicación y datos de las victorias. */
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
    /** Devuelve el planificador de las tareas del dispositivo. */
    public Scheduler deviceIo() { return deviceIo; }
    /** Selector de Google y cierre de la sesión Firebase. */
    public GoogleAccount googleAccount() { return googleAccount; }
    /** Datos del perfil, clasificación REST y bote compartido. */
    public FirebaseCommunityRepository community() { return community; }
    /** Nueva conexión del juego a la cuenta que esté activa en este momento. */
    public GameRepository communityGame() { return new CommunityGameRepository(community, repository); }
}
