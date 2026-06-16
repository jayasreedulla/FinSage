from pydantic import BaseModel, Field
from typing import List, Optional
from app.schemas.expense import ExpenseResponse
from app.schemas.income import IncomeResponse
from app.schemas.budget import BudgetResponse

class AdvisorRequest(BaseModel):
    income_data: Optional[List[IncomeResponse]] = Field(default=None, description="Optional custom list of income transactions. If omitted, database records are used.")
    expense_data: Optional[List[ExpenseResponse]] = Field(default=None, description="Optional custom list of expenses. If omitted, database records are used.")
    budget_data: Optional[List[BudgetResponse]] = Field(default=None, description="Optional custom list of category budgets. If omitted, database records are used.")

class AdvisorResponse(BaseModel):
    savings_recommendations: List[str] = Field(..., description="Tips and actionable recommendations on how the user can save money.")
    overspending_warnings: List[str] = Field(..., description="Alerts indicating categories where the user is over budget or spending too fast.")
    investment_suggestions: List[str] = Field(..., description="Recommendations for investing extra savings based on their current profile.")
    budgeting_advice: List[str] = Field(..., description="General suggestions for optimizing category budgets.")
    financial_health_score: int = Field(..., ge=1, le=100, description="Overall financial health score from 1 (poor) to 100 (excellent).")
