from fastapi import APIRouter, Depends, HTTPException, Query, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.mongodb import get_database
from app.core.dependencies import get_current_user
from app.schemas.expense import ExpenseCreate, ExpenseUpdate, ExpenseResponse
from app.services.expense_service import ExpenseService
from app.utils.response import success_response
from typing import Dict, Any, List, Optional

router = APIRouter(prefix="/expenses", tags=["Expenses"])

@router.post("", response_model=Dict[str, Any], status_code=status.HTTP_201_CREATED)
async def create_expense(
    expense_in: ExpenseCreate,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Create a new expense transaction."""
    user_id = current_user["_id"]
    expense = await ExpenseService.create_expense(db, user_id, expense_in)
    return success_response(data=expense, message="Expense created successfully")

@router.get("", response_model=Dict[str, Any])
async def get_expenses(
    start_date: Optional[float] = Query(None, description="Start date timestamp in ms"),
    end_date: Optional[float] = Query(None, description="End date timestamp in ms"),
    category: Optional[str] = Query(None, description="Filter by category"),
    min_amount: Optional[float] = Query(None, description="Filter by minimum amount"),
    max_amount: Optional[float] = Query(None, description="Filter by maximum amount"),
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Get list of expenses with optional query filters."""
    user_id = current_user["_id"]
    expenses = await ExpenseService.get_expenses(
        db=db,
        user_id=user_id,
        start_date=start_date,
        end_date=end_date,
        category=category,
        min_amount=min_amount,
        max_amount=max_amount
    )
    return success_response(data=expenses, message="Expenses retrieved successfully")

@router.get("/{id}", response_model=Dict[str, Any])
async def get_expense(
    id: str,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Get details of a single expense by ID."""
    user_id = current_user["_id"]
    expense = await ExpenseService.get_expense_by_id(db, user_id, id)
    return success_response(data=expense, message="Expense retrieved successfully")

@router.put("/{id}", response_model=Dict[str, Any])
async def update_expense(
    id: str,
    expense_in: ExpenseUpdate,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Update details of an existing expense."""
    user_id = current_user["_id"]
    expense = await ExpenseService.update_expense(db, user_id, id, expense_in)
    return success_response(data=expense, message="Expense updated successfully")

@router.delete("/{id}", response_model=Dict[str, Any])
async def delete_expense(
    id: str,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Delete an expense record."""
    user_id = current_user["_id"]
    await ExpenseService.delete_expense(db, user_id, id)
    return success_response(message="Expense deleted successfully")
