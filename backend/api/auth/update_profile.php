<?php
require_once __DIR__ . '/../common.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST' && $_SERVER['REQUEST_METHOD'] !== 'PUT') {
    sendResponse(false, "Method not allowed", null, 405);
}

$dbHelper = new Database();
$db = $dbHelper->getConnection();

$user = getAuthUser($db);
$input = getJsonInput();

$name = isset($input['name']) ? trim($input['name']) : '';

if (empty($name)) {
    sendResponse(false, "Name cannot be empty", null, 400);
}

try {
    $stmt = $db->prepare("UPDATE users SET name = :name WHERE uid = :uid");
    $stmt->execute([
        'name' => $name,
        'uid' => $user['uid']
    ]);

    $updatedUser = [
        "uid" => $user['uid'],
        "name" => $name,
        "email" => $user['email'],
        "createdAt" => (int)$user['created_at']
    ];

    sendResponse(true, "Profile updated successfully", $updatedUser);
} catch (PDOException $e) {
    sendResponse(false, "Profile update failed: " . $e->getMessage(), null, 500);
}
?>
