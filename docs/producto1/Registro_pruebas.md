# Registro de comprobaciones

## Resultados disponibles

| Fecha | Comprobación | Resultado y alcance |
| --- | --- | --- |
| 02/10/2026 | Compilación de depuración | APK generado con JDK 17 y SDK 35. |
| 02/10/2026 | Pruebas unitarias | 14 superadas: 8 de reglas y modelos y 6 del presentador. |
| 02/10/2026 | Android Lint | 0 errores y 16 avisos. No es una prueba de ejecución. |
| 01/11/2026 | Primera ejecución y juego | El juego arrancó y permitió jugar tras configurar el emulador. Falta registrar cada caso manual por separado. |
| 01/11/2026 | Revisión documental | Cambios limitados al Manifest comentado, README y documentos; se comprueba la equivalencia de los elementos XML del Manifest y la integridad del ZIP. |

Este registro recoge las comprobaciones de la versión 0.1. Los casos siguientes están pendientes de registrar en Android.

## Casos manuales

| ID | Acción | Resultado esperado | Estado |
| --- | --- | --- | --- |
| P01 | Crear una nueva partida | Saldo de 100 monedas. | Pendiente de registrar |
| P02 | Girar y esperar | Tres rodillos en movimiento y parada automática escalonada. | Pendiente de registrar |
| P03 | Girar y pulsar Parar | Frenada adelantada y una sola jugada guardada. | Pendiente de registrar |
| P04 | Comprobar una pareja exacta | Premio 10; saldo final igual al anterior al giro. | Pendiente de registrar |
| P05 | Comprobar un trío | Premio 100; saldo final anterior más 90. | Pendiente de registrar |
| P06 | Comprobar tres distintos | Premio 0; saldo final anterior menos 10. | Pendiente de registrar |
| P07 | Consultar histórico y mejores | Fecha, combinación y saldo coherentes; mejores por ganancia neta. | Pendiente de registrar |
| P08 | Cerrar y reabrir | Misma sesión, saldo e histórico. | Pendiente de registrar |
| P09 | Empezar otra partida | Saldo 100 e histórico anterior conservado. | Pendiente de registrar |
| P10 | Pulsar Girar varias veces seguidas | Una sola apuesta durante cada giro aceptado. | Pendiente de registrar |
| P11 | Rotar o enviar al fondo durante un giro | Estado persistido coherente, sin doble cargo. | Pendiente de registrar |
| P12 | Llegar a menos de 10 monedas | Girar desactivado y opción de nueva partida accesible. | Pendiente de registrar |
| P13 | Usar horizontal y texto ampliado | Botones accesibles y contenido legible o desplazable. | Pendiente de registrar |

Para cada caso, anotar fecha, dispositivo/API, resultado, saldo antes y después si corresponde, e incidencia o captura. Los premios aparecen por azar; anotar las combinaciones obtenidas durante la prueba.
