# Pruebas y vídeo del producto 3

## Comprobaciones automáticas

Los resultados exactos están en `Validacion.json`. Se comprueba la compilación Android, las pruebas Java, las reglas con el emulador de Firestore y las sentencias SQLite. Los datos y las identidades del emulador son exclusivamente de prueba; no son cuentas Google reales.

Desde la raíz del proyecto, en Windows:

```powershell
# Compila, ejecuta las pruebas Java y genera el informe de Lint.
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
# Comprueba los SQL reales de la migración si tienes Python instalado.
python tools/check_sqlite_migration.py
```

Para las reglas, instala Node.js 22 o posterior y Java 21; entra en `firebase/`:

```powershell
# Descarga las versiones fijadas en package-lock.json.
npm ci
# Ejecuta pruebas locales con el proyecto ficticio demo-tragaperras; no despliega nada.
npm test
```

Las pruebas Java cubren las reglas originales, las 125 combinaciones del bote, JSON incompleto o fuera de rango y cambios de cuenta durante una carga. Las reglas se prueban con permisos, premios, saldo insuficiente, escrituras incompletas, recibos repetidos y jugadores concurrentes. También se realiza una petición REST real contra el emulador local. Las cinco pruebas SQLite verifican migraciones 1→3 y 2→3, claves e índice de recibos.

## Prueba manual con Firebase

En el emulador Android inicié sesión con Google y guardé un alias. Después de jugar en Comunidad cambié de cuenta y volví al primer perfil. Las capturas del apartado 6.1 de la memoria corresponden a estas pruebas.

| Prueba | Resultado |
| --- | --- |
| Acceso y alias | Google permitió iniciar sesión. La app mostró los perfiles AndreaUOC y SegundoJugador. |
| Saldo de la segunda cuenta | 100 monedas de saldo online y 100 de mejor saldo en la captura. |
| Los diez mejores | Se mostraron los dos perfiles con un récord de 100 monedas cada uno. |
| Bote compartido | Con las dos cuentas apareció «Confirmado por el servidor» y un bote de 102 monedas. Cambiar de cuenta no suma monedas. |

La prueba permite comparar los dos perfiles en un único dispositivo. Para observar un incremento concreto conviene grabar el bote antes y después de un giro. El saldo actual puede bajar aunque el récord siga igual.

## Vídeo de funcionamiento, sin narración

Graba la pantalla de la aplicación. Pausa la grabación cuando el selector de Google muestre direcciones de correo y reanúdala al regresar al juego.

1. Abre el juego y entra en **Comunidad**. Pulsa **Iniciar sesión con Google**.
2. Deja visible unos segundos el alias del primer jugador, su saldo y su récord. Si es un perfil nuevo, pulsa **Guardar alias**.
3. Desliza la pantalla hasta el bote confirmado y **Los diez mejores**. Deja que se lea la cantidad antes del giro.
4. Pulsa **Jugar en comunidad** y realiza un giro. Deja que se vean los rodillos y el resultado. Vuelve a Comunidad para mostrar el nuevo saldo y el importe del bote.
5. Pulsa **Cerrar sesión** y entra con el segundo jugador. Muestra su alias y su propio saldo. Pulsa **Actualizar clasificación y saldo** para que se vean ambos jugadores y el mismo bote actualizado.
6. Haz un giro con el segundo jugador. Vuelve a la primera cuenta y muestra el bote y la clasificación. Si han salido tres gemas, deja visible el premio y el reinicio del bote.

En un giro normal, el bote aumenta en una moneda. Si salen tres gemas, se paga el bote con la aportación del giro y queda a cero. No hace falta esperar a esa combinación para mostrar que los jugadores comparten el bote.

## Otras pruebas posibles

Estos casos sirven para ampliar la comprobación y son independientes de la grabación.

| Caso | Pasos y resultado esperado | Estado |
| --- | --- | --- |
| Instalación sin configuración | Abrir la app sin JSON: se puede jugar localmente; Comunidad explica que falta configuración. | Pendiente en Android |
| Actualización del producto 2 | Instalar con la misma firma, sin desinstalar. Deben conservarse saldo, historial y opciones. | Pendiente |
| Alias | Cambiarlo y actualizar ranking. Comprobar alias corto, largo y con acentos. | Pendiente |
| Dos dispositivos a la vez | Entrar desde dos dispositivos con cuentas distintas. Ver ambos perfiles y un bote común. | Pendiente |
| Ranking | Conseguir puntuaciones distintas y actualizar: orden descendente; como máximo diez filas. | Pendiente |
| Premio común | Tres gemas: premio normal 100 más bote y aportación actual; bote a cero y ganador actualizado. | Pendiente |
| Dos giros simultáneos | Ambos dispositivos giran: ninguna aportación desaparece y no se duplica un mismo premio. | Pendiente |
| Corte de red | Cortar Internet durante la confirmación, recuperarlo y reabrir: una sola jugada por recibo, sin doble cobro. | Pendiente |
| Reinicio online | Recupera 100 monedas, mantiene récord e histórico y no reinicia el bote común. | Pendiente |
| Reapertura y rotación | Cerrar/reabrir y girar pantalla: se recuperan el saldo confirmado y la última combinación. | Pendiente |
| Funciones del producto 2 | Probar audio/foco, captura, calendario, notificación y ubicación en una victoria online. | Pendiente |
| Idiomas | Cambiar a inglés y revisar Comunidad, reglas, errores, ayuda y detalle. | Pendiente |
| Cancelar el acceso | Cerrar el selector de Google sin elegir cuenta y volver a abrirlo. | Pendiente |

## Entrega

- Revisar `Memoria_Producto3.docx` y su PDF; la memoria debe mantenerse dentro del máximo recomendado de diez páginas.
- Subir el proyecto a una rama nueva, por ejemplo `producto-3`, del repositorio indicado por el aula. No subir `app/google-services.json`, claves, `local.properties`, `build`, `.gradle` ni `firebase/node_modules`.
- Completar `entrega/Enlace_repositorio.txt` y `entrega/Enlace_video.txt` con enlaces reales.
- Crear el ZIP del aula con los documentos y enlaces indicados en el enunciado. Nombre: `Producto3(P código FP.061)_Apellido1Apellido2_Nombre.zip`, sustituyendo apellidos y nombre según el formato del aula.

Mensaje de commit propuesto: **Actualiza el README y los comentarios del producto 3: configuración de Firebase y archivos excluidos de GitHub.**
