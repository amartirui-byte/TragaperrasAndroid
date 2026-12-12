# Elección de bibliotecas para la comunicación

## Función de cada biblioteca

Retrofit define llamadas HTTP mediante una interfaz Java. Gson y Moshi convierten JSON en objetos y viceversa. Por tanto, Retrofit no sustituye a Gson/Moshi: trabaja con un convertidor de una de ellas.

| Aspecto | Gson | Moshi |
| --- | --- | --- |
| Modelos Java | Convierte clases Java y campos; adecuado para los DTO de esta app. | También admite Java y adaptadores personalizados. |
| Kotlin | No se necesita en este proyecto Java. | Ofrece integración específica y generación de adaptadores para Kotlin. |
| Personalización | Adaptadores de tipos y anotaciones como `SerializedName`. | Adaptadores, `Json` y tratamiento explícito de tipos. |
| Integración con Retrofit | `converter-gson`. | `converter-moshi`. |
| Decisión en esta versión | Se utiliza para la consulta REST y el recibo pendiente guardado en preferencias. | Se analiza como alternativa; no se añade una segunda biblioteca JSON sin necesidad. |

Se elige Gson porque los modelos son clases Java pequeñas y su convertidor permite leer la respuesta de Firestore con pocos elementos. No se afirma que Gson sea siempre más rápido o mejor. Moshi sería una alternativa razonable, especialmente si una versión posterior adoptara Kotlin. Gson se encuentra en modo de mantenimiento según su documentación; la elección aquí se limita al alcance y los modelos Java de la práctica.

## Llamada implementada

`FirestoreRestApi.topTen` realiza un **POST** a:

```text
https://firestore.googleapis.com/v1/projects/{project}/databases/(default)/documents:runQuery
```

El cuerpo selecciona la colección `players`, ordena `bestCoins` de mayor a menor y limita diez resultados. El token de Firebase se envía en `Authorization: Bearer …`; nunca se coloca en la URL ni se escribe en registros. La API REST aplica las reglas de Firestore a este token.

`RankingJson` representa los campos tipados de Firestore: `stringValue` para texto e `integerValue` para números, que llegan como cadenas. La conversión rechaza campos incompletos, valores fuera de rango y más de diez filas. Una respuesta vacía no se rellena con personas ficticias.

`RankingRestClient` usa `enqueue`, cancela la petición cuando se deja de observar y establece límites de espera. Si recibe HTTP 401, fuerza una renovación del token una sola vez. Un 403 se presenta como un problema de permisos y los fallos de red permiten volver a intentar. Antes de mostrar los resultados se comprueba que la cuenta siga siendo la misma.

Los giros utilizan el SDK de Firestore porque facilita transacciones con lectura y escritura de varios documentos. El ranking usa Retrofit de forma efectiva: no se limita a añadir la dependencia ni hace una consulta de demostración desligada de la interfaz.

## Fuentes

- [Retrofit, repositorio oficial](https://github.com/square/retrofit).
- [Gson, documentación y estado de mantenimiento](https://github.com/google/gson).
- [Moshi, documentación oficial](https://github.com/square/moshi).
- [Autenticación de la API REST de Firestore](https://firebase.google.com/docs/firestore/use-rest-api).
- [Referencia de documents:runQuery](https://firebase.google.com/docs/firestore/reference/rest/v1/projects.databases.documents/runQuery).
