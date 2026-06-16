import json
import logging
import google.generativeai as genai
from openai import AsyncOpenAI
from typing import List, Dict, Any
from app.core.config import settings
from app.schemas.advisor import AdvisorResponse
from app.schemas.expense import ExpenseResponse
from app.schemas.income import IncomeResponse
from app.schemas.budget import BudgetResponse

logger = logging.getLogger(__name__)

class AIAdvisorService:
    @staticmethod
    def _generate_rule_based_fallback(
        incomes: List[IncomeResponse],
        expenses: List[ExpenseResponse],
        budgets: List[BudgetResponse]
    ) -> AdvisorResponse:
        """
        Generate high-quality rule-based financial advice when no LLM API is available.
        This provides a fallback mechanism.
        """
        total_income = sum(inc.amount for inc in incomes)
        total_expense = sum(exp.amount for exp in expenses)
        savings = total_income - total_expense
        savings_rate = (savings / total_income * 100.0) if total_income > 0 else 0.0

        # Build warnings
        warnings = []
        for b in budgets:
            if b.spent_amount > b.monthly_limit:
                warnings.append(f"Overspent Budget: You exceeded your budget limit of ${b.monthly_limit:.2f} for {b.category} by ${b.spent_amount - b.monthly_limit:.2f}!")
            elif b.spent_amount >= b.monthly_limit * 0.8:
                warnings.append(f"Budget Warning: You have spent {b.spent_amount / b.monthly_limit * 100.0:.0f}% of your ${b.monthly_limit:.2f} budget for {b.category}.")

        if total_expense > total_income and total_income > 0:
            warnings.append(f"Spending exceeds income: You spent ${total_expense - total_income:.2f} more than you earned this period.")

        # Build savings recommendations
        savings_tips = [
            "Aim to save at least 20% of your total income monthly (50/30/20 rule).",
            "Review your recurring subscriptions and cancel any services you haven't used in the last 30 days."
        ]
        
        # Categorize expenses to find big buckets
        cat_totals = {}
        for exp in expenses:
            cat_totals[exp.category] = cat_totals.get(exp.category, 0.0) + exp.amount

        if cat_totals:
            highest_cat = max(cat_totals, key=cat_totals.get)
            highest_amt = cat_totals[highest_cat]
            if total_expense > 0 and (highest_amt / total_expense) > 0.3:
                savings_tips.append(f"Your highest spending category is '{highest_cat}' (${highest_amt:.2f}), representing {highest_amt / total_expense * 100.0:.0f}% of all expenses. Consider looking for cheaper alternatives in this category.")

        # Build investment suggestions
        investments = [
            "Establish an emergency fund of 3-6 months of essential living expenses in a High-Yield Savings Account (HYSA)."
        ]
        if savings > 100:
            investments.append("Consider setting up automatic monthly contributions to a low-cost stock index fund (e.g. S&P 500 ETF).")
            investments.append("Look into tax-advantaged retirement accounts like a Traditional IRA or Roth IRA.")
        else:
            investments.append("Focus on paying down high-interest credit card debt before deploying capital to investments.")

        # Build budgeting advice
        budgeting_tips = [
            "Track all daily micro-transactions. Coffee, snacks, and minor subscriptions add up quickly.",
            "Try planning your meals weekly to reduce impulse orders and dining out expenses."
        ]
        if not budgets:
            budgeting_tips.append("You haven't configured any category budgets yet. Head over to the Budget tab and set limits for categories like Food and Entertainment.")

        # Calculate a health score
        # Base score 60. Plus points for savings, minus for overspending
        score = 60
        if savings_rate > 30:
            score += 25
        elif savings_rate > 15:
            score += 15
        elif savings_rate > 0:
            score += 5
        else:
            score -= 20

        if len(warnings) > 2:
            score -= 10
            
        score = max(1, min(100, score))

        return AdvisorResponse(
            savings_recommendations=savings_tips,
            overspending_warnings=warnings if warnings else ["No major budget overspending detected. Keep it up!"],
            investment_suggestions=investments,
            budgeting_advice=budgeting_tips,
            financial_health_score=score
        )

    @classmethod
    async def analyze_finances(
        cls,
        incomes: List[IncomeResponse],
        expenses: List[ExpenseResponse],
        budgets: List[BudgetResponse]
    ) -> AdvisorResponse:
        """
        Analyze user income, expense, and budget data using LLMs (Gemini/OpenAI).
        Falls back to rule-based analysis if API keys are missing or requests fail.
        """
        # Format the data for prompt injection
        income_summary = [{"source": inc.source, "amount": inc.amount} for inc in incomes]
        expense_summary = [{"title": exp.title, "category": exp.category, "amount": exp.amount} for exp in expenses]
        budget_summary = [{"category": b.category, "limit": b.monthly_limit, "spent": b.spent_amount} for b in budgets]

        system_instruction = (
            "You are FinSage, an expert Personal Finance Advisor AI. Analyze the user's financial profile. "
            "You must return a raw JSON object matching this schema:\n"
            "{\n"
            "  \"savings_recommendations\": [\"tip1\", \"tip2\"],\n"
            "  \"overspending_warnings\": [\"warning1\"],\n"
            "  \"investment_suggestions\": [\"suggestion1\"],\n"
            "  \"budgeting_advice\": [\"advice1\"],\n"
            "  \"financial_health_score\": 85\n"
            "}\n"
            "Ensure the health score is between 1 and 100 based on savings rate, budget discipline, and spending trends. "
            "Return only valid JSON. Do not write explanations outside of the JSON object. Do not include markdown code block syntax (like ```json)."
        )

        user_prompt = (
            f"Analyze this financial data:\n\n"
            f"Income Records:\n{json.dumps(income_summary, indent=2)}\n\n"
            f"Expense Records:\n{json.dumps(expense_summary, indent=2)}\n\n"
            f"Active Budgets:\n{json.dumps(budget_summary, indent=2)}\n\n"
            f"Please generate the personalized advice now."
        )

        # 1. Try Gemini Integration
        if settings.AI_PROVIDER == "gemini" and settings.GEMINI_API_KEY:
            try:
                logger.info("Calling Google Gemini API...")
                genai.configure(api_key=settings.GEMINI_API_KEY)
                model = genai.GenerativeModel("gemini-1.5-flash")
                
                response = await model.generate_content_async(
                    f"{system_instruction}\n\n{user_prompt}",
                    generation_config={"response_mime_type": "application/json"}
                )
                
                # Parse response
                result_json = json.loads(response.text.strip())
                return AdvisorResponse(**result_json)
            except Exception as e:
                logger.error(f"Gemini AI advisor call failed: {e}. Falling back to OpenAI or rule-based.")

        # 2. Try OpenAI Integration
        if (settings.AI_PROVIDER == "openai" or settings.OPENAI_API_KEY) and settings.OPENAI_API_KEY:
            try:
                logger.info("Calling OpenAI API...")
                client = AsyncOpenAI(api_key=settings.OPENAI_API_KEY)
                completion = await client.chat.completions.create(
                    model="gpt-3.5-turbo",
                    messages=[
                        {"role": "system", "content": system_instruction},
                        {"role": "user", "content": user_prompt}
                    ],
                    response_format={"type": "json_object"},
                    temperature=0.7
                )
                
                result_json = json.loads(completion.choices[0].message.content.strip())
                return AdvisorResponse(**result_json)
            except Exception as e:
                logger.error(f"OpenAI advisor call failed: {e}. Falling back to rule-based.")

        # 3. Fallback to Rule-Based Advisor
        logger.info("Generating advice using local rule-based system.")
        return cls._generate_rule_based_fallback(incomes, expenses, budgets)
