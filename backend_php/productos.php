<?php
declare(strict_types=1);
require __DIR__ . '/config.php';

try {
    $language = ($_GET['idioma'] ?? 'es') === 'en' ? 'en' : 'es';
    $name = $language === 'en' ? 'nombre_en' : 'nombre_es';
    $description = $language === 'en' ? 'descripcion_en' : 'descripcion_es';
    $sql = "SELECT id, nombre_es AS nameEs, nombre_en AS nameEn,
                   descripcion_es AS descriptionEs, descripcion_en AS descriptionEn,
                   {$name} AS name, {$description} AS description,
                   categoria AS categoryEs, categoria_en AS categoryEn,
                   precio AS price, stock, imagen_url AS imagePath
            FROM productos WHERE stock > 0 ORDER BY categoria, {$name}";
    $products = db()->query($sql)->fetchAll();
    foreach ($products as &$product) {
        $product['id'] = (int)$product['id'];
        $product['price'] = (float)$product['price'];
        $product['stock'] = (int)$product['stock'];
        $scriptPath = str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '/'));
        $basePath = rtrim($scriptPath, '/');
        $product['imageUrl'] = !empty($product['imagePath'])
            ? (($_SERVER['REQUEST_SCHEME'] ?? 'http') . '://' . ($_SERVER['HTTP_HOST'] ?? 'localhost') . $basePath . '/' . ltrim($product['imagePath'], '/'))
            : null;
        unset($product['imagePath']);
    }
    unset($product);
    jsonResponse(['status' => 'ok', 'products' => $products]);
} catch (Throwable $e) {
    error_log($e->getMessage());
    jsonResponse(['status' => 'error', 'message' => 'No se pudo cargar el catálogo.'], 500);
}
