# Clases y carpetas del producto 3

La estructura mantiene el modelo de los productos anteriores: **XML dibuja**, **Activities conectan controles**, **presentadores coordinan** y **repositorios trabajan con datos**. Las reglas del juego son Java independiente de Android. Las explicaciones de los componentes del producto 2 siguen en `../producto2/Clases_y_flujos.md`.

## Carpetas

| Ruta | Contenido |
| --- | --- |
| `app/src/main/java/com/example/tragaperras/domain` | Modelos y contratos independientes de Android; incluye las reglas del bote. |
| `…/community` | Acceso Google, adaptadores Firebase, REST y recuperación de operaciones. |
| `…/data` | SQLite; versión 3 y copia de recibos online. |
| `…/presentation` | Estado y acciones de las pantallas. |
| `…/ui` | Activities, rodillos Canvas, navegación y mensajes traducidos. |
| `app/src/main/res/layout` | Diseños XML; se añade `activity_community.xml`. |
| `app/src/main/res/values` y `values-en` | Textos de comunidad en español e inglés. |
| `app/src/main/assets/help` | Ayuda HTML actualizada, accesible mediante WebView. |
| `app/src/test` | Pruebas Java de reglas, JSON y presentadores. |
| `firebase` | Reglas, configuración del emulador y pruebas del backend. No forma parte del APK. |
| `tools` | Comprobación reproducible de las sentencias de migración SQLite. |
| `docs/producto3` | Memoria, análisis, pruebas y configuración. Editar estos documentos no cambia el juego. |

## Nuevas clases

| Clase | Qué hace |
| --- | --- |
| `CommunityRules` | Calcula la aportación y el premio del bote; valida el alias y los límites. |
| `CommunityPlayer` | Representa alias, saldo, récord, sesión y última jugada de una cuenta. |
| `CommunitySpin` | Recibo confirmado por Firebase, con su identificador y premio del bote. |
| `RankingEntry` | Una fila del ranking: UID, alias y mejor saldo. |
| `SharedPot` | Estado del bote, último ganador e indicación de caché. |
| `CommunityException` | Distingue configuración, cuenta, conexión, permisos y datos incorrectos. |
| `CommunityRepository` | Contrato del perfil, clasificación y bote. |
| `GoogleAccount` | Credential Manager obtiene la credencial Google; Firebase Auth crea y mantiene la sesión. También cierra sesión. |
| `FirebaseTasks` | Espera tareas de Firebase fuera del hilo visual, establece un límite y traduce errores. |
| `FirebaseCommunityRepository` | Crea perfiles, modifica alias y confirma giros o reinicios mediante transacciones. Escucha el bote. |
| `PendingOperationStore` | Guarda el UUID y símbolos antes de enviar una operación. Los conserva por UID hasta confirmar Firebase y SQLite. |
| `CommunityGameRepository` | Adapta el juego online a `GameRepository`; permite reutilizar `GamePresenter` y `GameActivity`. |
| `FirestoreRestApi` | Declara con Retrofit el endpoint de consulta del top diez. |
| `RankingJson` | Modelos de petición/respuesta y validación del JSON tipado de Firestore. |
| `RankingRestClient` | Ejecuta y cancela la llamada HTTPS, adjunta el token y renueva una vez tras HTTP 401. |
| `CommunityPresenter` | Coordina lecturas y cambios de cuenta, sin dibujar ni conocer Activities. |
| `CommunityActivity` | Conecta botones y muestra perfil, ranking y bote; abre Google y la partida online. |
| `CommunityErrors` | Asocia los motivos de error con mensajes traducidos. |

## Cambios en clases existentes

`SlotApplication` crea los servicios compartidos y entrega el repositorio adecuado. `MainActivity` y `BaseActivity` añaden la entrada a Comunidad. `GameActivity` lee el modo del Intent y reutiliza los mismos rodillos y funciones del producto 2. El modelo `SpinResult` añade el origen y el premio del bote; `SpinAdapter` y `VictoryActivity` los muestran.

`GameDatabase` migra a la versión 3. `SqliteGameRepository` importa recibos sin tocar el registro `player`, que sigue perteneciendo al modo local. Un índice único sobre UID e identificador evita duplicar una jugada importada. `community_sessions` relaciona las sesiones remotas con las filas locales.

## Recorrido de un giro online

1. `GamePresenter` bloquea nuevas pulsaciones y pide un giro a `CommunityGameRepository`.
2. `PendingOperationStore` guarda un UUID y tres símbolos sorteados con `SecureRandom`. Si ya existe un giro pendiente, recupera esos mismos datos.
3. La transacción lee el recibo, perfil y bote. Si el recibo ya existe, devuelve el original sin volver a cobrar.
4. `CommunityRules` calcula el premio. Firestore valida y escribe saldo, bote y recibo de manera atómica.
5. Si otra jugada cambió los datos, se vuelven a leer y se conserva el mismo UUID y combinación. Los reintentos están limitados.
6. SQLite importa el recibo. Solo entonces se retira la operación pendiente y se animan los rodillos.
7. Audio, ubicación, duración, notificación, captura y calendario utilizan los componentes existentes del producto 2.

El sorteo se realiza antes de la animación. Pulsar Parar no cambia el resultado.

## Recuperación y límites

Un límite de espera no demuestra que una escritura haya fallado: el servidor podría confirmarla después. Por eso se conserva la operación pendiente. Al reabrir el juego se busca el mismo recibo. Cerrar sesión no borra lo pendiente de esa cuenta.

Una instalación nueva recupera el saldo y el último giro de la cuenta. El histórico local contiene las jugadas del dispositivo y los recibos importados; no descarga todos los giros de otros dispositivos.

Las reglas verifican autorización, estructura, operaciones atómicas y aritmética. **No demuestran que un cliente modificado haya sorteado de forma honesta.** El prototipo usa monedas virtuales y no implementa apuestas reales. Un juego competitivo publicado necesitaría generar los resultados en un backend de confianza.

## Modelo de datos

| Documento o tabla | Datos principales | Lectura |
| --- | --- | --- |
| Firestore `players/{uid}` | Alias, monedas, mejor saldo, sesión, total de giros, identificadores de operación y fecha del servidor. | Miembros autenticados; las consultas de lista tienen límite diez. |
| Firestore `players/{uid}/operations/{uuid}` | Tipo, símbolos, coste, premio normal, bote, saldos y fecha del servidor. | Solo su propietario. No se pueden modificar ni borrar desde la app. |
| Firestore `shared/pot` | Monedas, número de premios, último ganador y última operación. | Miembros autenticados. |
| SQLite `player` | Saldo y partida del modo local. | Dispositivo. |
| SQLite `spins` | Histórico, duración, ubicación y origen de la jugada. | Dispositivo. |
| SQLite `community_sessions` | Correspondencia UID/sesión remota/sesión local. | Dispositivo. |

Firebase Authentication administra la información de la cuenta Google. La colección pública `players` no guarda correo, nombre real de Google, fotos ni coordenadas. El usuario elige su alias.
