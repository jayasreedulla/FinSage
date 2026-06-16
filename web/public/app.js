// FinSage Web Application State
let isDemoMode = false;
let token = localStorage.getItem('token') || null;
let currentUser = null;

// Mock Store for Local Demo Mode
let mockData = {
    user: {
        name: 'FinSage Explorer',
        email: 'explorer@finsage.local',
        phone: '+1 (555) 019-2834',
        level: 1,
        xp: 35,
        healthScore: 92
    },
    transactions: [
        { id: 't1', title: 'Monthly Salary', amount: 3500.00, date: new Date(Date.now() - 10 * 24 * 3600 * 1000).toISOString().split('T')[0], category: 'Salary', isIncome: true, paymentMethod: 'Bank Transfer', notes: 'Main job paycheck' },
        { id: 't2', title: 'Whole Foods Groceries', amount: 124.50, date: new Date(Date.now() - 2 * 24 * 3600 * 1000).toISOString().split('T')[0], category: 'Food', isIncome: false, paymentMethod: 'Debit Card', notes: 'Weekly groceries' },
        { id: 't3', title: 'Netflix Subscription', amount: 15.49, date: new Date(Date.now() - 5 * 24 * 3600 * 1000).toISOString().split('T')[0], category: 'Entertainment', isIncome: false, paymentMethod: 'Credit Card', notes: 'Monthly premium' },
        { id: 't4', title: 'Gas Station Fuel', amount: 45.00, date: new Date(Date.now() - 1 * 24 * 3600 * 1000).toISOString().split('T')[0], category: 'Transport', isIncome: false, paymentMethod: 'Cash', notes: 'Car refueling' }
    ],
    budgets: [
        { id: 'b1', name: 'Food Budget', category: 'Food', limit: 400.00, spent: 124.50, period: 'Monthly' },
        { id: 'b2', name: 'Entertainment Budget', category: 'Entertainment', limit: 100.00, spent: 15.49, period: 'Monthly' },
        { id: 'b3', name: 'Transport Budget', category: 'Transport', limit: 200.00, spent: 45.00, period: 'Monthly' }
    ],
    goals: [
        { id: 'g1', name: 'Emergency Fund', targetAmount: 2000, savedAmount: 500, deadline: '2026-12-31', status: 'In Progress' },
        { id: 'g2', name: 'New iPad', targetAmount: 800, savedAmount: 800, deadline: '2026-08-15', status: 'Completed' }
    ],
    achievements: [
        { id: 'a1', title: 'First Step', description: 'Log your very first transaction', xpReward: 100, isUnlocked: true },
        { id: 'a2', title: 'Budget Planner', description: 'Create your first category budget rule', xpReward: 150, isUnlocked: true },
        { id: 'a3', title: 'Goal Chaser', description: 'Create your first savings goal', xpReward: 200, isUnlocked: false },
        { id: 'a4', title: 'Sage Financialist', description: 'Maintain a Financial Health Score above 90 for 7 days', xpReward: 500, isUnlocked: false }
    ]
};

// Charts Global Instances
let spendingTrendChart = null;
let categoryBreakdownChart = null;

// INIT WEB APPLICATION
document.addEventListener('DOMContentLoaded', async () => {
    // Initialize Lucide Icons
    lucide.createIcons();
    
    // Set current date in modals
    document.getElementById('txn-date').value = new Date().toISOString().split('T')[0];

    // Setup Form Listeners
    setupForms();

    // Check auth session
    await checkSession();
});

// Setup Forms submission events
function setupForms() {
    // Login Submission
    document.getElementById('login-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const email = document.getElementById('login-email').value;
        const password = document.getElementById('login-password').value;
        
        await handleLogin(email, password);
    });

    // Signup Submission
    document.getElementById('signup-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        const name = document.getElementById('signup-name').value;
        const email = document.getElementById('signup-email').value;
        const phone = document.getElementById('signup-phone').value;
        const password = document.getElementById('signup-password').value;

        await handleSignup(name, email, phone, password);
    });

    // Transaction Modal Submission
    document.getElementById('modal-transaction-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        await saveTransaction();
    });

    // Inline Budget Submission
    document.getElementById('budget-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        await saveBudget();
    });

    // Inline Goal Submission
    document.getElementById('goal-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        await saveGoal();
    });

    // Goal Contribution Modal Submission
    document.getElementById('modal-savings-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        await saveGoalContribution();
    });

    // Chat Message Send
    document.getElementById('chat-input-form').addEventListener('submit', (e) => {
        e.preventDefault();
        sendChatMessage();
    });

    // Profile Edit Submission
    document.getElementById('profile-update-form').addEventListener('submit', async (e) => {
        e.preventDefault();
        await saveProfileEdit();
    });
}

