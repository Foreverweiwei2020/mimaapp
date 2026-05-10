<?php
/**
 * App 颜色配置接口
 * 访问此文件返回 JSON 格式的颜色配置，供 App 拉取。
 * 通过 admin.html 可视化编辑颜色。
 */
header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');

$file = __DIR__ . '/data.json';

if (!file_exists($file)) {
    http_response_code(500);
    echo json_encode(['error' => 'data.json not found']);
    exit;
}

echo file_get_contents($file);
