# Pruebas y vídeo del producto 2

## Comprobaciones disponibles

| Comprobación | Resultado | Alcance |
| --- | --- | --- |
| Compilación de depuración | Correcta | Generación del APK de la versión 0.2. |
| Pruebas unitarias | 18 superadas | 8 de reglas, 6 de GamePresenter y 4 de VictoryPresenter. |
| Android Lint | 0 errores y 36 avisos | Los avisos se concentran en plurales, compatibilidad y fondos superpuestos. |
| Migración SQL de 1 a 2 | Correcta sobre datos de prueba | Conserva los datos anteriores; falta probar la actualización real en Android. |
| Recursos de idioma | Mismas claves en español e inglés | Falta comprobar los textos en las pantallas. |
| Tres melodías externas | Formatos y duración comprobados; lectura completa sin errores | Falta seleccionar y reproducir cada archivo desde la app. |

La compilación y las pruebas automáticas corresponden a la implementación de la versión 0.2. Esta revisión actualiza comentarios, documentos y recursos de audio de la documentación. Las comprobaciones de dispositivo siguen pendientes.

## Preparación

- Conservar una instalación del producto 1 con un saldo y varias jugadas conocidos.
- Abrir este proyecto con Android Studio en el mismo equipo y compilar con la misma clave de depuración.
- Copiar los tres audios de `audio/` a Descargas del emulador o móvil. Los pasos están en `Melodias_y_licencias.md`. Preparar también un calendario que permita escribir.
- Activar la ubicación del dispositivo. En el emulador, configurar una posición desde sus controles ampliados.
- Elegir en Ajustes si se permite guardar la ubicación y recibir notificaciones.

## Registro

Anotar dispositivo, versión de Android, resultado observado e incidencias al ejecutar cada caso.

| Prueba | Resultado esperado | Estado |
| --- | --- | --- |
| Actualizar producto 1 a 2 | Mismo saldo e histórico; no pide borrar datos. | Pendiente |
| Música oficial | Suena al entrar; interruptor y botón la silencian. | Pendiente |
| Amusement Park Stage | Se selecciona el MP3, suena y sigue elegido al reiniciar. | Pendiente |
| Select Amusement Park | Se selecciona el MP3, suena y sigue elegido al reiniciar. | Pendiente |
| Arcade Background Music | Se selecciona el WAV, suena y sigue elegido al reiniciar. | Pendiente |
| Audio eliminado o permiso revocado | Vuelve a la melodía oficial y avisa sin cerrar la app. | Pendiente |
| Efectos y animación | Sonido de giro, tres paradas y sonido de victoria; interruptor independiente. | Pendiente |
| Cambiar de app y bloquear pantalla | El audio se detiene; vuelve al regresar cuando se obtiene foco. | Pendiente |
| Llamada y alarma | Pausa durante la interrupción y reanuda al recuperar el foco. | Pendiente |
| Otra app de música | No mezcla audio tras perder el foco; vuelve al recuperar foco transitorio o regresar a la app. | Pendiente |
| Pareja y trío | Pareja conserva saldo; trío gana 90 y habilita acciones de victoria. | Pendiente |
| Captura en galería | PNG visible en Imágenes/Tragaperras. | Pendiente |
| Captura con selector | Permite elegir nombre y carpeta; cancelar no falla. | Pendiente |
| Rotar durante el selector | El archivo temporal se recupera y se guarda la victoria correcta. | Pendiente |
| Calendario | Inserta en el calendario elegido con fecha y hora del giro. | Pendiente |
| Repetir guardado de calendario | No crea un segundo evento de la misma jugada. | Pendiente |
| Sin calendario o permiso | Mensaje comprensible y juego utilizable. | Pendiente |
| Notificación permitida | Icono de la app y enlace a la jugada correcta con duración. | Pendiente |
| Notificación denegada | Se puede jugar y abrir la victoria desde la app. | Pendiente |
| Abrir un aviso antiguo | Muestra esa jugada, aunque existan giros más recientes. | Pendiente |
| Ubicación precisa y aproximada | Guarda coordenadas, precisión y momento de la medida en SQLite. | Pendiente |
| GPS desactivado o permiso denegado | El giro continúa y las coordenadas quedan sin registrar. | Pendiente |
| Español e inglés | Traduce pantallas, avisos, ayuda y eventos nuevos. | Pendiente |
| Idioma del dispositivo | Sigue el idioma del móvil y permite volver a selección automática. | Pendiente |
| Ayuda sin conexión | WebView legible, ajustable y accesible desde el menú. | Pendiente |
| Cierre durante el giro y reapertura | Conserva resultado y saldo, sin cobrar otro giro. | Pendiente |
| API 24–28 y API 33–35 | Respeta los distintos permisos y funciones disponibles. | Pendiente |

## Guion del vídeo

1. Mostrar la pantalla inicial y explicar que se continúa el producto 1.
2. Abrir Ajustes, activar y desactivar música y efectos, y seleccionar una de las melodías incluidas.
3. Jugar y mostrar la animación con sonido; cambiar de app para comprobar la pausa y el regreso.
4. Mostrar una victoria real y abrir su detalle con la duración.
5. Guardar una captura, abrir la galería y mostrar el PNG. Mostrar también el selector de carpeta.
6. Guardar la victoria en un calendario y comprobar fecha y hora.
7. Abrir una notificación y comprobar que muestra la misma jugada.
8. Con permiso de ubicación, consultar las coordenadas en el detalle o en Database Inspector.
9. Cambiar a inglés, abrir la ayuda y volver al idioma del dispositivo.
10. Explicar la separación de capas y el uso de servicio, hilos y RxJava.

El resultado del juego es aleatorio. Para mostrar una victoria se puede utilizar una jugada real ya guardada en el histórico; para el aviso, debe obtenerse una nueva victoria con notificaciones habilitadas.

## Antes de entregar

Revisar la memoria y su autoevaluación después de las pruebas. Publicar el proyecto en el repositorio indicado por el aula, completar los archivos de enlaces y añadir el vídeo o su enlace.
