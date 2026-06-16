const express = require('express');
const router = express.Router();
const auth = require('../middleware/auth');

// POST /api/ai/chat
router.post('/chat', auth, async (req, res) => {
  const { message, history, financeData } = req.body;
  const apiKey = process.env.GEMINI_API_KEY;

  if (!message) {
    return res.status(400).json({ success: false, message: 'Message is required.' });
  }

  // Fallback if API key is not set
  if (!apiKey || apiKey.trim() === '') {
    return res.json({
      success: true,
      isMock: true,
      response: "Advisor notice: GEMINI_API_KEY is not defined in the backend server's .env file. Running in rule-based analysis fallback mode."
    });
  }

  try {
    // Construct system prompt with user's financial details to give grounded advice
    let contextPrompt = "You are Sage, a gamified Personal Finance Assistant for the FinSage Web app.\n";
    contextPrompt += "Your tone is encouraging, gamified, and expert. Avoid generic answers; use the user's specific context below if provided:\n\n";
    
    if (financeData) {
      contextPrompt += `User Profile: Level ${financeData.level}, XP ${financeData.xp}, Health Score ${financeData.healthScore}/100.\n`;
      contextPrompt += `Current Stats: Monthly Income: $${financeData.income}, Monthly Expenses: $${financeData.expense}, Balance: $${financeData.balance}.\n`;
      if (financeData.budgets && financeData.budgets.length > 0) {
        contextPrompt += "Active Budgets:\n";
        financeData.budgets.forEach(b => {
          contextPrompt += `- Category: ${b.category}, Limit: $${b.limit}, Spent: $${b.spent}\n`;
        });
      }
    }

    contextPrompt += `\nUser question: "${message}"\nProvide a concise and helpful response. Use formatting like bullet points or bold text where appropriate.`;

    const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=${apiKey}`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        contents: [{
          parts: [{ text: contextPrompt }]
        }]
      })
    });

    const data = await response.json();
    
    if (data.candidates && data.candidates[0] && data.candidates[0].content && data.candidates[0].content.parts[0]) {
      const reply = data.candidates[0].content.parts[0].text;
      res.json({ success: true, isMock: false, response: reply });
    } else {
      res.json({
        success: true,
        isMock: true,
        response: "I encountered an issue parsing the Gemini API response. Using rule-based fallback advice."
      });
    }
  } catch (err) {
    console.error('Error generating AI content:', err);
    res.status(500).json({ success: false, message: 'AI advisor failed to respond.' });
  }
});

module.exports = router;
