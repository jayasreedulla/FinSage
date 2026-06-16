from fastapi import APIRouter, Depends, HTTPException, status
from motor.motor_asyncio import AsyncIOMotorDatabase
from app.database.mongodb import get_database
from app.core.dependencies import get_current_user
from app.schemas.budget import BudgetCreate, BudgetUpdate, BudgetResponse
from app.services.budget_service import BudgetService
from app.utils.response import success_response
from typing import Dict, Any, List

router = APIRouter(prefix="/budget", tags=["Budgets"])

@router.post("", response_model=Dict[str, Any], status_code=status.HTTP_201_CREATED)
async def set_budget(
    budget_in: BudgetCreate,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Set or update a budget limit for a category."""
    user_id = current_user["_id"]
    budget = await BudgetService.create_or_update_budget(db, user_id, budget_in)
    return success_response(data=budget, message="Budget saved successfully")

@router.get("", response_model=Dict[str, Any])
async def get_budgets(
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Retrieve all category budgets configured by the user."""
    user_id = current_user["_id"]
    budgets = await BudgetService.get_budgets(db, user_id)
    return success_response(data=budgets, message="Budgets retrieved successfully")

@router.put("/{id}", response_model=Dict[str, Any])
async def update_budget(
    id: str,
    budget_in: BudgetUpdate,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Modify the limit of an existing budget."""
    user_id = current_user["_id"]
    budget = await BudgetService.update_budget(db, user_id, id, budget_in)
    return success_response(data=budget, message="Budget updated successfully")

@router.delete("/{id}", response_model=Dict[str, Any])
async def delete_budget(
    id: str,
    current_user: Dict[str, Any] = Depends(get_current_user),
    db: AsyncIOMotorDatabase = Depends(get_database)
):
    """Remove a budget configuration."""
    user_id = current_user["_id"]
    await BudgetService.delete_budget(db, user_id, id)
    return success_response(message="Budget deleted successfully")
