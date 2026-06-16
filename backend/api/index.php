<?php
require_once __DIR__ . '/config/db.php';

$dbHelper = new Database();
$dbConnected = false;
$dbError = "";
$stats = [
    'users' => 0,
    'expenses' => 0,
    'budgets' => 0,
    'transactions' => 0
];

try {
    $db = $dbHelper->getConnection();
    if ($db) {
        $dbConnected = true;
        
        // Fetch stats if tables exist
        $tables = ['users', 'expenses', 'budgets', 'transactions'];
        foreach ($tables as $table) {
            $stmt = $db->query("SELECT COUNT(*) as cnt FROM `{$table}`");
            if ($stmt) {
                $stats[$table] = $stmt->fetch()['cnt'];
            }
        }
    }
} catch (Exception $e) {
    $dbError = $e->getMessage();
}
?>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>FinSage API Dashboard</title>
    <link rel="preconnect" href="https://fonts.googleapis.com">
    <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
    <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@300;400;500;600;700&display=swap" rel="stylesheet">
    <style>
        :root {
            --bg-color: #0f172a;
            --card-bg: rgba(30, 41, 59, 0.7);
            --border-color: rgba(255, 255, 255, 0.08);
            --primary: #10b981;
            --primary-glow: rgba(16, 185, 129, 0.15);
            --text-main: #f8fafc;
            --text-muted: #94a3b8;
            --accent-blue: #3b82f6;
            --accent-purple: #8b5cf6;
            --danger: #ef4444;
        }

        * {
            box-sizing: border-box;
            margin: 0;
            padding: 0;
        }

        body {
            font-family: 'Plus Jakarta Sans', sans-serif;
            background-color: var(--bg-color);
            background-image: 
                radial-gradient(at 0% 0%, rgba(16, 185, 129, 0.1) 0px, transparent 50%),
                radial-gradient(at 100% 100%, rgba(59, 130, 246, 0.1) 0px, transparent 50%);
            background-attachment: fixed;
            color: var(--text-main);
            min-height: 100vh;
            display: flex;
            flex-direction: column;
            justify-content: space-between;
            overflow-x: hidden;
        }

        .container {
            max-width: 1100px;
            margin: 0 auto;
            padding: 40px 20px;
            width: 100%;
        }

        header {
            display: flex;
            justify-content: space-between;
            align-items: center;
            margin-bottom: 40px;
            padding-bottom: 20px;
            border-bottom: 1px solid var(--border-color);
        }

        .logo {
            display: flex;
            align-items: center;
            gap: 12px;
            font-size: 24px;
            font-weight: 700;
            letter-spacing: -0.5px;
            background: linear-gradient(135deg, #10b981, #3b82f6);
            -webkit-background-clip: text;
            -webkit-text-fill-color: transparent;
        }

        .logo-icon {
            font-size: 28px;
            background: none;
            -webkit-text-fill-color: initial;
        }

        .status-badge {
            display: flex;
            align-items: center;
            gap: 8px;
            padding: 8px 16px;
            border-radius: 99px;
            font-size: 14px;
            font-weight: 600;
            background-color: rgba(30, 41, 59, 0.8);
            border: 1px solid var(--border-color);
        }

        .status-dot {
            width: 8px;
            height: 8px;
            border-radius: 50%;
            background-color: var(--danger);
            box-shadow: 0 0 10px var(--danger);
        }

        .status-dot.active {
            background-color: var(--primary);
            box-shadow: 0 0 10px var(--primary);
        }

        .hero {
            text-align: center;
            margin-bottom: 50px;
            padding: 40px 20px;
            border-radius: 24px;
            background: linear-gradient(135deg, rgba(30, 41, 59, 0.4), rgba(15, 23, 42, 0.6));
            border: 1px solid var(--border-color);
            backdrop-filter: blur(8px);
        }

        .hero h1 {
            font-size: 36px;
            font-weight: 800;
            margin-bottom: 12px;
            letter-spacing: -0.5px;
        }

        .hero p {
            font-size: 16px;
            color: var(--text-muted);
            max-width: 600px;
            margin: 0 auto;
        }

        .grid {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
            gap: 20px;
            margin-bottom: 50px;
        }

        .card {
            background-color: var(--card-bg);
            border: 1px solid var(--border-color);
            border-radius: 20px;
            padding: 24px;
            backdrop-filter: blur(12px);
            transition: all 0.3s ease;
            position: relative;
            overflow: hidden;
        }

        .card::before {
            content: '';
            position: absolute;
            top: 0;
            left: 0;
            width: 100%;
            height: 4px;
            background: linear-gradient(90deg, transparent, var(--primary), transparent);
            opacity: 0;
            transition: opacity 0.3s ease;
        }

        .card:hover {
            transform: translateY(-5px);
            border-color: rgba(16, 185, 129, 0.3);
            box-shadow: 0 10px 25px -5px rgba(0, 0, 0, 0.3);
        }

        .card:hover::before {
            opacity: 1;
        }

        .card-title {
            font-size: 14px;
            color: var(--text-muted);
            text-transform: uppercase;
            font-weight: 600;
            letter-spacing: 0.5px;
            margin-bottom: 8px;
        }

        .card-value {
            font-size: 36px;
            font-weight: 700;
            color: var(--text-main);
        }

        .card-icon {
            position: absolute;
            right: 20px;
            bottom: 20px;
            font-size: 40px;
            opacity: 0.08;
        }

        .endpoints-section {
            background-color: var(--card-bg);
            border: 1px solid var(--border-color);
            border-radius: 24px;
            padding: 30px;
            backdrop-filter: blur(12px);
            margin-bottom: 40px;
        }

        .endpoints-section h2 {
            font-size: 20px;
            font-weight: 700;
            margin-bottom: 20px;
            display: flex;
            align-items: center;
            gap: 10px;
        }

        .route-row {
            display: grid;
            grid-template-columns: 100px 1fr 250px;
            padding: 14px 20px;
            border-bottom: 1px solid rgba(255, 255, 255, 0.04);
            align-items: center;
            transition: background 0.2s ease;
            border-radius: 8px;
        }

        .route-row:hover {
            background-color: rgba(255, 255, 255, 0.02);
        }

        .route-row:last-child {
            border-bottom: none;
        }

        .method {
            display: inline-block;
            font-size: 12px;
            font-weight: 700;
            padding: 4px 8px;
            border-radius: 6px;
            text-align: center;
            text-transform: uppercase;
            width: max-content;
        }

        .method.post {
            background-color: rgba(16, 185, 129, 0.15);
            color: #10b981;
            border: 1px solid rgba(16, 185, 129, 0.2);
        }

        .method.get {
            background-color: rgba(59, 130, 246, 0.15);
            color: #3b82f6;
            border: 1px solid rgba(59, 130, 246, 0.2);
        }

        .method.put {
            background-color: rgba(245, 158, 11, 0.15);
            color: #f59e0b;
            border: 1px solid rgba(245, 158, 11, 0.2);
        }

        .method.delete {
            background-color: rgba(239, 68, 68, 0.15);
            color: #ef4444;
            border: 1px solid rgba(239, 68, 68, 0.2);
        }

        .path {
            font-family: monospace;
            font-size: 14px;
            color: #cbd5e1;
        }

        .desc {
            font-size: 13px;
            color: var(--text-muted);
            text-align: right;
        }

        footer {
            text-align: center;
            padding: 30px 20px;
            color: var(--text-muted);
            font-size: 12px;
            border-top: 1px solid var(--border-color);
        }

        @media (max-width: 768px) {
            .route-row {
                grid-template-columns: 1fr;
                gap: 8px;
                padding: 16px;
                text-align: left;
            }
            .desc {
                text-align: left;
                margin-top: 4px;
            }
        }
    </style>
</head>
<body>
    <div class="container">
        <header>
            <div class="logo">
                <span class="logo-icon">🧠</span> FinSage API
            </div>
            <div class="status-badge">
                <div class="status-dot <?php echo $dbConnected ? 'active' : ''; ?>"></div>
                <span>Server Status: <?php echo $dbConnected ? 'Online' : 'Offline'; ?></span>
            </div>
        </header>

        <section class="hero">
            <h1>FinSage Personal Finance Backend</h1>
            <p>Welcome to the PHP & MySQL backend dashboard. All APIs are live and active. The mobile application will communicate directly with these endpoints during local operations.</p>
        </section>

        <?php if (!$dbConnected): ?>
        <div style="background-color: rgba(239, 68, 68, 0.1); border: 1px solid rgba(239, 68, 68, 0.2); border-radius: 16px; padding: 20px; margin-bottom: 40px;">
            <h3 style="color: var(--danger); margin-bottom: 8px;">Database Setup Required</h3>
            <p style="font-size: 14px; color: var(--text-muted);">
                Could not connect to MySQL server. Please make sure that Apache and MySQL are running in your XAMPP Control Panel.
                <br><br>
                <strong>Error Details:</strong> <?php echo htmlspecialchars($dbError); ?>
            </p>
        </div>
        <?php endif; ?>

        <div class="grid">
            <div class="card">
                <div class="card-title">Total Users</div>
                <div class="card-value"><?php echo $stats['users']; ?></div>
                <div class="card-icon">👥</div>
            </div>
            <div class="card">
                <div class="card-title">Total Expenses</div>
                <div class="card-value"><?php echo $stats['expenses']; ?></div>
                <div class="card-icon">💸</div>
            </div>
            <div class="card">
                <div class="card-title">Active Budgets</div>
                <div class="card-value"><?php echo $stats['budgets']; ?></div>
                <div class="card-icon">🎯</div>
            </div>
            <div class="card">
                <div class="card-title">Transactions Logged</div>
                <div class="card-value"><?php echo $stats['transactions']; ?></div>
                <div class="card-icon">📈</div>
            </div>
        </div>

        <section class="endpoints-section">
            <h2>🔗 Active API Endpoints</h2>
            <div style="margin-top: 20px;">
                <div class="route-row">
                    <span class="method post">POST</span>
                    <span class="path">/backend/api/auth/register.php</span>
                    <span class="desc">Create new user account</span>
                </div>
                <div class="route-row">
                    <span class="method post">POST</span>
                    <span class="path">/backend/api/auth/login.php</span>
                    <span class="desc">Verify credentials & get JWT</span>
                </div>
                <div class="route-row">
                    <span class="method get">GET</span>
                    <span class="path">/backend/api/auth/me.php</span>
                    <span class="desc">Get logged-in user profile</span>
                </div>
                <div class="route-row">
                    <span class="method post">POST</span>
                    <span class="path">/backend/api/auth/update_profile.php</span>
                    <span class="desc">Update display name</span>
                </div>
                <div class="route-row">
                    <span class="method get">GET</span>
                    <span class="path">/backend/api/expenses.php</span>
                    <span class="desc">Fetch user expense history</span>
                </div>
                <div class="route-row">
                    <span class="method post">POST</span>
                    <span class="path">/backend/api/expenses.php</span>
                    <span class="desc">Log new expense & sync budget</span>
                </div>
                <div class="route-row">
                    <span class="method put">PUT</span>
                    <span class="path">/backend/api/expenses.php?id={id}</span>
                    <span class="desc">Edit an existing expense</span>
                </div>
                <div class="route-row">
                    <span class="method delete">DELETE</span>
                    <span class="path">/backend/api/expenses.php?id={id}</span>
                    <span class="desc">Remove expense & revert budget</span>
                </div>
                <div class="route-row">
                    <span class="method get">GET</span>
                    <span class="path">/backend/api/budgets.php</span>
                    <span class="desc">Fetch active budget rules</span>
                </div>
                <div class="route-row">
                    <span class="method post">POST</span>
                    <span class="path">/backend/api/budgets.php</span>
                    <span class="desc">Add or modify budget limits</span>
                </div>
                <div class="route-row">
                    <span class="method delete">DELETE</span>
                    <span class="path">/backend/api/budgets.php?id={id}</span>
                    <span class="desc">Remove category budget rule</span>
                </div>
                <div class="route-row">
                    <span class="method get">GET</span>
                    <span class="path">/backend/api/transactions.php</span>
                    <span class="desc">List all financial transactions</span>
                </div>
                <div class="route-row">
                    <span class="method post">POST</span>
                    <span class="path">/backend/api/transactions.php</span>
                    <span class="desc">Log income or adjust transaction</span>
                </div>
                <div class="route-row">
                    <span class="method delete">DELETE</span>
                    <span class="path">/backend/api/transactions.php?id={id}</span>
                    <span class="desc">Delete transaction entry</span>
                </div>
            </div>
        </section>
    </div>

    <footer>
        FinSage Personal Finance System • Running on local XAMPP Server
    </footer>
</body>
</html>
