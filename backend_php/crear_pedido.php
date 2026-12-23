<?php
declare(strict_types=1);
require __DIR__ . '/config.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') jsonResponse(['status' => 'error', 'message' => 'Método no permitido.'], 405);
$body = json_decode(file_get_contents('php://input'), true);
if (!is_array($body) || trim((string)($body['clienteNombre'] ?? '')) === '' || trim((string)($body['direccion'] ?? '')) === '' || !is_array($body['lineas'] ?? null) || count($body['lineas']) === 0 || !preg_match('/^[a-f0-9-]{36}$/i', (string)($body['requestId'] ?? ''))) {
    jsonResponse(['status' => 'error', 'message' => 'Pedido incompleto.'], 400);
}

try {
    $pdo = db();
    $pdo->beginTransaction();
    $requestId = (string)$body['requestId'];
    $findOrder = $pdo->prepare('SELECT id FROM pedidos WHERE request_id = ?');
    $findOrder->execute([$requestId]);
    $existingId = $findOrder->fetchColumn();
    if ($existingId !== false) {
        $pdo->commit();
        jsonResponse(['status' => 'ok', 'pedidoId' => (int)$existingId, 'duplicate' => true]);
    }
    $requested = [];
    foreach ($body['lineas'] as $line) {
        $id = filter_var($line['productoId'] ?? null, FILTER_VALIDATE_INT);
        $qty = filter_var($line['cantidad'] ?? null, FILTER_VALIDATE_INT);
        if (!$id || !$qty || $qty < 1) {
            $pdo->rollBack();
            jsonResponse(['status' => 'error', 'message' => 'Línea de pedido no válida.'], 400);
        }
        $requested[$id] = ($requested[$id] ?? 0) + $qty;
    }
    $lines = [];
    $subtotal = 0.0;
    $find = $pdo->prepare('SELECT id, nombre_es, nombre_en, precio, stock FROM productos WHERE id = ? FOR UPDATE');
    foreach ($requested as $id => $qty) {
        $find->execute([$id]);
        $product = $find->fetch();
        if (!$product || (int)$product['stock'] < $qty) {
            $pdo->rollBack();
            jsonResponse(['status' => 'stock_conflict', 'message' => 'Stock insuficiente.', 'productoId' => (int)$id], 409);
        }
        $price = (float)$product['precio'];
        $subtotal += $price * $qty;
        $lines[] = ['product' => $product, 'quantity' => $qty, 'price' => $price];
    }

    $total = round($subtotal * 1.10, 2);
    $insertOrder = $pdo->prepare('INSERT INTO pedidos (request_id, cliente_nombre, direccion, total) VALUES (?, ?, ?, ?)');
    $insertOrder->execute([$requestId, trim($body['clienteNombre']), trim($body['direccion']), $total]);
    $orderId = (int)$pdo->lastInsertId();
    $insertLine = $pdo->prepare('INSERT INTO lineas_pedido (pedido_id, producto_id, cantidad, precio_unitario, nombre_es, nombre_en) VALUES (?, ?, ?, ?, ?, ?)');
    $updateStock = $pdo->prepare('UPDATE productos SET stock = stock - ? WHERE id = ?');
    foreach ($lines as $line) {
        $p = $line['product'];
        $insertLine->execute([$orderId, $p['id'], $line['quantity'], $line['price'], $p['nombre_es'], $p['nombre_en']]);
        $updateStock->execute([$line['quantity'], $p['id']]);
    }
    $pdo->commit();
    jsonResponse(['status' => 'ok', 'pedidoId' => $orderId, 'total' => $total]);
} catch (Throwable $e) {
    if (isset($pdo) && $pdo instanceof PDO && $pdo->inTransaction()) $pdo->rollBack();
    if (isset($pdo) && $pdo instanceof PDO && isset($requestId)) {
        $findOrder = $pdo->prepare('SELECT id FROM pedidos WHERE request_id = ?');
        $findOrder->execute([$requestId]);
        $existingId = $findOrder->fetchColumn();
        if ($existingId !== false) jsonResponse(['status' => 'ok', 'pedidoId' => (int)$existingId, 'duplicate' => true]);
    }
    error_log($e->getMessage());
    jsonResponse(['status' => 'error', 'message' => 'No se pudo guardar el pedido.'], 500);
}
