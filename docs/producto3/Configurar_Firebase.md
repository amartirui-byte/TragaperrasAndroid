# Conectar el producto 3 a Firebase

El proyecto Android ya contiene el acceso con Google, las consultas a Firestore, el ranking con Retrofit y las reglas de la base de datos. Falta crear el proyecto en tu cuenta y añadir su configuración. Sin ella, la app permite jugar localmente y explica que Comunidad todavía no está disponible.

## 1. Crear el proyecto

1. Abre [Firebase Console](https://console.firebase.google.com/) con tu cuenta de Google.
2. Crea un proyecto y elige un nombre, por ejemplo **Tragaperras Producto 3**. El identificador debe ser único; conserva el que te proponga la consola o elige uno disponible.
3. Google Analytics y las ayudas de IA son opcionales para esta práctica. No hacen falta para el juego.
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
5. Copia el archivo en **`TragaperrasAndroid/app/google-services.json`**, junto a `app/build.gradle`. No va en `res`, `src` ni en la carpeta raíz del proyecto.
6. En Android Studio, pulsa **Sync Project with Gradle Files** y vuelve a compilar.

No cambies los identificadores dentro del JSON ni inventes sus valores. Este archivo identifica tu proyecto; no es una clave de administración. Está excluido del repositorio para que cada instalación tenga su propia configuración. No descargues ni compartas claves privadas de cuentas de servicio para esta app.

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

1. Usa tu móvil con Google Play Services o un emulador con imagen **Google Play**. Añade tu cuenta de Google en los ajustes del dispositivo. Puede ser necesario crear un emulador distinto del utilizado para el producto 1.
2. Ejecuta la app y entra en **Comunidad**.
3. Pulsa **Iniciar sesión con Google**, elige una cuenta y escribe un alias de 3 a 24 caracteres.
4. Pulsa **Guardar alias**. Deben aparecer 100 monedas online y el perfil en la clasificación.
5. Pulsa **Jugar en comunidad**. Tras un giro, vuelve a Comunidad: el saldo se recupera del servidor y el bote ha recibido una moneda de su coste.
6. Abre la misma aplicación en otro móvil/emulador, con el mismo `google-services.json` y una segunda cuenta de Google. Si compilas en otro ordenador, añade también la huella de su certificado.
7. Guarda otro alias. Comprueba que ambas personas aparecen en el ranking y ven el mismo bote.
8. Comprueba el caso de tres gemas cuando se produzca: se abonan 100 monedas más el bote, incluida la aportación actual; el bote queda a cero. No hay botón para forzar premios en la app entregada.

En Firestore verás `players`, `shared/pot` y los recibos dentro de `players/{uid}/operations`. En Authentication aparecerán las cuentas que han accedido.

## Si aparece un error

| Mensaje o síntoma | Qué revisar |
| --- | --- |
| Comunidad todavía no configurada | JSON dentro de `app/`, sincronización Gradle y descarga posterior a habilitar Google. |
| No hay credencial de Google | Cuenta añadida al móvil, Google Play Services y emulador con Google Play. |
| No se pudo acceder / error del desarrollador | Paquete exacto, SHA1 del certificado usado, proveedor Google y cliente OAuth del JSON. |
| Firebase no permite esta operación | Publicación completa de `firestore.rules`, base `(default)` y cuenta Google autenticada. |
| No se pudo confirmar la operación | Recuperar conexión y volver a abrir la partida; no borrar datos para resolver un giro pendiente. |
| Ranking vacío | Guardar al menos un alias y pulsar Actualizar clasificación y saldo. |
| La app no se actualiza sobre el producto 2 | Compilar con el certificado original. No desinstalar si quieres conservar el historial local. |

## Qué queda pendiente después de configurar

Ejecuta los casos manuales de `Pruebas_y_video.md` con dos cuentas reales y graba el vídeo. Las pruebas del emulador de Firestore incluidas no sustituyen esa comprobación en Android ni prueban el selector real de Google.
