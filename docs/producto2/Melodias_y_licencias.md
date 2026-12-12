# Melodías y licencias

He reunido tres melodías de estilo arcade para probar la selección de música del dispositivo. Están en la carpeta `audio/`, junto a este documento. Son recursos externos y se conservan los nombres de sus autores.

| Melodía | Autor | Formato | Duración aproximada | Archivo |
| --- | --- | --- | --- | --- |
| [Amusement Park Stage](https://opengameart.org/content/amusement-park-stage) | MintoDog | MP3 | 1:04 | [01_Amusement_Park_Stage.mp3](audio/01_Amusement_Park_Stage.mp3) |
| [Select Amusement Park](https://opengameart.org/content/8bit-action-stage-select) | MintoDog | MP3 | 0:33 | [02_Select_Amusement_Park.mp3](audio/02_Select_Amusement_Park.mp3) |
| [Arcade Background Music](https://opengameart.org/content/arcade-background-music) | aqrezes | WAV | 1:24 | [03_Arcade_Background_Music.wav](audio/03_Arcade_Background_Music.wav) |

## Uso en el juego

Las tres melodías permiten comparar alternativas para el fondo musical. Amusement Park Stage y Arcade Background Music encajan con la partida; Select Amusement Park es una opción más corta para probar otro ambiente. La versión actual permite seleccionar una canción como fondo general: no asigna automáticamente una canción distinta a cada pantalla.

La melodía oficial incluida en `app/src/main/res/raw/official_theme.wav` y los efectos del juego siguen siendo los recursos sintetizados del proyecto. Los tres archivos de esta carpeta se distribuyen como material de prueba y no se incorporan al APK. Para escucharlos en la aplicación hay que copiarlos al dispositivo y elegirlos en Ajustes.

## Probarlos en el emulador

1. Descomprimir el proyecto y localizar `docs/producto2/audio/`.
2. Iniciar el emulador de Android Studio y arrastrar un archivo MP3 o WAV a su pantalla. Normalmente se copia a Descargas. Comprobar que aparece con la aplicación Archivos.
3. Abrir Tragaperras → menú → Ajustes, activar la música y pulsar la opción para elegir un archivo de audio.
4. En el selector de Android, abrir Descargas y seleccionar la melodía. Si aparece la vista de archivos recientes, abrir el menú lateral para localizar Descargas.
5. Volver a la partida y comprobar que suena. Cerrar y abrir la app para comprobar que conserva la selección.
6. Repetir con las otras melodías y probar el interruptor de música, el cambio de aplicación y una interrupción de audio. Anotar los resultados en `Pruebas_y_video.md`.

En un móvil físico se pueden copiar los archivos a Descargas por USB y seleccionarlos de la misma forma. Para elegir audio se utiliza el selector de Android y un permiso sobre el archivo concreto.

## Licencia y créditos

Las fichas originales de OpenGameArt publican las tres obras bajo **CC0 1.0**. Esta dedicación permite copiar, modificar y distribuir el audio, también dentro de un juego. No exige atribución, pero aquí se conservan los créditos y las fuentes para identificar el material utilizado.

Los audios se distribuyen completos, sin recortes ni conversiones. Solo se han cambiado sus nombres de archivo para ordenarlos. La autoría de las composiciones corresponde a MintoDog y aqrezes.

- [CC0 1.0 — explicación en español](https://creativecommons.org/publicdomain/zero/1.0/deed.es)
- [CC0 1.0 — texto legal](https://creativecommons.org/publicdomain/zero/1.0/legalcode)

## Estado de las comprobaciones

Se han comprobado el formato, la duración y la lectura completa de los tres archivos de audio. La selección y reproducción dentro de Android, la recuperación de la canción al reiniciar y las interrupciones por llamadas o alarmas quedan pendientes de comprobar en el emulador o móvil.
