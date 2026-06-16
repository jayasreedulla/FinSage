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
        // List all expenses
        try {
            $stmt = $db->prepare("SELECT id, user_id as userId, amount, category, description, date FROM expenses WHERE user_id = :user_id ORDER BY date DESC");
            $stmt->execute(['user_id' => $userId]);
            $expenses = $stmt->fetchAll();
            
            // Format numbers correctly as floats
            foreach ($expenses as &$exp) {
                $exp['amount'] = (float)$exp['amount'];
                $exp['date'] = (int)$exp['date'];
            }
            
            sendResponse(true, "Expenses retrieved successfully", $expenses);
        } catch (PDOException $e) {
            sendResponse(false, "Failed to retrieve expenses: " . $e->getMessage(), null, 500);
        }
        break;

    case 'POST':
        // Add new expense
        $input = getJsonInput();
        $id = isset($input['id']) ? trim($input['id']) : '';
        $amount = isset($input['amount']) ? (double)$input['amount'] : 0.0;
        $category = isset($input['category']) ? trim($input['category']) : '';
        $description = isset($input['description']) ? trim($input['description']) : '';
        $date = isset($input['date']) ? (int)$input['date'] : round(microtime(true) * 1000);

        if (empty($id) || empty($category) || $amount <= 0) {
            sendResponse(false, "Invalid ID, category or amount", null, 400);
        }

        try {
            $db->beginTransaction();

            // Insert into expenses
            $stmt = $db->prepare("INSERT INTO expenses (id, user_id, amount, category, description, date) VALUES (:id, :user_id, :amount, :category, :description, :date)");
            $stmt->execute([
                'id' => $id,
                'user_id' => $userId,
                'amount' => $amount,
                'category' => $category,
                'description' => $description,
                'date' => $date
            ]);

            // Insert into transactions
            $transactionId = "t_exp_" . $id;
            $stmt = $db->prepare("INSERT INTO transactions (id, user_id, type, amount, category, description, date) VALUES (:id, :user_id, :type, :amount, :category, :description, :date)");
            $stmt->execute([
                'id' => $transactionId,
                'user_id' => $userId,
                'type' => 'EXPENSE',
                'amount' => $amount,
                'category' => $category,
                'description' => $description,
                'date' => $date
            ]);

            // Update budget spent amount
            $stmt = $db->prepare("UPDATE budgets SET spent_amount = (SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE user_id = :user_id AND category = :category) WHERE user_id = :user_id AND category = :category");
            $stmt->execute([
                'user_id' => $userId,
                'category' => $category
            ]);

            $db->commit();

            $createdExpense = [
                "id" => $id,
                "userId" => $userId,
                "amount" => $amount,
                "category" => $category,
                "description" => $description,
                "date" => $date
            ];

            sendResponse(true, "Expense added successfully", $createdExpense, 201);
        } catch (PDOException $e) {
            $db->rollBack();
            sendResponse(false, "Failed to add expense: " . $e->getMessage(), null, 500);
        }
        break;

    case 'PUT':
        // Edit expense
        $id = isset($_GET['id']) ? trim($_GET['id']) : '';
        $input = getJsonInput();
        
        if (empty($id)) {
            sendResponse(false, "Expense ID is required in URL", null, 400);
        }

        $amount = isset($input['amount']) ? (double)$input['amount'] : 0.0;
        $category = isset($input['category']) ? trim($input['category']) : '';
        $description = isset($input['description']) ? trim($input['description']) : '';
        $date = isset($input['date']) ? (int)$input['date'] : 0;

        if (empty($category) || $amount <= 0 || $date <= 0) {
            sendResponse(false, "Invalid category, amount, or date", null, 400);
        }

        try {
            // Fetch old expense first to know the old category for budget recalculation
            $stmt = $db->prepare("SELECT category FROM expenses WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $id, 'user_id' => $userId]);
            $oldExpense = $stmt->fetch();

            if (!$oldExpense) {
                sendResponse(false, "Expense not found", null, 404);
            }
            $oldCategory = $oldExpense['category'];

            $db->beginTransaction();

            // Update expense
            $stmt = $db->prepare("UPDATE expenses SET amount = :amount, category = :category, description = :description, date = :date WHERE id = :id AND user_id = :user_id");
            $stmt->execute([
                'amount' => $amount,
                'category' => $category,
                'description' => $description,
                'date' => $date,
                'id' => $id,
                'user_id' => $userId
            ]);

            // Update matching transaction
            $transactionId = "t_exp_" . $id;
            $stmt = $db->prepare("UPDATE transactions SET amount = :amount, category = :category, description = :description, date = :date WHERE id = :id AND user_id = :user_id");
            $stmt->execute([
                'amount' => $amount,
                'category' => $category,
                'description' => $description,
                'date' => $date,
                'id' => $transactionId,
                'user_id' => $userId
            ]);

            // Recalculate budget spent for new category
            $stmt = $db->prepare("UPDATE budgets SET spent_amount = (SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE user_id = :user_id AND category = :category) WHERE user_id = :user_id AND category = :category");
            $stmt->execute([
                'user_id' => $userId,
                'category' => $category
            ]);

            // Recalculate budget spent for old category if it changed
            if ($oldCategory !== $category) {
                $stmt->execute([
                    'user_id' => $userId,
                    'category' => $oldCategory
                ]);
            }

            $db->commit();

            $updatedExpense = [
                "id" => $id,
                "userId" => $userId,
                "amount" => $amount,
                "category" => $category,
                "description" => $description,
                "date" => $date
            ];

            sendResponse(true, "Expense updated successfully", $updatedExpense);
        } catch (PDOException $e) {
            $db->rollBack();
            sendResponse(false, "Failed to update expense: " . $e->getMessage(), null, 500);
        }
        break;

    case 'DELETE':
        // Delete expense
        $id = isset($_GET['id']) ? trim($_GET['id']) : '';

        if (empty($id)) {
            sendResponse(false, "Expense ID is required in URL", null, 400);
        }

        try {
            // Fetch expense to find category
            $stmt = $db->prepare("SELECT category FROM expenses WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $id, 'user_id' => $userId]);
            $expense = $stmt->fetch();

            if (!$expense) {
                sendResponse(false, "Expense not found", null, 404);
            }
            $category = $expense['category'];

            $db->beginTransaction();

            // Delete expense
            $stmt = $db->prepare("DELETE FROM expenses WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $id, 'user_id' => $userId]);

            // Delete transaction
            $transactionId = "t_exp_" . $id;
            $stmt = $db->prepare("DELETE FROM transactions WHERE id = :id AND user_id = :user_id");
            $stmt->execute(['id' => $transactionId, 'user_id' => $userId]);

            // Recalculate budget spent
            $stmt = $db->prepare("UPDATE budgets SET spent_amount = (SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE user_id = :user_id AND category = :category) WHERE user_id = :user_id AND category = :category");
            $stmt->execute([
                'user_id' => $userId,
                'category' => $category
            ]);

            $db->commit();

            sendResponse(true, "Expense deleted successfully");
        } catch (PDOException $e) {
            $db->rollBack();
            sendResponse(false, "Failed to delete expense: " . $e->getMessage(), null, 500);
        }
        break;

    default:
        sendResponse(false, "Method not allowed", null, 405);
}
?>
