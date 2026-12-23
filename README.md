# FreshMarket

Aplicación Android nativa en Kotlin para una tienda de supermercado. Incluye catálogo con búsqueda e imágenes, cesta y favoritos guardados en SQLite, selector ES/EN, confirmación de pedidos e historial PHP/MySQL.

## Requisitos

- Android Studio con JDK 17 y Android SDK 36.
- XAMPP con **Apache y MySQL** iniciados.
- Emulador Android o dispositivo Android conectado a la misma red que el PC.

## Preparar el backend

1. En phpMyAdmin, importa `backend_php/freshmarket_db.sql`. El SQL crea o actualiza `freshmarket_db`, carga 15 productos e imágenes y aplica la clave que impide pedidos duplicados. Conserva los pedidos existentes.
2. Copia el contenido de `backend_php` a `C:\xampp\htdocs\freshmarket_api`. La carpeta `imagenes` debe quedar al mismo nivel que los archivos PHP.
3. Prueba `http://localhost/freshmarket_api/productos.php?idioma=es` en el navegador; debe devolver JSON con `status: "ok"`.
4. Revisa credenciales en `backend_php/config.php` si MySQL no usa el usuario `root` sin contraseña.

Los detalles de endpoints, rutas de imágenes e idempotencia están en [backend_php/README.md](backend_php/README.md).

## Ejecutar Android

1. Abre esta carpeta en Android Studio y espera a que Gradle sincronice.
2. Para el emulador, `API_BASE_URL` ya usa `http://10.0.2.2/freshmarket_api/`. En un teléfono, cambia ese valor en `app/build.gradle.kts` por la IP local del PC, por ejemplo `http://192.168.1.20/freshmarket_api/`.
3. Selecciona la configuración `app` y pulsa **Run**.

El APK de depuración se genera en `app/build/outputs/apk/debug/app-debug.apk` con `gradlew.bat assembleDebug`.

## Comportamiento

- La cesta y los favoritos se guardan en SQLite; los datos bilingües del producto se conservan para mostrarlos también sin conexión.
- El catálogo oculta productos sin stock. El servidor valida y descuenta stock dentro de una transacción.
- Un borrador local conserva nombre y dirección mientras se cambia la cesta y entre reinicios.
- Cada confirmación usa una clave de idempotencia para evitar pedidos duplicados por doble toque o reintentos de red.
- El historial es compartido: esta práctica no implementa cuentas de usuario.
