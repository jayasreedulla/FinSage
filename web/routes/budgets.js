const express = require('express');
const router = express.Router();
const auth = require('../middleware/auth');
const Budget = require('../models/Budget');
const Transaction = require('../models/Transaction');
const User = require('../models/User');
const Achievement = require('../models/Achievement');
const { updateHealthAndGamification } = require('./transactions');

// GET /api/budgets
router.get('/', auth, async (req, res) => {
  try {
    const budgets = await Budget.find({ userId: req.user.id });
    res.json({ success: true, budgets });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to retrieve budgets.' });
  }
});

// POST /api/budgets
router.post('/', auth, async (req, res) => {
  const { category, limit } = req.body;

  if (!category || limit === undefined || limit < 0) {
    return res.status(400).json({ success: false, message: 'Category and a non-negative limit are required.' });
  }

  try {
    // Check total spent in this category
    const transactions = await Transaction.find({
      userId: req.user.id,
      isIncome: false,
      category: { $regex: new RegExp('^' + category + '$', 'i') }
    });
    const spent = transactions.reduce((sum, t) => sum + t.amount, 0);

    let budget = await Budget.findOne({ userId: req.user.id, category: { $regex: new RegExp('^' + category + '$', 'i') } });

    if (budget) {
      budget.limit = parseFloat(limit);
      budget.spent = spent;
      await budget.save();
    } else {
      budget = new Budget({
        userId: req.user.id,
        name: `${category} Budget`,
        category,
        limit: parseFloat(limit),
        spent,
        period: 'Monthly'
      });
      await budget.save();
    }

    // Award set budget XP
    const user = await User.findById(req.user.id);
    if (user) {
      user.xp += 20; // +20 XP for planning a budget
      await user.save();
    }

    // Check achievement "Budget Planner"
    const budgetsCount = await Budget.countDocuments({ userId: req.user.id });
    if (budgetsCount >= 1 && user) {
      const ach = await Achievement.findOne({ userId: req.user.id, title: 'Budget Planner', isUnlocked: false });
      if (ach) {
        ach.isUnlocked = true;
        ach.unlockedAt = new Date();
        await ach.save();
        user.xp += ach.xpReward;
        await user.save();
      }
    }

    await updateHealthAndGamification(req.user.id);

    res.status(200).json({ success: true, budget });
  } catch (err) {
    console.error(err);
    res.status(500).json({ success: false, message: 'Failed to save budget.' });
  }
});

// DELETE /api/budgets/:id
router.delete('/:id', auth, async (req, res) => {
  try {
    const budget = await Budget.findOneAndDelete({ _id: req.params.id, userId: req.user.id });
    if (!budget) {
      return res.status(404).json({ success: false, message: 'Budget rule not found.' });
    }

    await updateHealthAndGamification(req.user.id);
    res.json({ success: true, message: 'Budget deleted successfully.' });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to delete budget.' });
  }
});

module.exports = router;
