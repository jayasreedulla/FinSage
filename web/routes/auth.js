const express = require('express');
const router = express.Router();
const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const auth = require('../middleware/auth');
const User = require('../models/User');
const Achievement = require('../models/Achievement');

const JWT_SECRET = process.env.JWT_SECRET || '9a7c36a445dbe19e0789ad4db23db8d5300062a4f6cf7d8fe9e8e25d2ea99a0f';

// POST /api/auth/signup
router.post('/signup', async (req, res) => {
  const { name, email, phone, password } = req.body;

  if (!name || !email || !password) {
    return res.status(400).json({ success: false, message: 'Please provide name, email, and password.' });
  }

  try {
    let user = await User.findOne({ email });
    if (user) {
      return res.status(400).json({ success: false, message: 'User already exists with this email.' });
    }

    user = new User({
      name,
      email,
      phone: phone || '',
      level: 1,
      xp: 0,
      healthScore: 100
    });

    const salt = await bcrypt.genSalt(10);
    user.password = await bcrypt.hash(password, salt);
    await user.save();

    // Seed default achievements for the user
    const defaultAchievements = [
      { userId: user._id, title: 'First Step', description: 'Log your very first transaction', xpReward: 100 },
      { userId: user._id, title: 'Budget Planner', description: 'Create your first category budget rule', xpReward: 150 },
      { userId: user._id, title: 'Goal Chaser', description: 'Create your first savings goal', xpReward: 200 },
      { userId: user._id, title: 'Sage Financialist', description: 'Maintain a Financial Health Score above 85 for 7 days', xpReward: 500 }
    ];
    await Achievement.insertMany(defaultAchievements);

    // Create JWT token
    const token = jwt.sign({ id: user._id, email: user.email }, JWT_SECRET, { expiresIn: '30d' });

    res.status(201).json({
      success: true,
      message: 'Signup successful!',
      token,
      user: {
        id: user._id,
        name: user.name,
        email: user.email,
        phone: user.phone,
        level: user.level,
        xp: user.xp,
        healthScore: user.healthScore
      }
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ success: false, message: 'Server error during registration.' });
  }
});

// POST /api/auth/login
router.post('/login', async (req, res) => {
  const { email, password } = req.body;

  if (!email || !password) {
    return res.status(400).json({ success: false, message: 'Please provide email and password.' });
  }

  try {
    const user = await User.findOne({ email });
    if (!user) {
      return res.status(400).json({ success: false, message: 'Invalid credentials.' });
    }

    const isMatch = await bcrypt.compare(password, user.password);
    if (!isMatch) {
      return res.status(400).json({ success: false, message: 'Invalid credentials.' });
    }

    const token = jwt.sign({ id: user._id, email: user.email }, JWT_SECRET, { expiresIn: '30d' });

    res.json({
      success: true,
      message: 'Login successful!',
      token,
      user: {
        id: user._id,
        name: user.name,
        email: user.email,
        phone: user.phone,
        level: user.level,
        xp: user.xp,
        healthScore: user.healthScore
      }
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ success: false, message: 'Server error during login.' });
  }
});

// GET /api/auth/me
router.get('/me', auth, async (req, res) => {
  try {
    const user = await User.findById(req.user.id).select('-password');
    if (!user) {
      return res.status(404).json({ success: false, message: 'User not found.' });
    }
    res.json({ success: true, user });
  } catch (err) {
    console.error(err);
    res.status(500).json({ success: false, message: 'Server error fetching profile.' });
  }
});

// POST /api/auth/update-profile
router.post('/update-profile', auth, async (req, res) => {
  const { name, phone } = req.body;

  if (!name) {
    return res.status(400).json({ success: false, message: 'Name is required.' });
  }

  try {
    const user = await User.findById(req.user.id);
    if (!user) {
      return res.status(404).json({ success: false, message: 'User not found.' });
    }

    user.name = name;
    if (phone !== undefined) user.phone = phone;
    await user.save();

    res.json({
      success: true,
      message: 'Profile updated successfully!',
      user: {
        id: user._id,
        name: user.name,
        email: user.email,
        phone: user.phone,
        level: user.level,
        xp: user.xp,
        healthScore: user.healthScore
      }
    });
  } catch (err) {
    console.error(err);
    res.status(500).json({ success: false, message: 'Server error updating profile.' });
  }
});

module.exports = router;