// CHECK SESSION ON STARTUP
async function checkSession() {
    const onboarded = localStorage.getItem('onboarded');
    if (!onboarded) {
        document.getElementById('onboarding-overlay').classList.add('active');
        return;
    } else {
        document.getElementById('onboarding-overlay').classList.add('hidden');
    }

    if (!token) {
        showAuthScreen();
        return;
    }

    try {
        // Try contacting Node API Server
        const response = await fetch('/api/auth/me', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const resData = await response.json();
        
        if (resData.success) {
            currentUser = resData.user;
            showMainApp();
        } else {
            localStorage.removeItem('token');
            showAuthScreen();
        }
    } catch (err) {
        console.warn('Backend server unreachable. Falling back to Local Storage Demo Mode.');
        activateDemoMode();
    }
}

// ENABLE DEMO MODE (In-Browser Storage)
function activateDemoMode() {
    isDemoMode = true;
    showToast('Offline Demo Mode Active (Data saved in browser)');
    
    // Load data from LocalStorage if present, otherwise seed
    const storedData = localStorage.getItem('mockData');
    if (storedData) {
        mockData = JSON.parse(storedData);
    } else {
        localStorage.setItem('mockData', JSON.stringify(mockData));
    }
    
    currentUser = mockData.user;
    showMainApp();
}

// TOAST NOTIFICATIONS
function showToast(message) {
    const toast = document.getElementById('toast-banner');
    toast.textContent = message;
    toast.classList.add('show');
    setTimeout(() => {
        toast.classList.remove('show');
    }, 3500);
}

// ONBOARDING SCREEN NAVIGATION
function nextStep(step) {
    document.querySelectorAll('.onboarding-step').forEach(el => el.classList.remove('active'));
    document.getElementById(`step-${step}`).classList.add('active');
}

function finishOnboarding() {
    localStorage.setItem('onboarded', 'true');
    document.getElementById('onboarding-overlay').classList.add('hidden');
    checkSession();
}

// AUTHENTICATION NAVIGATION & FORMS
function toggleAuthForm(type) {
    if (type === 'signup') {
        document.getElementById('login-form').classList.add('hidden');
        document.getElementById('signup-form').classList.remove('hidden');
    } else {
        document.getElementById('login-form').classList.remove('hidden');
        document.getElementById('signup-form').classList.add('hidden');
    }
}

function showAuthScreen() {
    document.getElementById('auth-container').classList.remove('hidden');
    document.getElementById('main-app').classList.add('hidden');
}

function showMainApp() {
    document.getElementById('auth-container').classList.add('hidden');
    document.getElementById('main-app').classList.remove('hidden');
    
    // Set Sidebar User Pill Details
    document.getElementById('pill-name').textContent = currentUser.name;
    document.getElementById('pill-level').textContent = `Level ${currentUser.level}`;
    document.getElementById('avatar-letter').textContent = currentUser.name.charAt(0).toUpperCase();

    // Set Profile tab edit fields
    document.getElementById('profile-edit-name').value = currentUser.name;
    document.getElementById('profile-edit-phone').value = currentUser.phone || '';

    // Switch to Dashboard Tab by default
    switchTab('dashboard');
}

// LOGIN ACTION
async function handleLogin(email, password) {
    if (isDemoMode || email === 'explorer@finsage.local') {
        activateDemoMode();
        return;
    }

    try {
        const response = await fetch('/api/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });
        const data = await response.json();
        
        if (data.success) {
            token = data.token;
            localStorage.setItem('token', token);
            currentUser = data.user;
            showToast('Welcome to FinSage!');
            showMainApp();
        } else {
            showToast(data.message || 'Login failed.');
        }
    } catch (err) {
        console.error(err);
        showToast('Connection failed. Starting Demo Mode...');
        activateDemoMode();
    }
}

// SIGNUP ACTION
async function handleSignup(name, email, phone, password) {
    try {
        const response = await fetch('/api/auth/signup', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, phone, password })
        });
        const data = await response.json();
        
        if (data.success) {
            token = data.token;
            localStorage.setItem('token', token);
            currentUser = data.user;
            showToast('Account registered successfully!');
            showMainApp();
        } else {
            showToast(data.message || 'Signup failed.');
        }
    } catch (err) {
        console.error(err);
        showToast('Connection failed. Starting Demo Mode...');
        activateDemoMode();
    }
}

// LOGOUT
function logout() {
    localStorage.removeItem('token');
    token = null;
    currentUser = null;
    isDemoMode = false;
    showAuthScreen();
}

// TAB SCREEN SWITCHER
function switchTab(tabId) {
    // Remove active state from all nav items
    document.querySelectorAll('.nav-item, .bottom-nav-item').forEach(el => el.classList.remove('active'));
    
    // Add active state to matching desktop/mobile nav items
    document.querySelectorAll(`.sidebar-nav a, .bottom-nav a`).forEach(el => {
        if (el.getAttribute('onclick').includes(`'${tabId}'`)) {
            el.classList.add('active');
        }
    });

    // Hide all tab panes and show the selected one
    document.querySelectorAll('.tab-pane').forEach(el => el.classList.remove('active'));
    document.getElementById(`tab-${tabId}`).classList.add('active');

    // Update Header Text
    const titleMap = {
        'dashboard': { title: 'Dashboard', sub: 'Your financial overview & gamified progression.' },
        'transactions': { title: 'Transactions Ledger', sub: 'Inspect your financial logs & records.' },
        'budget': { title: 'Budgets & Savings Goals', sub: 'Manage category limits and monitor milestones.' },
        'ai-assistant': { title: 'Sage AI Advisor', sub: 'Ask questions, audit budgets, and receive tips.' },
        'profile': { title: 'Profile & Achievements', sub: 'Manage your level and unlock XP badges.' }
    };

    document.getElementById('current-tab-title').textContent = titleMap[tabId].title;
    document.getElementById('current-tab-subtitle').textContent = titleMap[tabId].sub;

    // Load data specific to tabs
    loadTabData(tabId);
}

// FETCH DATA FOR RELEVANT TABS
async function loadTabData(tabId) {
    if (tabId === 'dashboard') {
        await renderDashboard();
    } else if (tabId === 'transactions') {
        await renderTransactionsTab();
    } else if (tabId === 'budget') {
        await renderBudgetsGoalsTab();
    } else if (tabId === 'profile') {
        renderProfileTab();
    }
}

// RENDER DASHBOARD INTERFACE
async function renderDashboard() {
    // 1. Load data
    const txns = await getTransactions();
    const budgets = await getBudgets();
    const goals = await getGoals();
    
    // 2. Compute balance, income, expense totals
    let balance = 0;
    let income = 0;
    let expense = 0;

    txns.forEach(t => {
        if (t.isIncome) {
            income += t.amount;
            balance += t.amount;
        } else {
            expense += t.amount;
            balance -= t.amount;
        }
    });

    document.getElementById('dash-balance').textContent = `$${balance.toLocaleString(undefined, {minimumFractionDigits: 2, maximumFractionDigits: 2})}`;
    document.getElementById('dash-income').textContent = `+$${income.toLocaleString(undefined, {minimumFractionDigits: 2, maximumFractionDigits: 2})}`;
    document.getElementById('dash-expense').textContent = `-$${expense.toLocaleString(undefined, {minimumFractionDigits: 2, maximumFractionDigits: 2})}`;

    // 3. Render Health Score & Rings
    updateHealthWidget();

    // 4. Render level bar
    updateLevelProgress();

    // 5. Render charts
    renderCharts(txns);

    // 6. Recent transactions
    renderRecentTransactions(txns);

    // 7. Active budgets list
    renderActiveBudgetsList(budgets);
}

