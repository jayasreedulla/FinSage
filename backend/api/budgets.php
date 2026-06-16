<?php
require_once __DIR__ . '/common.php';

$dbHelper = new Database();
$db = $dbHelper->getConnection();

// Authenticate user
$user = getAuthUser($db);
$userId = $user['uid'];

$method = $_SERVER['REQUEST_METHOD'];

switch ($method) {
    case 'GET':
        // List all budgets
        try {
            $stmt = $db->prepare("SELECT id, user_id as userId, category, limit_amount as limitAmount, spent_amount as spentAmount, period FROM budgets WHERE user_id = :user_id");
            $stmt->execute(['user_id' => $userId]);
            $budgets = $stmt->fetchAll();
            
            // Format numbers correctly as floats
            foreach ($budgets as &$budget) {
                $budget['limitAmount'] = (float)$budget['limitAmount'];
                $budget['spentAmount'] = (float)$budget['spentAmount'];
            }
            
            sendResponse(true, "Budgets retrieved successfully", $budgets);
        } catch (PDOException $e) {
            sendResponse(false, "Failed to retrieve budgets: " . $e->getMessage(), null, 500);
        }
        break;

    case 'POST':
        // Create or update budget
        $input = getJsonInput();
        $category = isset($input['category']) ? trim($input['category']) : '';
        $limitAmount = isset($input['limitAmount']) ? (double)$input['limitAmount'] : 0.0;

        if (empty($category) || $limitAmount < 0) {
            sendResponse(false, "Category and non-negative limitAmount are required", null, 400);
        }

        try {
            // Recalculate spent amount from current expenses
            $stmt = $db->prepare("SELECT COALESCE(SUM(amount), 0) as spent FROM expenses WHERE user_id = :user_id AND category = :category");
            $stmt->execute(['user_id' => $userId, 'category' => $category]);
            $spentAmount = (double)$stmt->fetch()['spent'];

            // Check if budget exists
            $stmt = $db->prepare("SELECT id FROM budgets WHERE user_id = :user_id AND category = :category");
            $stmt->execute(['user_id' => $userId, 'category' => $category]);
            $existing = $stmt->fetch();

            if ($existing) {
                $id = $existing['id'];
                $stmt = $db->prepare("UPDATE budgets SET limit_amount = :limit_amount, spent_amount = :spent_amount WHERE id = :id");
                $stmt->execute([
                    'limit_amount' => $limitAmount,
                    'spent_amount' => $spentAmount,
                    'id' => $id
                ]);
            } else {
                $id = "budget_" . bin2hex(random_bytes(16));
                $stmt = $db->prepare("INSERT INTO budgets (id, user_id, category, limit_amount, spent_amount) VALUES (:id, :user_id, :category, :limit_amount, :spent_amount)");
                $stmt->execute([
                    'id' => $id,
                    'user_id' => $userId,
                    'category' => $category,
                    'limit_amount' => $limitAmount,
                    'spent_amount' => $spentAmount
                ]);
            }

            $budgetResponse = [
                "id" => $id,
                "userId" => $userId,
                "category" => $category,
                "limitAmount" => $limitAmount,
                "spentAmount" => $spentAmount,
                "period" => "Monthly"
            ];

            sendResponse(true, "Budget saved successfully", $budgetResponse);
        } catch (PDOException $e) {
            sendResponse(false, "Failed to save budget: " . $e->getMessage(), null, 500);
        }
        break;

    case 'DELETE':
        // Delete budget
        $id = isset($_GET['id']) ? trim($_GET['id']) : '';

        if (empty($id)) {
            sendResponse(false, "Budget ID is required in URL", null, 400);
        }

        try {
            $stmt = $db->prepare("DELETE FROM budgets WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $id, 'user_id' => $userId]);

            sendResponse(true, "Budget deleted successfully");
        } catch (PDOException $e) {
            sendResponse(false, "Failed to delete budget: " . $e->getMessage(), null, 500);
        }
        break;

    default:
        sendResponse(false, "Method not allowed", null, 405);
}
?>
