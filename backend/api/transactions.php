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
        // List all transactions
        try {
            $stmt = $db->prepare("SELECT id, user_id as userId, type, amount, category, description, date FROM transactions WHERE user_id = :user_id ORDER BY date DESC");
            $stmt->execute(['user_id' => $userId]);
            $transactions = $stmt->fetchAll();
            
            // Format types correctly
            foreach ($transactions as &$trans) {
                $trans['amount'] = (float)$trans['amount'];
                $trans['date'] = (int)$trans['date'];
            }
            
            sendResponse(true, "Transactions retrieved successfully", $transactions);
        } catch (PDOException $e) {
            sendResponse(false, "Failed to retrieve transactions: " . $e->getMessage(), null, 500);
        }
        break;

    case 'POST':
        // Add or update a transaction (usually INCOME, since EXPENSE is handled by expenses.php)
        $input = getJsonInput();
        $id = isset($input['id']) ? trim($input['id']) : '';
        $type = isset($input['type']) ? trim($input['type']) : 'INCOME';
        $amount = isset($input['amount']) ? (double)$input['amount'] : 0.0;
        $category = isset($input['category']) ? trim($input['category']) : '';
        $description = isset($input['description']) ? trim($input['description']) : '';
        $date = isset($input['date']) ? (int)$input['date'] : round(microtime(true) * 1000);

        if (empty($id) || empty($category) || $amount <= 0) {
            sendResponse(false, "Invalid transaction details", null, 400);
        }

        try {
            // Check if transaction exists to support both create and update
            $stmt = $db->prepare("SELECT id FROM transactions WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $id, 'user_id' => $userId]);
            $existing = $stmt->fetch();

            if ($existing) {
                // Update existing transaction
                $stmt = $db->prepare("UPDATE transactions SET type = :type, amount = :amount, category = :category, description = :description, date = :date WHERE id = :id AND user_id = :user_id");
                $stmt->execute([
                    'type' => $type,
                    'amount' => $amount,
                    'category' => $category,
                    'description' => $description,
                    'date' => $date,
                    'id' => $id,
                    'user_id' => $userId
                ]);
            } else {
                // Insert new transaction
                $stmt = $db->prepare("INSERT INTO transactions (id, user_id, type, amount, category, description, date) VALUES (:id, :user_id, :type, :amount, :category, :description, :date)");
                $stmt->execute([
                    'id' => $id,
                    'user_id' => $userId,
                    'type' => $type,
                    'amount' => $amount,
                    'category' => $category,
                    'description' => $description,
                    'date' => $date
                ]);
            }

            $transactionResponse = [
                "id" => $id,
                "userId" => $userId,
                "type" => $type,
                "amount" => $amount,
                "category" => $category,
                "description" => $description,
                "date" => $date
            ];

            sendResponse(true, "Transaction saved successfully", $transactionResponse);
        } catch (PDOException $e) {
            sendResponse(false, "Failed to save transaction: " . $e->getMessage(), null, 500);
        }
        break;

    case 'DELETE':
        // Delete transaction
        $id = isset($_GET['id']) ? trim($_GET['id']) : '';

        if (empty($id)) {
            sendResponse(false, "Transaction ID is required in URL", null, 400);
        }

        try {
            $db->beginTransaction();

            // If it is an expense transaction, we should also delete the corresponding expense and recalculate budget spent!
            if (strpos($id, 't_exp_') === 0) {
                $expenseId = substr($id, 6); // Extract the original expense ID
                
                // Fetch expense to find category
                $stmt = $db->prepare("SELECT category FROM expenses WHERE id = :id AND user_id = :user_id");
                $stmt->execute(['id' => $expenseId, 'user_id' => $userId]);
                $expense = $stmt->fetch();

                if ($expense) {
                    $category = $expense['category'];
                    // Delete the expense
                    $stmt = $db->prepare("DELETE FROM expenses WHERE id = :id AND user_id = :user_id");
                    $stmt->execute(['id' => $expenseId, 'user_id' => $userId]);

                    // Recalculate budget spent
                    $stmt = $db->prepare("UPDATE budgets SET spent_amount = (SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE user_id = :user_id AND category = :category) WHERE user_id = :user_id AND category = :category");
                    $stmt->execute([
                        'user_id' => $userId,
                        'category' => $category
                    ]);
                }
            }

            // Delete transaction
            $stmt = $db->prepare("DELETE FROM transactions WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $id, 'user_id' => $userId]);

            $db->commit();

            sendResponse(true, "Transaction deleted successfully");
        } catch (PDOException $e) {
            $db->rollBack();
            sendResponse(false, "Failed to delete transaction: " . $e->getMessage(), null, 500);
        }
        break;

    default:
        sendResponse(false, "Method not allowed", null, 405);
}
?>