// LEVEL PROGRESS RENDERING
function updateLevelProgress() {
    document.getElementById('profile-level-val').textContent = currentUser.level;
    document.getElementById('profile-xp-val').textContent = currentUser.xp;
    document.getElementById('profile-health-val').textContent = currentUser.healthScore;
    
    document.getElementById('level-badge').textContent = `LVL ${currentUser.level}`;

    // Level XP calculation: level threshold: currentLevel * 300 XP
    let previousThreshold = 0;
    let nextThreshold = 200;
    for (let i = 2; i <= currentUser.level; i++) {
        previousThreshold = nextThreshold;
        nextThreshold += i * 300;
    }

    const levelXp = currentUser.xp - previousThreshold;
    const levelMaxXp = nextThreshold - previousThreshold;
    const progressPct = Math.min(100, (levelXp / levelMaxXp) * 100);

    document.getElementById('level-xp-text').textContent = `${levelXp} / ${levelMaxXp} XP`;
    document.getElementById('level-progress-fill').style.width = `${progressPct}%`;
}

// HEALTH SCORE CARD
function updateHealthWidget() {
    const health = currentUser.healthScore;
    document.getElementById('health-value').textContent = health;
    
    const ring = document.getElementById('health-ring');
    
    let color = '#10b981';
    let statusText = 'Excellent! Keep keeping categories within limits.';
    if (health < 40) {
        color = '#ef4444';
        statusText = 'Critical. Overspent budgets and cashflow deficit detected.';
    } else if (health < 75) {
        color = '#f59e0b';
        statusText = 'Warning. Watch category limits to restore budget status.';
    }

    ring.style.background = `conic-gradient(${color} ${health * 3.6}deg, rgba(255, 255, 255, 0.05) 0deg)`;
    document.getElementById('health-status').textContent = statusText;
}

