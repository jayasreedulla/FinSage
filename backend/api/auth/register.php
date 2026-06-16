<?php
require_once __DIR__ . '/../common.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    sendResponse(false, "Method not allowed", null, 405);
}

$input = getJsonInput();

$name = isset($input['name']) ? trim($input['name']) : '';
$email = isset($input['email']) ? trim($input['email']) : '';
$password = isset($input['password']) ? trim($input['password']) : '';

if (empty($name) || empty($email) || empty($password)) {
    sendResponse(false, "Name, email, and password are required", null, 400);
}

if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    sendResponse(false, "Invalid email address format", null, 400);
}

if (strlen($password) < 6) {
    sendResponse(false, "Password must be at least 6 characters long", null, 400);
}

$dbHelper = new Database();
$db = $dbHelper->getConnection();

// Check if user already exists
$stmt = $db->prepare("SELECT uid FROM users WHERE email = :email");
$stmt->execute(['email' => $email]);
if ($stmt->fetch()) {
    sendResponse(false, "A user with this email address already exists", null, 400);
}

// Generate a unique UID
$uid = "user_" . bin2hex(random_bytes(16));
$hashedPassword = password_hash($password, PASSWORD_BCRYPT);
$createdAt = round(microtime(true) * 1000); // Unix timestamp in milliseconds

try {
    $stmt = $db->prepare("INSERT INTO users (uid, name, email, password, created_at) VALUES (:uid, :name, :email, :password, :created_at)");
    $stmt->execute([
        'uid' => $uid,
        'name' => $name,
        'email' => $email,
        'password' => $hashedPassword,
        'created_at' => $createdAt
    ]);

    // Return user details
    $userResponse = [
        "uid" => $uid,
        "name" => $name,
        "email" => $email,
        "createdAt" => $createdAt
    ];

    sendResponse(true, "User registered successfully", $userResponse, 201);
} catch (PDOException $e) {
    sendResponse(false, "Registration failed: " . $e->getMessage(), null, 500);
}
?>
