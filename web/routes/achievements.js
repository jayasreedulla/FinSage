const express = require('express');
const router = express.Router();
const auth = require('../middleware/auth');
const Achievement = require('../models/Achievement');
const User = require('../models/User');

// GET /api/achievements
router.get('/', auth, async (req, res) => {
  try {
    const achievements = await Achievement.find({ userId: req.user.id });
    res.json({ success: true, achievements });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to retrieve achievements.' });
  }
});

// POST /api/achievements/unlock/:id
router.post('/unlock/:id', auth, async (req, res) => {
  try {
    let achievement = await Achievement.findOne({ _id: req.params.id, userId: req.user.id });
    if (!achievement) {
      return res.status(404).json({ success: false, message: 'Achievement not found.' });
    }

    if (achievement.isUnlocked) {
      return res.status(400).json({ success: false, message: 'Achievement is already unlocked.' });
    }

    achievement.isUnlocked = true;
    achievement.unlockedAt = new Date();
    await achievement.save();

    // Reward XP
    const user = await User.findById(req.user.id);
    if (user) {
      user.xp += achievement.xpReward;
      
      // Re-level check
      let calculatedLevel = 1;
      let nextThreshold = 200;
      while (user.xp >= nextThreshold) {
        calculatedLevel++;
        nextThreshold += calculatedLevel * 300;
      }
      user.level = calculatedLevel;
      await user.save();
    }

    res.json({ success: true, achievement, userLevel: user ? user.level : 1, userXp: user ? user.xp : 0 });
  } catch (err) {
    res.status(500).json({ success: false, message: 'Failed to unlock achievement.' });
  }
});

module.exports = router;