// CHARTS DEFINITIONS
function renderCharts(txns) {
    const canvasTrend = document.getElementById('spendingTrendChart');
    const canvasCategory = document.getElementById('categoryBreakdownChart');

    if (!canvasTrend || !canvasCategory) return;

    // Destroy existing instances if any
    if (spendingTrendChart) spendingTrendChart.destroy();
    if (categoryBreakdownChart) categoryBreakdownChart.destroy();

    // Group expenses by category
    const categoryMap = {};
    txns.filter(t => !t.isIncome).forEach(t => {
        categoryMap[t.category] = (categoryMap[t.category] || 0) + t.amount;
    });

    const categories = Object.keys(categoryMap);
    const categoryAmounts = Object.values(categoryMap);

    // Group transactions by date (Income vs. Expense)
    // Let's summarize the last 5 logs
    const recentTxns = [...txns].reverse().slice(-6);
    const trendLabels = recentTxns.map(t => t.title.slice(0, 10));
    const trendDataExpense = recentTxns.map(t => !t.isIncome ? t.amount : 0);
    const trendDataIncome = recentTxns.map(t => t.isIncome ? t.amount : 0);

    // Render category breakdown Doughnut
    categoryBreakdownChart = new Chart(canvasCategory, {
        type: 'doughnut',
        data: {
            labels: categories.length ? categories : ['No expenses'],
            datasets: [{
                data: categoryAmounts.length ? categoryAmounts : [1],
                backgroundColor: ['#10b981', '#3b82f6', '#8b5cf6', '#f59e0b', '#ef4444', '#ec4899'],
                borderWidth: 0
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom',
                    labels: { color: '#9ca3af', boxWidth: 12, font: { size: 10 } }
                }
            }
        }
    });

    // Render trend Bar Chart
    spendingTrendChart = new Chart(canvasTrend, {
        type: 'bar',
        data: {
            labels: trendLabels.length ? trendLabels : ['No logs'],
            datasets: [
                {
                    label: 'Income',
                    data: trendDataIncome,
                    backgroundColor: '#10b981',
                    borderRadius: 4
                },
                {
                    label: 'Expense',
                    data: trendDataExpense,
                    backgroundColor: '#ef4444',
                    borderRadius: 4
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { display: false }
            },
            scales: {
                x: { grid: { display: false }, ticks: { color: '#9ca3af', font: { size: 9 } } },
                y: { grid: { color: 'rgba(255,255,255,0.03)' }, ticks: { color: '#9ca3af', font: { size: 9 } } }
            }
        }
    });
}

// DASHBOARD LISTS POPULATION
function renderRecentTransactions(txns) {
    const list = document.getElementById('recent-transactions-list');
    list.innerHTML = '';
    
    const recent = txns.slice(0, 4);
    
    if (recent.length === 0) {
        list.innerHTML = `<div class="empty-state">No transactions recorded yet. Click "Add Transaction" to start!</div>`;
        return;
    }

    recent.forEach(t => {
        const item = document.createElement('div');
        item.className = 'item-pill';
        item.innerHTML = `
            <div class="item-left">
                <div class="item-icon">${t.isIncome ? '💰' : '🛒'}</div>
                <div class="item-details">
                    <h5>${escapeHtml(t.title)}</h5>
                    <p>${t.category} • ${t.date.split('T')[0]}</p>
                </div>
            </div>
            <div class="item-value ${t.isIncome ? 'income' : 'expense'}">
                ${t.isIncome ? '+' : '-'}$${t.amount.toFixed(2)}
            </div>
        `;
        list.appendChild(item);
    });
}

function renderActiveBudgetsList(budgets) {
    const list = document.getElementById('dashboard-budgets-list');
    list.innerHTML = '';

    if (budgets.length === 0) {
        list.innerHTML = `<div class="empty-state">No budgets planned. Go to the Budgets tab to plan!</div>`;
        return;
    }

    budgets.slice(0, 3).forEach(b => {
        const pct = Math.min(100, (b.spent / b.limit) * 100);
        const overspent = b.spent > b.limit;
        
        const item = document.createElement('div');
        item.className = 'budget-item-box';
        item.innerHTML = `
            <div class="budget-item-header">
                <span>${escapeHtml(b.category)}</span>
                <span>$${b.spent.toFixed(0)} / $${b.limit.toFixed(0)}</span>
            </div>
            <div class="budget-progress-track">
                <div class="budget-progress-fill ${overspent ? 'overspent' : ''}" style="width: ${pct}%"></div>
            </div>
        `;
        list.appendChild(item);
    });
}

// RENDER FULL TRANSACTIONS TAB
async function renderTransactionsTab() {
    const txns = await getTransactions();
    
    // Populate filter categories
    const categoriesSet = new Set(txns.map(t => t.category));
    const filterCatSelect = document.getElementById('filter-category');
    filterCatSelect.innerHTML = `<option value="all">All Categories</option>`;
    categoriesSet.forEach(c => {
        filterCatSelect.innerHTML += `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`;
    });

    renderTransactionsTableList(txns);
}

function renderTransactionsTableList(txns) {
    const tbody = document.getElementById('full-transactions-list');
    tbody.innerHTML = '';

    if (txns.length === 0) {
        tbody.innerHTML = `<tr><td colspan="6" style="text-align: center; color: var(--text-muted);">No logs found. Try adding a transaction!</td></tr>`;
        return;
    }

    txns.forEach(t => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td class="txn-title-cell">${escapeHtml(t.title)}</td>
            <td><span class="txn-badge">${escapeHtml(t.category)}</span></td>
            <td>${t.date.split('T')[0]}</td>
            <td>${escapeHtml(t.paymentMethod)}</td>
            <td class="txn-amount-val ${t.isIncome ? 'income' : 'expense'}">
                ${t.isIncome ? '+' : '-'}$${t.amount.toFixed(2)}
            </td>
            <td>
                <div class="table-actions">
                    <button class="action-btn-mini delete" onclick="deleteTransactionItem('${t.id || t._id}')" title="Delete Log">
                        <i data-lucide="trash-2"></i>
                    </button>
                </div>
            </td>
        `;
        tbody.appendChild(tr);
    });
    
    lucide.createIcons();
}

// FILTER TRANSACTIONS EVENT
async function filterTransactions() {
    const search = document.getElementById('transaction-search').value.toLowerCase();
    const type = document.getElementById('filter-type').value;
    const category = document.getElementById('filter-category').value;

    const txns = await getTransactions();

    const filtered = txns.filter(t => {
        const matchSearch = t.title.toLowerCase().includes(search) || t.notes.toLowerCase().includes(search) || t.paymentMethod.toLowerCase().includes(search);
        const matchType = type === 'all' || (type === 'income' && t.isIncome) || (type === 'expense' && !t.isIncome);
        const matchCategory = category === 'all' || t.category.toLowerCase() === category.toLowerCase();

        return matchSearch && matchType && matchCategory;
    });

    renderTransactionsTableList(filtered);
}

// RENDER BUDGETS & SAVINGS GOALS TAB
async function renderBudgetsGoalsTab() {
    const budgets = await getBudgets();
    const goals = await getGoals();

    // Render budgets
    const budgetList = document.getElementById('full-budgets-list');
    budgetList.innerHTML = '';
    
    if (budgets.length === 0) {
        budgetList.innerHTML = `<div class="empty-state">No category budget limits set. Create a rule above!</div>`;
    } else {
        budgets.forEach(b => {
            const pct = Math.min(100, (b.spent / b.limit) * 100);
            const overspent = b.spent > b.limit;
            const card = document.createElement('div');
            card.className = 'budget-detail-card';
            card.innerHTML = `
                <div class="budget-detail-header">
                    <div class="budget-detail-title">${escapeHtml(b.category)}</div>
                    <button class="budget-delete-btn" onclick="deleteBudgetRule('${b.id || b._id}')">
                        <i data-lucide="trash-2"></i>
                    </button>
                </div>
                <div class="budget-progress-track">
                    <div class="budget-progress-fill ${overspent ? 'overspent' : ''}" style="width: ${pct}%"></div>
                </div>
                <div class="budget-meta-text" style="margin-top: 8px;">
                    <span>Spent: $${b.spent.toFixed(2)}</span>
                    <span>Limit: $${b.limit.toFixed(2)}</span>
                </div>
            `;
            budgetList.appendChild(card);
        });
    }

    // Render goals
    const goalList = document.getElementById('full-goals-list');
    goalList.innerHTML = '';

    if (goals.length === 0) {
        goalList.innerHTML = `<div class="empty-state">No active savings goals found. Set a goal above!</div>`;
    } else {
        goals.forEach(g => {
            const pct = Math.min(100, (g.savedAmount / g.targetAmount) * 100);
            const completed = g.status === 'Completed';
            const card = document.createElement('div');
            card.className = `goal-card ${completed ? 'completed' : ''}`;
            card.innerHTML = `
                <div class="goal-card-header">
                    <div class="goal-card-title">
                        <h5>${escapeHtml(g.name)} ${completed ? '🏆' : ''}</h5>
                        <p>Deadline: ${g.deadline ? g.deadline.split('T')[0] : 'None'}</p>
                    </div>
                    <div class="goal-actions">
                        ${!completed ? `
                            <button class="goal-add-savings-btn" onclick="openAddSavingsModal('${g.id || g._id}')">
                                Contribute
                            </button>
                        ` : ''}
                        <button class="goal-delete-btn" onclick="deleteSavingsGoal('${g.id || g._id}')">
                            <i data-lucide="trash-2"></i>
                        </button>
                    </div>
                </div>
                <div class="goal-progress-box">
                    <div class="goal-progress-meta">
                        <span>$${g.savedAmount.toFixed(0)} saved</span>
                        <span>$${g.targetAmount.toFixed(0)} target (${pct.toFixed(0)}%)</span>
                    </div>
                    <div class="goal-progress-bar-container">
                        <div class="goal-progress-fill" style="width: ${pct}%"></div>
                    </div>
                </div>
            `;
            goalList.appendChild(card);
        });
    }

    lucide.createIcons();
}

// RENDER PROFILE TAB
async function renderProfileTab() {
    document.getElementById('profile-name').textContent = currentUser.name;
    document.getElementById('profile-email').textContent = currentUser.email;
    document.getElementById('profile-level-val').textContent = currentUser.level;
    document.getElementById('profile-xp-val').textContent = currentUser.xp;
    document.getElementById('profile-health-val').textContent = currentUser.healthScore;

    // Load achievements list
    const achs = await getAchievements();
    const achGrid = document.getElementById('profile-achievements-list');
    achGrid.innerHTML = '';

    achs.forEach(a => {
        const div = document.createElement('div');
        div.className = `badge-card ${!a.isUnlocked ? 'locked' : ''}`;
        div.innerHTML = `
            <div class="badge-icon-box">${a.isUnlocked ? '🏅' : '🔒'}</div>
            <div class="badge-details">
                <h5>${escapeHtml(a.title)}</h5>
                <p>${escapeHtml(a.description)}</p>
            </div>
            <div class="badge-reward-xp">+${a.xpReward} XP</div>
        `;
        achGrid.appendChild(div);
    });
}

// MODAL CONTROLS
function openAddTransactionModal() {
    document.getElementById('add-transaction-modal').classList.add('active');
}

function closeAddTransactionModal() {
    document.getElementById('add-transaction-modal').classList.remove('active');
    document.getElementById('modal-transaction-form').reset();
    document.getElementById('txn-date').value = new Date().toISOString().split('T')[0];
}

function openAddSavingsModal(goalId) {
    document.getElementById('savings-goal-id').value = goalId;
    document.getElementById('goal-savings-modal').classList.add('active');
}

function closeGoalSavingsModal() {
    document.getElementById('goal-savings-modal').classList.remove('active');
    document.getElementById('modal-savings-form').reset();
}

// THEME SYSTEM (Dark / Light Theme Toggle)
function toggleTheme() {
    const isLight = document.body.classList.toggle('light-theme');
    localStorage.setItem('theme', isLight ? 'light' : 'dark');
}

// Set active theme from localStorage on load
if (localStorage.getItem('theme') === 'light') {
    document.body.classList.add('light-theme');
}

// DATA WRAPPERS: ROUTING DATA FLOW HYBRID (DEMO FALLBACK vs NODE SERVER)

// 1. Transactions logs
async function getTransactions() {
    if (isDemoMode) {
        return mockData.transactions;
    }
    try {
        const res = await fetch('/api/transactions', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        return d.success ? d.transactions : [];
    } catch (e) {
        return [];
    }
}

async function saveTransaction() {
    const title = document.getElementById('txn-title').value;
    const amount = document.getElementById('txn-amount').value;
    const type = document.getElementById('txn-type').value;
    const category = document.getElementById('txn-category').value;
    const method = document.getElementById('txn-method').value;
    const date = document.getElementById('txn-date').value;
    const notes = document.getElementById('txn-notes').value;

    const payload = {
        title,
        amount: parseFloat(amount),
        isIncome: type === 'income',
        category,
        paymentMethod: method,
        date: date ? new Date(date).toISOString() : new Date().toISOString(),
        notes
    };

    if (isDemoMode) {
        const newTxn = {
            id: 't_' + Date.now(),
            ...payload
        };
        mockData.transactions.unshift(newTxn);
        mockData.user.xp += 10; // logging xp
        
        // check achievements trigger
        const firstStepAch = mockData.achievements.find(a => a.title === 'First Step');
        if (firstStepAch && !firstStepAch.isUnlocked) {
            firstStepAch.isUnlocked = true;
            mockData.user.xp += firstStepAch.xpReward;
            showToast('🏆 Achievement Unlocked: First Step! +100 XP');
        }

        recalculateMockDashboard();
        saveMockDataLocal();
        closeAddTransactionModal();
        showToast('Transaction recorded successfully! +10 XP');
        switchTab('dashboard');
        return;
    }

    try {
        const response = await fetch('/api/transactions', {
            method: 'POST',
            headers: { 
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}` 
            },
            body: JSON.stringify(payload)
        });
        const data = await response.json();
        if (data.success) {
            closeAddTransactionModal();
            showToast('Transaction logged! +10 XP');
            // Refresh user level
            await syncUserInfo();
            switchTab('dashboard');
        } else {
            showToast(data.message || 'Error saving transaction.');
        }
    } catch (err) {
        showToast('Error sending request.');
    }
}

