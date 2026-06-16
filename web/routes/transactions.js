const express = require('express');
const router = express.Router();
const auth = require('../middleware/auth');
const Transaction = require('../models/Transaction');
const Budget = require('../models/Budget');
const User = require('../models/User');
const Achievement = require('../models/Achievement');

// Helper to update budget compliance, achievements and XP
async function updateHealthAndGamification(userId) {
  try {
    const user = await User.findById(userId);
    if (!user) return;

    const transactions = await Transaction.find({ userId });
    const budgets = await Budget.find({ userId });

    // Calculate totals
    let totalIncome = 0;
    let totalExpense = 0;
    transactions.forEach(t => {
      if (t.isIncome) totalIncome += t.amount;
      else totalExpense += t.amount;
    });

    // 1. Recalculate and update budget spent values
    for (let budget of budgets) {
      const categoryExpenses = transactions
        .filter(t => !t.isIncome && t.category.toLowerCase() === budget.category.toLowerCase())
        .reduce((sum, t) => sum + t.amount, 0);
      budget.spent = categoryExpenses;
      await budget.save();
    }

    // 2. Health Score calculation
    let health = 100;
    
    // Deduct for overspending budgets
    budgets.forEach(b => {
      if (b.spent > b.limit) {
        const overpct = (b.spent - b.limit) / b.limit;
        health -= Math.min(25, Math.round(overpct * 15 + 5));
      }
    });

    // Deduct/reward based on savings rate
    if (totalIncome > 0) {
      const savings = totalIncome - totalExpense;
      const savingsRate = savings / totalIncome;
      if (savingsRate < 0) {
        health -= 20; // Deficit spending
      } else if (savingsRate < 0.1) {
        health -= 5;
      } else if (savingsRate >= 0.25) {
        health += 10; // High saver reward
      }
    } else if (totalExpense > 0) {
      health -= 30; // Negative cash flow
    }

    user.healthScore = Math.max(0, Math.min(100, health));

    // 3. Unlock achievements check
    // "First Step" achievement
    if (transactions.length >= 1) {
      const ach = await Achievement.findOne({ userId, title: 'First Step', isUnlocked: false });
      if (ach) {
        ach.isUnlocked = true;
        ach.unlockedAt = new Date();
        await ach.save();
        user.xp += ach.xpReward;
      }
    }

    // "Sage Financialist" achievement
    if (user.healthScore >= 90 && transactions.length >= 3) {
      const ach = await Achievement.findOne({ userId, title: 'Sage Financialist', isUnlocked: false });
      if (ach) {
        ach.isUnlocked = true;
        ach.unlockedAt = new Date();
        await ach.save();
        user.xp += ach.xpReward;
      }
    }

    // 4. Level calculation based on XP thresholds
    let calculatedLevel = 1;
    let nextThreshold = 200;
    while (user.xp >= nextThreshold) {
      calculatedLevel++;
      nextThreshold += calculatedLevel * 300;
    }
    user.level = calculatedLevel;

    await user.save();
  } catch (err) {
    console.error('Error updating health & gamification:', err);
  }
}

// GET /api/transactions
router.get('/', auth, async (req, res) => {
  try {
    const transactions = await Transaction.find({ userId: req.user.id }).sort({ date: -1 });
    res.json({ success: true, transactions });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to retrieve transactions.' });
  }
});

// POST /api/transactions
router.post('/', auth, async (req, res) => {
  const { title, amount, date, category, isIncome, paymentMethod, notes } = req.body;

  if (!title || amount === undefined || !category) {
    return res.status(400).json({ success: false, message: 'Title, amount, and category are required.' });
  }

  try {
    const transaction = new Transaction({
      userId: req.user.id,
      title,
      amount: parseFloat(amount),
      date: date || new Date(),
      category,
      isIncome: !!isIncome,
      paymentMethod: paymentMethod || 'Cash',
      notes: notes || ''
    });

    await transaction.save();

    // Reward transaction log XP
    const user = await User.findById(req.user.id);
    if (user) {
      user.xp += 10; // +10 XP for logging a transaction
      await user.save();
    }

    // Recalculate totals & achievements
    await updateHealthAndGamification(req.user.id);

    res.status(201).json({ success: true, transaction });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to create transaction.' });
  }
});

// PUT /api/transactions/:id
router.put('/:id', auth, async (req, res) => {
  const { title, amount, date, category, isIncome, paymentMethod, notes } = req.body;

  try {
    let transaction = await Transaction.findOne({ _id: req.params.id, userId: req.user.id });
    if (!transaction) {
      return res.status(404).json({ success: false, message: 'Transaction not found.' });
    }

    if (title !== undefined) transaction.title = title;
    if (amount !== undefined) transaction.amount = parseFloat(amount);
    if (date !== undefined) transaction.date = date;
    if (category !== undefined) transaction.category = category;
    if (isIncome !== undefined) transaction.isIncome = !!isIncome;
    if (paymentMethod !== undefined) transaction.paymentMethod = paymentMethod;
    if (notes !== undefined) transaction.notes = notes;

    await transaction.save();
    await updateHealthAndGamification(req.user.id);

    res.json({ success: true, transaction });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to update transaction.' });
  }
});

// DELETE /api/transactions/:id
router.delete('/:id', auth, async (req, res) => {
  try {
    const transaction = await Transaction.findOneAndDelete({ _id: req.params.id, userId: req.user.id });
    if (!transaction) {
      return res.status(404).json({ success: false, message: 'Transaction not found.' });
    }

    await updateHealthAndGamification(req.user.id);
    res.json({ success: true, message: 'Transaction deleted successfully.' });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to delete transaction.' });
  }
});

module.exports = router;
module.exports.updateHealthAndGamification = updateHealthAndGamification;
