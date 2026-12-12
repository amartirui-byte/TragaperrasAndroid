# Requisitos del producto 3

La referencia es el enunciado facilitado. Las imágenes antiguas de la rúbrica no están disponibles para verificar criterios adicionales.

| Requisito | Implementación | Comprobación pendiente |
| --- | --- | --- |
| Nueva versión a partir del producto 2 | Versión 0.3; conserva Java/XML, rodillos, audio, capturas, calendario, notificaciones, ubicación y dos idiomas. | Regresión en móvil. |
| Firebase y Google | Firebase Auth, Credential Manager y Cloud Firestore. | Crear proyecto, publicar reglas e iniciar sesión con Google real. |
| Almacenar y recuperar top ten | Perfil por UID, máximo saldo histórico, consulta ordenada y limitada a diez. | Ver dos cuentas reales; la consulta y las reglas ya tienen pruebas locales. |
| Premio común | Bote único; cada giro aporta una moneda de su coste; tres gemas lo ganan. | Ver actualización entre dispositivos y una victoria real. |
| Analizar Moshi/Gson y Retrofit | Comparativa en `Analisis_Moshi_Gson_Retrofit.md`; uso de Gson y Retrofit. | Explicar la elección en la presentación. |
| Una llamada REST a Firebase como mínimo | `FirestoreRestApi.topTen`: POST a `documents:runQuery` con token Firebase. | Ejecutar la llamada desde la app conectada al proyecto real. |
| Vídeo | Guion y lista de comprobaciones preparados. | Grabar y añadir enlace. |
| Memoria y repositorio | Memoria editable/PDF y estructura de entrega. | Revisar autoevaluación y completar enlace del repositorio FP JE UOC. |

El multijugador se interpreta según lo pedido: cuentas independientes que comparten ranking y premio común. No se añaden salas, turnos entre rivales ni partidas simultáneas en una misma máquina porque el enunciado no los solicita.

La entrega todavía necesita la configuración real de Firebase, las pruebas en dispositivos y el vídeo. No se considera completamente validada solo porque compile.
