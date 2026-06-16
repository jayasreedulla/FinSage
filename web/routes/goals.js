const express = require('express');
const router = express.Router();
const auth = require('../middleware/auth');
const Goal = require('../models/Goal');
const User = require('../models/User');
const Achievement = require('../models/Achievement');
const { updateHealthAndGamification } = require('./transactions');

// GET /api/goals
router.get('/', auth, async (req, res) => {
  try {
    const goals = await Goal.find({ userId: req.user.id });
    res.json({ success: true, goals });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to retrieve goals.' });
  }
});

// POST /api/goals
router.post('/', auth, async (req, res) => {
  const { name, targetAmount, savedAmount, deadline, status } = req.body;

  if (!name || targetAmount === undefined || targetAmount <= 0) {
    return res.status(400).json({ success: false, message: 'Goal name and target amount are required.' });
  }

  try {
    const goal = new Goal({
      userId: req.user.id,
      name,
      targetAmount: parseFloat(targetAmount),
      savedAmount: parseFloat(savedAmount) || 0,
      deadline: deadline || null,
      status: status || 'In Progress'
    });

    if (goal.savedAmount >= goal.targetAmount) {
      goal.status = 'Completed';
    }

    await goal.save();

    const user = await User.findById(req.user.id);
    if (user) {
      user.xp += 15; // +15 XP for creating a goal
      await user.save();

      // Check achievement "Goal Chaser"
      const goalsCount = await Goal.countDocuments({ userId: req.user.id });
      if (goalsCount >= 1) {
        const ach = await Achievement.findOne({ userId: req.user.id, title: 'Goal Chaser', isUnlocked: false });
        if (ach) {
          ach.isUnlocked = true;
          ach.unlockedAt = new Date();
          await ach.save();
          user.xp += ach.xpReward;
          await user.save();
        }
      }
    }

    await updateHealthAndGamification(req.user.id);

    res.status(201).json({ success: true, goal });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to create goal.' });
  }
});

// PUT /api/goals/:id/add-savings
router.put('/:id/add-savings', auth, async (req, res) => {
  const { amount } = req.body;

  if (amount === undefined || amount <= 0) {
    return res.status(400).json({ success: false, message: 'Savings amount must be positive.' });
  }

  try {
    let goal = await Goal.findOne({ _id: req.params.id, userId: req.user.id });
    if (!goal) {
      return res.status(404).json({ success: false, message: 'Savings goal not found.' });
    }

    goal.savedAmount += parseFloat(amount);
    if (goal.savedAmount >= goal.targetAmount) {
      goal.savedAmount = goal.targetAmount;
      goal.status = 'Completed';

      // Reward completing a goal
      const user = await User.findById(req.user.id);
      if (user) {
        user.xp += 100; // +100 XP for achieving a savings goal!
        await user.save();
      }
    }

    await goal.save();
    await updateHealthAndGamification(req.user.id);

    res.json({ success: true, goal });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to add savings.' });
  }
});

// DELETE /api/goals/:id
router.delete('/:id', auth, async (req, res) => {
  try {
    const goal = await Goal.findOneAndDelete({ _id: req.params.id, userId: req.user.id });
    if (!goal) {
      return res.status(404).json({ success: false, message: 'Goal not found.' });
    }

    res.json({ success: true, message: 'Goal deleted successfully.' });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to delete goal.' });
  }
});

module.exports = router;
