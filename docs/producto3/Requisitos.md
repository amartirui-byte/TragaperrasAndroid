# Producto 3: requisitos y resultados

| Requisito | Implementación | Comprobación |
| --- | --- | --- |
| Ampliación del producto 2 | La versión 0.3 conserva las partidas locales, los rodillos, las funciones multimedia y los textos en español e inglés. | La app arranca en el emulador. Queda probar la actualización sobre una instalación del producto 2. |
| Acceso con Google | Credential Manager y Firebase Authentication. | He utilizado dos cuentas, cerrando la primera sesión antes de abrir la segunda. |
| Diez mejores puntuaciones | Firestore guarda el récord de cada cuenta. El servidor ordena los perfiles por `bestCoins` de mayor a menor, con un límite de diez. | La lista mostró dos perfiles empatados a 100 monedas. El límite se aplica a la consulta; la prueba manual se hizo con dos participantes. |
| Premio común | Cada giro aporta una de las diez monedas que cuesta. Tres gemas reparten el bote y el premio del trío. | Ambos perfiles vieron 102 monedas confirmadas por el servidor. El reparto y las jugadas simultáneas se probaron en el emulador local de Firestore. |
| Análisis de las bibliotecas | Comparación de Moshi, Gson y Retrofit. | Decisión documentada en [Análisis de bibliotecas](Analisis_Moshi_Gson_Retrofit.md). |
| Llamada REST a Firebase | `FirestoreRestApi.topTen` envía un POST a `documents:runQuery` con Retrofit. Gson procesa la respuesta. | La aplicación conectada a Firebase mostró los dos alias en «Los diez mejores». |
| Vídeo | Demostración del juego en Android. | Secuencia en [Pruebas y vídeo](Pruebas_y_video.md). Queda grabarla. |
| Memoria y repositorio | Memoria de nueve páginas en Word y PDF. | Capturas en el apartado 6.1. Falta completar los enlaces de entrega. |

La prueba manual se hizo por turnos en un único emulador Android. La prueba automática de concurrencia utiliza el emulador de Firestore y cuentas de prueba, sin intervenir en los datos de las partidas reales.
