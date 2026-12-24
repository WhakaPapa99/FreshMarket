CREATE DATABASE IF NOT EXISTS freshmarket_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE freshmarket_db;

CREATE TABLE IF NOT EXISTS productos (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nombre_es VARCHAR(100) NOT NULL,
  nombre_en VARCHAR(100) NOT NULL,
  descripcion_es TEXT NOT NULL,
  descripcion_en TEXT NOT NULL,
  categoria VARCHAR(50) NOT NULL,
  categoria_en VARCHAR(50) NOT NULL DEFAULT '',
  precio DECIMAL(10,2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  imagen_url VARCHAR(500) NULL,
  CHECK (precio >= 0),
  CHECK (stock >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Migración segura para bases creadas con la versión anterior del ejercicio.
SET @column_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'productos' AND COLUMN_NAME = 'categoria_en'
);
SET @migration = IF(@column_exists = 0,
  CONCAT('ALTER TABLE productos ADD COLUMN categoria_en VARCHAR(50) NOT NULL DEFAULT ', CHAR(39), CHAR(39)),
  'SELECT 1'
);
PREPARE migration_stmt FROM @migration;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;

CREATE TABLE IF NOT EXISTS pedidos (
  id INT AUTO_INCREMENT PRIMARY KEY,
  request_id CHAR(36) NULL,
  cliente_nombre VARCHAR(100) NOT NULL,
  direccion VARCHAR(200) NOT NULL,
  total DECIMAL(10,2) NOT NULL,
  fecha_pedido TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_pedidos_request_id (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Añade una clave de idempotencia a la tabla de pedidos ya existente.
SET @column_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'pedidos' AND COLUMN_NAME = 'request_id'
);
SET @migration = IF(@column_exists = 0,
  'ALTER TABLE pedidos ADD COLUMN request_id CHAR(36) NULL, ADD UNIQUE KEY uq_pedidos_request_id (request_id)',
  'SELECT 1'
);
PREPARE migration_stmt FROM @migration;
EXECUTE migration_stmt;
DEALLOCATE PREPARE migration_stmt;

CREATE TABLE IF NOT EXISTS lineas_pedido (
  id INT AUTO_INCREMENT PRIMARY KEY,
  pedido_id INT NOT NULL,
  producto_id INT NOT NULL,
  cantidad INT NOT NULL,
  precio_unitario DECIMAL(10,2) NOT NULL,
  nombre_es VARCHAR(100) NOT NULL,
  nombre_en VARCHAR(100) NOT NULL,
  FOREIGN KEY (pedido_id) REFERENCES pedidos(id) ON DELETE CASCADE,
  FOREIGN KEY (producto_id) REFERENCES productos(id),
  CHECK (cantidad > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO productos
  (id, nombre_es, nombre_en, descripcion_es, descripcion_en, categoria, categoria_en, precio, stock, imagen_url)
VALUES
  (1, 'Leche entera asturiana 1 l', 'Asturian whole milk 1 L', 'Leche entera de origen nacional.', 'Whole milk sourced locally.', 'Lácteos', 'Dairy', 1.15, 42, 'imagenes/leche_entera.jpg'),
  (2, 'Aguacate Hass (malla 500 g)', 'Hass avocado (500 g bag)', 'Aguacate maduro listo para consumir.', 'Ripe avocado, ready to eat.', 'Frutería', 'Produce', 2.89, 18, 'imagenes/aguacate.jpg'),
  (3, 'Café molido 250 g', 'Ground coffee 250 g', 'Café molido de tueste natural.', 'Naturally roasted ground coffee.', 'Despensa', 'Pantry', 3.40, 17, 'imagenes/cafe.jpg'),
  (4, 'Pan integral', 'Wholegrain bread', 'Pan integral horneado cada día.', 'Wholegrain bread baked fresh every day.', 'Panadería', 'Bakery', 2.10, 26, 'imagenes/pan.jpg'),
  (5, 'Agua mineral 1,5 l', 'Mineral water 1.5 L', 'Agua mineral natural.', 'Natural mineral water.', 'Bebidas', 'Drinks', 0.65, 50, 'imagenes/agua.jpg'),
  (6, 'Aceite de oliva virgen extra', 'Extra virgin olive oil', 'Aceite de oliva de primera calidad.', 'Premium extra virgin olive oil.', 'Despensa', 'Pantry', 6.90, 14, 'imagenes/aceite.jpg'),
  (7, 'Plátanos de Canarias', 'Canary Islands bananas', 'Plátanos dulces seleccionados.', 'Selected sweet bananas.', 'Frutería', 'Produce', 1.89, 32, 'imagenes/platano.jpg'),
  (8, 'Tomate de rama', 'Vine tomatoes', 'Tomates frescos de rama.', 'Fresh vine tomatoes.', 'Frutería', 'Produce', 2.35, 20, 'imagenes/tomate.jpg'),
  (9, 'Pechuga de pollo', 'Chicken breast', 'Pechuga de pollo fresca.', 'Fresh chicken breast.', 'Carnicería', 'Butcher', 7.50, 11, 'imagenes/pollo.jpg'),
  (10, 'Carne picada de ternera', 'Ground beef', 'Carne picada de ternera recién preparada.', 'Freshly prepared ground beef.', 'Carnicería', 'Butcher', 8.20, 9, 'imagenes/carne_picada.jpg'),
  (11, 'Espaguetis 500 g', 'Spaghetti 500 g', 'Pasta de trigo duro.', 'Durum wheat pasta.', 'Despensa', 'Pantry', 1.25, 35, 'imagenes/spaghetti.jpg'),
  (12, 'Queso curado', 'Aged cheese', 'Queso curado de sabor intenso.', 'Full-flavoured aged cheese.', 'Lácteos', 'Dairy', 4.60, 16, 'imagenes/queso.jpg'),
  (13, 'Yogur natural', 'Natural yoghurt', 'Yogur natural sin azúcar añadido.', 'Natural yoghurt with no added sugar.', 'Lácteos', 'Dairy', 0.55, 40, 'imagenes/yogur.jpg'),
  (14, 'Croissant de mantequilla', 'Butter croissant', 'Croissant hojaldrado recién horneado.', 'Freshly baked flaky butter croissant.', 'Panadería', 'Bakery', 1.20, 18, 'imagenes/croissant.jpg'),
  (15, 'Zumo de naranja', 'Orange juice', 'Zumo de naranja exprimido.', 'Freshly squeezed orange juice.', 'Bebidas', 'Drinks', 2.45, 13, 'imagenes/zumo_naranja_botella_01.jpg'),
  (16, 'Piña', 'Pineapple', 'Piña fresca', 'Fresh pineapple', 'Frutería', 'Produce', 10.00, 10, 'imagenes/pina.png')
ON DUPLICATE KEY UPDATE
  nombre_es = VALUES(nombre_es), nombre_en = VALUES(nombre_en),
  descripcion_es = VALUES(descripcion_es), descripcion_en = VALUES(descripcion_en),
  categoria = VALUES(categoria), categoria_en = VALUES(categoria_en),
  precio = VALUES(precio), stock = VALUES(stock), imagen_url = VALUES(imagen_url);
