const mongoose = require('mongoose');

const TransactionSchema = new mongoose.Schema({
  userId: {
    type: mongoose.Schema.Types.ObjectId,
    ref: 'User',
    required: true
  },
  title: {
    type: String,
    required: true,
    trim: true
  },
  amount: {
    type: Number,
    required: true
  },
  date: {
    type: Date,
    default: Date.now
  },
  category: {
    type: String,
    required: true,
    trim: true
  },
  isIncome: {
    type: Boolean,
    default: false
  },
  paymentMethod: {
    type: String,
    default: 'Cash'
  },
  notes: {
    type: String,
    default: ''
  }
});

module.exports = mongoose.model('Transaction', TransactionSchema);
