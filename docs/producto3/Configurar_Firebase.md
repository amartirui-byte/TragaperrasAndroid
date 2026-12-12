# Conectar el producto 3 a Firebase

El proyecto de pruebas tiene habilitado el acceso con Google y las reglas de Firestore publicadas. Elige el caso que corresponde a tu instalación:

- **Copia completa en el equipo registrado:** comprueba que existe `app/google-services.json`, sincroniza Gradle y ve al apartado 6.
- **Copia de GitHub con acceso al mismo proyecto Firebase:** pide el archivo Android al responsable del proyecto. Si utilizas otra firma, obtén la huella SHA-1 del apartado 2 y pide que la registre. Añade el archivo actualizado según el apartado 3. No hace falta crear otra base de datos.
- **Copia de GitHub con un proyecto Firebase propio:** sigue todos los apartados desde el principio. En este caso la clasificación y el bote serán nuevos.

El modo local funciona sin Firebase. Las dos copias tienen las mismas reglas de juego.

## 1. Crear el proyecto

1. Abre [Firebase Console](https://console.firebase.google.com/) con tu cuenta de Google.
2. Crea un proyecto y elige un nombre, por ejemplo **Tragaperras Producto 3**. El identificador debe ser único; conserva el que te proponga la consola o elige uno disponible.
3. Google Analytics es opcional para esta práctica.
4. Mantén el plan **Spark**. Esta versión utiliza Authentication y Cloud Firestore Standard y puede probarse dentro de sus cuotas gratuitas. No necesita Cloud Functions, Cloud Storage ni activar una cuenta de facturación.

Consulta las [cuotas oficiales](https://firebase.google.com/pricing) si cambian las opciones de la consola. No se debe cambiar a Blaze para completar esta guía.

## 2. Registrar la aplicación Android

1. En la descripción general del proyecto, añade una aplicación **Android**.
2. Nombre del paquete: **`com.example.tragaperras`**. Debe coincidir exactamente con `applicationId` en `app/build.gradle`.
3. El apodo puede ser **Tragaperras Android**.
4. Obtén las huellas de la instalación que compilas en tu ordenador. En la terminal de Android Studio, situada en la carpeta que contiene `gradlew.bat`, ejecuta:

```powershell
# Muestra las huellas del certificado de depuración de este ordenador.
.\gradlew.bat signingReport
```

En macOS/Linux se utiliza `./gradlew signingReport`. Si aparece la incompatibilidad con JVM 25, selecciona **JVM 21** en los ajustes de Gradle de Android Studio.

5. Localiza la variante **debug** y copia **SHA1** y **SHA-256**. Añádelas en Configuración del proyecto → General → Tus aplicaciones → Huellas digitales del certificado SHA. No utilices huellas copiadas de otro ordenador.
6. Registra la app. Las dependencias y el complemento Google Services ya están añadidos: no es necesario duplicar los bloques Gradle del asistente.

## 3. Activar el acceso con Google

1. Entra en **Authentication** y comienza su configuración.
2. En **Método de acceso / Sign-in method**, habilita **Google**.
3. Selecciona tu correo de asistencia si la consola lo solicita y guarda.
4. Vuelve a Configuración del proyecto → General → Tu aplicación Android y descarga **de nuevo** `google-services.json`. Es importante hacerlo después de habilitar Google y registrar las huellas, para incluir el cliente OAuth.
5. Copia el archivo en **`app/google-services.json`**, junto a `app/build.gradle`. No va en `res`, `src` ni en la carpeta raíz del proyecto. Revisa que la descarga no haya añadido un sufijo como `(1)`.
6. En Android Studio, pulsa **Sync Project with Gradle Files** y vuelve a compilar.

Este archivo identifica el proyecto. El complemento Google Services lo usa para generar los recursos de Android, entre ellos el identificador de cliente web. El archivo queda fuera de Git. Firebase Authentication identifica al jugador y las reglas de Firestore controlan las lecturas y escrituras. La aplicación no utiliza claves de administrador.

Referencia: [acceso con Google en Android mediante Firebase](https://firebase.google.com/docs/auth/android/google-signin).

## 4. Crear Cloud Firestore

1. En la consola abre **Firestore Database** y pulsa **Crear base de datos**.
2. Selecciona **Standard edition**, si se ofrece esa elección, y la base de datos **`(default)`**.
3. Elige una ubicación europea adecuada para tus pruebas. Revisa la elección antes de confirmar: [la ubicación de una base de datos no se cambia después](https://firebase.google.com/docs/firestore/locations).
4. Empieza en **modo producción**. A continuación publicarás las reglas específicas del juego.
5. No necesitas añadir documentos a mano. Al guardar el primer alias, la app crea el perfil con 100 monedas y el bote inicial con 100 monedas.

La implementación utiliza **Cloud Firestore**, no Realtime Database. No hay que poner una URL `firebaseio.com` ni crear una segunda base de datos.

## 5. Publicar las reglas

1. Abre la pestaña **Reglas / Rules** de Firestore.
2. Abre en el proyecto el archivo `firebase/firestore.rules`.
3. Copia su contenido completo, sustituye el contenido del editor de reglas de esta nueva base y pulsa **Publicar / Publish**.
4. No utilices reglas de prueba que permitan leer o escribir a cualquiera. Las reglas incluidas exigen Google, limitan los cambios de saldo y vinculan cada giro con su recibo y el bote.

La clasificación solo ordena por `bestCoins`: utiliza el índice de campo único que Firestore mantiene por defecto. No desactives ese índice. `firestore.indexes.json` no declara índices compuestos porque no son necesarios para esta consulta.

Como alternativa a pegar las reglas, desde la carpeta `firebase/` puedes usar la CLI:

```powershell
# Instala las herramientas locales del proyecto.
npm ci
# Accede a tu cuenta en la CLI.
npx firebase login
# Sustituye TU_PROJECT_ID por el identificador real antes de ejecutar.
npx firebase deploy --only firestore:rules,firestore:indexes --project TU_PROJECT_ID
```

La CLI es opcional: copiar y publicar las reglas desde la consola basta. No ejecutes `firebase init` sobre estos archivos para evitar sobrescribirlos.

## 6. Primera comprobación en Android Studio

1. Utiliza el móvil o el emulador con Servicios de Google Play y una cuenta de Google añadida en los ajustes de Android.
2. Ejecuta la app y entra en **Comunidad**.
3. Pulsa **Iniciar sesión con Google**, elige una cuenta y escribe un alias de 3 a 24 caracteres.
4. Pulsa **Guardar alias** si es una cuenta nueva. Se inicia con 100 monedas. Una cuenta existente recupera su saldo y su récord.
5. Fíjate en el bote y pulsa **Jugar en comunidad**. Después de un giro vuelve a la pantalla anterior. Si nadie más ha jugado, el bote habrá subido una moneda, salvo que hayan salido tres gemas.
6. Pulsa **Cerrar sesión**, entra con una segunda cuenta y guarda su alias si es nueva. Comprueba que la clasificación muestra los dos perfiles y que el bote mantiene el último importe confirmado.
7. Con tres gemas se abonan 100 monedas más el bote, incluida la aportación del giro. El bote queda a cero.

En Firestore verás `players`, `shared/pot` y los recibos dentro de `players/{uid}/operations`. En Authentication aparecerán las cuentas que han accedido.

## Si aparece un error

| Mensaje o síntoma | Qué revisar |
| --- | --- |
| Botón de acceso desactivado y aviso de Comunidad sin configurar | Comprueba que has abierto la carpeta correcta. Añade `app/google-services.json`, sincroniza y ejecuta de nuevo. Si el fichero es anterior a la activación de Google, descarga el actualizado. |
| No hay credencial de Google | Cuenta añadida al móvil, Google Play Services y emulador con Google Play. |
| No se pudo acceder / error del desarrollador | Paquete exacto, SHA1 del certificado usado, proveedor Google y cliente OAuth del JSON. |
| Firebase no permite esta operación | Publicación completa de `firestore.rules`, base `(default)` y cuenta Google autenticada. |
| No se pudo confirmar la operación | Recuperar conexión y volver a abrir la partida; no borrar datos para resolver un giro pendiente. |
| Ranking vacío | Guardar al menos un alias y pulsar Actualizar clasificación y saldo. |
| La app no se actualiza sobre el producto 2 | Compilar con el certificado original. No desinstalar si quieres conservar el historial local. |

## Demostración

La secuencia de grabación y los resultados de la prueba con dos perfiles están en [Pruebas y vídeo](Pruebas_y_video.md).
