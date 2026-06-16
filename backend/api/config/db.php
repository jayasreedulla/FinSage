<?php
class Database {
    private $host = "127.0.0.1";
    private $db_name = "finsage_db";
    private $username = "root";
    private $password = "";
    private $conn = null;

    public function getConnection() {
        if ($this->conn !== null) {
            return $this->conn;
        }

        try {
            // First connect without database selection to ensure we can create it if missing
            $dsn = "mysql:host=" . $this->host . ";charset=utf8mb4";
            $options = [
                PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
                PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
                PDO::ATTR_EMULATE_PREPARES => false
            ];
            $pdo = new PDO($dsn, $this->username, $this->password, $options);

            // Create database if not exists
            $pdo->exec("CREATE DATABASE IF NOT EXISTS `{$this->db_name}` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;");
            
            // Reconnect/Select the database
            $pdo->exec("USE `{$this->db_name}`;");
            
            // Create tables if not exists
            $this->createTables($pdo);

            $this->conn = $pdo;
        } catch (PDOException $exception) {
            header('Content-Type: application/json; charset=utf-8');
            echo json_encode([
                "success" => false,
                "message" => "Database connection error: " . $exception->getMessage()
            ]);
            exit;
        }

        return $this->conn;
    }

    private function createTables($pdo) {
        // Users Table
        $pdo->exec("CREATE TABLE IF NOT EXISTS `users` (
            `uid` VARCHAR(64) NOT NULL,
            `name` VARCHAR(100) NOT NULL,
            `email` VARCHAR(150) NOT NULL,
            `password` VARCHAR(255) NOT NULL,
            `created_at` BIGINT NOT NULL,
            PRIMARY KEY (`uid`),
            UNIQUE KEY `email_unique` (`email`)
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;");

        // Expenses Table
        $pdo->exec("CREATE TABLE IF NOT EXISTS `expenses` (
            `id` VARCHAR(64) NOT NULL,
            `user_id` VARCHAR(64) NOT NULL,
            `amount` DOUBLE NOT NULL,
            `category` VARCHAR(100) NOT NULL,
            `description` TEXT,
            `date` BIGINT NOT NULL,
            PRIMARY KEY (`id`),
            KEY `user_id_idx` (`user_id`),
            CONSTRAINT `fk_expenses_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`uid`) ON DELETE CASCADE
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;");

        // Budgets Table
        $pdo->exec("CREATE TABLE IF NOT EXISTS `budgets` (
            `id` VARCHAR(64) NOT NULL,
            `user_id` VARCHAR(64) NOT NULL,
            `category` VARCHAR(100) NOT NULL,
            `limit_amount` DOUBLE NOT NULL,
            `spent_amount` DOUBLE DEFAULT 0.0,
            `period` VARCHAR(50) DEFAULT 'Monthly',
            PRIMARY KEY (`id`),
            UNIQUE KEY `unique_user_category` (`user_id`, `category`),
            CONSTRAINT `fk_budgets_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`uid`) ON DELETE CASCADE
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;");

        // Transactions Table
        $pdo->exec("CREATE TABLE IF NOT EXISTS `transactions` (
            `id` VARCHAR(64) NOT NULL,
            `user_id` VARCHAR(64) NOT NULL,
            `type` VARCHAR(20) NOT NULL,
            `amount` DOUBLE NOT NULL,
            `category` VARCHAR(100) NOT NULL,
            `description` TEXT,
            `date` BIGINT NOT NULL,
            PRIMARY KEY (`id`),
            KEY `user_transaction_idx` (`user_id`),
            CONSTRAINT `fk_transactions_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`uid`) ON DELETE CASCADE
        ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;");
    }
}
?>
