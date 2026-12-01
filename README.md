# Tragaperras Android — Producto 2

Aplicación nativa de Android con Java, XML, SQLite y RxJava. Esta versión amplía el producto 1 con funciones multimedia y del dispositivo. El código está comentado en español y separa reglas, acceso a datos, servicios y pantallas.

## Abrir y ejecutar

1. Descomprime el proyecto y abre en Android Studio la carpeta que contiene `settings.gradle`.
2. Utiliza Android SDK Platform 35 y Build Tools 35.0.0. En Gradle JDK selecciona **JVM 21**. Si Android Studio muestra el aviso de incompatibilidad entre Gradle 8.13 y JVM 25, pulsa **Use JVM 21**. El código de la aplicación utiliza Java 17.
3. Sincroniza Gradle, selecciona el módulo `app` y el emulador o móvil, y pulsa Run.
4. La aplicación se puede instalar desde Android 7 (API 24). La primera sincronización necesita Internet; el juego y su ayuda funcionan sin conexión.

Para actualizar una instalación del producto 1, utiliza Android Studio en el mismo equipo y conserva su clave de depuración. Se mantiene `com.example.tragaperras`, se aumenta `versionCode` a 2 y SQLite migra de 1 a 2 sin borrar datos. No desinstales la app ni borres sus datos si quieres conservar monedas e histórico. Si Android rechaza la instalación por una firma distinta, compila con la clave original antes de continuar.

Guarda una copia de tu proyecto anterior antes de sustituir archivos. La documentación del producto 1 se conserva en `docs/producto1`. La del producto 2 está en `docs/producto2`.

## Reglas

Se empieza con 100 monedas virtuales y cada giro cuesta 10. El resultado se sortea al pulsar Girar. Parar adelanta la frenada, sin cambiar el sorteo.

| Combinación | Premio bruto | Cambio real de saldo |
| --- | ---: | ---: |
| Tres símbolos iguales | 100 | +90 |
| Exactamente dos iguales | 10 | 0 |
| Tres distintos | 0 | −10 |

Una **victoria** es una jugada con ganancia neta positiva: el trío. Una pareja recupera la apuesta. Si no quedan 10 monedas, se puede empezar otra partida. Nueva partida reinicia el saldo y conserva el histórico.

## Funciones del producto 2

| Función | Cómo utilizarla |
| --- | --- |
| Música | Interruptor en Ajustes o botón en la partida. Incluye una melodía; permite elegir audio del dispositivo. |
| Efectos | Interruptor propio para el giro, la parada de cada rodillo y la victoria. |
| Foco de audio | Pausa durante pérdidas de foco y al salir de la app. Reanuda al recuperar foco transitorio o volver a la aplicación. |
| Capturas | Tras un trío, Ver victoria y guardarla → Guardar captura. Se puede elegir galería o carpeta y nombre con el selector de Android. |
| Calendario | En el detalle de una victoria, elegir calendario y guardar. Usa la fecha y hora del giro, con duración mínima del evento de un minuto. |
| Notificaciones | Se ofrecen al conseguir la primera victoria; también se activan en Ajustes. Al tocar el aviso se abre esa jugada con su duración. |
| Ubicación | Activar Guardar ubicación de las jugadas en Ajustes. Se solicita una posición al girar y se guarda en SQLite. |
| Ayuda | Menú → Ayuda. WebView local en español o inglés. |
| Idiomas | Menú → Ajustes → Idioma. Automático, español o inglés. |
| Histórico | Tocar una fila abre su detalle, con duración y ubicación cuando existen. |

Las jugadas antiguas o interrumpidas pueden no tener duración. La duración corresponde al tiempo de la animación y no influye en el premio. Las coordenadas pueden tardar hasta 12 segundos; pulsa Actualizar datos para consultarlas de nuevo.

## Melodías para probar la selección de audio

He incluido tres alternativas de estilo arcade en `docs/producto2/audio/`. Las fichas de OpenGameArt las publican bajo **CC0 1.0** y se conservan sus autores y fuentes.

