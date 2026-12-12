# Clases y flujos del producto 2

Se mantienen las clases del producto 1. Las reglas y el cálculo de premios continúan en `GameRules`; el producto 2 añade capacidades alrededor de cada giro.

| Clase nueva | Explicación |
| --- | --- |
| `GeoPoint` | Una posición con latitud, longitud, precisión y fecha de medida. Valida los valores y no usa Android. |
| `SpinDetails` | Une un resultado con duración, posición, referencia de calendario y estado del aviso. |
| `GameExtrasRepository` | Contrato asíncrono para consultar y guardar esos datos. |
| `AppSettings` | Guarda preferencias pequeñas, como música, efectos y ubicación. |
| `AppLanguages` | Resuelve idioma del dispositivo, selección manual y contextos traducidos. |
| `AudioController` | Observa cuándo las pantallas entran y salen y comparte el servicio de audio. |
| `AudioService` | Reproduce música y efectos, gestiona el foco y libera recursos. Sus operaciones se realizan en un HandlerThread. |
| `LocationGateway` | Solicita una posición puntual o utiliza una muy reciente. Cancela al completar o agotar el tiempo. |
| `CalendarGateway` | Consulta calendarios e inserta eventos mediante ContentResolver y RxJava. Evita duplicados con una marca por jugada y una operación sincronizada. |
| `ScreenshotStore` | Dibuja la tarjeta de victoria, comprime PNG y lo guarda en MediaStore o en la URI seleccionada. |
| `VictoryNotifications` | Crea el canal y la notificación. El PendingIntent conserva el identificador concreto de la jugada. |
| `GameExtrasCoordinator` | Coordina duración, ubicación y aviso sin depender de una Activity. |
| `VictoryPresenter` | Recupera el detalle y evita enviar resultados a una pantalla cerrada. |
| `SettingsActivity` | Muestra controles, idiomas, permisos y selección de audio. |
| `VictoryActivity` | Presenta el detalle, permite capturar la tarjeta y elegir calendario. |
| `HelpActivity` | Carga el HTML local del idioma correspondiente en un WebView restringido. |

## Clases modificadas

- `SlotApplication` crea las dependencias compartidas. Un repositorio SQLite, un controlador de audio y un grupo de dos hilos de trabajo para las tareas del dispositivo.
- `GameDatabase` migra a versión 2 con ALTER TABLE; no borra el histórico.
- `SqliteGameRepository` implementa también GameExtrasRepository. Todas las nuevas consultas y escrituras pasan por su planificador RxJava.
- `BaseActivity` aplica el idioma y añade Ajustes y Ayuda al menú.
- `GameActivity` coordina la animación con los efectos, mide su duración y muestra el botón de victoria.
- `HistoryActivity` permite abrir cada jugada.
- `SpinAdapter` formatea las fechas según el idioma efectivo de la app.

## Flujo de una victoria

1. Girar solicita una transacción: sorteo, premio, resultado y saldo se guardan juntos.
2. Empiezan los rodillos y sus sonidos. Si se activó la ubicación, se solicita una posición.
3. Al detenerse el tercer rodillo, se muestra el resultado y se guarda la duración.
4. Un trío muestra las acciones de victoria y, con permiso, una notificación.
5. La notificación o el botón abre VictoryActivity con el id de la jugada.
6. La captura y el evento de calendario se generan solo al pedirlos desde esa pantalla.

El cierre o la rotación no repiten la apuesta. Una animación interrumpida conserva el resultado de SQLite y puede no tener duración registrada. Las jugadas antiguas pueden mostrar la duración como no disponible.

## SQLite versión 2

Las tablas originales `sessions`, `player` y `spins` se conservan. `spins` incorpora `duration_ms`, `latitude`, `longitude`, `accuracy_m`, `location_at`, `calendar_event_id` y `notification_sent`. Los datos opcionales se representan con NULL; `notification_sent` comienza en 0.

La duración se guarda con COALESCE para conservar el primer valor válido. El evento del calendario se identifica con una URI propia basada en el id de la jugada para evitar duplicados al reintentar una operación.

## Selección de una melodía

1. `SettingsActivity` abre el selector de archivos de Android mediante `ACTION_OPEN_DOCUMENT`.
2. Android devuelve la URI del archivo elegido y la pantalla conserva el permiso de lectura.
3. `AppSettings` guarda esa URI. El archivo de audio permanece en su ubicación del dispositivo.
4. `AudioController` comunica el cambio al servicio compartido.
5. `AudioService` libera el reproductor anterior y prepara la nueva canción con `MediaPlayer.prepareAsync` en su hilo de audio.
6. Si el archivo ya no se puede leer, se recupera la melodía oficial y se avisa en pantalla.

Los tres archivos de `audio/` sirven para probar este recorrido. No contienen código ni se cargan automáticamente desde la carpeta de documentación. Sus fuentes y licencias están en `Melodias_y_licencias.md`.
