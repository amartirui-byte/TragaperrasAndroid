# Requisitos del producto 1

Versión 0.1

La aplicación es una tragaperras Android de un jugador con monedas virtuales. Una partida es una sesión con varias jugadas; cada pulsación aceptada de Girar crea una jugada. La puntuación usada para ordenar las mejores es el premio menos el coste del giro.

| ID | Función | Criterio de aceptación |
| --- | --- | --- |
| RF01 | Bienvenida y continuidad | Mostrar iniciar o continuar según exista una sesión y mostrar su saldo cuando exista. |
| RF02 | Nueva partida | Asignar 100 monedas, cerrar la sesión anterior y conservar las jugadas registradas. |
| RF03 | Navegación | Acceder a Inicio, Histórico y Cómo se juega desde la barra de acción. |
| RF04 | Sorteo | Obtener tres símbolos independientes entre cinco posibles al aceptar un giro. |
| RF05 | Coste y premios | Cobrar 10; añadir 100 por trío, 10 por pareja exacta o 0 por tres distintos. |
| RF06 | Animación | Desplazar los tres rodillos y detenerlos de forma escalonada en el resultado guardado. |
| RF07 | Parada | Adelantar la frenada al pulsar Parar y frenar automáticamente si no se pulsa. |
| RF08 | Saldo insuficiente | Desactivar Girar con menos de 10 monedas y permitir iniciar una nueva partida. |
| RF09 | Guardado local | Guardar sesión, fecha, símbolos, coste, premio y saldos en SQLite. |
| RF10 | Recuperación | Recuperar la sesión y el saldo guardados al volver a abrir la aplicación. |
| RF11 | Histórico y mejores | Mostrar las jugadas recientes primero y las tres mejores por ganancia neta en Inicio, con fecha. |
| RF12 | Control de operaciones | Bloquear nuevas apuestas durante el guardado y el giro; informar de errores de datos. |
| RF13 | Salir | Permitir volver al inicio y cerrar la app conservando sus datos locales. |

## Condiciones técnicas

- Java y XML con Android SDK oficial; compilación y destino API 35, instalación desde API 24.
- MVP y capas separadas: interfaz, presentadores, dominio y datos.
- SQLite local para sesiones, saldo e histórico; datos privados de la aplicación.
- RxJava para las consultas y escrituras; RxAndroid para recibir los resultados en el hilo de la interfaz.
- Dibujos vectoriales en recursos estáticos; Canvas y ValueAnimator para los rodillos.
- Contenido desplazable, tamaños relativos y una altura de rodillo específica para horizontal.
- Comentarios explicativos en español, README y documentación de análisis y diseño.

## Reglas concretas

Saldo inicial: 100. Coste del giro: 10. Cinco símbolos equiprobables e independientes. Tres iguales: premio bruto 100 y cambio neto +90. Exactamente dos iguales en cualquier posición: premio 10 y cambio neto 0. Tres distintos: premio 0 y cambio neto -10. El trío no acumula el premio de pareja.

Parar solo cambia el momento de la frenada. El resultado y el saldo se guardan juntos antes de animarlos. El juego no utiliza dinero real y funciona sin conexión.

## Trazabilidad

RF01-03: MainActivity, BaseActivity y HomePresenter. RF04-05: GameRules. RF06-07: GameActivity y ReelView. RF08 y RF12: GamePresenter. RF09-10: SqliteGameRepository y GameDatabase. RF11: HomePresenter, HistoryPresenter y SpinAdapter. RF13: MainActivity, GameActivity y el repositorio.

Los criterios describen el comportamiento implementado. El estado de las comprobaciones figura en Registro_pruebas.md.
