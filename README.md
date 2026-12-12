# Tragaperras Android — Producto 3

Juego de azar nativo para Android Studio, escrito en Java y XML, con SQLite y RxJava. Esta versión conserva las funciones del producto 2 y añade Google, Firebase, un top diez y un premio común. Las funciones están comentadas en español y la interfaz está separada de reglas y acceso a datos.

**Estado:** he probado el acceso con Google en el emulador Android conectado a Cloud Firestore. Tras alternar dos cuentas, las dos mostraron la misma clasificación y un bote de 102 monedas confirmado por el servidor. Las capturas están en la página 7 de la memoria.

## Abrir en Android Studio

1. Descomprime y abre la carpeta `TragaperrasAndroid`, que contiene `settings.gradle`.
2. Selecciona **Gradle JVM 21**. El código utiliza Java 17; Gradle Wrapper es 8.13 y Android Gradle Plugin 8.13.2.
3. Instala Android SDK Platform **35** y Build Tools **35.0.0**. La app admite Android 7 (API 24) o posterior.
4. Sincroniza Gradle, selecciona el módulo `app`, elige móvil/emulador y pulsa **Run**.
5. Para conectar Comunidad, sigue [Configurar Firebase](docs/producto3/Configurar_Firebase.md). El archivo real debe ir en `app/google-services.json`.

Conserva una copia del producto 2. Para actualizar la app sin perder datos, utiliza el mismo paquete y certificado de depuración de tu ordenador. No desinstales ni borres datos. `versionCode` sube a **3** y SQLite migra de las versiones 1 o 2 a la 3.

La primera sincronización necesita Internet. El modo local sigue funcionando sin conexión; los giros comunitarios requieren el servidor.

## Reglas y modalidades

Se empieza con 100 monedas virtuales. Cada giro cuesta 10. Girar sortea los símbolos y Parar adelanta la frenada sin cambiar el resultado.

| Combinación | Premio normal | Cambio neto local |
| --- | ---: | ---: |
| Tres iguales | 100 | +90 |
| Exactamente dos iguales | 10 | 0 |
| Tres diferentes | 0 | −10 |

Una victoria tiene ganancia neta positiva. Las capturas, el calendario y las notificaciones se ofrecen en esas jugadas.

En **Comunidad** cada cuenta Google tiene otro saldo, separado del local. Cada giro aporta **una moneda de su coste de diez** al bote común. **Tres gemas** ganan el premio normal de 100 más el bote, incluida la aportación actual, y dejan el bote a cero. El bote inicial es 100 y solo se crea una vez. Por ejemplo, con 100 monedas y bote 100, tres gemas dejan un saldo de **291**: 100 − 10 + 100 + 101.

El ranking ordena el **mejor saldo histórico por cuenta**, no el total de premios ni el número de victorias. Se piden como máximo diez perfiles. Los empates conservan el orden del servidor. Nueva partida online restablece cien monedas, conserva el récord y no reinicia el bote. El modo local y el online no transfieren monedas entre sí.

## Cómo utilizar Comunidad

1. Entra desde el botón de bienvenida o el menú.
2. Inicia sesión con Google y guarda un alias público de 3 a 24 caracteres.
3. Consulta saldo, récord, bote y clasificación; pulsa Jugar en comunidad.
4. Vuelve a Comunidad para ver los cambios. El bote se escucha en directo; el ranking se recarga al entrar o al pulsar Actualizar clasificación y saldo.
5. En un único emulador, pulsa **Cerrar sesión** y entra con otra cuenta de Google. Cambiar solo el alias mantiene la misma cuenta. Para ver el bote en directo en dos pantallas, abre la aplicación en dos dispositivos conectados al mismo proyecto.

No se publica el correo en la clasificación. Firebase Authentication administra la cuenta Google; Firestore guarda el alias elegido, estadísticas y recibos. Ubicación y capturas no se envían a Firebase. Un calendario del dispositivo puede sincronizar sus eventos por su cuenta.

## Qué se conserva del producto 2

| Función | Acceso |
| --- | --- |
| Música activable y audio del dispositivo | Ajustes y botón de música en la partida. |
| Efectos y animación de tres rodillos | Girar y Parar; Canvas y servicio de audio. |
| Gestión de llamada/alarma | Foco de audio y ciclo de vida de la aplicación. |
| Captura de victoria | Detalle de la victoria → galería o selector de carpeta. |
| Calendario | Detalle de la victoria → seleccionar calendario y guardar. |
| Notificación | Aviso de victoria que abre su detalle, con permiso cuando corresponde. |
| Ubicación | Activación opcional en Ajustes; guardado local en SQLite. |
| Ayuda WebView | Menú → Ayuda, disponible sin Internet. |
| Español e inglés | Ajustes → Idioma; incluye los nuevos textos de Comunidad. |

El histórico distingue jugadas locales y comunitarias. Al entrar en otra instalación se recuperan el saldo online y el último giro; no se descarga todo el historial remoto. Los giros interrumpidos pueden no tener duración registrada. Los permisos siguen solicitándose al usar cada función.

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

## Organización

