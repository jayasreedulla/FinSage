const mongoose = require('mongoose');

const BudgetSchema = new mongoose.Schema({
  userId: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'User',
    required: true
  },
  name: {
    type: String,
    required: true,
    trim: true
  },
  limit: {
    type: Number,
    required: true
  },
  spent: {
    type: Number,
    default: 0
  },
  period: {
    type: String,
    default: 'Monthly'
  },
  category: {
    type: String,
    required: true,
    trim: true
  }
});

module.exports = mongoose.model('Budget', BudgetSchema);
