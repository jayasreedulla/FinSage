<?php
require_once __DIR__ . '/../common.php';

if ($_SERVER['REQUEST_METHOD'] !== 'GET') {
    sendResponse(false, "Method not allowed", null, 405);
}

$dbHelper = new Database();
$db = $dbHelper->getConnection();

$user = getAuthUser($db);

$userResponse = [
    "uid" => $user['uid'],
    "name" => $user['name'],
    "email" => $user['email'],
    "createdAt" => (int)$user['created_at']
];

sendResponse(true, "Profile retrieved successfully", $userResponse);
?>