| Carpeta | Responsabilidad |
| --- | --- |
| `domain` | Reglas, modelos Java y contratos de datos. |
| `community` | Google, Firestore, Retrofit, Gson y recuperación de operaciones. |
| `data` | SQLite y migraciones mediante RxJava. |
| `presentation` | Estado y acciones de pantallas, con interfaces de vista. |
| `ui` | Activities, rodillos, navegación y selectores Android. |
| `audio`, `device`, `settings` | Servicios y funciones del producto 2. |
| `res/layout`, `res/values`, `res/values-en` | Diseños, textos y traducciones. |
| `assets/help` | Ayuda HTML local. |
| `firebase` | Reglas y pruebas del backend; no se empaqueta en el APK. |
| `tools` | Comprobación del SQL de migración. |
| `docs` | Documentación de los tres productos; no modifica el juego. |

Las responsabilidades de cada clase se explican en [Clases y flujos](docs/producto3/Clases_y_flujos.md). Las memorias anteriores se conservan como documentación de sus versiones.

## Firebase, REST y concurrencia

Se utiliza **Cloud Firestore**, junto con Firebase Auth y Credential Manager. El top diez ejecuta realmente una llamada **Retrofit** a `documents:runQuery`; **Gson** convierte el JSON tipado. La comparación con Moshi está en [Análisis de bibliotecas](docs/producto3/Analisis_Moshi_Gson_Retrofit.md).

El acceso al backend y a SQLite se realiza fuera del hilo visual. Cada giro guarda un UUID y símbolos antes de enviarse. Firestore confirma perfil, bote y recibo en una transacción. Después se importa el recibo en SQLite mediante un índice único. Si se pierde la respuesta o se cierra la pantalla, se recupera el mismo identificador; no se cobra una segunda apuesta. Los cambios de cuenta cancelan las respuestas visuales anteriores.

Las reglas exigen Google, limitan los cambios de datos y comprueban coste, símbolos, premios y aportaciones. **El sorteo se genera en el cliente:** un cliente manipulado podría elegir símbolos válidos y las reglas no detectarían esa manipulación. Es un prototipo académico de monedas virtuales; un sistema competitivo necesitaría sorteo autorizado por un servidor. No se utiliza dinero real.

Esta copia para GitHub excluye `app/google-services.json`. Si ya tienes la app conectada a Firebase, conserva el archivo de tu instalación. En una instalación nueva, sigue la guía de configuración para utilizar Comunidad. Sin el archivo, la partida local sigue disponible.

## Verificación

[Validacion.json](docs/producto3/Validacion.json) recoge 39 pruebas Java, 21 de Firestore en el emulador local y 5 de migración SQLite. Por separado, he comprobado en Android el acceso con Google, el cambio de cuenta, las dos posiciones de la clasificación y la lectura del bote compartido.

```powershell
# Desde la raíz, en Windows: compila y comprueba la parte Android.
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
# Comprueba los SQL si tienes Python instalado.
python tools/check_sqlite_migration.py
# Desde firebase/: prueba las reglas localmente, sin proyecto real.
npm ci
npm test
```

En macOS/Linux se utiliza `./gradlew` en lugar de `gradlew.bat`. Las pruebas de Firestore necesitan Node.js 22 o posterior y Java 21; no son necesarios para abrir la app en Android Studio. El [registro de pruebas y guion de vídeo](docs/producto3/Pruebas_y_video.md) diferencia lo verificado de lo pendiente.

## Documentación y entrega

- [Memoria editable](docs/producto3/Memoria_Producto3.docx) y [PDF](docs/producto3/Memoria_Producto3.pdf).
- [Requisitos y estado](docs/producto3/Requisitos.md).
- [Configuración de Firebase](docs/producto3/Configurar_Firebase.md).
- [Clases y flujos](docs/producto3/Clases_y_flujos.md) y [diagrama de clases](docs/producto3/Arquitectura.mmd).
- [Análisis de Moshi, Gson y Retrofit](docs/producto3/Analisis_Moshi_Gson_Retrofit.md).
- [Pruebas, vídeo y Git](docs/producto3/Pruebas_y_video.md).

Para entregar, graba la demostración, completa los enlaces de `docs/producto3/entrega` y sube el contenido del proyecto a la rama `producto-3` del repositorio FP JE UOC. El ZIP del aula contiene la memoria en PDF, el enlace al repositorio y el vídeo o su enlace.

## Recursos y licencias

Se mantienen las melodías externas con sus créditos CC0, la melodía y efectos sintetizados del proyecto, los recursos vectoriales y `GRADLE-LICENSE.txt`. Las bibliotecas conservan sus licencias propias. Consulta las fuentes adicionales en la memoria y en el análisis de bibliotecas.

- [Firebase Google en Android](https://firebase.google.com/docs/auth/android/google-signin)
- [Transacciones de Firestore](https://firebase.google.com/docs/firestore/manage-data/transactions)
- [Reglas de Firestore](https://firebase.google.com/docs/firestore/security/rules-conditions)
- [Firestore REST](https://firebase.google.com/docs/firestore/use-rest-api)
- [Pruebas de reglas](https://firebase.google.com/docs/rules/unit-tests)
- [Retrofit](https://github.com/square/retrofit), [Gson](https://github.com/google/gson) y [Moshi](https://github.com/square/moshi)

Versión de la aplicación: **0.3**.
