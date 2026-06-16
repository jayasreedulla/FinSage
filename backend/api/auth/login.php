<?php
require_once __DIR__ . '/../common.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    sendResponse(false, "Method not allowed", null, 405);
}

$input = getJsonInput();

$email = isset($input['email']) ? trim($input['email']) : '';
$password = isset($input['password']) ? trim($input['password']) : '';

if (empty($email) || empty($password)) {
    sendResponse(false, "Email and password are required", null, 400);
}

$dbHelper = new Database();
$db = $dbHelper->getConnection();

$stmt = $db->prepare("SELECT uid, name, email, password, created_at FROM users WHERE email = :email");
$stmt->execute(['email' => $email]);
$user = $stmt->fetch();

if (!$user || !password_verify($password, $user['password'])) {
    sendResponse(false, "Invalid email or password", null, 401);
}

// Generate JWT tokens
$payload = [
    "uid" => $user['uid'],
    "email" => $user['email']
];

$accessToken = JWT::encode($payload, 86400 * 30); // 30 days access token
$refreshToken = JWT::encode($payload, 86400 * 90); // 90 days refresh token

$tokenResponse = [
    "accessToken" => $accessToken,
    "refreshToken" => $refreshToken,
    "tokenType" => "Bearer"
];

sendResponse(true, "Login successful", $tokenResponse);
?>
