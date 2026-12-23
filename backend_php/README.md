# Backend FreshMarket (XAMPP)

1. Importa `freshmarket_db.sql` desde phpMyAdmin.
2. Copia esta carpeta en `htdocs/freshmarket_api`.
3. Ajusta la conexión en `config.php` o define `FRESHMARKET_DB_HOST`, `FRESHMARKET_DB_NAME`, `FRESHMARKET_DB_USER` y `FRESHMARKET_DB_PASS`.
4. En `app/build.gradle.kts`, cambia `API_BASE_URL` por `http://10.0.2.2/freshmarket_api/` para el emulador Android. En un teléfono usa la IP local del PC, por ejemplo `http://192.168.1.20/freshmarket_api/`.

## Endpoints

- `GET /productos.php?idioma=es|en`: productos disponibles (`stock > 0`) con nombres y descripciones bilingües.
- `POST /crear_pedido.php`: JSON con `clienteNombre`, `direccion`, `total`, `requestId` (UUID) y `lineas` (`productoId`, `cantidad`, `precioUnitario`). El servidor vuelve a calcular precios/IVA, valida y descuenta stock en una transacción. La clave `requestId` hace seguros los reintentos y evita pedidos duplicados. Responde `409` con `status=stock_conflict` si el stock cambió.
- `GET /historial_pedidos.php`: lista de pedidos confirmados.

Todas las tablas usan `utf8mb4`; las respuestas JSON se codifican como UTF-8. El historial es compartido en esta versión de práctica porque el enunciado no define cuentas ni autenticación.

Las imágenes deben permanecer en `imagenes/` junto a los PHP. El SQL asigna las rutas relativas de los 15 productos y `productos.php` las convierte en URL usando el host de la petición, así funciona tanto con emulador como con móvil físico. Al volver a importar el SQL, los productos de ejemplo con ID 1–15 se actualizan en vez de duplicarse; los pedidos existentes se conservan y la columna de idempotencia se añade a la tabla existente.
