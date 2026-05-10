<?php
/**
 * 保存颜色配置
 * 从 admin.html 接收 POST JSON，写入 data.json。
 */
header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');

// 只接受 POST
if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    http_response_code(405);
    echo json_encode(['success' => false, 'error' => '仅支持 POST']);
    exit;
}

// 读取请求体
$raw = file_get_contents('php://input');
$data = json_decode($raw, true);

if ($data === null) {
    http_response_code(400);
    echo json_encode(['success' => false, 'error' => '无效的 JSON']);
    exit;
}

// 校验必要字段
if (!isset($data['version']) || !isset($data['light']) || !isset($data['dark'])) {
    http_response_code(400);
    echo json_encode(['success' => false, 'error' => '缺少必要字段 (version, light, dark)']);
    exit;
}

// 写入文件
$json = json_encode($data, JSON_PRETTY_PRINT | JSON_UNESCAPED_UNICODE);
$written = file_put_contents(__DIR__ . '/data.json', $json);

if ($written === false) {
    http_response_code(500);
    echo json_encode(['success' => false, 'error' => '文件写入失败，请检查目录权限']);
    exit;
}

echo json_encode(['success' => true, 'version' => $data['version']]);