async function deleteTransactionItem(id) {
    if (isDemoMode) {
        mockData.transactions = mockData.transactions.filter(t => t.id !== id);
        recalculateMockDashboard();
        saveMockDataLocal();
        showToast('Transaction deleted.');
        renderTransactionsTab();
        return;
    }

    try {
        const res = await fetch(`/api/transactions/${id}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        if (d.success) {
            showToast('Transaction deleted successfully.');
            await syncUserInfo();
            renderTransactionsTab();
        }
    } catch (e) {
        showToast('Error deleting transaction.');
    }
}

// 2. Budgets
async function getBudgets() {
    if (isDemoMode) {
        return mockData.budgets;
    }
    try {
        const res = await fetch('/api/budgets', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        return d.success ? d.budgets : [];
    } catch (e) {
        return [];
    }
}

async function saveBudget() {
    const category = document.getElementById('budget-category').value;
    const limit = document.getElementById('budget-limit').value;

    const payload = { category, limit: parseFloat(limit) };

    if (isDemoMode) {
        // Calculate current spent on category
        const categoryTxns = mockData.transactions.filter(t => !t.isIncome && t.category.toLowerCase() === category.toLowerCase());
        const spent = categoryTxns.reduce((sum, t) => sum + t.amount, 0);

        let budget = mockData.budgets.find(b => b.category.toLowerCase() === category.toLowerCase());
        if (budget) {
            budget.limit = parseFloat(limit);
            budget.spent = spent;
        } else {
            budget = {
                id: 'b_' + Date.now(),
                name: `${category} Budget`,
                category,
                limit: parseFloat(limit),
                spent,
                period: 'Monthly'
            };
            mockData.budgets.push(budget);
        }

        mockData.user.xp += 20; // planning budget reward

        const plannerAch = mockData.achievements.find(a => a.title === 'Budget Planner');
        if (plannerAch && !plannerAch.isUnlocked) {
            plannerAch.isUnlocked = true;
            mockData.user.xp += plannerAch.xpReward;
            showToast('🏆 Achievement Unlocked: Budget Planner! +150 XP');
        }

        recalculateMockDashboard();
        saveMockDataLocal();
        document.getElementById('budget-form').reset();
        showToast('Budget rule updated! +20 XP');
        renderBudgetsGoalsTab();
        return;
    }

    try {
        const res = await fetch('/api/budgets', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify(payload)
        });
        const d = await res.json();
        if (d.success) {
            document.getElementById('budget-form').reset();
            showToast('Budget rule saved! +20 XP');
            await syncUserInfo();
            renderBudgetsGoalsTab();
        }
    } catch (e) {
        showToast('Error setting budget.');
    }
}

async function deleteBudgetRule(id) {
    if (isDemoMode) {
        mockData.budgets = mockData.budgets.filter(b => b.id !== id);
        recalculateMockDashboard();
        saveMockDataLocal();
        showToast('Budget rule deleted.');
        renderBudgetsGoalsTab();
        return;
    }

    try {
        const res = await fetch(`/api/budgets/${id}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        if (d.success) {
            showToast('Budget deleted.');
            await syncUserInfo();
            renderBudgetsGoalsTab();
        }
    } catch (e) {
        showToast('Error deleting budget.');
    }
}

// 3. Goals
async function getGoals() {
    if (isDemoMode) {
        return mockData.goals;
    }
    try {
        const res = await fetch('/api/goals', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        return d.success ? d.goals : [];
    } catch (e) {
        return [];
    }
}

async function saveGoal() {
    const name = document.getElementById('goal-name').value;
    const targetAmount = document.getElementById('goal-target').value;
    const deadline = document.getElementById('goal-deadline').value;

    const payload = {
        name,
        targetAmount: parseFloat(targetAmount),
        savedAmount: 0,
        deadline,
        status: 'In Progress'
    };

    if (isDemoMode) {
        const newGoal = {
            id: 'g_' + Date.now(),
            ...payload
        };
        mockData.goals.push(newGoal);
        mockData.user.xp += 15; // goal set reward

        const chaserAch = mockData.achievements.find(a => a.title === 'Goal Chaser');
        if (chaserAch && !chaserAch.isUnlocked) {
            chaserAch.isUnlocked = true;
            mockData.user.xp += chaserAch.xpReward;
            showToast('🏆 Achievement Unlocked: Goal Chaser! +200 XP');
        }

        recalculateMockDashboard();
        saveMockDataLocal();
        document.getElementById('goal-form').reset();
        showToast('Savings Goal created! +15 XP');
        renderBudgetsGoalsTab();
        return;
    }

    try {
        const res = await fetch('/api/goals', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify(payload)
        });
        const d = await res.json();
        if (d.success) {
            document.getElementById('goal-form').reset();
            showToast('Savings Goal created! +15 XP');
            await syncUserInfo();
            renderBudgetsGoalsTab();
        }
    } catch (e) {
        showToast('Error saving goal.');
    }
}

async function saveGoalContribution() {
    const goalId = document.getElementById('savings-goal-id').value;
    const amount = document.getElementById('savings-amount').value;

    if (isDemoMode) {
        const goal = mockData.goals.find(g => g.id === goalId);
        if (goal) {
            goal.savedAmount += parseFloat(amount);
            if (goal.savedAmount >= goal.targetAmount) {
                goal.savedAmount = goal.targetAmount;
                goal.status = 'Completed';
                mockData.user.xp += 100; // completion reward
                showToast('🎉 Savings Goal Completed! +100 XP');
            }
            recalculateMockDashboard();
            saveMockDataLocal();
            closeGoalSavingsModal();
            showToast('Savings contributed.');
            renderBudgetsGoalsTab();
        }
        return;
    }

    try {
        const res = await fetch(`/api/goals/${goalId}/add-savings`, {
            method: 'PUT',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify({ amount: parseFloat(amount) })
        });
        const d = await res.json();
        if (d.success) {
            closeGoalSavingsModal();
            showToast('Contribution recorded successfully!');
            await syncUserInfo();
            renderBudgetsGoalsTab();
        }
    } catch (e) {
        showToast('Error contributing savings.');
    }
}

async function deleteSavingsGoal(id) {
    if (isDemoMode) {
        mockData.goals = mockData.goals.filter(g => g.id !== id);
        recalculateMockDashboard();
        saveMockDataLocal();
        showToast('Goal deleted.');
        renderBudgetsGoalsTab();
        return;
    }

    try {
        const res = await fetch(`/api/goals/${id}`, {
            method: 'DELETE',
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        if (d.success) {
            showToast('Goal deleted.');
            renderBudgetsGoalsTab();
        }
    } catch (e) {
        showToast('Error deleting goal.');
    }
}

// 4. Achievements List
async function getAchievements() {
    if (isDemoMode) {
        return mockData.achievements;
    }
    try {
        const res = await fetch('/api/achievements', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const d = await res.json();
        return d.success ? d.achievements : [];
    } catch (e) {
        return [];
    }
}

// 5. Profile Edit
async function saveProfileEdit() {
    const name = document.getElementById('profile-edit-name').value;
    const phone = document.getElementById('profile-edit-phone').value;

    const payload = { name, phone };

    if (isDemoMode) {
        mockData.user.name = name;
        mockData.user.phone = phone;
        currentUser = mockData.user;
        saveMockDataLocal();
        showMainApp();
        showToast('Profile updated locally.');
        return;
    }

    try {
        const res = await fetch('/api/auth/update-profile', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                'Authorization': `Bearer ${token}`
            },
            body: JSON.stringify(payload)
        });
        const d = await res.json();
        if (d.success) {
            currentUser = d.user;
            showMainApp();
            showToast('Account details updated successfully.');
        }
    } catch (e) {
        showToast('Error updating account.');
    }
}

// SYNC USER DATA AND CALC LEVELS
async function syncUserInfo() {
    try {
        const response = await fetch('/api/auth/me', {
            headers: { 'Authorization': `Bearer ${token}` }
        });
        const resData = await response.json();
        if (resData.success) {
            currentUser = resData.user;
            document.getElementById('pill-level').textContent = `Level ${currentUser.level}`;
            document.getElementById('pill-name').textContent = currentUser.name;
        }
    } catch (err) {
        console.warn('Sync failed.');
    }
}

// RECALCULATE MOCK DATA INTERNALLY (XP Levels & Health Score)
function recalculateMockDashboard() {
    let health = 100;
    
    // Deduct for overspending budgets
    mockData.budgets.forEach(b => {
        if (b.spent > b.limit) {
            const overpct = (b.spent - b.limit) / b.limit;
            health -= Math.min(25, Math.round(overpct * 15 + 5));
        }
    });

    let totalIncome = 0;
    let totalExpense = 0;
    mockData.transactions.forEach(t => {
        if (t.isIncome) totalIncome += t.amount;
        else totalExpense += t.amount;
    });

    if (totalIncome > 0) {
        const savings = totalIncome - totalExpense;
        const savingsRate = savings / totalIncome;
        if (savingsRate < 0) {
            health -= 20; // deficit
        } else if (savingsRate < 0.1) {
            health -= 5;
        } else if (savingsRate >= 0.25) {
            health += 10;
        }
    } else if (totalExpense > 0) {
        health -= 30;
    }

    mockData.user.healthScore = Math.max(0, Math.min(100, health));

    // Achievements checklist
    if (mockData.user.healthScore >= 90 && mockData.transactions.length >= 3) {
        const ach = mockData.achievements.find(a => a.title === 'Sage Financialist');
        if (ach && !ach.isUnlocked) {
            ach.isUnlocked = true;
            mockData.user.xp += ach.xpReward;
            showToast('🏆 Achievement Unlocked: Sage Financialist! +500 XP');
        }
    }

    // Level calculation
    let calculatedLevel = 1;
    let nextThreshold = 200;
    while (mockData.user.xp >= nextThreshold) {
        calculatedLevel++;
        nextThreshold += calculatedLevel * 300;
    }
    mockData.user.level = calculatedLevel;

    currentUser = mockData.user;
}

function saveMockDataLocal() {
    localStorage.setItem('mockData', JSON.stringify(mockData));
}

// SAGE AI ADVISOR LOGIC (RULE-BASED INTELLIGENCE FALLBACK)
function sendSuggestion(text) {
    document.getElementById('chat-input').value = text;
    sendChatMessage();
}

function sendChatMessage() {
    const input = document.getElementById('chat-input');
    const text = input.value.trim();
    if (!text) return;

    // Add user bubble
    appendMessage(text, 'user');
    input.value = '';

    // Add typing loader
    const typingId = appendMessage('Sage is analyzing...', 'advisor typing');
    
    if (isDemoMode) {
        // Simulate delay & answer locally in Demo mode
        setTimeout(() => {
            document.getElementById(typingId).remove();
            const responseText = generateSageAdvisorResponse(text);
            appendMessage(responseText, 'advisor');
        }, 1200);
        return;
    }

    // Call real backend AI endpoint with current financial context
    getTransactions().then(txns => {
        getBudgets().then(budgets => {
            let balance = 0;
            let income = 0;
            let expense = 0;
            txns.forEach(t => {
                if (t.isIncome) {
                    income += t.amount;
                    balance += t.amount;
                } else {
                    expense += t.amount;
                    balance -= t.amount;
                }
            });

            const financeData = {
                level: currentUser.level,
                xp: currentUser.xp,
                healthScore: currentUser.healthScore,
                balance,
                income,
                expense,
                budgets
            };

            fetch('/api/ai/chat', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Authorization': `Bearer ${token}`
                },
                body: JSON.stringify({ message: text, financeData })
            })
            .then(res => res.json())
            .then(data => {
                document.getElementById(typingId).remove();
                if (data.success) {
                    appendMessage(data.response, 'advisor');
                } else {
                    // Fallback to rule-based if API error
                    const responseText = generateSageAdvisorResponse(text);
                    appendMessage(responseText, 'advisor');
                }
            })
            .catch(err => {
                document.getElementById(typingId).remove();
                // Fallback to rule-based if fetch error
                const responseText = generateSageAdvisorResponse(text);
                appendMessage(responseText, 'advisor');
            });
        });
    });
}

