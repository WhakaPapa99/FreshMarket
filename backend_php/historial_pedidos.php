<?php
declare(strict_types=1);
require __DIR__ . '/config.php';

try {
    $pdo = db();
    $rows = $pdo->query("SELECT p.id, p.cliente_nombre AS customerName, DATE_FORMAT(p.fecha_pedido, '%Y-%m-%d %H:%i') AS date,
                                p.total, COUNT(l.id) AS lineCount
                         FROM pedidos p LEFT JOIN lineas_pedido l ON l.pedido_id = p.id
                         GROUP BY p.id, p.cliente_nombre, p.fecha_pedido, p.total
                         ORDER BY p.fecha_pedido DESC, p.id DESC")->fetchAll();
    $findLines = $pdo->prepare('SELECT producto_id AS productId, nombre_es AS nameEs, nombre_en AS nameEn,
                                       cantidad AS quantity, precio_unitario AS unitPrice
                                FROM lineas_pedido WHERE pedido_id = ? ORDER BY id');
    foreach ($rows as &$row) {
        $row['id'] = (int)$row['id'];
        $row['total'] = (float)$row['total'];
        $row['lineCount'] = (int)$row['lineCount'];
        $findLines->execute([$row['id']]);
        $row['lines'] = $findLines->fetchAll();
        foreach ($row['lines'] as &$line) {
            $line['productId'] = (int)$line['productId'];
            $line['quantity'] = (int)$line['quantity'];
            $line['unitPrice'] = (float)$line['unitPrice'];
        }
        unset($line);
    }
    unset($row);
    jsonResponse(['status' => 'ok', 'pedidos' => $rows]);
} catch (Throwable $e) {
    error_log($e->getMessage());
    jsonResponse(['status' => 'error', 'message' => 'No se pudo cargar el historial.'], 500);
}
