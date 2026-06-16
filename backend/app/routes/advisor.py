from fastapi import APIRouter, Depends, HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.mongodb import get_database
from app.core.dependencies import get_current_user
from app.schemas.advisor import AdvisorRequest, AdvisorResponse
from app.services.ai_advisor_service import AIAdvisorService
from app.services.income_service import IncomeService
from app.services.expense_service import ExpenseService
from app.services.budget_service import BudgetService
from app.utils.response import success_response
from typing import Dict, Any

router = APIRouter(prefix="/advisor", tags=["AI Advisor"])

@router.post("/analyze", response_model=Dict[str, Any])
async def analyze_finances(
    request: AdvisorRequest,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """
    Analyze the user's financial status and generate recommendations.
    Accepts customized datasets in the request body, or defaults to database records.
    """
    user_id = current_user["_id"]
    
    # 1. Resolve Income Data
    incomes = request.income_data
    if incomes is None:
        incomes = await IncomeService.get_incomes(db, user_id)
        
    # 2. Resolve Expense Data
    expenses = request.expense_data
    if expenses is None:
        expenses = await ExpenseService.get_expenses(db, user_id)
        
    # 3. Resolve Budget Data
    budgets = request.budget_data
    if budgets is None:
        budgets = await BudgetService.get_budgets(db, user_id)
        
    # 4. Generate Analysis
    try:
        analysis = await AIAdvisorService.analyze_finances(
            incomes=incomes,
            expenses=expenses,
            budgets=budgets
        )
        return success_response(data=analysis.model_dump(), message="Financial analysis completed successfully")
    except Exception as e:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail=f"Financial analysis failed: {str(e)}"
        )
