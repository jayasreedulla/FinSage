<?php
// Enable CORS and define headers
header("Access-Control-Allow-Origin: *");
header("Access-Control-Allow-Headers: Content-Type, Access-Control-Allow-Headers, Authorization, X-Requested-With");
header("Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS");
header("Content-Type: application/json; charset=UTF-8");

// Handle OPTIONS requests (preflight)
if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(200);
    exit();
}

require_once __DIR__ . '/config/db.php';
require_once __DIR__ . '/config/jwt.php';

// Helper function to return standardized JSON responses
function sendResponse($success, $message, $data = null, $code = 200) {
    http_response_code($code);
    echo json_encode([
        "success" => $success,
        "message" => $message,
        "data" => $data
    ]);
    exit();
}

// Helper function to authenticate request using Bearer JWT token
function getAuthUser($db) {
    $headers = apache_request_headers();
    $authHeader = isset($headers['Authorization']) ? $headers['Authorization'] : '';

    if (empty($authHeader) && isset($_SERVER['HTTP_AUTHORIZATION'])) {
        $authHeader = $_SERVER['HTTP_AUTHORIZATION'];
    }

    if (empty($authHeader)) {
        sendResponse(false, "Authorization header not found", null, 401);
    }

    if (preg_match('/Bearer\s(\S+)/', $authHeader, $matches)) {
        $token = $matches[1];
        $decoded = JWT::decode($token);
        
        if ($decoded && isset($decoded['uid'])) {
            // Verify user exists in database
            $stmt = $db->prepare("SELECT uid, name, email, created_at FROM users WHERE uid = :uid");
            $stmt->execute(['uid' => $decoded['uid']]);
            $user = $stmt->fetch();
            
            if ($user) {
                return $user;
            }
        }
    }
    
    sendResponse(false, "Invalid or expired authorization token", null, 401);
}

// Helper to get raw JSON inputs
function getJsonInput() {
    $input = file_get_contents("php://input");
    return json_decode($input, true) ?: [];
}
?>