function appendMessage(text, sender) {
    const container = document.getElementById('chat-messages-container');
    const bubble = document.createElement('div');
    const id = 'msg_' + Date.now() + Math.random().toString(36).substr(2, 4);
    bubble.id = id;
    bubble.className = `message ${sender}`;
    bubble.innerHTML = text.replace(/\n/g, '<br>');
    container.appendChild(bubble);
    
    // scroll down
    container.scrollTop = container.scrollHeight;
    return id;
}

function generateSageAdvisorResponse(input) {
    const lower = input.toLowerCase();
    
    // Compute stats
    let totalIncome = 0;
    let totalExpense = 0;
    const categoryMap = {};

    let listTxns = isDemoMode ? mockData.transactions : [];
    let listBudgets = isDemoMode ? mockData.budgets : [];

    // Fallback if not demo mode (load values from current stats)
    if (!isDemoMode) {
        // We can parse actual dashboard balance labels or values
        const bal = parseFloat(document.getElementById('dash-balance').textContent.replace(/[$,]/g, ''));
        const inc = parseFloat(document.getElementById('dash-income').textContent.replace(/[+$,]/g, ''));
        const exp = parseFloat(document.getElementById('dash-expense').textContent.replace(/[-$,]/g, ''));
        totalIncome = inc;
        totalExpense = exp;
    } else {
        listTxns.forEach(t => {
            if (t.isIncome) {
                totalIncome += t.amount;
            } else {
                totalExpense += t.amount;
                categoryMap[t.category] = (categoryMap[t.category] || 0) + t.amount;
            }
        });
    }

    if (lower.includes('analyze') || lower.includes('spending') || lower.includes('expense')) {
        if (totalExpense === 0) {
            return "I don't see any recorded expenses in your account. Once you log an expense, I will run a customized category audit!";
        }
        
        let highestCat = '';
        let highestAmount = 0;
        Object.entries(categoryMap).forEach(([cat, val]) => {
            if (val > highestAmount) {
                highestAmount = val;
                highestCat = cat;
            }
        });

        let response = `Here is your spending analysis: 📊\n\n`;
        response += `• **Total Expenses**: $${totalExpense.toFixed(2)}\n`;
        if (highestCat) {
            const pct = (highestAmount / totalExpense) * 100;
            response += `• **Highest Category**: ${highestCat} ($${highestAmount.toFixed(2)}), representing **${pct.toFixed(0)}%** of your total spending.\n`;
        }

        // Budget warning check
        const exceeded = listBudgets.filter(b => b.spent > b.limit);
        if (exceeded.length > 0) {
            response += `\n⚠️ **Budget Warnings**:\n`;
            exceeded.forEach(b => {
                const diff = b.spent - b.limit;
                response += `- You exceeded your **${b.category}** budget by **$${diff.toFixed(2)}**!\n`;
            });
        } else {
            response += `\n✅ Awesome! All category limits are currently in perfect standing.`;
        }

        return response;
    }

    if (lower.includes('saving') || lower.includes('tip') || lower.includes('invest')) {
        const savings = totalIncome - totalExpense;
        const rate = totalIncome > 0 ? (savings / totalIncome) * 100 : 0;

        let response = `Here are some personalized savings tips: 💡\n\n`;
        response += `• **Savings Rate**: ${rate.toFixed(0)}% `;
        
        if (rate <= 0) {
            response += `(Negative Cashflow)\n\n⚠️ Your expenses currently match or exceed your income. Try to:\n`;
            response += `1. Audit subscriptions immediately and pause one today.\n`;
            response += `2. Put a strict $50 cap on weekend leisure spending.\n`;
            response += `3. Wait 24 hours before buying non-essential items.`;
        } else if (rate < 20) {
            response += `(Below 20% benchmark)\n\n📈 You have a positive cashflow, let's optimize:\n`;
            response += `1. Set up an automatic 10% transfers to savings on payday.\n`;
            response += `2. Try preparing lunch at home 3 days a week.`;
        } else {
            response += `(Excellent! 🌟)\n\n💰 Outstanding savings rate! Here's how to build wealth:\n`;
            response += `1. Move savings into a High-Yield Savings Account (HYSA) to earn interest.\n`;
            response += `2. Look into tax-advantaged retirement accounts or index funds to make your money work.`;
        }
        return response;
    }

    if (lower.includes('budget') || lower.includes('suggest') || lower.includes('limit')) {
        if (listBudgets.length === 0) {
            return "You haven't set up any category budget rules yet. Head to the Budgets tab to plan some category limits. Tracking category limits is the best way to prevent impulse shopping!";
        }

        const totalBudgeted = listBudgets.reduce((sum, b) => sum + b.limit, 0);
        let response = `Budget Optimization Suggestions: 🎯\n\n`;
        response += `• **Total Budgeted monthly**: $${totalBudgeted.toFixed(2)}\n`;
        
        if (totalIncome > 0 && totalBudgeted > totalIncome) {
            response += `⚠️ **Critical**: Your category limits exceed your income by **$${(totalBudgeted - totalIncome).toFixed(2)}**. This is a deficit plan. Consider lowering limits.\n\n`;
        }

        let flags = false;
        listBudgets.forEach(b => {
            const usage = (b.spent / b.limit) * 100;
            if (usage >= 80 && usage <= 100) {
                response += `- Your **${b.category}** budget is at **${usage.toFixed(0)}%**. Slow down category spending for the rest of the month.\n`;
                flags = true;
            }
        });

        if (!flags) {
            response += `- All your category limits look very healthy. Keep tracking items carefully!`;
        }

        return response;
    }

    if (lower.includes('hello') || lower.includes('hi') || lower.includes('hey')) {
        return "Hey there! How can I help you manage your finances today? You can select one of the suggestion buttons below or ask a specific question!";
    }

    // Default Fallback
    return "I understand! To help you best, you can ask me to:\n" +
           "• **'Analyze spending'** - To audit your spending category limits.\n" +
           "• **'Savings tips'** - To review savings benchmarks.\n" +
           "• **'Budget rules'** - To suggest budget optimizations.\n\n" +
           "Let me know if you have a specific question about these!";
}

// SECURITY HELPERS
function escapeHtml(str) {
    if (!str) return '';
    return str.toString()
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#039;");
}