| Melodía | Autor | Formato | Duración aproximada | Descarga dentro del proyecto |
| --- | --- | --- | --- | --- |
| [Amusement Park Stage](https://opengameart.org/content/amusement-park-stage) | MintoDog | MP3 | 1:04 | [01_Amusement_Park_Stage.mp3](docs/producto2/audio/01_Amusement_Park_Stage.mp3) |
| [Select Amusement Park](https://opengameart.org/content/8bit-action-stage-select) | MintoDog | MP3 | 0:33 | [02_Select_Amusement_Park.mp3](docs/producto2/audio/02_Select_Amusement_Park.mp3) |
| [Arcade Background Music](https://opengameart.org/content/arcade-background-music) | aqrezes | WAV | 1:24 | [03_Arcade_Background_Music.wav](docs/producto2/audio/03_Arcade_Background_Music.wav) |

Para probarlas, arrastra un archivo al emulador y comprueba que aparece en Descargas. Después abre **Tragaperras → Ajustes**, activa la música y elige el archivo desde el selector de Android. En un móvil, puedes copiarlo por USB. Repite el proceso con las otras canciones y comprueba que la selección se mantiene al reiniciar.

Estos audios se incluyen como recursos de la documentación. La música que suena por defecto sigue siendo `app/src/main/res/raw/official_theme.wav`; las alternativas se seleccionan desde el dispositivo y no aumentan el tamaño del APK. La aplicación utiliza una canción de fondo general.

Los pasos completos, las fuentes y las condiciones de uso están en [Melodías y licencias](docs/producto2/Melodias_y_licencias.md). La reproducción de cada archivo en Android está pendiente de comprobación.

## Permisos y compatibilidad

| Permiso | Cuándo se solicita | Si no se concede |
| --- | --- | --- |
| Ubicación aproximada o precisa | Al activar su opción en Ajustes. | Se juega sin guardar coordenadas. |
| Leer y escribir calendario | Al guardar una victoria. | No se añade el evento; la victoria sigue en SQLite. |
| Notificaciones desde Android 13 | Primera victoria o Ajustes. | El resultado continúa disponible dentro de la app. |
| Almacenamiento hasta Android 9 | Al guardar en la galería. | Se puede usar Elegir carpeta y nombre. |

La selección de audio y el guardado mediante el selector utilizan permisos sobre una URI concreta. No se solicita acceso a toda la biblioteca ni ubicación en segundo plano. Debe existir un calendario escribible para guardar eventos. La función de galería de Android 10 o posterior usa MediaStore sin un permiso general de almacenamiento.

## Organización del código

| Carpeta | Responsabilidad |
| --- | --- |
| `domain` | Reglas y objetos Java independientes de Android; contratos de repositorios. |
| `data` | SQLite, migración y consultas mediante RxJava. |
| `presentation` | Coordina datos y estado visual mediante interfaces de vista. |
| `ui` | Activities, enlaces con XML, Canvas, permisos y selectores nativos. |
| `audio` | Servicio enlazado, foco, MediaPlayer, SoundPool y ciclo de vida. |
| `device` | Adaptadores de calendario, ubicación, capturas y notificaciones. |
| `settings` | Preferencias y cambio de idioma. |
| `res/layout` | Diseños de las pantallas. |
| `res/values` y `res/values-en` | Textos y traducción inglesa. |
| `res/raw` | Melodía oficial y efectos originales en WAV. |
| `assets/help` | Ayuda HTML bilingüe y sin conexión. |
| `src/test` | Pruebas unitarias de reglas y presentadores. |

Consulta `docs/producto2/Clases_y_flujos.md` para ver las nuevas clases y sus relaciones.

## Concurrencia y datos

- SQLite utiliza un único ejecutor que serializa consultas y transacciones, mediante RxJava.
- `AudioService` utiliza un `HandlerThread` y `prepareAsync`; una Activity no prepara audio por su cuenta. Es un servicio enlazado que se libera al salir.
- Capturas y calendario comparten dos hilos de trabajo. La captura de la vista se realiza en el hilo visual; la compresión y la escritura, en segundo plano.
- La ubicación es puntual, con cancelación y límite de tiempo; puede reutilizar una medida de menos de 30 segundos.
- La pérdida permanente del foco detiene el audio hasta una nueva interacción o regreso. La app no intenta quitarle el foco continuamente a otra aplicación.
- La migración añade columnas opcionales a `spins`; no elimina ni recrea las tablas del producto 1.

## Verificación

Comprobación automática disponible: compilación de depuración correcta, 18 pruebas unitarias superadas y análisis Android Lint con 0 errores y 36 avisos. Los avisos se refieren principalmente a plurales, compatibilidad de versiones y fondos superpuestos. Las pruebas de las funciones del dispositivo siguen pendientes.

Pruebas que requieren Android: audio real, llamadas/alarma, permisos, selección de archivos, MediaStore, calendario, notificaciones, GPS, recreación de pantallas y actualización de una instalación anterior. El registro de comprobaciones está en `docs/producto2/Pruebas_y_video.md`. El registro se completará después de ejecutar cada caso.

```bash
# Compila, ejecuta las pruebas unitarias y analiza problemas de Android.
./gradlew testDebugUnitTest assembleDebug lintDebug
```

En Windows se utiliza `gradlew.bat` en lugar de `./gradlew`.

## Entrega

La memoria editable y su PDF están en `docs/producto2`. Antes de entregar, revisa el texto y la autoevaluación, completa las pruebas en tu dispositivo y añade los enlaces reales de GitHub y del vídeo. Los archivos de enlaces pendientes están en `docs/producto2/entrega`.

El repositorio debe incluir el proyecto de Android Studio. El ZIP del aula contendrá la memoria, el enlace al repositorio indicado por el aula y el vídeo o su enlace. El enunciado no exige Firebase ni funciones multijugador en este producto.

## Recursos y licencias

La melodía oficial y los efectos de `res/raw` se han sintetizado para este proyecto. Las tres melodías externas se encuentran en `docs/producto2/audio/` y se acompañan de sus créditos y licencia CC0. Los dibujos son recursos vectoriales del juego. Se conserva `GRADLE-LICENSE.txt`, correspondiente al Gradle Wrapper.

- [Foco de audio](https://developer.android.com/media/optimize/audio-focus)
- [Servicios enlazados](https://developer.android.com/develop/background-work/services/bound-services)
- [Calendario](https://developer.android.com/identity/providers/calendar-provider)
- [Imágenes y MediaStore](https://developer.android.com/training/data-storage/shared/media)
- [Selector de documentos](https://developer.android.com/training/data-storage/shared/documents-files)
- [Idiomas de la aplicación](https://developer.android.com/guide/topics/resources/app-languages)
- [Contenido local en WebView](https://developer.android.com/develop/ui/views/layout/webapps/load-local-content)
- [LocationManager](https://developer.android.com/reference/android/location/LocationManager)
- [RxJava](https://github.com/ReactiveX/RxJava) y [RxAndroid](https://github.com/ReactiveX/RxAndroid)

Versión de la aplicación: 0.2.
